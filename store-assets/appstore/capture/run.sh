#!/usr/bin/env bash
# Captures the App Store screens and clips on an iOS simulator with no hand work (Tasks#2269).
#
# Runs on a Mac (the GitHub macOS runner in .github/workflows/store-screenshots.yml). Needs the
# debug simulator build already installed on the booted device, and `maestro` on the PATH.
#
# Usage: run.sh <iphone|ipad> <out folder> [--clips]
#
# Output: <out>/<set>/<shot id>.png for each shot in plan.json, and with --clips
#         <out>/video/<clip id>.mov. The shot ids are the ids in plan.json: the renderer reads them.
#
# How it works: the debug build reads user defaults `slnStoreScreenshots` (Premium, Night theme,
# first-run screens skipped) and `slnOpenWebLink` (a screen to open at launch), which this script
# sets with `defaults write` in the simulator. Maestro flows in flows/ then tap to the screen and
# take the picture. A shot that fails is reported and skipped; the script exits 1 at the end if any
# shot is missing, so the workflow shows red and still uploads what it has.
set -u

SET="${1:?set: iphone or ipad}"
OUT="${2:?output folder}"
CLIPS="no"; [ "${3:-}" = "--clips" ] && CLIPS="yes"

HERE="$(cd "$(dirname "$0")" && pwd)"
FLOWS="$HERE/flows"
BUNDLE="me.spacelaunchnow.spacelaunchnow"
SHOTS="$OUT/$SET"
VIDEO="$OUT/video"
LOGS="$OUT/logs/$SET"
mkdir -p "$SHOTS" "$LOGS"
[ "$CLIPS" = "yes" ] && mkdir -p "$VIDEO"
FAILED=""

sim() { xcrun simctl "$@"; }

set_defaults() { # <web link or empty>
  sim spawn booted defaults write "$BUNDLE" slnStoreScreenshots -bool YES
  if [ -n "$1" ]; then
    sim spawn booted defaults write "$BUNDLE" slnOpenWebLink -string "$1"
  else
    sim spawn booted defaults delete "$BUNDLE" slnOpenWebLink 2>/dev/null || true
  fi
}

# shot <id> <flow file> <web link or empty>
# The picture comes from `simctl io screenshot` after the flow ends, so it is the real display
# (status bar and Dynamic Island included). The flow also takes a Maestro picture, kept in the logs.
shot() {
  local id="$1" flow="$2" link="$3"
  echo "::group::shot $SET/$id"
  set_defaults "$link"
  ( cd "$LOGS" && maestro test -e SHOT="$id" "$FLOWS/$flow" ) >"$LOGS/$id.log" 2>&1
  local code=$?
  tail -n 25 "$LOGS/$id.log"
  if [ $code -eq 0 ]; then
    sim io booted screenshot "$SHOTS/$id.png" >>"$LOGS/$id.log" 2>&1
  fi
  if [ $code -ne 0 ] || [ ! -s "$SHOTS/$id.png" ]; then
    echo "::warning::shot $SET/$id failed (maestro exit $code)"
    # Keep what the screen showed, to see why it failed.
    sim io booted screenshot "$LOGS/$id-failed.png" >/dev/null 2>&1 || true
    FAILED="$FAILED $id"
  fi
  echo "::endgroup::"
}

# clip <id> <flow file> <web link or empty>: record the screen while the flow runs.
clip() {
  local id="$1" flow="$2" link="$3"
  echo "::group::clip $SET/$id"
  set_defaults "$link"
  xcrun simctl io booted recordVideo --codec=h264 --force "$VIDEO/$id.mov" >"$LOGS/$id-record.log" 2>&1 &
  local rec=$!
  sleep 2
  ( cd "$LOGS" && maestro test -e SHOT="$id" "$FLOWS/$flow" ) >"$LOGS/$id.log" 2>&1
  local code=$?
  kill -INT "$rec" 2>/dev/null
  wait "$rec" 2>/dev/null
  tail -n 15 "$LOGS/$id.log"
  if [ $code -ne 0 ] || [ ! -s "$VIDEO/$id.mov" ]; then
    echo "::warning::clip $id failed (maestro exit $code)"
    FAILED="$FAILED clip-$id"
  fi
  echo "::endgroup::"
}

# push_banner: leave the app, send a real notification payload through the simulator and
# take the picture while the banner is on screen.
push_banner() { # <out png or empty>
  set_defaults ""
  ( cd "$LOGS" && maestro test "$FLOWS/to-home-screen.yaml" ) >"$LOGS/to-home-screen.log" 2>&1 || true
  sim push booted "$BUNDLE" "$HERE/notification.apns" >>"$LOGS/push.log" 2>&1
  sleep 2
  if [ -n "$1" ]; then sim io booted screenshot "$1" >>"$LOGS/push.log" 2>&1; fi
}

# A clean, Apple-style status bar: 9:41, full battery, full signal, no carrier name.
sim status_bar booted override --time "9:41" --dataNetwork wifi --wifiMode active --wifiBars 3 \
  --cellularMode active --cellularBars 4 --operatorName "" --batteryState charged --batteryLevel 100 || true
sim ui booted appearance dark || true

set_defaults ""
# The system asks for notification permission once. The app asks from Settings, so a flow taps through it.
( cd "$LOGS" && maestro test "$FLOWS/grant-notifications.yaml" ) >"$LOGS/grant-notifications.log" 2>&1 || echo "::warning::could not grant notifications"
tail -n 12 "$LOGS/grant-notifications.log"

# Diagnostic: the same Home screen started with simctl, not Maestro, to tell a driver effect from an app layout fault.
set_defaults ""
sim terminate booted "$BUNDLE" >/dev/null 2>&1 || true
sim launch booted "$BUNDLE" >>"$LOGS/diag.log" 2>&1 || true
sleep 25
sim io booted screenshot "$LOGS/diag-plain-launch-home.png" >>"$LOGS/diag.log" 2>&1 || true

# ---- screenshots ----------------------------------------------------------------------------
shot 01-schedule    home.yaml            ""
shot 03-live-video  launch-video.yaml    ""
shot 04-filters     schedule-filter.yaml ""
shot 05-starship    open-link.yaml       "https://spacelaunchnow.app/starship"
shot 07-astronauts  open-link.yaml       "https://spacelaunchnow.app/astronaut"
shot 08-rockets     open-link.yaml       "https://spacelaunchnow.app/vehicle"
shot 09-mission     launch-mission.yaml  ""
shot 10-news        news-tab.yaml        ""

echo "::group::shot $SET/02-alerts"
push_banner "$SHOTS/02-alerts.png"
[ -s "$SHOTS/02-alerts.png" ] || FAILED="$FAILED 02-alerts"
echo "::endgroup::"

# Shot 06 (widgets) is a Home Screen shot. The flow that adds the widget (flows/add-widgets.yaml)
# does not work yet: on 2026-12-29 it added Apple's Maps and Calendar widgets, not ours, so it is
# off by default and the shot stays a DRAFT. Run with WIDGETS=yes to try it.
WIDGET_MISSING="yes"
if [ "${WIDGETS:-no}" = "yes" ]; then
  BEFORE_WIDGETS="$FAILED"
  shot 06-widgets add-widgets.yaml ""
  WIDGET_MISSING="no"
  case "$FAILED" in *06-widgets*) WIDGET_MISSING="yes"; FAILED="$BEFORE_WIDGETS" ;; esac
fi

# ---- clips ----------------------------------------------------------------------------------
if [ "$CLIPS" = "yes" ]; then
  clip 01 home.yaml            ""
  clip 03 launch-video.yaml    ""
  clip 04 schedule-filter.yaml ""
  clip 05 open-link.yaml       "https://spacelaunchnow.app/starship"
  # 02 (the alert) and 06 (the Home Screen) are clips of the system, recorded by hand-off:
  set_defaults ""
  xcrun simctl io booted recordVideo --codec=h264 --force "$VIDEO/02.mov" >"$LOGS/02-record.log" 2>&1 &
  rec=$!
  sleep 2
  push_banner ""
  sleep 4
  kill -INT "$rec" 2>/dev/null; wait "$rec" 2>/dev/null
  [ -s "$VIDEO/02.mov" ] || FAILED="$FAILED clip-02"
fi

echo "Shots saved:"; ls -1 "$SHOTS" || true
[ "$WIDGET_MISSING" = "yes" ] && echo "::warning::06-widgets not captured: the widget flow is off by default"
if [ -n "$FAILED" ]; then
  echo "Missing:$FAILED"
  exit 1
fi
