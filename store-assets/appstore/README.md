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
| `raw/iphone/`, `raw/ipad/` | Where the captures go, as `<shot id>.png`. Empty until captured. |

The look follows the SLN Web Night theme (Contracts `brand/social/tokens.json`): canvas `#030916`, ink `#eef2f8`, muted `#9aa8bf`, accent `#6ab2ff`.

## Rules for the captions

- Each caption names one feature. The first three work alone: what the app does, the alert before liftoff, live video.
- No claim without a source. Each shot has a `proof` path in `plan.json`. No "#1", no counts we cannot show.
- A caption names a Premium feature as Premium (the widgets). All three iOS widgets show an upsell to a user without Premium.
- No caption promises that notification filters hold. Reviews say the location filter does not hold. Shot 2 says only that alerts arrive.
- The captions hold search words: "rocket launch schedule", "launch alerts", "launch video", "Starship", "widgets", "astronauts".

## Capture

One real device capture per shot, taken by hand. Apple wants real app screens, so there is no mock-up and no Android capture.

1. iPhone with a 6.9 inch screen (Pro Max). The capture is 1290x2796, 1320x2868 or 1260x2736; the renderer scales it. iPad: 13 inch, 2064x2752.
2. A Premium account (no ads, widgets unlocked), English, Night theme, full battery, full signal, no personal notifications.
3. One launch for shots 1, 3 and 9: a launch that is Go, has a photo and a live stream, and is well known. The schedule decides it on the day.
4. Take the screenshot with the side button and volume up. Save it as `raw/iphone/<shot id>.png`. The "capture" line in `plan.json` says what to show.

## Render

```
node render.mjs --contact-sheet                 # both sets into ./out (ignored by git)
node render.mjs --set iphone --only 01-schedule # one shot
```

Needs Playwright and sharp. It uses a local install, else `SpaceLaunchNow-Tycho/node_modules` next to this repo, else `TYCHO_NODE_MODULES`. A shot with no raw capture is drawn as a labelled DRAFT wireframe, and the command exits with code 2. A DRAFT is never store-ready.

## Upload

Not here. After a yes on the task issue, Caleb uploads the PNGs in App Store Connect, or a later task adds an upload job. `fastlane/Fastfile` skips screenshots today.
