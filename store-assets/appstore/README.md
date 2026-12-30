# App Store screenshots

Source for the App Store iPhone and iPad screenshots. Task: [Tasks#2269](https://github.com/ItsCalebJones/SpaceLaunchNow-Tasks/issues/2269).

**Status: proposal.** Nothing here is live. A change to a store listing publishes to the store, so captions, order and screens need a yes on the task issue first. This folder uploads nothing.

## What is here

| Path | What it is |
|---|---|
| `plan.json` | The shots in order: caption, sub line, which screen to capture, the file that proves the claim. |
| `render.mjs` | Puts each raw device capture in the brand frame with its caption, at the App Store size. |
| `video-shot-list.md` | Shot list for the 15 to 30 second preview video. |
| `fonts/` | Schibsted Grotesk and IBM Plex Mono (OFL), from Contracts `brand/social/fonts`. |
| `raw/iphone/`, `raw/ipad/` | Where the captures go, as `<shot id>.png`. The workflow fills them; empty in git. |
| `capture/` | The unattended capture on the iOS simulator (below). |

The look follows the SLN Web Night theme (Contracts `brand/social/tokens.json`): canvas `#030916`, ink `#eef2f8`, muted `#9aa8bf`, accent `#6ab2ff`.

## Rules for the captions

- Each caption names one feature. The first three work alone: what the app does, the alert before liftoff, live video.
- No claim without a source. Each shot has a `proof` path in `plan.json`. No "#1", no counts we cannot show.
- A caption names a Premium feature as Premium (the widgets). All three iOS widgets show an upsell to a user without Premium.
- No caption promises that notification filters hold. Reviews say the location filter does not hold. Shot 2 says only that alerts arrive.
- The captions hold search words: "rocket launch schedule", "launch alerts", "launch video", "Starship", "widgets", "astronauts".

## Capture (no hand work)

A GitHub Actions job takes the raw screens and clips on an iOS simulator. Nobody holds a device.

Run **Store screenshots** (`.github/workflows/store-screenshots.yml`) from the Actions tab. It needs a macOS runner and takes about 40 minutes. It builds the debug app for the simulator (no signing), boots an iPhone 17 Pro Max (1320x2868) and an iPad Pro 13-inch (2064x2752), runs the Maestro flows in `capture/flows/`, and saves:

- `appstore-raw`: `iphone/<shot id>.png`, `ipad/<shot id>.png`, `video/<clip id>.mov`
- `appstore-store-ready`: the rendered set (`node render.mjs`) and the contact sheets
- `appstore-logs`: the Maestro logs and the build log

It uploads nothing to a store and uses no signing or App Store Connect secret.

How the app gets into the right state: the debug build reads two simulator user defaults, set by `capture/run.sh` with `defaults write`. `slnStoreScreenshots` turns on Premium (no ads), the Night theme and skips the first-run screens. `slnOpenWebLink` opens a screen at launch (Starship, astronauts, rockets). The code is `composeApp/src/iosMain/.../StoreScreenshotMode.kt`. It does nothing in a release build.

| Where | What |
|---|---|
| `capture/run.sh` | Boots nothing itself. Sets the state, runs one flow per shot, records the clips, saves the files. |
| `capture/flows/*.yaml` | One Maestro flow per screen; files that start with `_` are shared steps. Change a flow to change which screen a shot shows. |
| `capture/notification.apns` | The alert pushed for shot 02 with `simctl push`. |
| `capture/pick-device.py` | Picks the newest simulator of a kind. |

The data is the live API on the day of the run, so the launch shown is the next one. Captions live in `plan.json`: change them and run the **render** job again, with no new capture.

What the first runs (2026-12-29) showed:

- 9 of 10 shots are captured on the iPhone and on the iPad. Shot 02 is a notification banner over the Home Screen (sent with `simctl push`), not the lock screen. The text of that banner is a sample in `capture/notification.apns`.
- Shot 06 (widgets) is not captured. The one try at a flow added Apple's own Maps and Calendar widgets, not ours, so there is no widget flow. The shot stays a DRAFT.
- Shot 03 shows the video card with its play button, not a playing stream, and the page is scrolled so text runs under the status bar.
- Clips 01 to 05 are recorded (`video/NN.mov`, from the simulator). Clip 06 (Home Screen with the widgets) is not.
- On the iPhone 17 Pro Max simulator (iOS 26.5) the Home, Schedule and News top bars draw under the status bar, so the title overlaps the time. Starship, astronauts and rockets do not. A plain `simctl launch` shows the same, so it is the app, not the capture. Shots 01, 04 and 10 carry it until the app is fixed.
- The widget gallery shows the raw keys `widget_next_up_name` and `widget_next_up_description` where a name and a description should be.

## Render

```
node render.mjs --contact-sheet                 # both sets into ./out (ignored by git)
node render.mjs --set iphone --only 01-schedule # one shot
```

Needs Playwright and sharp. It uses a local install, else a `SpaceLaunchNow-Tycho` checkout in a parent folder, else `TYCHO_NODE_MODULES`. A shot with no raw capture is drawn as a labelled DRAFT wireframe, and the command exits with code 2. A DRAFT is never store-ready.

## Upload

Not here. After a yes on the task issue, Caleb uploads the PNGs in App Store Connect, or a later task adds an upload job. `fastlane/Fastfile` skips screenshots today.
