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
# sets with `defaults write` in the simulator. A Maestro flow in flows/ taps to the screen. The
# picture is then taken with `simctl io screenshot`, so it is the real display. A shot that fails is
# reported and skipped; the script exits 1 at the end if any shot is missing, so the workflow shows
# red and still uploads what it has.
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

# run_flow <log name> <flow file> <web link or empty>: set the demo state and run one Maestro flow.
run_flow() {
  set_defaults "$3"
  ( cd "$LOGS" && maestro test "$FLOWS/$2" ) >"$LOGS/$1.log" 2>&1
  local code=$?
  tail -n 15 "$LOGS/$1.log"
  return $code
}

# with_recording <clip id> <command...>: record the screen to <video>/<id>.mov while the command runs.
# The recorder is started as a plain command (not a shell function) so the SIGINT reaches simctl.
with_recording() {
  local id="$1"; shift
  xcrun simctl io booted recordVideo --codec=h264 --force "$VIDEO/$id.mov" >"$LOGS/$id-record.log" 2>&1 &
  local rec=$!
  sleep 2
  "$@"
  local code=$?
  kill -INT "$rec" 2>/dev/null
  wait "$rec" 2>/dev/null
  [ $code -eq 0 ] && [ -s "$VIDEO/$id.mov" ]
}

# shot <id> <flow file> <web link or empty>
shot() {
  echo "::group::shot $SET/$1"
  if run_flow "$1" "$2" "$3"; then
    sim io booted screenshot "$SHOTS/$1.png" >>"$LOGS/$1.log" 2>&1
  fi
  if [ ! -s "$SHOTS/$1.png" ]; then
    echo "::warning::shot $SET/$1 failed"
    sim io booted screenshot "$LOGS/$1-failed.png" >/dev/null 2>&1 || true # what the screen showed
    FAILED="$FAILED $1"
  fi
  echo "::endgroup::"
}

# clip <id> <flow file> <web link or empty>
clip() {
  echo "::group::clip $SET/$1"
  with_recording "$1" run_flow "$1" "$2" "$3" || { echo "::warning::clip $1 failed"; FAILED="$FAILED clip-$1"; }
  echo "::endgroup::"
}

# push_banner [out png] [seconds to wait after the shot]: leave the app, send a notification through the simulator and, when a
# path is given, take the picture while the banner is on screen.
push_banner() {
  run_flow to-home-screen to-home-screen.yaml "" || true
  sim push booted "$BUNDLE" "$HERE/notification.apns" >>"$LOGS/push.log" 2>&1
  sleep 2
  if [ -n "${1:-}" ]; then sim io booted screenshot "$1" >>"$LOGS/push.log" 2>&1; fi
  sleep "${2:-0}"
  return 0
}

# A clean, Apple-style status bar: 9:41, full battery, full signal, no carrier name.
sim status_bar booted override --time "9:41" --dataNetwork wifi --wifiMode active --wifiBars 3 \
  --cellularMode active --cellularBars 4 --operatorName "" --batteryState charged --batteryLevel 100 || true
sim ui booted appearance dark || true

# The system asks for notification permission once. The app asks from Settings, so a flow taps through it.
run_flow grant-notifications grant-notifications.yaml "" || echo "::warning::could not grant notifications"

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

# Shot 06 (widgets) is not captured. A flow that adds our widget to the Home Screen is not built:
# the first try added Apple's Maps and Calendar widgets instead. The shot stays a DRAFT.
echo "::warning::06-widgets is not captured (no working flow yet)"

# ---- clips ----------------------------------------------------------------------------------
if [ "$CLIPS" = "yes" ]; then
  clip 01 home.yaml            ""
  clip 03 launch-video.yaml    ""
  clip 04 schedule-filter.yaml ""
  clip 05 open-link.yaml       "https://spacelaunchnow.app/starship"
  echo "::group::clip $SET/02"
  with_recording 02 push_banner "" 4 || { echo "::warning::clip 02 failed"; FAILED="$FAILED clip-02"; }
  echo "::endgroup::"
fi

echo "Shots saved:"; ls -1 "$SHOTS" || true
if [ -n "$FAILED" ]; then
  echo "Missing:$FAILED"
  exit 1
fi
