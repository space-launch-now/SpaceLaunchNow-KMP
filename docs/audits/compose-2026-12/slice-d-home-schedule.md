# Slice D: ui/home, ui/schedule, ui/explore, ui/newsevents, ui/roadmap, widgets, ui/about

## Summary
- Composables reviewed: 94 (plus 70 previews, not graded). The script list was complete: 164 `@Composable` functions in the slice files, none missed, none false.
- Grades: A 46 / B 34 / C 11 / D 3
- Overall quality: State handling is mostly sound. Screens collect VM StateFlows with `collectAsStateWithLifecycle`, hoist state, and pass method references down. The countdown tick is scoped to the countdown composable, so the home screen does not recompose each second. The main risks are on the two hottest lists: Schedule launch rows have no `key`/`contentType`, and almost every list item loads images with `SubcomposeAsyncImage`. There are also three real defects: a stale-state tab desync in News & Events, a `!!` crash path on the home hero card, and a broken (unused) launch carousel.

Grading rule used for P9: `SubcomposeAsyncImage` in an item of a lazy list = C. In a short fixed `Column` (3–5 cards) = B.

Stability facts checked: `Launch` and `Event` are `@Immutable`. `ViewState<T>` is a plain generic data class whose fields are all stable, so `ViewState<Launch?>` compares by `equals`. `ViewState<List<…>>`, `Article`, `Update`, `ScheduleFilterState` (holds `Set`s) and `List` params compare by `===`.

## Inventory
| # | Composable | Location | Kind | State source | Grade | Issues |
|---|---|---|---|---|---|---|
| 1 | `LaunchListWidgetLockedContent` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/LaunchListWidget.kt:134` | platform (Glance) | stateless params | A | — |
| 2 | `LaunchListWidgetContent` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/LaunchListWidget.kt:201` | platform (Glance) | stateless params | B | P1 (Glance `items` without `itemId`), E2 (logs in the `provideContent` body, LaunchListWidget.kt:88-91) |
| 3 | `LaunchListItem` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/LaunchListWidget.kt:279` | list item (Glance) | stateless params | A | — |
| 4 | `NextUpWidgetContent` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/NextUpWidget.kt:115` | platform (Glance) | stateless params | A | — |
| 5 | `CountdownDisplay` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/NextUpWidget.kt:244` | leaf (Glance) | `Clock.now()` at render (OK for a widget snapshot) | A | — |
| 6 | `CountdownUnit` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/NextUpWidget.kt:280` | leaf (Glance) | stateless | A | — |
| 7 | `CountdownSeparator` | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/widgets/NextUpWidget.kt:303` | leaf (Glance) | stateless | A | — |
| 8 | `AboutLibrariesScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/about/AboutLibrariesScreen.kt:78` | screen | local remember + LaunchedEffect(Unit) file read | B | P4 (JSON parse in composition, :85) |
| 9 | `AboutHeader` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/about/AboutLibrariesScreen.kt:161` | section | stateless | A | — |
| 10 | `AboutLinkButton` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/about/AboutLibrariesScreen.kt:222` | leaf (private) | stateless | A | — |
| 11 | `AboutSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/about/AboutLibrariesScreen.kt:238` | section | stateless | A | — |
| 12 | `ExploreScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/explore/ExploreScreen.kt:47` | screen | static sections; keyed staggered grid | A | — |
| 13 | `ExploreCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/explore/components/ExploreCard.kt:43` | list item | stateless params | A | — |
| 14 | `HomeScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/HomeScreen.kt:43` | screen | 6 VMs, 12 StateFlows via collectAsStateWithLifecycle; keyed `remember` derivations | C | refresh indicator never shows (:134-145, :168-177), P4 (`Clock.now()` + date math on every recomposition, :129) |
| 15 | `ArticlesView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ArticlesView.kt:50` | section | stateless params | B | M1 |
| 16 | `ArticleItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ArticlesView.kt:139` | list item (Column, 5 items) | stateless params | B | P9, P4 (:210, :232), M1 |
| 17 | `ArticleErrorCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ArticlesView.kt:244` | leaf | stateless | B | M1 |
| 18 | `NewsItemShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ArticlesView.kt:278` | leaf | stateless | B | M1; the boxes have no background or shimmer, so it draws blank space |
| 19 | `EventsView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/EventsView.kt:59` | section | stateless params | C | P1 (:92, :111, :128), LazyRow swaps between `when` branches, M1 |
| 20 | `EventItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/EventsView.kt:165` | list item (LazyRow) | stateless params + shared-transition locals | C | P9 (:194, :318), P4 (:294, :398), M1, body copied in two branches |
| 21 | `EventItemShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/EventsView.kt:410` | leaf | stateless | B | M1 |
| 22 | `EventErrorCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/EventsView.kt:464` | leaf | stateless | B | M1 |
| 23 | `FeaturedLaunchesRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/FeaturedLaunchesRow.kt:33` | section | stateless params; `take(3)` in Column (fine) | A | — |
| 24 | `FeaturedLaunchesColumnShimmer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/FeaturedLaunchesRow.kt:92` | leaf | stateless | A | — |
| 25 | `FeaturedLaunchRowCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/FeaturedLaunchRowCard.kt:72` | list item (Column, 3 items) | stateless; countdown ticks inside `CompactLaunchCountdown` | B | P9 (:103) |
| 26 | `LaunchDateRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/FeaturedLaunchRowCard.kt:282` | leaf | stateless | A | — |
| 27 | `FeaturedLaunchesCountdownStack` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/FeaturedLaunchRowCard.kt:383` | preview helper | preview data | A | — |
| 28 | `HomeTopBar` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/HomeTopBar.kt:44` | section | `rememberIsPremium()` | B | M1 |
| 29 | `SupportUsButton` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/HomeTopBar.kt:82` | leaf (private) | infinite transition | B | P5 (`Modifier.scale(scale)` reads the animated value in composition, :136) |
| 30 | `HomeUpgradeRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/HomeUpgradeRow.kt:47` | section | 2× `koinInject`, `collectAsState`, LaunchedEffect(Unit) | C | S1 (:56), S7 (:51-52), M3 (:39, :61) |
| 31 | `LastLaunchCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LastLaunchCard.kt:43` | section | stateless params | A | — |
| 32 | `LatestUpdatesView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LatestUpdatesView.kt:71` | section | stateless; `take(5)` Column (fine) | B | the `modifier` param is never applied (:73) |
| 33 | `UpdateItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LatestUpdatesView.kt:147` | list item (Column, 5 items) | stateless params | B | P9 (:179; `profileImage ?: ""` starts a request that always fails, :180), P4 small |
| 34 | `UpdateCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LatestUpdatesView.kt:314` | list item | stateless params | B | P9 (:362), same `?: ""` model |
| 35 | `UpdateLoadingCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LatestUpdatesView.kt:504` | leaf | stateless | A | — |
| 36 | `ErrorCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LatestUpdatesView.kt:572` | leaf | stateless | A | — |
| 37 | `EmptyUpdatesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LatestUpdatesView.kt:621` | leaf | stateless | A | — |
| 38 | `LaunchListView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:87` | section (UNUSED) | local remember, scroll state | D | P1 (index in key, :171), P8 (extra `draggable` on a LazyRow, :134), E4 (one coroutine per drag delta, :137-139), wrong snap maths (:146), M1 |
| 39 | `LaunchItemView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:191` | list item (history LazyRow) | `remember(launch)`, `remember(launch.net)` | C | P9 (:221), P7 (gradient Brushes rebuilt on each recomposition, :250, :274, :297) |
| 40 | `LaunchStatusChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:362` | leaf | stateless | B | P7 small (`statusColor.copy()` does nothing, new shape each call) |
| 41 | `MissionTypeChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:388` | leaf (unused) | stateless | A | — |
| 42 | `ProgramChip` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:412` | leaf (unused) | stateless | A | — |
| 43 | `LaunchListErrorCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:437` | leaf | stateless | B | M1 |
| 44 | `LiveLaunchCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LiveLaunchCard.kt:75` | section card | `remember(launch){ mutableStateOf(..) }` | B | S6 (state wrapper around a derived value, :80), P9 (:115) |
| 45 | `LiveLaunchSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LiveLaunchCard.kt:248` | section | stateless | A | — |
| 46 | `LiveLaunchCardPreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LiveLaunchCard.kt:269` | preview helper | preview data | A | — |
| 47 | `NextLaunchView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/NextUpView.kt:64` | section (home hero) | stateless `ViewState` param | B | M1 |
| 48 | `NextLaunchItemView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/NextUpView.kt:106` | section card | stateless; ticking scoped to `LaunchCountdown` | D | `launch.net!!` crashes when NET is null (:220), M1, P9 (:149) |
| 49 | `ErrorMessageView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/NextUpView.kt:318` | leaf | stateless | B | M1 |
| 50 | `PinnedContentCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PinnedContentCard.kt:86` | section card | stateless | B | P9 (:144), P4 small (`formatLaunchTitle` not remembered, :94) |
| 51 | `MessageOfTheDayBanner` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PinnedContentCard.kt:295` | leaf | stateless | A | — |
| 52 | `PinnedContentSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PinnedContentCard.kt:359` | section | stateless | A | — |
| 53 | `PinnedContentCardPreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PinnedContentCard.kt:388` | preview helper | preview data | A | — |
| 54 | `HorizontalScrollableList` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PlaceholderComponents.kt:23` | section (unused) | none | B | M1; dead code |
| 55 | `PlaceholderCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PlaceholderComponents.kt:34` | leaf (unused) | none | B | M1; dead code |
| 56 | `LargePlaceholderCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/PlaceholderComponents.kt:49` | leaf (unused) | none | B | M1; dead code |
| 57 | `QuickStatsSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/QuickStatsSection.kt:54` | section | stateless Int params | A | — |
| 58 | `StatItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/QuickStatsSection.kt:146` | leaf | stateless | A | — |
| 59 | `ResponsiveHomeContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ResponsiveHomeContent.kt:90` | section (home body) | hoisted ViewStates; keyed LazyColumn | C | E1 (`LaunchedEffect(Unit)` loaders inside lazy items run again on each scroll-back, :213, :257, :288), M2 (~290 lines), M3 small (dedupe logic, :122-141) |
| 60 | `TabletHistoryCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ResponsiveHomeContent.kt:388` | section | stateless | A | — |
| 61 | `SearchBar` (home) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/SearchBar.kt:28` | leaf (unused) | `remember { TextFieldValue("") }`, no-op `onValueChange` | B | does not work (input is dropped); dead code, M1 |
| 62 | `SectionTitle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/SectionTitle.kt:29` | leaf | stateless | B | M1 |
| 63 | `ThisDayInHistorySection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ThisDayInHistorySection.kt:52` | section | stateless `ViewState` | B | `BoxWithConstraints` (subcomposition) inside a lazy item only to size cards |
| 64 | `HistoryLaunchRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/ThisDayInHistorySection.kt:158` | list (LazyRow) | stateless | B | P1 (:168) |
| 65 | `NewsDetailScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsDetailScreen.kt:50` | screen | local remember (`mutableIntStateOf` used correctly) | A | — |
| 66 | `NewsEventsFilterBottomSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsFilterBottomSheet.kt:53` | dialog | stateless; short `verticalScroll` (fine) | A | — |
| 67 | `NewsSiteFilterContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsFilterBottomSheet.kt:142` | section | stateless; FlowRow of chips (short) | A | — |
| 68 | `EventTypeFilterContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsFilterBottomSheet.kt:180` | section | stateless | A | — |
| 69 | `NewsEventsScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:93` | screen | VM StateFlow via collectAsStateWithLifecycle; method references | A | — |
| 70 | `NewsEventsContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:139` | section (stateless content) | hoisted `uiState`; pager + list states | D | S3 stale `uiState` in a long-lived effect (:171-180), tabs fall out of sync |
| 71 | `NewsTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:360` | list | stateless; `key = { it.id }` | A | — |
| 72 | `EventsTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:430` | list | stateless; `key = { it.id }` | A | — |
| 73 | `LoadingState` (news) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:503` | leaf | stateless | A | — |
| 74 | `ErrorState` (news) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:515` | leaf | stateless | A | — |
| 75 | `EmptyState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:546` | leaf | stateless | A | — |
| 76 | `EventListItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/components/EventListItem.kt:61` | list item (paged LazyColumn) | stateless | C | P9 (:86), P4 (:152, :182) |
| 77 | `NewsListItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/components/NewsListItem.kt:62` | list item (paged LazyColumn) | stateless | C | P9 (:87), P4 (:151, :179) |
| 78 | `RoadmapScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:73` | screen | VM StateFlow via collectAsStateWithLifecycle | B | P6 (new `RoadmapData` on each recomposition, :79) |
| 79 | `LoadingState` (roadmap) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:130` | leaf | stateless | A | — |
| 80 | `ErrorState` (roadmap) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:150` | leaf | stateless | A | — |
| 81 | `RoadmapContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:181` | list | stateless | B | P1 (`items(size)` without key, :222) |
| 82 | `RoadmapTimelineItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:238` | list item | stateless | A | — |
| 83 | `StatusBadge` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:346` | leaf | stateless | A | — |
| 84 | `getStatusColor` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:363` | value-returning | pure | A | — (does not need `@Composable`) |
| 85 | `PlaceholderRoadmapData.toRoadmapData` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/roadmap/RoadmapScreen.kt:382` | value-returning | string resources | B | P4/P6 (builds a new list on each call) |
| 86 | `ScheduleFilterBottomSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleFilterBottomSheet.kt:39` | dialog | `remember(currentFilterState)` pending state | B | S4 (pending edits lost on rotation, :55), state duplicated with content |
| 87 | `ScheduleFilterContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleFilterContent.kt:83` | section | local copy of filter state pushed up by LaunchedEffect | C | P6 (`toList()` on each recomposition, :272/286/301/318/333/348/363/378), S3/E1 (state sync by effect, :103-105), M2 (~318 lines) |
| 88 | `FilterSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleFilterContent.kt:403` | section | local remember + debounce effect (good) | B | P3 (dropdown composes every option at once, :526) |
| 89 | `BooleanFilterRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleFilterContent.kt:569` | leaf | stateless | A | — |
| 90 | `ScheduleFilterSideSheet` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleFilterSideSheet.kt:45` | dialog | `remember(currentFilterState)` pending state | B | S4 (:62), state duplicated with content |
| 91 | `ScheduleScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleScreen.kt:107` | screen | VM via koinViewModel | B | S8 (plain `var selectedLaunchId` on the VM, read once, ScheduleViewModel.kt:75) |
| 92 | `ScheduleContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleScreen.kt:160` | section (screen body) | VM StateFlow via collectAsStateWithLifecycle | C | P1+P2 (launch rows, :541), M2 (~370 lines), S2 (VM passed down) |
| 93 | `ScheduleLaunchView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/components/ScheduleLaunchCard.kt:59` | list item (hottest list) | stateless | C | P9 (:80), P4 (date format + `resolve()` on each recomposition, :74) |
| 94 | `RocketIconPlaceholder` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/components/ScheduleLaunchCard.kt:153` | leaf | stateless | A | — |

## Findings (C and D first, then notable B)

### News & Events tab gets out of sync after a swipe back — High — S3 (D)
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/newsevents/NewsEventsScreen.kt:171-180`
- What: `LaunchedEffect(pagerState)` never restarts, but its `snapshotFlow` collector compares against `uiState.selectedTab` from the first composition. Example: the screen opens on News, the user swipes to Events (selectTab(EVENTS) is called), then swipes back to News. `NEWS != NEWS` (the stale value) is false, so selectTab is never called.
- Why it matters: The pager shows News, but the VM still says Events. The tab indicator, search placeholder, pull-to-refresh target and filter sheet all act on Events.
- Fix: Read fresh state, e.g. `val currentTab by rememberUpdatedState(uiState.selectedTab)` and compare `tab != currentTab`. Or drop the guard and let the VM ignore a no-op `selectTab`.

### Home hero card crashes when NET is null — High — defect (D)
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/NextUpView.kt:220` (`launchTime = launch.net!!`)
- What: `Launch.net` is nullable, and every other card handles null (`launch.net?.let`, the "TBD" fallback). The home hero and the onboarding `LaunchCardPage` force-unwrap it.
- Why it matters: If the featured launch has no NET, the home screen crashes with an NPE.
- Fix: `launch.net?.let { LaunchCountdown(it, launch.status, launch.netPrecision) } ?: Text(stringResource(Res.string.common_tbd))`.

### `LaunchListView` is dead code with a broken carousel — Medium — P1, P8, E4 (D)
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/home/components/LaunchListView.kt:87-188`
- What: Nothing calls it. Its key `"${id}_$index"` changes for every item when the list shifts. It adds a `draggable` on top of a LazyRow that already scrolls. It launches one coroutine per drag delta. The snap maths compares a px offset against `340 + 16`, a dp number for an old card width.
- Why it matters: Anyone who reuses it gets jumpy snapping and keys that do not keep identity.
- Fix: Delete `LaunchListView`, `MissionTypeChip`, `ProgramChip`, `PlaceholderComponents.kt` and the home `SearchBar.kt` (all unused). Keep `LaunchItemView` and `LaunchStatusChip`, which have callers.

### Schedule launch rows have no key or contentType — High — P1, P2 (C)
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/schedule/ScheduleScreen.kt:541` (`itemsIndexed(launches.subList(from, to))`)
- What: This is the most-used list in the app. Its launch rows take index keys, and the ad rows between them have keys and `contentType = "ad_banner"`.
- Why it matters: After a refresh, a filter change or a search, rows are matched by position and not by launch. Item state and in-flight image requests rebind to other launches, so images flash. Scroll position cannot follow an item. Without a contentType, the reuse pool cannot tell launch rows from the other row kinds.
- Fix: `items(launches.subList(from, to), key = { it.id }, contentType = { "launch" }) { launch -> … }`. Also give the error, loading and empty items keys and content types.

### `SubcomposeAsyncImage` in lazy list items — Medium — P9 (C)
- Where: `ui/schedule/components/ScheduleLaunchCard.kt:80`, `ui/newsevents/components/NewsListItem.kt:87`, `ui/newsevents/components/EventListItem.kt:86`, `ui/home/components/EventsView.kt:194, :318`, `ui/home/components/LaunchListView.kt:221` (history row). The same pattern appears in the short home Columns (B): `ArticlesView.kt:156`, `LatestUpdatesView.kt:179, :362`, `FeaturedLaunchRowCard.kt:103`, `LiveLaunchCard.kt:115`, `PinnedContentCard.kt:144`, `NextUpView.kt:149`.
- What: Each item uses a subcomposition to switch between the loading, error and success slots. This is the costly path that Coil's docs warn against in lists.
- Why it matters: Every item that scrolls in pays for an extra subcomposition and a recomposition when the image state changes. That adds frame time on fast flings through Schedule and News.
- Fix: Use `AsyncImage(model, placeholder = painter, error = painter, …)` with fixed-size painters. Or use `rememberAsyncImagePainter` and draw the shimmer in a sibling based on `painter.state`. For `UpdateItem`/`UpdateCard`, pass `null` and not `""` when there is no profile image, so no request is made that is sure to fail.

### Per-item formatting runs on each recomposition — Low/Medium — P4 (C with P9 above)
- Where: `ScheduleLaunchCard.kt:74` (`dateWithPrecisionFallback(...).resolve()`), `NewsListItem.kt:151, :179`, `EventListItem.kt:152, :182`, `ArticlesView.kt:210, :232`, `EventsView.kt:294, :398`
- What: Date formatting and `String.replace` chains run in the item body.
- Why it matters: The work is cheap one at a time, but it runs for every item on every bind or recomposition in the hottest lists.
- Fix: `val dateText = remember(launch.net, launch.netPrecision, useUtc) { … }`. If `resolve()` needs composition, format the date part in a `remember` and resolve only the template. Or precompute display strings in the VM/UI model.

### Home section loaders run again on each scroll-back — Medium — E1 (C)
- Where: `ui/home/components/ResponsiveHomeContent.kt:213, :257, :288`
- What: `LaunchedEffect(Unit) { onStatsVisible() }` and `onPreviousLaunchesVisible()` sit inside lazy items. LazyColumn disposes items that leave the screen. `StatsViewModel.loadAllStats()` and `LaunchesViewModel.loadPreviousLaunches()` have no "already loaded" guard (StatsViewModel.kt:48, LaunchesViewModel.kt:331).
- Why it matters: Each time the user scrolls past Quick Stats and back, three stats requests start again, and the previous-launches state flips `isLoading`.
- Fix: Make the VM calls idempotent (skip if data loaded and not forced), or trigger once from the parent with a `rememberSaveable` flag.

### Pull-to-refresh indicator never shows — Medium — wrong behaviour (C)
- Where: `ui/home/HomeScreen.kt:134-145, :168-177`
- What: `isRefreshing = true`, then the VM calls start their async work, then `isRefreshing = false` in the same frame.
- Why it matters: The user gets no feedback that a refresh is in progress. The indicator snaps back at once.
- Fix: Derive `isRefreshing` from VM state (for example, any `isUserInitiated && isLoading`), the way Schedule does with `uiState.isRefreshing`.
- Also: `Clock.System.now().toLocalDateTime(...)` at :129 runs on every emission of all 12 collected flows. Put it in `remember` with a midnight-aware key, or move it to the VM.

### Home Events carousel resets on refresh — Medium — P1 (C)
- Where: `ui/home/components/EventsView.kt:87-157`
- What: There are four separate `LazyRow` call sites in different `when` branches (stale+error, loading+data, data, shimmer), and none of the items have keys.
- Why it matters: When the state moves from "loading with data" to "data", the row leaves composition and a new one is made. Scroll position is lost and all cards and images compose again.
- Fix: Use one `LazyRow` with a hoisted `rememberLazyListState()`, `items(events, key = { it.id })`, and the banner/shimmer outside it.

### `HomeUpgradeRow` does its own DI, flow collection and entitlement logic — Medium — S1, S7, M3 (C)
- Where: `ui/home/components/HomeUpgradeRow.kt:51-61`
- What: The component injects `RemoteConfigRepository` and preferences, collects the DataStore flow with `collectAsState` (not lifecycle-aware), and decides when to show based on premium status.
- Why it matters: The flow stays collected while the app is in the background. The row cannot be previewed or tested without Koin. Entitlement logic sits in UI.
- Fix: Expose `showUpgradeRow: StateFlow<Boolean>` from a VM (the home VM or a small one) that does the flag, premium and dismissed logic. Pass `visible` and `onDismiss` into a stateless row.

### Filter content rebuilds selection lists on every recomposition — Medium — P6, S3, M2 (C)
- Where: `ui/schedule/ScheduleFilterContent.kt:99-105, :272, :286, :301, :318, :333, :348, :363, :378`
- What: `filterState.selectedXIds.toList()` makes a new `List` on each recomposition. Under strong skipping the List is compared by `===`, so every `FilterSection` recomposes and its `remember(selectedIds, options)` filter runs again whenever any filter changes. The local copy is pushed to the parent with `LaunchedEffect(filterState) { onFilterStateChange(filterState) }`. That is a state-sync effect that also fires on first composition, and it captures the callback without `rememberUpdatedState`.
- Why it matters: All eight sections recompose on every chip tap. There are two sources of truth (the sheet's `pendingFilterState` and the content's `filterState`).
- Fix: Pass `Set<Int>` through (or `remember(filterState.selectedAgencyIds) { … toList() }`). Make the content stateless: take `filterState` and call `onFilterStateChange(newState)` from the click handlers. Keep one `rememberSaveable` pending state in the sheet.
- Related (B): `FilterSection` (:526) composes every option eagerly in a `DropdownMenu`. Rocket and location lists can run to hundreds. Use a `LazyColumn` with a height limit, or show only filtered results.

### `ScheduleContent` is a 370-line function that receives the VM — Low — M2, S2 (C, with P1 above)
- Where: `ui/schedule/ScheduleScreen.kt:160-531`
- What: The title/search bar, tabs, pager, list builder and filter sheets all sit in one function that takes `ScheduleViewModel`.
- Why it matters: It cannot be previewed, and any `uiState` change re-runs the whole body. Keystrokes in search re-run the pager content lambda. Items still skip because `Launch` is `@Immutable` and the click lambdas memoize.
- Fix: Split into `ScheduleTopBar(uiState.search…)`, `ScheduleTabs(...)` and `ScheduleList(tabState, listState, …)`, each taking plain state and lambdas.

### Notable B
- `SupportUsButton` (HomeTopBar.kt:136): `Modifier.scale(scale)` reads the infinite-transition value in composition, so the button recomposes every frame during each beat. Use `Modifier.graphicsLayer { scaleX = scale; scaleY = scale }`.
- `LaunchItemView` (LaunchListView.kt:250, :274, :297): the constant scrim `Brush.verticalGradient(colorStops…)` is rebuilt on every recomposition. Hoist it to a top-level `val`. Remember the theme-based gradient on the colour scheme.
- `LiveLaunchCard` (LiveLaunchCard.kt:80): `remember(launch) { mutableStateOf(format…) }`. Use `remember(launch) { format… }`, since no state object is needed.
- `AboutLibrariesScreen` (AboutLibrariesScreen.kt:85): `Libs.Builder().withJson(json).build()` parses the whole licence JSON on every recomposition and gives `LibrariesContainer` a new instance. Use `remember(json) { … }`, or parse in the `LaunchedEffect`.
- `RoadmapScreen` (RoadmapScreen.kt:79): `toRoadmapData()` builds a new `RoadmapData` on each recomposition, so `RoadmapContent` never skips. This is a cold screen.
- `LatestUpdatesView` (LatestUpdatesView.kt:73): the `modifier` param is never used.
- `NewsItemShimmer` (ArticlesView.kt:278): the placeholder boxes have no background or `.shimmer()`, so the "loading" state is empty space.
- Schedule filter sheets (ScheduleFilterBottomSheet.kt:55, ScheduleFilterSideSheet.kt:62): pending selections use `remember` and are lost on rotation. Use `rememberSaveable` (`ScheduleFilterState` is `@Serializable`, so a saver is easy).
- M1 on public leaf components with no `modifier` param: `ArticlesView`, `ArticleItem`, `ArticleErrorCard`, `EventsView`, `EventItem`, `EventItemShimmer`, `EventErrorCard`, `HomeTopBar`, `NextLaunchView`, `NextLaunchItemView`, `ErrorMessageView`, `LaunchListErrorCard`, `SectionTitle`.
- Widgets: the `provideContent` body logs five lines on every Glance recomposition (LaunchListWidget.kt:88-91, NextUpWidget.kt:79). Glance `items(launches)` has no `itemId`, so give it `itemId = { it.id.hashCode().toLong() }`.
- Cross-slice (for the owner of `ui/compose/CountdownWidget.kt:303`): `rememberCountdownState` ticks every second even when `showCountdown` is false (launches far out or with imprecise NET). The home Featured cards then recompose `CompactLaunchCountdown` each second for nothing. Gate the loop on `showCountdown`, or tick per minute when days > 0.

## Good patterns worth keeping
- The countdown ticker lives inside `LaunchCountdown`/`CompactLaunchCountdown` (`rememberCountdownState`), so the per-second recomposition stays in the countdown and never reaches `HomeScreen`, `ResponsiveHomeContent` or the cards (no P10).
- All screens use `collectAsStateWithLifecycle`. Home hoists every ViewState into `ResponsiveHomeContent` and derives `isAnyViewLoading`, `isOffline` and `oldestCacheTimestamp` with keyed `remember`.
- The home LazyColumn gives every section a stable string key. News and Events lists use `key = { it.id }`. Schedule ad slots use a key and `contentType`.
- `NewsEventsScreen` passes VM method references (`viewModel::selectTab`), so the lambdas are stable and the content is stateless and previewable.
- Pagination triggers use `snapshotFlow { … }.distinctUntilChanged()` (Schedule) and `derivedStateOf` (News & Events) and do not read scroll state in composition.
- `FilterSection` debounces search with `LaunchedEffect(searchQuery) { delay(300) }` and filters in `remember(debouncedQuery, options)`.
- `Launch` and `Event` are `@Immutable`, and `LaunchItemView` remembers its title and date on `launch`/`launch.net`.
- `NewsDetailScreen` uses `mutableIntStateOf` for its back trigger.
- Schedule inline ad slots are hoisted (`rememberInlineAdSlots`) above the lists, so scrolling a slot away and back keeps its ad.
