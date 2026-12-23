# Slice C: shared components (ui/compose, ui/components), ui/theme, ui/layout app shell, root files (App.kt, Main.kt, Platform*.kt), i18n test harness, util, analytics/navigation, domain/mapper, wear theme

## Summary
- Composables reviewed: 133 (plus 23 previews, not graded: 22 `@Preview` functions and the preview helper `CompactCountdownPreviewContent`). Change from the input list: `AppIconBox` has `@Preview` on it, but it is a real component used on 4 screens, so it is graded.
- Grades: A 77 / B 50 / C 5 / D 1
- Overall quality: most leaf components are small, stateless and cheap. The two detail scaffolds put scroll and image size reads in the layout and draw phases, which is good. The weak points are in the app shell and the hot-path animations. `AdaptiveAppScaffold` puts the NavHost in a different branch for tab routes and for other routes, and it adds a second copy of the theme. `SharedDetailTitle` and `LiveIndicator` read values that change every frame in composition. Each countdown ticks once a second even when it shows no digits.

## Inventory
| # | Composable | Location | Kind | State source | Grade | Issues |
|---|---|---|---|---|---|---|
| 1 | `setOrientationLandscapeFromComposable` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/Platform.android.kt:35` | effect | LocalContext | B | E2 (sets `requestedOrientation` in the composition body with no restore; no callers) |
| 2 | `setOrientationPortraitFromComposable` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/Platform.android.kt:41` | effect | LocalContext | B | E2 (same; no callers) |
| 3 | `setOrientationSensorFromComposable` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/Platform.android.kt:47` | effect | LocalContext | B | E2 (same; no callers) |
| 4 | `getOrientation` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/Platform.android.kt:53` | platform (value) | LocalConfiguration | A | |
| 5 | `PlatformBackHandler` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/components/BackHandler.android.kt:11` | platform | params | A | |
| 6 | `WebView` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.android.kt:24` | platform | AndroidView; local remember | B | S3 (callbacks and `url` are captured once in `factory`) |
| 7 | `initPlatformSpecific` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/PlatformSpecificInit.kt:6` | platform | none (no-op) | A | dead code |
| 8 | `isTabletOrDesktop` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/App.kt:142` | platform (value) | window size class | B | E2 (logs in composition), deprecated but still used by ScheduleScreen |
| 9 | `SpaceLaunchNowApp` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/App.kt:167` | screen (root) | DataStore and VM flows via `collectAsState`; koinInject; local remember | C | S1, E2, M2, M3, unused `subscriptionState`, duplicate nav routes |
| 10 | `getOrientation` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:38` | platform (value) | n/a | A | |
| 11 | `setOrientationLandscapeFromComposable` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:47` | platform | n/a | A | |
| 12 | `setOrientationPortraitFromComposable` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:50` | platform | n/a | A | |
| 13 | `setOrientationSensorFromComposable` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:53` | platform | n/a | A | |
| 14 | `isDesktop` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:56` | platform (value) | getPlatform | A | |
| 15 | `isAndroid` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:61` | platform (value) | getPlatform | A | |
| 16 | `isIOS` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:66` | platform (value) | getPlatform | A | |
| 17 | `isMobile` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:71` | platform (value) | getPlatform | A | |
| 18 | `isLargeScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:83` | platform (value) | window size class | A | deprecated |
| 19 | `getWindowSize` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/Platform.kt:91` | platform (value) | window size class | A | |
| 20 | `AnalyticsScreenTracker` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/analytics/navigation/AnalyticsScreenTracker.kt:16` | effect | `currentBackStackEntryAsState`; LaunchedEffect(route) | A | |
| 21 | `StringResource?.orApi` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:222` | value | stringResource | A | |
| 22 | `launchStatusLabel(id, apiText)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:226` | value | stringResource | A | |
| 23 | `launchStatusAbbrevLabel(id, apiText)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:230` | value | stringResource | A | |
| 24 | `orbitLabel(id, apiText)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:234` | value | stringResource | A | |
| 25 | `missionTypeLabel` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:238` | value | stringResource | A | |
| 26 | `countryLabel(code, apiText)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:242` | value | stringResource | A | |
| 27 | `launchStatusLabel(status)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:246` | value | stringResource | A | |
| 28 | `launchStatusAbbrevLabel(status)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:250` | value | stringResource | A | |
| 29 | `orbitLabel(orbit)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:254` | value | stringResource | A | |
| 30 | `countryLabel(country)` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/domain/mapper/ApiEnumLabels.kt:258` | value | stringResource | A | |
| 31 | `AppIconBox` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/AppIconBox.kt:36` | leaf | stateless params | B | `@Preview` on a public component with parameters; `Brush.sweepGradient` built on each recomposition (cold path) |
| 32 | `AppRatingDialog` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/AppRatingDialog.kt:37` | dialog | stateless params | A | |
| 33 | `FeedbackDialog` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/AppRatingDialog.kt:99` | dialog | stateless params | A | |
| 34 | `PlatformBackHandler` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/BackHandler.kt:16` | platform | n/a | A | |
| 35 | `CountryChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/CountryChip.kt:32` | leaf | stateless params | B | M1 |
| 36 | `FilterChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/FilterChip.kt:30` | leaf | stateless params | A | |
| 37 | `FinePrint` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/FinePrint.kt:57` | section | stateless params | B | M1 |
| 38 | `InfoButton` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/InfoButton.kt:19` | leaf | stateless params | A | style: `modifier` is the first parameter |
| 39 | `InfoChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/InfoChip.kt:20` | leaf | stateless params | B | M1 |
| 40 | `InfoTile` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/InfoTile.kt:47` | leaf | stateless params | A | |
| 41 | `InfoTileHorizontal` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/InfoTileHorizontal.kt:21` | leaf | stateless params | B | M1 |
| 42 | `LegalLinksText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/LegalLinksText.kt:35` | leaf | stateless params | B | S6 (AnnotatedString rebuilt on each recomposition), deprecated `ClickableText` (use `LinkAnnotation`) |
| 43 | `OfflineBanner` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/OfflineBanner.kt:27` | leaf | stateless params | A | nit: `cacheTimestamp` not used |
| 44 | `CacheIndicator` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/OfflineBanner.kt:89` | leaf | stateless params | B | no callers (dead code); `cacheTimestamp` not used |
| 45 | `SearchBar` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/SearchBar.kt:40` | leaf | hoisted `query` | A | |
| 46 | `SortMenu` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/SortMenu.kt:45` | dialog | local remember (expanded) | B | M1, finds desktop by matching the platform name string, no callers |
| 47 | `SpecCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/SpecCard.kt:19` | leaf | stateless params | A | |
| 48 | `StatCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/StatCard.kt:27` | leaf | stateless params | A | |
| 49 | `StatusChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/StatusChip.kt:16` | leaf (used in list items) | stateless params | B | M1 |
| 50 | `WebView` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.kt:22` | platform | n/a | A | |
| 51 | `WebViewBrowserFallback` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebViewBrowserFallback.kt:33` | leaf | LaunchedEffect(url) | A | |
| 52 | `AgencyLogoBadge` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/AgencyLogoBadge.kt:37` | leaf | stateless params | B | P9 (`SubcomposeAsyncImage` for a 56 dp logo; used in detail headers and AgencyDetailsCard) |
| 53 | `BottomNavigationBar` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/BottomNavigationBar.kt:31` | section | NavController back stack | B | deprecated; only caller is the unused `PhoneLayout`; M1 |
| 54 | `LaunchCountdown` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:91` | section (home/detail card) | local remember (dialog flag) | B | M1 |
| 55 | `LaunchStatusDialog` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:152` | dialog | stateless params | A | |
| 56 | `CountdownDisplay` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:203` | section | `rememberCountdownState` (ticks once a second) | A | good: the tick stays in this small scope |
| 57 | `CompactLaunchCountdown` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:229` | list item part (FeaturedLaunchRowCard) | `rememberCountdownState` | C | P10 (recomposes every second even when it shows only the fallback date) |
| 58 | `rememberCountdownState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:295` | value (state holder) | `mutableStateOf<Duration>` + LaunchedEffect loop | C | P10, S3 |
| 59 | `CountdownDigits` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:330` | leaf | params | A | |
| 60 | `CountdownDigitRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:338` | leaf | params | B | P7 (the `BoxWithConstraints` subcomposition and four `stringResource` lookups run again on each tick) |
| 61 | `CountdownSeparator` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:403` | leaf | params | B | M1 (public) |
| 62 | `CountdownItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:414` | leaf | params | B | M1 (public) |
| 63 | `EmptyStateCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/EmptyStateCard.kt:49` | leaf | params incl. `NavController?` | B | NavController passed into a reusable leaf (hoist to `onActionClick`) |
| 64 | `HeroDetailScaffold` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/HeroDetailScaffold.kt:74` | scaffold | `rememberScrollState` | B | M1; otherwise good (parallax is deferred) |
| 65 | `HeroImage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/HeroDetailScaffold.kt:171` | leaf | scroll provider lambda | A | good: `graphicsLayer {}` reads scroll in draw |
| 66 | `HeroShimmerPlaceholder` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/HeroDetailScaffold.kt:220` | leaf | none | A | |
| 67 | `BoxScope.HeroBottomScrim` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/HeroDetailScaffold.kt:245` | leaf | none | A | |
| 68 | `AgencyLogoShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchCardHeader.kt:58` | leaf (loading slot) | infinite transition read in composition | B | P5, P7 (new list and Brush every frame while the logo loads) |
| 69 | `LaunchCardHeaderOverlay` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchCardHeader.kt:95` | section (home NextUp hero, onboarding) | params; remember(launch) | B | P4 (date formatting not remembered), P7 (4 TextStyle/Shadow copies on each recomposition), P9 |
| 70 | `LaunchWindowSkyStrip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:119` | section (launch detail) | `produceState` 30 s clock; keyed remembers | B | P4 (hour labels: format + Regex on each 30 s tick; small) |
| 71 | `LaunchWindowNotAnnounced` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:221` | leaf | none | A | |
| 72 | `SkyCanvas` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:241` | leaf | params | B | P7 (Path, Brush, PathEffect and stops list built on each draw; use `drawWithCache`) |
| 73 | `PinnedRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:328` | leaf (custom Layout) | params | A | |
| 74 | `CaptionDot` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:367` | leaf | params | A | |
| 75 | `captionText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:384` | value | stringResource | A | |
| 76 | `lengthText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:440` | value | stringResource | A | |
| 77 | `spokenLength` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchWindowSkyStrip.kt:451` | value | pluralStringResource | A | |
| 78 | `ListDetailWrapper` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ListDetailWrapper.kt:36` | scaffold | `rememberListDetailPaneScaffoldNavigator`; scope used in handlers | B | M1 |
| 79 | `LiveIndicator` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LiveIndicator.kt:35` | leaf (LiveLaunchCard on home) | infinite transition read in composition | C | P5 |
| 80 | `SharedDetailScaffold` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:141` | scaffold | `rememberScrollState` | B | M1; P6 (new default `bgColors` list on each recomposition; rare) |
| 81 | `SharedDetailBackground` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:204` | leaf | infinite transition (read in draw) | B | a 300 s infinite animation under `blur(40.dp)` redraws every frame while the screen is open (battery) |
| 82 | `SharedDetailBody` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:245` | scaffold part | ScrollState | A | |
| 83 | `SharedDetailTitle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:299` | scaffold part | `scroll.value` read in composition | C | P5 |
| 84 | `SharedDetailImage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:397` | leaf | collapse-fraction lambda | A | good: provider lambda read in layout |
| 85 | `SharedDetailUp` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:468` | leaf | CompositionLocal | A | |
| 86 | `SharedDetailActions` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:519` | leaf | params | A | |
| 87 | `CollapsingImageLayout` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:545` | leaf (custom Layout) | provider lambda | A | |
| 88 | `NextUpShimmerBox` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:34` | leaf (loading) | none | B | M1; `.shimmer()` nested in `.shimmer()` (PlainShimmerCard adds its own) |
| 89 | `LaunchListShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:49` | leaf (loading) | none | B | M1 |
| 90 | `UpdatesShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:84` | leaf (loading) | none | B | M1 |
| 91 | `PlainShimmerCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:119` | leaf (loading) | none | A | |
| 92 | `StarshipOverviewShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:151` | leaf (loading) | none | B | M1; nested shimmer |
| 93 | `StarshipEventsShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:178` | leaf (loading) | none | B | M1; nested shimmer |
| 94 | `StarshipVehiclesShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:206` | leaf (loading) | none | B | M1; nested shimmer |
| 95 | `IssMapShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:264` | leaf (loading) | none | B | nested shimmer |
| 96 | `ExpeditionInfoShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:381` | leaf (loading) | none | A | |
| 97 | `StationSpecsShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:464` | leaf (loading) | none | B | `modifier` goes to an inner Card, not the root |
| 98 | `OwnerAgenciesShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:577` | leaf (loading) | none | B | `modifier` goes to each card inside `repeat(2)` |
| 99 | `DockingLocationsShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:641` | leaf (loading) | none | B | `modifier` goes to each card inside `repeat(2)` |
| 100 | `StationReportsShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:705` | leaf (loading) | none | B | `modifier` goes to an inner Card, not the root |
| 101 | `LaunchVideoPlayer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/VideoPlayer.kt:64` | section (launch detail) | hoisted visibility; remember(url) host; local remember | B | S3 (`expanded`/`hasOverflow` not keyed on the description), P6 (default `VideoPlayerConfig(...)` is a new instance on each recomposition), close to M2 (~250 lines) |
| 102 | `VideoPlayerError` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/VideoPlayer.kt:320` | leaf | params | A | |
| 103 | `AdaptiveAppScaffold` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/AdaptiveAppScaffold.kt:74` | scaffold (app shell) | `currentBackStackEntryAsState`; rail state | D | NavHost recreated when the nav bar shows or hides; second `SpaceLaunchNowTheme`; unused `rememberCoroutineScope`; M1 |
| 104 | `rememberAdaptiveLayoutState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/AdaptiveLayoutState.kt:52` | value | window adaptive info | B | name says "remember" but nothing is remembered; it returns a new instance of an unstable class on each call (P6 for callers that pass it down); called 5 times in one SharedDetailScaffold |
| 105 | `TabletDesktopLayout` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/desktop/TabletDesktopLayout.kt:100` | scaffold | back stack | B | deprecated, no callers (dead code); nested theme; hard-coded English labels |
| 106 | `PhoneLayout` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/phone/PhoneLayout.kt:81` | scaffold | back stack | B | deprecated, no callers (dead code) |
| 107 | `PhoneContentWrapper` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/phone/PhoneLayout.kt:158` | scaffold part | back stack | B | dead code (only caller is `PhoneLayout`) |
| 108 | `initPlatformSpecific` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/PlatformSpecificInit.kt:6` | platform | n/a | A | no callers |
| 109 | `SpaceLaunchNowTheme` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/Theme.kt:18` | theme | koinInject + 3 DataStore flows via `collectAsState` | B | S1, S7 (it is the app root, so the DI lookup is acceptable; see the nested-theme finding) |
| 110 | `SpaceLaunchNowPreviewTheme` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/Theme.kt:72` | theme | params | A | |
| 111 | `LocalizedText.resolve` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/util/LocalizedText.kt:25` | value | stringResource | A | |
| 112 | `getLaunchStatusButtonColors` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/util/StatusColorUtil.kt:20` | value | ButtonDefaults | A | |
| 113 | `getLandingStatusButtonColors` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/util/StatusColorUtil.kt:53` | value | ButtonDefaults | A | |
| 114 | `DesktopApp` | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/Main.kt:56` | screen (desktop root) | DataStore flows via `collectAsState`; Koin get | B | S1 (minor on desktop); new `ContextFactory()` on each recomposition, so `LocalContextFactory` changes and every reader recomposes |
| 115 | `setOrientationLandscapeFromComposable` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/Platform.desktop.kt:27` | platform | none | A | |
| 116 | `setOrientationPortraitFromComposable` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/Platform.desktop.kt:32` | platform | none | A | |
| 117 | `setOrientationSensorFromComposable` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/Platform.desktop.kt:37` | platform | none | A | |
| 118 | `getOrientation` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/Platform.desktop.kt:41` | platform (value) | none | B | `TODO()` throws if any desktop code calls it (the only callers today are Android and iOS) |
| 119 | `PlatformBackHandler` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/ui/components/BackHandler.desktop.kt:10` | platform | none | A | |
| 120 | `WebView` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.desktop.kt:12` | platform | params | B | E2 (calls `onLoadingChanged`/`onCanGoBackChanged` in the composition body) |
| 121 | `initPlatformSpecific` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/PlatformSpecificInit.kt:6` | platform | none | A | |
| 122 | `FixedFont` | `composeApp/src/desktopTest/kotlin/me/calebjones/spacelaunchnow/i18n/ScreenLayoutHarness.kt:128` | test harness | MaterialTheme | A | test only |
| 123 | `WithKoin` | `composeApp/src/desktopTest/kotlin/me/calebjones/spacelaunchnow/i18n/ScreenLayoutHarness.kt:159` | test harness | KoinIsolatedContext | A | test only |
| 124 | `SharedTransitionHost` | `composeApp/src/desktopTest/kotlin/me/calebjones/spacelaunchnow/i18n/ScreenLayoutHarness.kt:166` | test harness | remember(MutableTransitionState) | A | test only |
| 125 | `setOrientationLandscapeFromComposable` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/Platform.ios.kt:28` | platform | none | A | |
| 126 | `setOrientationPortraitFromComposable` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/Platform.ios.kt:33` | platform | none | A | |
| 127 | `setOrientationSensorFromComposable` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/Platform.ios.kt:38` | platform | none | A | |
| 128 | `getOrientation` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/Platform.ios.kt:43` | platform (value) | none | A | stub returns 0, which is not the 1 = portrait the doc gives |
| 129 | `PlatformBackHandler` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/components/BackHandler.ios.kt:11` | platform | none | A | |
| 130 | `WebView` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.ios.kt:44` | platform | remember (WKWebView, delegate) | B | S3 (`url` is read only in `factory`, and the remembered WKWebView has no key); no stopLoading on release |
| 131 | `initPlatformSpecific` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/PlatformSpecificInit.kt:6` | platform | none | A | |
| 132 | `wearHorizontalPadding` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/theme/WearPadding.kt:18` | value | LocalConfiguration | A | |
| 133 | `WearTheme` | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/theme/WearTheme.kt:63` | theme | static color scheme | A | |

## Findings (C and D first, then notable B)

### NavHost is torn down and rebuilt whenever the nav bar shows or hides: High (D, structure/state)
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/AdaptiveAppScaffold.kt:97-178` (`content()` is called at :105, :165 and :176 in three different branches)
- What: `content` is the hoisted NavHost from `App.kt`. It is composed in a different branch for each case: tab route on compact, tab route on rail, and any other route. When you go from Home (a tab, nav shown) to LaunchDetail (nav hidden), `showNavigation` flips. Compose then disposes the NavHost in the old branch and builds a new one in the other branch. This also happens on rotation or resize across the compact/medium boundary.
- Why it matters: the whole NavHost subtree, including the screen you leave, is rebuilt on each tab-to-detail move and back. The NavHost's `SaveableStateHolder` goes with it, so `rememberSaveable` state is lost, for example list scroll positions that are not in a ViewModel. The enter and exit transitions and shared-element transitions run against a fresh NavHost. Every screen also pays the full first-composition cost. ViewModels and the back stack survive, because the NavController sits higher up, so this is easy to miss. Check it on a device: scroll Home, open a launch, go back, and see if the scroll position and the animation survive.
- Fix: keep one call site for `content()` and change only what sits around it. For example, always render `Row { if (showRail) Rail(...); Box(Modifier.weight(1f)) { content() } }`, and switch insets and padding with values, not branches. Or wrap it once: `val navHost = remember { movableContentOf { content() } }` and call `navHost()` in each branch.

### Theme is built twice, and the outer theme collects flows without lifecycle: Medium (C on `SpaceLaunchNowApp`, also counted on `AdaptiveAppScaffold`), S1, S7
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/App.kt:308` (outer `SpaceLaunchNowTheme`), `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/layout/AdaptiveAppScaffold.kt:88` (second `SpaceLaunchNowTheme`), `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/theme/Theme.kt:22-27`
- What: the theme wraps the app in `SpaceLaunchNowApp`, and then `AdaptiveAppScaffold` wraps all content in a second `SpaceLaunchNowTheme`. Each copy does its own `koinInject<ThemePreferences>()`, collects three DataStore flows with `collectAsState` (no lifecycle), and builds a dynamic Material color scheme from the seed (`DynamicMaterialTheme(animate = true)`).
- Why it matters: at startup and on each theme change, the tonal palette is computed and animated twice. The three flows are collected twice and stay active in the background. Each copy starts with `initial = null`, so on cold start the default seed renders first and then switches to the custom seed: a color flash for premium users.
- Fix: remove the inner `SpaceLaunchNowTheme` in `AdaptiveAppScaffold` (and from the dead `PhoneLayout` and `TabletDesktopLayout`). In `SpaceLaunchNowTheme`, use `collectAsStateWithLifecycle`. Better still, take the seed and palette as parameters from a theme ViewModel, so the theme does no DI lookup.

### Root composable: unused flow, `collectAsState`, logs in composition, duplicate routes: Medium (C), S1, E2, M2, M3
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/App.kt:325-328, 362-364, 431` (`collectAsState`); `App.kt:328` (`subscriptionState` is collected but never read); `App.kt:189, 382, 384` (`log.v`/`log.i` in the composition body); `App.kt:529` and `App.kt:629` (route `AgencyDetail` registered twice); `App.kt:547` and `App.kt:665` (route `SpaceStationDetail` registered twice); `App.kt:167-795` (about 630 lines in one function)
- What: seven ViewModel and DataStore flows are collected with `collectAsState`. `subscriptionState` is collected but never read. Log calls run on every recomposition of the root, and one of them logs at info level. Two routes are declared twice with the same body, and the later one replaces the earlier one. The startup work (FCM, ads, notification and billing init) and the `koin.get<ScheduleViewModel>()` inside a nav lambda are business logic in UI.
- Why it matters: each `subscriptionState` emission recomposes the root content lambda for nothing. With `collectAsState`, the flows keep collecting while the app is in the background. Info logs on each root recomposition add noise and cost. The duplicate routes are dead code that can drift apart. Fetching `ScheduleViewModel` from global Koin gives a different instance from the one the Schedule NavBackStackEntry owns, so the filter may not apply. Check this.
- Fix: delete `subscriptionState`. Switch to `collectAsStateWithLifecycle`. Move the logs into effects or delete them. Delete the second `AgencyDetail` and `SpaceStationDetail` blocks. Move the startup block into an `AppStartup` class or the Application, and split the nav graph into `NavGraphBuilder` extension functions per area. Pass the agency filter as a route argument (`Schedule(agencyId)`), not through a global ViewModel lookup.

### Countdown ticks every second even when it shows no digits: Medium (C), P10, S3
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/CountdownWidget.kt:300-322` (`rememberCountdownState`), used by `CompactLaunchCountdown` at :236 (home FeaturedLaunchRowCard) and by `CountdownDisplay` at :204
- What: the loop runs while `!isFinal`. It does not check whether the countdown is shown. A launch more than 30 days out, or with an imprecise NET (precision not in 0..4), shows only the fallback date, yet it still writes state every second. `rememberCountdownState` is not restartable, so `CompactLaunchCountdown` recomposes every second, and its `fallback()` call runs again with it. Also, `remember { mutableStateOf(launchTime - now) }` has no key. When `launchTime` changes while the status is final, the old value stays.
- Why it matters: each featured card on Home runs a coroutine and a recomposition every second for nothing. Most upcoming launches fall in this group. This costs battery and frame time on the busiest screen.
- Fix: do not tick when `precision?.id !in 0..4`, because precision does not change over time. When the launch is more than 30 days out, `delay(remaining - 30.days)` before you start the 1 s loop. Key the state: `remember(launchTime) { mutableStateOf(...) }`. For the compact card, keep the per-second read inside a small child composable (as `CountdownDisplay` does), not in the card-level function.

### `SharedDetailTitle` reads scroll offset in composition: Medium (C), P5
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/SharedDetailScaffold.kt:315-338` (`collapseFraction` from `scroll.value`), used for padding at :361-364
- What: `collapseFraction`, `currentImageSize` and `rightPaddingPx` come from `scroll.value` in the composition body. The `offset {}` lambda at :351 is already deferred, but the padding is not.
- Why it matters: the whole title block (Texts and `AgencyLogoBadge`) recomposes on every scroll frame of the Rocket, Station, Astronaut and Agency detail screens. While the image collapses, the padding changes every frame and the title is measured again.
- Fix: compute the end padding in a custom `layout {}` modifier or a small `Layout` that reads `scroll.value` in the measure phase, as `CollapsingImageLayout` already does. Or round the value to a threshold with `derivedStateOf { scroll.value / collapseRange > 0.5f }`, so composition sees only the boolean.

### `LiveIndicator` recomposes every frame: Medium (C), P5
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LiveIndicator.kt:37-56` (`alpha` from `animateFloat` passed to `Surface(color = liveRed.copy(alpha = alpha))`), used in `LiveLaunchCard` on Home
- What: the animated alpha is read in composition, so the Surface and Text recompose at frame rate for as long as the badge is on screen.
- Why it matters: a continuous recomposition on the home screen while a launch is live, which is when users have the app open.
- Fix: keep the color constant and animate in the draw phase: `Surface(modifier = modifier.graphicsLayer { this.alpha = alpha }, color = liveRed)`. Read `alpha` inside the lambda (use the `State` and not `by`, or a lambda read). Or draw the background in `drawBehind { drawRect(liveRed.copy(alpha = alphaState.value)) }`.

### Shimmer placeholders: Brush every frame, nested shimmers, misplaced modifiers: Low (B), P5, P7, M1
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchCardHeader.kt:58-84` (`AgencyLogoShimmer`); `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/ShimmerEffect.kt:39` + `:128` (nested `.shimmer()`), also :154, :181, :209, :269; `ShimmerEffect.kt:478, 593, 657, 719` (`modifier` applied to an inner or repeated child)
- What: `AgencyLogoShimmer` reads the animation in composition and builds a new list and `Brush.linearGradient` every frame. Several shimmer screens apply `.shimmer()` to a parent and again to each `PlainShimmerCard`. Four station shimmers take `modifier` but apply it to an inner card, or to every card inside `repeat(2)`.
- Why it matters: shimmers run only while content loads, so the cost is short. The modifier misuse means callers cannot size or pad the placeholder as they expect.
- Fix: draw the logo shimmer in `drawWithCache`/`drawBehind`, or reuse the `compose-shimmer` library the rest of the file already uses. Drop the inner `.shimmer()` when a parent already has one. Apply `modifier` to the root of each shimmer only.

### `LaunchCardHeaderOverlay`: formatting and styles rebuilt on each recomposition: Low (B), P4, P7, P9
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/compose/LaunchCardHeader.kt:119-125` (date), `:168-243` (four `TextStyle.copy(shadow = Shadow(...))`), `:133` (`SubcomposeAsyncImage`)
- What: the comment says `resolve()` must run in composition, but the `LocalizedText` tree can still be remembered: `remember(it, useUtc) { DateTimeUtil.relativeLaunchDateTime(it, useUtc) }.resolve()`. The shadow styles could be file-level constants. `SubcomposeAsyncImage` adds a subcomposition. This sits on the Home "Next Up" hero, which is a single item, so it rates B.
- Fix: remember the date tree, hoist the `Shadow` and `TextStyle` objects to `private val`, and use `AsyncImage` with a `placeholder` painter, or `rememberAsyncImagePainter` with state, in place of `SubcomposeAsyncImage`.

### Platform WebViews capture callbacks and URL only once: Low (B), S3, E2
- Where: `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.android.kt:44-63`; `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.ios.kt:44-80`; `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/ui/components/webview/WebView.desktop.kt:12-22`
- What: on Android, `onLoadingChanged`, `onCanGoBackChanged` and `url` are captured in `factory`, so a new lambda or a new URL is ignored. On iOS, `url` is loaded only in `factory`, and the remembered WKWebView has no key. On desktop, the callbacks are called in the composition body.
- Why it matters: this does not break today if the URL is fixed per screen. It breaks if a caller reuses the view for another URL. The desktop pattern writes caller state during composition.
- Fix: on Android, use `rememberUpdatedState` for the callbacks and load a changed URL in `update` (track the last URL loaded). On iOS, do the same in `update`, and add `onRelease = { it.stopLoading() }`. On desktop, move the calls into `LaunchedEffect(Unit)`.

### Notable B items
- `SharedDetailBackground` (`SharedDetailScaffold.kt:208-238`): the animation is read in the draw phase, which is good. But an endless 300 s gradient animation under `blur(40.dp)` redraws every frame for the whole time a detail screen is open. Consider a static gradient, or pause the animation when the screen is idle.
- `rememberAdaptiveLayoutState` (`AdaptiveLayoutState.kt:52-67`): it remembers nothing and builds a new `AdaptiveLayoutState` (which holds an unstable `WindowSizeClass`) on each call. Callers that pass it down never skip. Wrap it in `remember(windowInfo.windowSizeClass) { ... }`, or pass only the `LayoutTier` enum.
- `SkyCanvas` (`LaunchWindowSkyStrip.kt:243-260`): builds a Path, Brush, stops list and PathEffect on each draw. Move them into `Modifier.drawWithCache`.
- `AdaptiveAppScaffold.kt:113`: unused `rememberCoroutineScope()`. `:114-119`: unused, hard-coded English `headerDescription`.
- Dead code to delete: `PhoneLayout`, `PhoneContentWrapper`, `TabletDesktopLayout`, `BottomNavigationBar`, `SortMenu`, `CacheIndicator`, `initPlatformSpecific`/`ImageColorExtractor`, and the `set*FromComposable` functions. The Android `set*FromComposable` versions would set orientation in the composition body with no restore if anyone called them.
- `Platform.desktop.kt:41`: `getOrientation()` is `TODO()` and throws if any desktop code calls it. Return `1`.
- M1 on shared leaves that list items use: `StatusChip`, `CountryChip`, `InfoChip`, `InfoTileHorizontal`, `CountdownItem`, `CountdownSeparator`, `LaunchCountdown`.

## Good patterns worth keeping
- `HeroImage` reads scroll in `graphicsLayer { translationY = ... }` through a provider lambda, so the parallax never recomposes.
- `CollapsingImageLayout` and `SharedDetailImage` pass a `() -> Float` collapse fraction and read it in the measure phase.
- `SharedDetailBackground` reads the animated offset inside `drawWithCache`, not in composition.
- `CountdownDisplay` keeps the per-second tick in its own small restartable scope, and `CountdownDigits` uses a stable data class.
- `LaunchWindowSkyStrip` keys its heavy maths with `remember(windowStart, windowEnd, net, latitude, longitude)` and ticks every 30 s with `produceState`, not a fast clock.
- `LaunchVideoPlayer` keys `MediaPlayerHost` on the URL and hoists player visibility to the ViewModel.
- `AnalyticsScreenTracker` fires screen views from `LaunchedEffect(route)`, not from the composition body.
- `ListDetailWrapper` launches navigator work only from handlers and effects, never during composition.
- The leaf library (`InfoTile`, `StatCard`, `SpecCard`, `FilterChip`, `SearchBar`) is stateless with hoisted state and needs no change.
