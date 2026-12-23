# Slice F: ui/weather, ui/starship, ui/spacestation

## Summary
- Composables reviewed: 85 (plus 8 previews, not graded). The script list was complete: 93 `@Composable` functions in the slice files, all 93 in the JSON. Counted in: the `expect` IssMapView, the 3 `actual`s, 1 desktopTest helper and 17 value-returning helpers. `UpdateCard.kt` in starship/components is an empty file (0 lines).
- Grades: A 43 / B 29 / C 11 / D 2
- Overall quality: Weather is the cleanest area: small stateless leaves, one Premium gate and good effect use. But `LaunchWeatherSection` fetches data and looks up DI inside the UI. Starship has a good screen-level pattern (`collectAsStateWithLifecycle`, keyed paginated grids, `derivedStateOf` load-more), but its history timeline draws up to 50 cards at once inside one lazy item. Space station collects 9 flows with `collectAsState` at the screen root, so each 10 s ISS position tick recomposes the whole detail screen. The iOS map also resets the user's zoom on each tick.

## Inventory
| # | Composable | Location | Kind | State source | Grade | Issues |
|---|---|---|---|---|---|---|
| 1 | `IssMapView` (android actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/IssMapView.android.kt:35` | platform | params; `remember(orbitPath)` segments; marker/camera state; LaunchedEffect | C | behaviour (re-centres interactive map every tick), P7, P4 |
| 2 | `SpaceStationDetailLoadingView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailLoadingView.kt:42` | screen | stateless params | A | — |
| 3 | `SpaceStationDetailErrorView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailLoadingView.kt:84` | screen | stateless params | A | — |
| 4 | `SpaceStationDetailScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailScreen.kt:25` | screen | VM StateFlow via `collectAsState` (9x); DisposableEffect lifecycle observer | C | S1, P10, P4 |
| 5 | `SpaceStationDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailView.kt:82` | screen | stateless params | C | P6, P10 |
| 6 | `SpaceStationDetailContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailView.kt:127` | section | params; local `remember` (isMapFullscreen) | C | M2, P6, P10, S4 |
| 7 | `IssPositionInfoSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailView.kt:433` | section | stateless params | A | — |
| 8 | `CrewCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/CrewCard.kt:39` | section | stateless params | B | dead code (only previews call it) |
| 9 | `CrewMemberItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/CrewCard.kt:62` | list item | stateless params | B | P9 |
| 10 | `DockingLocationsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/DockingLocationsCard.kt:48` | section | stateless params | B | M1 (modifier on each child, several root nodes), P4 (small) |
| 11 | `DockedVehicleItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/DockingLocationsCard.kt:86` | list item | stateless params | B | P9, P4 (small) |
| 12 | `ExpeditionInfoCard` (ExpeditionDetailItem) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/ExpeditionInfoCard.kt:53` | section | stateless params | B | P9, P4 (small) |
| 13 | `ExpeditionInfoCard` (ExpeditionMiniItem) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/ExpeditionInfoCard.kt:181` | section | stateless params | A | — |
| 14 | `CrewMemberRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/ExpeditionInfoCard.kt:238` | list item | stateless params | B | P9 (also 96 dp error icon in a 48 dp slot) |
| 15 | `IssMapView` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/IssMapView.kt:16` | platform | declaration only | A | — |
| 16 | `OwnerAgenciesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/OwnerAgenciesCard.kt:44` | section | stateless params | B | M1 (modifier on each child, several root nodes) |
| 17 | `AgencyItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/OwnerAgenciesCard.kt:71` | list item | stateless params | A | — |
| 18 | `PositionCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/PositionCard.kt:40` | section | stateless params | B | dead code (no callers) |
| 19 | `StationReportsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/StationReportsCard.kt:36` | section | local `remember` (showAll) | B | S4, M1 (several root nodes) |
| 20 | `StationSpecsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/StationSpecsCard.kt:44` | section | stateless params | B | M1 (header outside modifier), P4 (small) |
| 21 | `StatItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/StationSpecsCard.kt:166` | leaf | stateless params | A | — |
| 22 | `StarshipScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/StarshipScreen.kt:69` | screen | VM StateFlow via `collectAsStateWithLifecycle` (20x); pager state; local `remember` | B | unused `selectedTab` collect, S2 (NavController passed down) |
| 23 | `StarshipEventsTab` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipEventsTab.kt:57` | section | stateless params | C | P1, P2, S2 |
| 24 | `EventListCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipEventsTab.kt:195` | list item | stateless params | C | P9, P4 (small) |
| 25 | `StarshipHistoryTimeline` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipHistoryTimeline.kt:61` | section | stateless params | D | P3, P4, P8 |
| 26 | `NextLaunchTimelineCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipHistoryTimeline.kt:181` | leaf | stateless params | A | — |
| 27 | `HistoryTimelineCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipHistoryTimeline.kt:269` | list item | `remember(launch)` title | B | P4 (small date format) |
| 28 | `YearDivider` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipHistoryTimeline.kt:361` | leaf | stateless params | A | — |
| 29 | `TimelineConnector` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipHistoryTimeline.kt:449` | leaf | stateless params | A | — |
| 30 | `StarshipOverviewTab` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipOverviewTab.kt:74` | section | stateless params | B | S2 (NavController) |
| 31 | `TabletOverviewLayout` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipOverviewTab.kt:159` | section | `rememberScrollState` | C | P3, S2 |
| 32 | `PhoneOverviewLayout` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipOverviewTab.kt:299` | section | stateless params | C | P1, P2, P3/P8 (giant item), S2 |
| 33 | `StalenessIndicator` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipOverviewTab.kt:414` | leaf | none | A | — |
| 34 | `ProgramInfoCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipOverviewTab.kt:433` | leaf | stateless params | A | — |
| 35 | `StarshipVehiclesTab` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipVehiclesTab.kt:62` | section | stateless params; AnimatedContent; back handler | B | style (19 params; group into one UI state) |
| 36 | `ConfigurationsView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipVehiclesTab.kt:138` | section | stateless params | B | P2 |
| 37 | `VehiclesView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipVehiclesTab.kt:266` | section | stateless params | A | — |
| 38 | `VehicleSectionHeader` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleCommonComponents.kt:20` | leaf | stateless params | A | — |
| 39 | `VehicleErrorState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleCommonComponents.kt:43` | leaf | stateless params | A | — |
| 40 | `VehicleEmptyState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleCommonComponents.kt:72` | leaf | stateless params | A | — |
| 41 | `SpacecraftConfigCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleConfigCards.kt:43` | list item | stateless params | B | P9, P7 (small grid) |
| 42 | `LauncherConfigCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleConfigCards.kt:126` | list item | stateless params | B | P9, P7 (small grid) |
| 43 | `ConfigCardShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleConfigCards.kt:217` | leaf | none | A | — |
| 44 | `SpacecraftGridCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleGridCards.kt:45` | list item | stateless params | C | P9, P7 |
| 45 | `LauncherGridCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleGridCards.kt:138` | list item | stateless params | C | P9, P7 |
| 46 | `SpacecraftGrid` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleGrids.kt:40` | section | `rememberLazyStaggeredGridState`; `remember(keys){derivedStateOf}`; LaunchedEffect | B | P2, duplicate of LaunchersGrid |
| 47 | `LaunchersGrid` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleGrids.kt:132` | section | same as SpacecraftGrid | B | P2, duplicate of SpacecraftGrid |
| 48 | `LaunchWeatherLine` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherLine.kt:45` | leaf | stateless params | A | — |
| 49 | `stormInAmber` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherLine.kt:98` | value | params + theme | A | — |
| 50 | `LaunchWeatherSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSection.kt:35` | section | `koinInject` x4; `produceState` repository fetch; prefs Flow via `collectAsState`; local `remember` | C | S7, S2, M3, S1, S4 |
| 51 | `LaunchWeatherSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:92` | dialog | `rememberModalBottomSheetState`; slots | A | — |
| 52 | `LaunchWeatherSheetContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:112` | section | stateless params; `rememberScrollState` | B | M1 |
| 53 | `UnitSwitch` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:175` | leaf | stateless params | A | — |
| 54 | `CreditLink` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:195` | leaf | stateless params | A | — |
| 55 | `WeatherDetailsBody` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:235` | section | stateless params | A | — |
| 56 | `WeatherFacts` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:249` | section | stateless params | A | — (short fixed grid; forEach is fine) |
| 57 | `speedText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:277` | value | params + resources | A | — |
| 58 | `percentFact` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:287` | value | params + resources | A | — |
| 59 | `FactTile` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:291` | leaf | stateless params | A | — |
| 60 | `WeatherHours` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:318` | section | stateless params; CompositionLocals | B | P4 (small: t0 search each recomposition) |
| 61 | `HourCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:348` | list item | stateless params | A | — |
| 62 | `weatherTileColor` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:386` | value | theme | A | — |
| 63 | `WeatherSourceText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSheet.kt:393` | leaf | stateless params | B | M1 |
| 64 | `WeatherDetailsGate` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:81` | section (slot wrapper) | delegates to PremiumFeatureGate | A | — |
| 65 | `WeatherPremiumBadge` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:94` | leaf | via `hasPaidWeatherDetails` (DI + collectAsState) | B | M1, S7, S1 |
| 66 | `hasPaidWeatherDetails` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:111` | value | `koinInject` repo; StateFlow via `collectAsState` | B | S7, S1 |
| 67 | `WeatherDetailsUnlocked` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:118` | section | params + `hasPaidWeatherDetails` | B | S7 (indirect) |
| 68 | `WeatherDetailsLocked` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:137` | section | params; LaunchedEffect(Unit) analytics | B | S7 (default `watchAd` slot), P7 (cold) |
| 69 | `WeatherRewardedOffer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:196` | section | `koinInject<TemporaryPremiumAccess>` | B | S7 |
| 70 | `WatchAdButton` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:215` | leaf | stateless params | A | — |
| 71 | `UnlockTimeBar` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherDetailsGate.kt:231` | leaf | offer state (ticking time read in the leaf) | A | — |
| 72 | `WeatherSkyIcon` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherIcons.kt:62` | leaf | stateless params | A | — |
| 73 | `WindArrow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherIcons.kt:81` | leaf | stateless params | A | — |
| 74 | `skySummaryText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:99` | value | resources | A | — |
| 75 | `sheetWhenText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:131` | value | params + resources | A | — |
| 76 | `thunderstormColor` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:175` | value | theme | A | — |
| 77 | `temperatureText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:179` | value | resources | A | — |
| 78 | `temperatureShortText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:188` | value | resources | A | — |
| 79 | `speedUnitText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:192` | value | resources | A | — |
| 80 | `windText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:198` | value | resources | A | — |
| 81 | `extraFactText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:212` | value | resources | A | — |
| 82 | `rememberWeatherLineText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/WeatherText.kt:228` | value | resources | B | S6 (name says `remember`, nothing is remembered) |
| 83 | `IssMapView` (desktop actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/IssMapView.desktop.kt:20` | platform | stateless params | A | — |
| 84 | `WithEnv` (test helper) | `composeApp/src/desktopTest/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherUiTest.kt:101` | test | `koinApplication {}` built in composition | B | P4 (Koin app rebuilt on each recomposition; test only) |
| 85 | `IssMapView` (iOS actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/IssMapView.ios.kt:41` | platform | `remember` native objects; UIKitView factory/update | D | behaviour (zoom reset each tick), E2, P4 |

## Findings (C and D first, then notable B)

### Starship history timeline draws all launches at once inside one lazy item — High — P3, P4, P8
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipHistoryTimeline.kt:130-171`; hosted as one `item {}` at `StarshipOverviewTab.kt:377-386` (phone) and inside a `verticalScroll` Column at `StarshipOverviewTab.kt:173-176, 238` (tablet).
- What: The VM loads up to 50 history launches (`StarshipViewModel.loadHistoryLaunches`, `limit = 50`). The timeline groups them with `groupBy` on each recomposition. It then draws every launch with `forEach` in a Column: a 140 dp `AsyncImage` card per launch, each row measured with `IntrinsicSize.Min`.
- Why it matters: The LazyColumn cannot recycle or defer anything inside the one item. When the user scrolls to the timeline, about 50 cards with images and an intrinsic measure pass per row compose in one frame, which is a clear jank point. On a tablet the whole tab is a `verticalScroll` Column, so all 50 cards compose before the tab first shows. `groupBy` and the year calculation run again on each recomposition of the item.
- Fix: Make the timeline LazyListScope content, not a composable. Put a `fun LazyListScope.starshipHistoryTimeline(...)` in the phone LazyColumn, with `item(key = "year_$year", contentType = "year")` and `items(launches, key = { it.id }, contentType = { "launch" })`. Do the grouping once, in the VM or in `remember(historyLaunchesState.data) { data.groupBy { … } }`. Make the tablet layout a LazyColumn too, or a two-pane layout with a lazy timeline pane.

### iOS ISS map resets the user's zoom and rebuilds every overlay on each tick — High — behaviour, E2, P4
- Where: `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/IssMapView.ios.kt:50-51, 123-170`
- What: The `update` block runs on each recomposition, which happens at least every 10 s when the position changes. It calls `setRegion(... 5_000_000 m span ...)` even when `isInteractive = true`; the comment says "even in interactive mode for now to debug". It also removes and re-adds all orbit polylines when `orbitPath` has not changed. Two `log.i` calls run in the composition body on every recomposition.
- Why it matters: In the fullscreen map dialog, every 10 s the map jumps back to the ISS and loses the user's pan and zoom, so the interactive mode does not work. The polyline rebuild allocates C arrays and new overlays on every tick, and the `log.i` lines fill the release log.
- Fix: Keep the last-applied position and path in `remember` holders. In `update`, call `setRegion` only when `!isInteractive` or on the first fix, and keep the current span: `setCenterCoordinate(coord, animated = true)`. Rebuild polylines only when `orbitPath !== lastPath`. Move the logs into a `LaunchedEffect(currentPosition)` at debug level, or remove them.

### Space station screen recomposes in full on each ISS position tick — Medium — S1, P10, P6
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailScreen.kt:33-41`; `SpaceStationDetailView.kt:98-107` (new `listOf` for `backgroundColors`), `SpaceStationDetailView.kt:170-177, 215-222` (new `VideoPlayerConfig(...)`).
- What: The screen collects 9 VM flows with `collectAsState()` at the root, including `issPosition` and `issPositionData`, which change every 10 s (`POSITION_UPDATE_INTERVAL_MS`). Each tick recomposes the screen, `SpaceStationDetailView` and `SpaceStationDetailContent`. A new `backgroundColors` list goes to `SharedDetailScaffold` on every pass. `VideoPlayerConfig` comes from the external chaintech library, so Compose treats it as unstable and compares it by instance; a new instance goes to `VideoPlayerCard` on every pass.
- Why it matters: Every 10 s the scaffold, the video player card (possibly a live stream) and the content column recompose, though only the map marker and four numbers changed. With `collectAsState` the collection also goes on while the screen is in the back stack. The manual ON_PAUSE observer stops tracking, which limits the waste.
- Fix: Use `collectAsStateWithLifecycle()` for all 9 flows. Hoist the constants: `remember(colorScheme) { listOf(...) }` for the colours, and a top-level `private val IssPlayerConfig = VideoPlayerConfig(...)`. Keep the position out of the root: pass `issPosition: () -> LatLng?` (a lambda that reads the State) to the map section, or collect `issPosition` inside a small `IssLiveSection` composable, so that only that subtree recomposes on each tick.

### SpaceStationDetailContent is one 300-line function — Medium — M2, S4
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/SpaceStationDetailView.kt:127-426`
- What: Video, expeditions (three branches that repeat almost the same loop), map, fullscreen dialog, specs, agencies, docking, ad and reports are all in one body. `isMapFullscreen` is a plain `remember` inside the `issPosition != null` branch (line 270).
- Why it matters: With one large restart scope, the 10 s tick re-runs all of it. If the position goes null for one emission, the fullscreen dialog closes, and a rotation also closes it.
- Fix: Split into `IssVideoAndExpeditions`, `IssMapSection` (which owns the tick) and `StationInfoSections`. Hoist `var isMapFullscreen by rememberSaveable { mutableStateOf(false) }` above the null check.

### LaunchWeatherSection fetches data and looks up DI inside the UI — Medium — S7, S2, M3, S1, S4
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/weather/LaunchWeatherSection.kt:40-53`; called from `ui/detail/compose/components/CombinedLaunchOverviewCard.kt:195` (launch detail screen).
- What: The section calls `koinInject` for the repository, preferences, environment and analytics. It fetches with `produceState { repository.getLaunchWeather(launch.id) }` and collects `preferences.unitsFlow` with `collectAsState`. `showSheet` is a plain `remember`.
- Why it matters: The launch detail ViewModel does not own the weather. A pull-to-refresh on the detail screen does not refresh it, and the section cannot be previewed or tested without a Koin context (the test needs the `WithEnv` helper). The fetch runs again each time the section re-enters composition; the repository's memory cache keeps that cheap. The units flow is collected while the screen is in the background. The open sheet closes on rotation.
- Fix: Expose `weather: StateFlow<LaunchWeather?>` and `units` from the launch detail VM, collect both with `collectAsStateWithLifecycle()` in the screen, and pass `weather`, `system`, `onUnitsChange` and `onTrack` down. Use `rememberSaveable(launch.id) { mutableStateOf(false) }` for `showSheet`.

### Starship lists have no keys or content types — Medium — P1, P2
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/StarshipEventsTab.kt:105` (`items(events)`); `StarshipOverviewTab.kt:364` (`LazyRow items(allUpdates)`); the LazyColumns at `StarshipEventsTab.kt:80` and `StarshipOverviewTab.kt:310` mix headers, video, cards and the timeline with no `contentType`.
- What: The items use position as identity, and the lists mix item types.
- Why it matters: After a refresh that adds or reorders events, item state and the remembered image requests attach to the wrong rows, and scroll position can jump. Without `contentType`, the lazy layout cannot reuse compositions by type.
- Fix: `items(events, key = { it.id }, contentType = { "event" })`, `items(allUpdates, key = { it.id })`, and a `contentType` on each `item {}`.

### SubcomposeAsyncImage and per-pass Brush in grid and list items — Medium — P9, P7
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/starship/components/VehicleGridCards.kt:61, 103, 154, 197`; `VehicleConfigCards.kt:62, 92, 145, 175`; `StarshipEventsTab.kt:218`; space station: `CrewCard.kt:77`, `DockingLocationsCard.kt:106`, `ExpeditionInfoCard.kt:70, 249`.
- What: Every card uses `SubcomposeAsyncImage` with a `loading` slot. The grid cards also build `Brush.verticalGradient(listOf(...))` on every recomposition.
- Why it matters: `SubcomposeAsyncImage` runs a subcomposition per item. In the paginated staggered grids (Spacecraft/Launchers) and the events list, this adds cost to every item that scrolls in. It is the documented slow path for list items. The Brush and list allocations repeat for each visible item on each pass.
- Fix: Use `AsyncImage` with a `placeholder` painter, or a `Modifier.shimmer()` box behind it shown via `onState`. Hoist the gradient to a top-level `private val BottomScrim = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))`. The space station cards are short fixed lists, so they are graded B.

### Android ISS map re-centres the interactive map on each tick — Low — behaviour, P7, P4
- Where: `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/spacestation/components/IssMapView.android.kt:149-168, 177-192, 210-215`
- What: `LaunchedEffect(googleCurrentPosition, mapLoaded)` animates the camera to the ISS on every position change, also when `isInteractive = true`. `MapProperties`, `MapUiSettings` and a `String.format` snippet are rebuilt on every recomposition.
- Why it matters: In fullscreen the user's pan snaps back every 10 s. The zoom is kept, so this is milder than on iOS. The other rebuilds are small.
- Fix: Skip the follow-camera when `isInteractive` (or offer a "follow" toggle). Hoist the properties with `remember(isInteractive) { MapUiSettings(...) }` and `remember { MapProperties(...) }`.

### Notable B items
- Space station cards put the caller's `modifier` on an inner Card, and on every child in a loop (`DockingLocationsCard.kt:74`, `OwnerAgenciesCard.kt:57`). Several of them (`StationSpecsCard.kt:54`, `StationReportsCard.kt:45`) also emit more than one root node: a header Text outside the modified Card. Give each one a single root Column that takes `modifier`.
- `hasPaidWeatherDetails()` (`WeatherDetailsGate.kt:111-114`) and `WeatherRewardedOffer` (`:201`) inject repositories inside leaves (S7). Pass `hasPaidDetails: Boolean` and the offer state down from the section or VM.
- `StationReportsCard.kt:43`: `showAll` should be `rememberSaveable` (S4).
- `StarshipScreen.kt:99`: collects `selectedTab` and never reads it, which causes extra recompositions of the screen root. NavController is passed into three tabs (`StarshipOverviewTab`, `StarshipEventsTab`, both layouts); pass `onLaunchClick` / `onEventClick` lambdas instead (S2).
- `rememberWeatherLineText` (`WeatherText.kt:228`) is named like a `remember` function but rebuilds every string on each call. Rename it `weatherLineText` or wrap the non-resource parts in `remember(weather, system)`.
- Dead code: `PositionCard` (no callers), `CrewCard` (only previews call it), and the empty `starship/components/UpdateCard.kt`.
- `SpacecraftGrid` and `LaunchersGrid` (`VehicleGrids.kt`) are copies of each other. They are good, but one generic grid would halve the code. Add `contentType` for the staleness, card and loading-more items.

## Good patterns worth keeping
- `StarshipScreen` collects all 20 flows with `collectAsStateWithLifecycle()` and passes plain values down.
- Paginated grids use stable keys (`"spacecraft_${id}"`) and `remember(hasMore, isLoadingMore) { derivedStateOf { … } }` plus `LaunchedEffect(shouldLoadMore)` for load-more, which is the right pattern.
- `SpaceStationDetailScreen` registers its lifecycle observer in a `DisposableEffect(lifecycleOwner)` with a matching `removeObserver`.
- The Android map does the antimeridian segment split in `remember(orbitPath)` and updates the marker through `rememberMarkerState` in an effect. It also gates camera updates on `mapLoaded`.
- Weather leaves are small, stateless and take `modifier`. The `UnlockTimeBar` countdown is read in the smallest leaf, not high in the tree. `WeatherDetailsLocked` logs its analytics view in a `LaunchedEffect`, not in the body.
- `HistoryTimelineCard` uses `remember(launch)` for the formatted title.
- `LaunchWeatherSheetContent` is split from the modal container so it can be previewed and tested without the sheet.
