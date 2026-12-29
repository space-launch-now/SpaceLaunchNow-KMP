# App Store preview video: shot list

Task: [Tasks#2269](https://github.com/ItsCalebJones/SpaceLaunchNow-Tasks/issues/2269). Proposal, not approved.

**Length:** 24 seconds, in 6 shots. The store allows 15 to 30 seconds.
**Sound:** none needed. A preview plays muted in search results, so every shot carries a burned-in caption, the same words as the screenshots. Add a quiet music bed only if Caleb wants one.
**Source:** screen recordings from the iOS simulator job (`capture/`), portrait, on a Premium account, with the same launch as the screenshots. The video shows the app in use: no title cards of more than a second, no device frame.
**Size:** 886x1920 for the 6.9 inch set. Check the size in App Store Connect when uploading. H.264, 30 fps, at most 500 MB, 15 to 30 seconds.

| # | Time | What the screen shows | Caption (burned in) |
|---|---|---|---|
| 1 | 0 to 4 s | Home tab. The next launch, the countdown ticking. | Every launch, counted down |
| 2 | 4 to 8 s | A launch alert arrives on the lock screen. Swipe to open it. | Alerts before liftoff |
| 3 | 8 to 13 s | Launch detail. The video player starts the stream. | Watch launches live |
| 4 | 13 to 17 s | Schedule tab. Open the filter, pick an agency, the list changes. | Find any launch fast |
| 5 | 17 to 21 s | Explore tab. Starship page, then astronauts. | Starship. Astronauts. Rockets. |
| 6 | 21 to 24 s | Home Screen with the widgets, then the app icon. | Space Launch Now |

The first 3 seconds decide whether a person keeps watching, so shot 1 opens on motion (the countdown) and the first caption is on screen at once. No claim without a source: the captions are the screenshot captions.

## Build

The simulator job records clips 01 to 05 (`capture/run.sh --clips`, artifact `appstore-raw`, `video/NN.mov`). Clip 06 (Home Screen with the widgets) is not recorded: the widget flow does not work yet. With the clips in `raw/video/`:

```
ffmpeg -i raw/video/NN.mov -vf "scale=886:1920,drawtext=...caption..." -r 30 -c:v libx264 -pix_fmt yuv420p part-NN.mp4
ffmpeg -f concat -safe 0 -i parts.txt -c copy preview.mp4
```
