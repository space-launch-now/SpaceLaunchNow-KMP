# Compose state and performance audit (December 2026)

Task: [Tasks#2194](https://github.com/ItsCalebJones/SpaceLaunchNow-Tasks/issues/2194)
Code audited: `main` at `2cd36727`. The audit read the code only. It changed no code.

## Method

- **Standard.** The `compose-expert` skill references: `state-management.md`, `performance.md`, `side-effects.md` and `lists-scrolling.md`. These follow the Android Compose guidance. The android/skills library has no Compose state or performance skill, so the audit used these references.
- **Inventory.** A script found every `@Composable` function in `composeApp`, `androidApp` and `wearApp` (not the generated API clients). It found 862 functions: 665 real composables and 197 previews. The reviewers corrected the list by hand and added 4 composables that the script missed.
- **Review.** Seven reviewers each read one slice of the source in full. They graded each composable and wrote down each issue with a fixed code (see [Issue codes](#issue-codes)). I checked the most serious findings against the source myself: `launch.net!!`, the stale `uiState` in News & Events, `koinInject()` ViewModels, the tab state in plain `remember`, and the schedule rows with no key.
- **Not measured.** Compose compiler reports were not available: Kotlin 2.4.21 wrote empty report files for this module. The audit also has no frame timing, because the repo has no Macrobenchmark module. The grades come from reading the code, not from runtime data.

## Grades

| Grade | Meaning | Count | Share |
|---|---|---|---|
| A | Follows the guidance | 353 | 53% |
| B | Minor issues only | 245 | 37% |
| C | Real state or performance risk on a path users use often | 50 | 8% |
| D | Defect: crash, leak, stale state, wrong behavior, or jank on a hot path | 17 | 3% |

### Overall verdict

UI performance is **good at the component level and weak at a few hubs**.

- Most leaf components are small, stateless and hoisted. Most list items have keys. Paging uses `derivedStateOf`. Most countdowns tick inside their own leaf, so the home screen does not recompose every second.
- The risk is in a small number of hubs:
  - the app shell (`AdaptiveAppScaffold`, `App.kt`)
  - the schedule list
  - the space station and starship screens
  - the settings and onboarding screens, which hold their own state
  - the Wear app
- `collectAsState()` is still used 94 times. `collectAsStateWithLifecycle()` is used 79 times. These collectors keep running in the background on Android.
- Project-level gaps:
  - **No baseline profile.** First-run and cold-start Compose code runs interpreted until the JIT warms up. This is likely the single largest perf win that costs no UI change.
  - **No stability config and no `kotlinx.collections.immutable`.** Strong skipping is on (Kotlin 2.4), so this matters only where a caller makes new list instances on each emission. The reviewers found 15 such places.
  - **No Macrobenchmark or JankStats.** There is no way to measure jank or startup, so regressions go unseen.

### By area

GPA uses A=4, B=3, C=2, D=1.

| Area | Composables | A | B | C | D | GPA |
|---|---|---|---|---|---|---|
| ui/layout (app shell) | 5 | 0 | 4 | 0 | 1 | 2.60 |
| wear/ui/launch | 10 | 5 | 1 | 0 | 4 | 2.70 |
| ui/schedule | 9 | 2 | 4 | 3 | 0 | 2.89 |
| ui/starship | 26 | 10 | 9 | 6 | 1 | 3.08 |
| ui/spacestation | 23 | 8 | 10 | 4 | 1 | 3.09 |
| ui/home | 51 | 18 | 25 | 6 | 2 | 3.16 |
| ui/detail | 63 | 25 | 32 | 4 | 2 | 3.27 |
| ui/compose (shared) | 51 | 20 | 27 | 4 | 0 | 3.31 |
| ui/settings | 49 | 27 | 14 | 6 | 2 | 3.35 |
| ui/astronaut | 19 | 9 | 9 | 1 | 0 | 3.42 |
| ui/rockets | 20 | 11 | 8 | 0 | 1 | 3.45 |
| ui/newsevents | 13 | 10 | 0 | 2 | 1 | 3.46 |
| ui/subscription | 31 | 17 | 12 | 2 | 0 | 3.48 |
| ui/ads | 60 | 35 | 21 | 3 | 1 | 3.50 |
| ui/agencies | 22 | 12 | 9 | 1 | 0 | 3.50 |
| ui/onboarding | 43 | 26 | 14 | 2 | 1 | 3.51 |
| ui/components | 27 | 15 | 12 | 0 | 0 | 3.56 |
| ui/event | 19 | 13 | 4 | 2 | 0 | 3.58 |
| ui/weather | 36 | 25 | 10 | 1 | 0 | 3.67 |
| Other (theme, widgets, platform, i18n, util, domain, small screens) | 88 | 65 | 20 | 3 | 0 | — |

### Most common issues

| Code | Issue | Rows | In C/D rows |
|---|---|---|---|
| M1 | Reusable component has no `modifier` parameter | 104 | 11 |
| P4 | Heavy work in composition is not remembered | 40 | 15 |
| S1 | `collectAsState()` instead of `collectAsStateWithLifecycle()` | 36 | 22 |
| P9 | `SubcomposeAsyncImage` in list items | 32 | 10 |
| S7 | `koinInject` inside a reusable component | 30 | 12 |
| P7 | New objects made on each recomposition in a hot path | 26 | 7 |
| S3 | Stale capture or wrong `remember` keys | 25 | 12 |
| E2 | Side effect (mostly logging) in the composition body | 22 | 5 |
| M2 | Composable longer than about 250 lines | 21 | 15 |
| M3 | Business logic in UI | 21 | 16 |
| S2 | ViewModel passed into or looked up in a non-screen composable | 20 | 11 |
| P1 | Lazy items without a stable key | 14 | 6 |

## Findings to fix first

Ranked by user impact. Full detail, with the fix for each, is in the slice reports.

### Defects (D)

1. **Home hero card crashes when a launch has no NET.** `launch.net!!` is used, but `Launch.net` is nullable. [`NextUpView.kt:220`](../../../composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/NextUpView.kt). Slice D.
2. **App shell rebuilds the NavHost when the nav bar shows or hides.** `content()` is called in three branches of `AdaptiveAppScaffold` (`:105`, `:165`, `:176`). Going from a tab to a detail screen can drop `rememberSaveable` state and the scroll position. The reviewer found this by reading the code. Confirm it on a device: scroll Home, open a launch, go back. Slice C.
3. **ViewModels obtained with `koinInject()`.** `OnboardingPaywallScreen.kt:135` and `DebugSettingsScreen.kt:98-99` get ViewModels that are registered with `viewModelOf`. They are not tied to a `ViewModelStore`, so `onCleared()` never runs, and a new composition makes a new instance. Use `koinViewModel()`. Slice E.
4. **Onboarding paywall can lose its "completed" write after a purchase.** The write starts in a composition scope, and the screen leaves at once, which can cancel it (`OnboardingPaywallScreen.kt:177-185`). The paywall can show again on the next start. Move the write into the ViewModel. Slice E.
5. **News & Events tabs fall out of sync after a swipe back.** `LaunchedEffect(pagerState)` reads `uiState` from its first composition (`NewsEventsScreen.kt:171-180`). Use `rememberUpdatedState`. Slice D.
6. **Launch detail tab resets to Overview after back navigation.** The tab index is plain `remember` (`PhoneLaunchDetailContent.kt:84`). Use `rememberSaveable`. Slice A.
7. **Launch timeline never moves to "passed" while the screen is open.** `remember(net, relativeTime)` with no time source (`TimelineCard.kt:68-76`). Slice A.
8. **Seed colour picker ignores outside changes.** It keeps HSV state in `remember {}` with no key, so it does not show the saved colour, a palette tap or a Reset (`ThemeCustomizationScreen.kt:821-826`). Slice E.
9. **iOS ISS map resets the user's zoom and rebuilds every overlay on each 10 s tick** (`IssMapView.ios.kt:123-170`). Slice F.
10. **iOS inline banners ignore the ad cover.** They stay visible under sheets, dialogs and the keyboard. This is an AdMob overlap policy risk. Android checks `isAdCovered()` (`SmartBannerAd.ios.kt:259-346`). Slice B.
11. **Starship history draws up to 50 cards at once inside one lazy item** (`StarshipHistoryTimeline.kt:130-171`). Slice F.
12. **`RocketDetailScreen` reuses the list ViewModel.** This causes extra network calls on each visit, and a list error can replace a rocket that already loaded. Slice G.
13. **Wear:**
    - The detail countdown ticks at 1 Hz for a display that changes once a minute, and keeps running in the background and in ambient mode.
    - Each load starts one more 30 s ViewModel ticker, and the UI never reads what the tickers write.
    - The list countdown text is frozen at first composition.
    - Nothing navigates to the Settings screen.

    Slice G.

### High-traffic risks (C)

1. **Schedule rows have no `key` or `contentType`** (`ScheduleScreen.kt:541`, `itemsIndexed(launches.subList(...))`). Slice D.
2. **`SubcomposeAsyncImage` in list items** on schedule, news, events, home, astronauts, starship and space station. Each image makes a subcomposition. Use `AsyncImage` with a placeholder painter. Slices C, D, F and G.
3. **Space station detail recomposes in full on each ISS tick.** Nine flows are collected with `collectAsState` at the screen root (`SpaceStationDetailScreen.kt:33-41`). Slice F.
4. **The countdown on home cards recomposes every second,** even when it shows only a date (`CountdownWidget.kt:300-322`). Slice C.
5. **Values that change every frame are read in composition.** `SharedDetailTitle` reads the scroll offset (`SharedDetailScaffold.kt:315-338`). `LiveIndicator` reads its pulse alpha (`LiveIndicator.kt:37-56`). Move both reads into `graphicsLayer {}` or `drawBehind {}`. Slice C.
6. **The holiday offer sheet recomposes 20 times a second** during its close countdown (`HolidayOfferSheet.kt`, `tickMs = 50L`). Slice B.
7. **Home section loaders run again each time you scroll back** (`ResponsiveHomeContent.kt:213, 257, 288`), and the pull-to-refresh indicator never shows (`HomeScreen.kt:134-177`). Slice D.
8. **`WithPreloadedAds` calls `content()` from two places,** so the whole app subtree rebuilds when consent resolves (`AdSupport.android.kt`, `AdSupport.ios.kt`). Slice B.
9. **The theme is built twice** (`App.kt:308` and `AdaptiveAppScaffold.kt:88`). Both copies collect flows without lifecycle awareness. `App.kt` also collects `subscriptionState` and never reads it, logs during composition, and registers two routes twice. Slice C.
10. **DI and entitlement logic inside reusable UI:**
    - the ad-free check in every banner (`PremiumFeatureGate.kt:414-442`)
    - `HomeUpgradeRow`
    - `LaunchWeatherSection`
    - the event agency rows, which each look up a `LaunchViewModel`
    - `SupportUsScreen`, which calls `koinInject` inside a lazy `item {}`

    Slices A, B, D and F.

### Project-level actions

1. Add a baseline profile module (`androidx.baselineprofile`) and a Macrobenchmark for startup and for scrolling Home and Schedule.
2. Replace every `collectAsState()` that collects a ViewModel or repository flow with `collectAsStateWithLifecycle()`. This is a mechanical change at 36 sites.
3. Add a lint rule or detekt-compose rules (`compose:vm-injection-check`, `compose:modifier-missing-check`, `compose:remember-missing-check`, `compose:lambda-param-event-trailing`) so that these issues do not return.
4. Delete dead composables: `LaunchListView`, the unused onboarding and settings helpers listed in slice E, and the empty `starship/components/UpdateCard.kt`.

## Full inventory

Each slice report lists every non-preview composable in its slice. Each row gives the location, the kind, the state source, the grade and the issue codes. The findings in each report say what is wrong, why it matters, and how to fix it.

| Slice | Areas | Composables | Report |
|---|---|---|---|
| A | ui/detail, ui/event, ui/video | 86 | [slice-a-detail-event.md](slice-a-detail-event.md) |
| B | ui/ads, ui/subscription, ui/offer, ui/winback, ui/preload | 98 | [slice-b-ads-billing.md](slice-b-ads-billing.md) |
| C | ui/compose, ui/components, ui/theme, ui/layout, root files | 133 | [slice-c-shared-shell.md](slice-c-shared-shell.md) |
| D | ui/home, ui/schedule, ui/explore, ui/newsevents, ui/roadmap, widgets, ui/about | 94 | [slice-d-home-schedule.md](slice-d-home-schedule.md) |
| E | ui/settings, ui/onboarding | 93 | [slice-e-settings-onboarding.md](slice-e-settings-onboarding.md) |
| F | ui/weather, ui/starship, ui/spacestation | 85 | [slice-f-weather-starship-station.md](slice-f-weather-starship-station.md) |
| G | ui/agencies, ui/rockets, ui/astronaut, wearApp | 76 | [slice-g-explore-wear.md](slice-g-explore-wear.md) |

## Issue codes

State:

| Code | Issue |
|---|---|
| S1 | `collectAsState()` where `collectAsStateWithLifecycle()` should be used |
| S2 | A ViewModel or repository is passed into, or looked up in, a non-screen composable |
| S3 | `remember` keys are wrong, or a stale value is captured without `rememberUpdatedState` |
| S4 | State is lost where `rememberSaveable` is needed |
| S5 | A boxed primitive is held in `mutableStateOf` |
| S6 | A derived value is computed in composition and not remembered |
| S7 | DI lookup inside a leaf component |
| S8 | A ViewModel holds Compose state, or an event is modelled as state |

Effects:

| Code | Issue |
|---|---|
| E1 | `LaunchedEffect` keys are wrong |
| E2 | A side effect runs in the composition body |
| E3 | `DisposableEffect` has no cleanup, or the cleanup is wrong |
| E4 | `rememberCoroutineScope` is misused |

Performance:

| Code | Issue |
|---|---|
| P1 | Lazy items have no key |
| P2 | Lazy items have no `contentType` |
| P3 | Unbounded data is shown in a non-lazy list |
| P4 | Heavy work in composition |
| P5 | A value that changes fast is read in composition, not deferred to layout or draw |
| P6 | Skipping is defeated by new unstable instances |
| P7 | Objects are allocated in a hot path |
| P8 | Nested scrolling on the same axis |
| P9 | Image loading cost |
| P10 | A ticker high in the tree recomposes a large subtree |

Structure:

| Code | Issue |
|---|---|
| M1 | No `modifier` parameter |
| M2 | Composable longer than about 250 lines |
| M3 | Business logic in UI |
