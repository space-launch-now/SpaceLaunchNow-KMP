# Slice G: ui/agencies, ui/rockets, ui/astronaut, wearApp

## Summary
- Composables reviewed: 76 (plus 10 previews, not graded). The script missed 3 Wear composables, which I added: `SettingsScreen`, `WearTheme` and `wearHorizontalPadding`. All 70 commonMain entries in the slice were real.
- Grades: A 40 / B 28 / C 3 / D 5
- Overall quality: The phone screens are sound. They hoist state, use `items(key = { it.id })` and drive paging from `derivedStateOf`, so most issues are minor (`collectAsState` without lifecycle, a few public components without `modifier`). The real defects are in the Wear app: a 1 Hz countdown loop that keeps running when the app is in the background, ViewModel tickers that stack up, list countdowns that never update, and a Settings screen that nothing navigates to. On the phone, `RocketDetailScreen` reuses the list ViewModel, which makes extra network calls on every visit and can show an error screen over loaded content.

## Inventory
| # | Composable | Location | Kind | State source | Grade | Issues |
|---|---|---|---|---|---|---|
| 1 | `AgencyDetailScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/AgencyDetailScreen.kt:16` | screen | VM StateFlow x3 via collectAsState | B | S1, E2 (unused logger looked up on every recomposition, line 21) |
| 2 | `AgencyFilterSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/AgencyFilterSheet.kt:74` | section (sheet) | stateless params + local remember | B | S4 (unapplied search text uses `remember`) |
| 3 | `AgencyListScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/AgencyListScreen.kt:78` | screen | VM StateFlow via collectAsState; derivedStateOf for paging | B | S1, S4 (showFilterSheet) |
| 4 | `LoadingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/AgencyListScreen.kt:262` | leaf | none | A | |
| 5 | `ErrorContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/AgencyListScreen.kt:282` | leaf | stateless params | A | |
| 6 | `EmptyContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/AgencyListScreen.kt:321` | leaf | none | A | |
| 7 | `AgencyDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:112` | section | stateless params | B | M1, P6 (new `listOf` colors on each recomposition; cold) |
| 8 | `AgencyDetailContentInBody` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:133` | section | params + CompositionLocal | A | |
| 9 | `AgencyOverviewCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:257` | section | stateless params | B | P9 (one SubcomposeAsyncImage, size-bound, detail only), P4 (buildList each recomposition; cheap) |
| 10 | `AgencyLaunchStatistics` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:423` | section | stateless params | A | |
| 11 | `AgencyLandingStatistics` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:501` | section | stateless params | A | |
| 12 | `AgencySpacecraftLandingStatistics` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:561` | section | stateless params | A | |
| 13 | `VehiclesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:601` | section | stateless params | A | |
| 14 | `StatCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:647` | leaf | stateless params | A | |
| 15 | `AgencyDetailErrorView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:706` | leaf | stateless params | B | M1 |
| 16 | `AgencyDetailLoadingView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyDetailView.kt:781` | leaf | stateless params | B | M1 |
| 17 | `AgencyListView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:67` | screen (unused) | stateless params | B | M1; dead code (no callers) |
| 18 | `AgencyList` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:127` | section (unused) | stateless params | B | P1 (`items(agencies)` without key, line 135); dead code |
| 19 | `AgencyListItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:145` | list item | stateless params | C | P8/P3 (a LazyRow nested in every list row, line 223), P1 (LazyRow items have no key), M1 |
| 20 | `LoadingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:248` | leaf | none | A | |
| 21 | `ErrorContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:258` | leaf | stateless params | A | |
| 22 | `EmptyContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:296` | leaf | none | A | |
| 23 | `AstronautDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautDetailView.kt:66` | screen | VM StateFlow via collectAsState | B | S1; empty `LaunchedEffect(astronautId) {}` (line 74) is dead code |
| 24 | `LoadingView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautDetailView.kt:142` | leaf | stateless params | A | |
| 25 | `ErrorView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautDetailView.kt:164` | leaf | stateless params | A | |
| 26 | `AstronautFilterSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautFilterSheet.kt:95` | section (sheet) | stateless params + local remember | B | M2 (~420 lines, repeated segmented-row blocks), S4 |
| 27 | `AstronautListScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautListScreen.kt:79` | screen | VM StateFlow via collectAsState; derivedStateOf for paging | B | S1, S4 (showFilterSheet) |
| 28 | `LoadingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautListScreen.kt:284` | leaf | none | A | |
| 29 | `ErrorContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautListScreen.kt:304` | leaf | stateless params | A | |
| 30 | `EmptyContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/AstronautListScreen.kt:343` | leaf | none | A | |
| 31 | `AstronautCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautCard.kt:55` | list item | stateless params | C | P9 (SubcomposeAsyncImage in a LazyColumn item, line 95) |
| 32 | `AstronautFlightHistoryCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautFlightHistoryCard.kt:36` | section | stateless params | A | forEach over flights is fine: a short, bounded list |
| 33 | `AstronautInfoCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautInfoCard.kt:40` | section | local remember (isExpanded) | B | S4 (expand state lost on rotation; minor) |
| 34 | `AstronautLinksCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautLinksCard.kt:50` | section | stateless params | A | |
| 35 | `LinkItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautLinksCard.kt:119` | leaf | stateless params | A | (`url` param unused) |
| 36 | `SocialMediaLinkItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautLinksCard.kt:160` | leaf | stateless params | A | |
| 37 | `AstronautPersonalInfoCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautPersonalInfoCard.kt:44` | section (unused) | stateless params | B | dead code (only previews call it); duplicates AstronautStatsCard |
| 38 | `getStatusColor` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautPersonalInfoCard.kt:125` | value-returning helper | params | B | M3 (picks colour by matching English status names); duplicate |
| 39 | `AstronautProfileCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautProfileCard.kt:68` | list item (crew Column) | stateless params | B | P9 (2 x SubcomposeAsyncImage per card; used in a short crew Column, so the cost is bounded) |
| 40 | `AstronautStatsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautStatsCard.kt:61` | section | stateless params | B | P4 (ISO duration parse x2, not remembered; cold) |
| 41 | `getStatusColor` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautStatsCard.kt:201` | value-returning helper | params | B | M3; duplicate of #38 |
| 42 | `RocketDetailScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/RocketDetailScreen.kt:16` | screen | list VM (`RocketViewModel`) StateFlow via collectAsState | D | S1, M3, wrong behaviour (shares list VM; see findings) |
| 43 | `RocketListScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/RocketListScreen.kt:78` | screen | VM StateFlow via collectAsState; derivedStateOf for paging | B | S1, S4 (showFilterSheet) |
| 44 | `LoadingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/RocketListScreen.kt:286` | leaf | none | A | |
| 45 | `ErrorContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/RocketListScreen.kt:306` | leaf | stateless params | A | |
| 46 | `EmptyContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/RocketListScreen.kt:345` | leaf | none | A | |
| 47 | `RocketDetailLoadingView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailLoadingErrorViews.kt:40` | leaf | stateless params | B | M1 |
| 48 | `RocketDetailErrorView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailLoadingErrorViews.kt:73` | leaf | stateless params | B | M1 |
| 49 | `RocketDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:68` | section | stateless params | B | M1, P6 (new `listOf` colors; cold) |
| 50 | `RocketDetailContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:88` | section | params + CompositionLocal | A | |
| 51 | `RocketInfoCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:148` | section | stateless params | A | |
| 52 | `DescriptionCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:183` | section | stateless params | A | |
| 53 | `PerformanceCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:209` | section | stateless params | A | |
| 54 | `CapacityCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:252` | section | stateless params | A | |
| 55 | `LaunchStatsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:279` | section | stateless params | A | |
| 56 | `LandingStatsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:317` | section | stateless params | A | |
| 57 | `InfoRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketDetailView.kt:349` | leaf | stateless params | A | |
| 58 | `RocketFilterSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketFilterSheet.kt:98` | section (sheet) | stateless params + local remember | B | M2 (~286 lines), S4 |
| 59 | `FilterSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketFilterSheet.kt:390` | section | local remember + debounce LaunchedEffect | B | P3 (dropdown composes every option at once, line 504), duplicate of #60 |
| 60 | `FilterSectionByName` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketFilterSheet.kt:547` | section | local remember + debounce LaunchedEffect | B | P3 (line 661), duplicate of #59 |
| 61 | `RocketListItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/compose/RocketListItem.kt:43` | list item | stateless params | B | M1 |
| 62 | `WearApp` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/WearApp.kt:29` | screen (root/nav) | koinInject + DataStore Flow via collectAsState | C | S1, E2 (log in body, line 44), E1 (deep-link not a key; double navigation, line 49) |
| 63 | `LaunchDetailScreen` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:64` | screen | VM param; StateFlow via collectAsState | D | S1, E1 (each run of the effect starts one more VM ticker), unused `onOpenOnPhone` param |
| 64 | `LaunchDetailContent` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:78` | section | stateless params; TLC state | B | P4 (title split + date format in composition), P7 (Brush per recomposition; cold) |
| 65 | `IconRow` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:284` | leaf | stateless params | A | |
| 66 | `CountdownSegments` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:318` | leaf (ticker) | local mutableStateOf + LaunchedEffect loop | D | P10 / battery: 1 Hz loop for a minute display that keeps running in the background and in ambient |
| 67 | `ScaleToFitHorizontally` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:349` | platform (layout) | none | A | |
| 68 | `CountdownSegment` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:374` | leaf | stateless params | A | |
| 69 | `CountdownColon` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:390` | leaf | none | A | |
| 70 | `LaunchListScreen` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchListScreen.kt:46` | screen | VM param; StateFlow via collectAsState | D | S1, wrong behaviour (`onSettingsClick` dropped; Settings unreachable) |
| 71 | `LaunchListContent` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchListScreen.kt:59` | section | stateless params; TLC state | A | keys present; `hPadding` unused |
| 72 | `LaunchCard` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchListScreen.kt:132` | list item | remember(launch) | D | S3 (countdown text frozen at first composition, line 140) |
| 73 | `PremiumGateScreen` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/premium/PremiumGateScreen.kt:41` | screen | rememberCoroutineScope in onClick | A | |
| 74 | `SettingsScreen` (missed by script) | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/settings/SettingsScreen.kt:22` | screen | none | B | unreachable (see #70); version is hard-coded "1.0.0" |
| 75 | `WearTheme` (missed by script) | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/theme/WearTheme.kt:63` | platform (theme) | static color scheme | A | |
| 76 | `wearHorizontalPadding` (missed by script) | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/theme/WearPadding.kt:18` | value-returning helper | LocalConfiguration | A | |

## Findings (C and D first, then notable B)

### Wear countdown ticks every second and keeps running in the background — High — P10, E1
- Where: `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:319-326`
- What: `LaunchedEffect(net) { while (true) { now = Clock.System.now(); delay(1_000) } }`. The display shows only days, hours and minutes, so 59 of every 60 ticks change nothing on screen. Nothing checks the lifecycle or ambient mode. `delay` does not use the frame clock, so the loop keeps waking the CPU after the activity stops (watch face shown, wrist down), for as long as the activity is alive.
- Why it matters: The CPU wakes once a second for as long as the detail screen stays in the back stack. On a watch this costs battery, and Wear OS quality guidance flags it. There is no ambient handling (`WearActivity` has no ambient observer), so the always-on display gets no low-power path.
- Fix: Tick on minute boundaries, and only while the lifecycle is at least STARTED:
  ```kotlin
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(net, lifecycle) {
      lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
          while (true) {
              now = Clock.System.now()
              delay(60_000 - now.toEpochMilliseconds() % 60_000)
          }
      }
  }
  ```
  Drop `remember(now, net)`. `now` changes on every tick, so that remember does nothing.

### Wear detail ViewModel tickers stack up, and the UI never reads their output — High — E1, S8
- Where: `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchDetailScreen.kt:69` (`LaunchedEffect(launchId) { viewModel.loadLaunch(launchId) }`); `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/viewmodel/LaunchDetailViewModel.kt:41,52,77-86`
- What: Each `loadLaunch` call starts a new `while (isActive)` ticker in `viewModelScope` (every 30 s) and never cancels the old one. The effect runs again on every new composition of the destination, for example after activity recreation (font size or locale change), while the ViewModel survives. Each tick writes `uiState.countdown`, which the UI never reads; `CountdownSegments` computes its own value.
- Why it matters: Tickers pile up and run until the ViewModel is cleared, even when the app is in the background. Each tick emits a new `uiState`, so `LaunchDetailContent` and its `TransformingLazyColumn` content recompose for no visible change.
- Fix: Remove `countdown` and `startCountdownTicker` from the ViewModel, because the UI already ticks. Or keep one `Job`, cancel it on reload, and make `loadLaunch` do nothing when the same id is already loaded. Collect with `collectAsStateWithLifecycle()`.

### Wear list countdown is frozen — Medium — S3
- Where: `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchListScreen.kt:140`
- What: `remember(launch) { formatWearCountdown(resources, launch.net) }` reads `Clock.System.now()` once. Nothing makes it compute again until the repository emits a new `CachedLaunch`. The ViewModel also removes past launches only when it receives an emission (`LaunchListViewModel.observeData`).
- Why it matters: A card that says "T-2h 05m" still says so an hour later, and launches that have gone stay in the list until the next data refresh.
- Fix: Hoist one minute-aligned, lifecycle-aware `now` (see the first finding) to `LaunchListContent`. Pass it in, or key on it: `remember(launch.net, nowMinute) { ... }`. One tick per minute for the whole list is cheap.

### Wear Settings screen is unreachable — Medium — wrong behaviour
- Where: `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/launch/LaunchListScreen.kt:49` (param), `:52-55` (not passed on); route declared at `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/WearApp.kt:86,110`
- What: `onSettingsClick` is accepted and then dropped. `LaunchListContent` has no button that calls it, and no other path navigates to `WearScreen.Settings`.
- Why it matters: `SettingsScreen` is dead UI. The same pattern appears in `LaunchDetailScreen`: `onOpenOnPhone` (line 67) is unused, and the screen calls the ViewModel instead.
- Fix: Add a settings `Button` item at the end of the `TransformingLazyColumn` that calls `onSettingsClick`, or delete the route and the parameter.

### RocketDetailScreen reuses the list ViewModel — Medium — M3, S2-style VM misuse, wrong behaviour
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/rockets/RocketDetailScreen.kt:20-24,36`; `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/viewmodel/RocketViewModel.kt:48-51,380-399`
- What: `koinViewModel<RocketViewModel>()` builds the list ViewModel, whose `init` calls `loadRockets()` and `loadFilterOptions()`. The detail fetch and the list load run in parallel and both write the shared `uiState.isLoading` and `uiState.error`. The screen checks `uiState.error` before `rocketDetails`.
- Why it matters: Every rocket detail visit makes extra network calls (page 1 of the list plus filter options). If the list or filter load fails, even after the detail has loaded, the error screen replaces the loaded rocket. Retry then calls only `fetchRocketDetails`, and the next list error can put the error screen back.
- Fix: Give the detail screen its own small `RocketDetailViewModel(id)` with a single `uiState` (sealed Loading/Success/Error), as `AstronautDetailViewModel` does. Collect it with `collectAsStateWithLifecycle()`.

### WearApp navigates twice at start and does not key the deep link — Medium — E1, S1, E2
- Where: `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/WearApp.kt:31,44,49-72`
- What: The `NavHost` already starts at the right destination (line 68). The `LaunchedEffect(hasWearOs)` then navigates to the same route with `popUpTo(start) { inclusive = true }`, which pops the start entry and makes a new one. When the entitlement changes, `startDestination` changes as well, so the nav graph is rebuilt and the effect also navigates. `deepLinkLaunchId` is not an effect key, and it is replayed each time `hasWearOs` turns true. The entitlement DataStore flow uses `collectAsState`, so it keeps collecting in the background. `log.d` runs on every recomposition.
- Why it matters: On cold start the first `LaunchListViewModel` entry is thrown away and made again, which runs a second `refresh()` network call on the watch. A later entitlement sync can reopen a stale deep-link detail screen.
- Fix: Keep `startDestination` fixed (for example the list), or keep it reactive but remove the navigate-to-start call from the effect. Handle the deep link once, with `LaunchedEffect(deepLinkLaunchId)` plus a consumed flag. Use `collectAsStateWithLifecycle(initialValue = null)`. Move the log into the effect.

### LazyRow inside every agency list row — Medium — P8/P3, P1
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/agencies/compose/AgencyListView.kt:223-239` (used by `AgencyListScreen.kt:202` and onboarding `ExplorePage.kt:140`)
- What: Each `AgencyListItem` holds a `LazyRow` for 1–3 country chips, with `items(agency.countries)` and no key.
- Why it matters: Each visible row sets up its own lazy layout, subcomposition and scroll state. This costs much more than a plain row for a few chips, and the cost recurs on every scroll of a paginated list.
- Fix: Use `FlowRow` or a `Row` with `horizontalScroll` for the chips, and add `modifier: Modifier = Modifier`.

### SubcomposeAsyncImage in astronaut list items — Medium — P9
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/astronaut/components/AstronautCard.kt:95` (in the `AstronautListScreen` LazyColumn; also onboarding)
- What: Each card uses `SubcomposeAsyncImage` with `loading` and `error` slots.
- Why it matters: Subcomposition per item makes scrolling slower in a paginated list. The Coil docs advise against it in lazy lists.
- Fix: Use `AsyncImage` with `placeholder`/`error` painters, or `rememberAsyncImagePainter` and draw the shimmer box under it. The same applies, with lower priority, to `AstronautProfileCard.kt:111,189` (short crew Column) and `AgencyDetailView.kt:278` (a single detail image).

### Notable B items
- **S1 everywhere in this slice.** Every screen here uses `collectAsState()`: `AgencyDetailScreen.kt:23-25`, `AgencyListScreen.kt:83`, `AstronautDetailView.kt:72`, `AstronautListScreen.kt:84`, `RocketListScreen.kt:83`, `RocketDetailScreen.kt:21-22`, and Wear `LaunchListScreen.kt:51` and `LaunchDetailScreen.kt:70`. Change them to `collectAsStateWithLifecycle()`. This matters most on Wear.
- **Filter dropdowns compose every option** (`RocketFilterSheet.kt:504,661`). `DropdownMenu` is a scrolling Column, so 100+ programs or families are all composed when the menu opens. Use a `LazyColumn` with `heightIn(max = 400.dp)` inside the menu, or cap the rows shown until the user types. Merge `FilterSection` and `FilterSectionByName`; they differ only in the key selector.
- **Copied list screens.** `AgencyListScreen`, `RocketListScreen` and `AstronautListScreen` are near-identical, including the `LoadingContent`/`ErrorContent`/`EmptyContent` trio, which appears four times. A shared `PagedListScaffold` would fix S1 and S4 once.
- **Dead code:** `AgencyListView` and `AgencyList` (whose list items have no key), and `AstronautPersonalInfoCard`.
- **M1:** `AgencyListItem`, `RocketListItem`, `AgencyDetailView`, `AgencyDetailErrorView`, `AgencyDetailLoadingView`, `RocketDetailView`, `RocketDetailLoadingView` and `RocketDetailErrorView` have no `modifier` parameter.

## Good patterns worth keeping
- Paging trigger: `remember { derivedStateOf { lastVisible >= total - 5 && hasMore && !isLoadingMore } }` with `LaunchedEffect(shouldLoadMore)`. It reads the scroll state in the right place and fires only when the state changes.
- `items(items = ..., key = { it.id })` on all three phone lists and on the Wear `TransformingLazyColumn` list.
- `activeFilterCount` is `remember`ed with the exact filter fields as keys.
- The filter sheets hoist all real state to the ViewModel. Local state holds only text being typed (`remember(searchQuery)` resets it from the source), and the search has a 300 ms `LaunchedEffect(searchQuery)` debounce with a `remember(debounced, options)` filter.
- `ScaleToFitHorizontally` scales in the layout and placement phase (`placeWithLayer { scaleX/scaleY }`), with no recomposition, which is the right way to fit large fonts on Wear.
- Wear uses the current `TransformingLazyColumn`, `transformedHeight` and `SurfaceTransformation` with `ScreenScaffold(scrollState)`, not the older `ScalingLazyColumn`.
- `PremiumGateScreen` launches from `rememberCoroutineScope` only inside `onClick`.
- Lambdas that capture stable values (`openUrl`, `onClick = { onX(item.id) }`) are memoized under strong skipping, so the item lambdas do not defeat skipping.
