# Slice A: ui/detail, ui/event, ui/video

## Summary
- Composables reviewed: 86 (plus 21 previews, not graded)
- Grades: A 39 / B 39 / C 6 / D 2
- Overall quality: The detail screens are mostly stateless cards fed by an `@Immutable` `Launch`, and the live countdown ticks inside its own leaf, so recomposition stays contained. The real problems are at the edges: both screens collect VM flows with `collectAsState()`, the phone tab index is plain `remember` (it resets when you come back from a sub-screen), the launch timeline freezes its "passed" state, and the event agency rows each look up a whole `LaunchViewModel`.

Script corrections: the slice list matched every `@Composable` in the files (107 total, 21 previews). Some `loc` values were wrong: `LaunchVehicleDetailsCard` is about 400 lines (script said 3), `EventDetailView` is about 70 (script said 5), and `AgencyDetailsCard` is about 155 (script said 4). The `lazy_items_with_contentType` flags on `TabletLaunchDetailContent` and `OverviewTabContent` are false hits: neither has a lazy list.

## Inventory
| # | Composable | Location | Kind | State source | Grade | Issues |
|---|---|---|---|---|---|---|
| 1 | `LaunchDetailScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/LaunchDetailScreen.kt:48` | screen | VM StateFlow via `collectAsState` (12x); koinInject LaunchCache; remember(launchId) | C | S1 |
| 2 | `LaunchDetailErrorView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailStateViews.kt:70` | section | stateless params | B | M1 |
| 3 | `LaunchDetailLoadingView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailStateViews.kt:115` | section | stateless; adaptive layout state | B | M1 |
| 4 | `ErrorCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailStateViews.kt:152` | leaf | stateless params | A | |
| 5 | `LaunchDetailLoadingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailStateViews.kt:222` | section | CompositionLocal only | A | |
| 6 | `LoadingCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailStateViews.kt:297` | leaf | stateless | A | |
| 7 | `LaunchDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailView.kt:72` | section | stateless params (hoisted from screen) | B | M1 |
| 8 | `TabletLaunchDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailView.kt:154` | section | stateless params | A | |
| 9 | `PhoneLaunchDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchDetailView.kt:232` | section | stateless params | A | |
| 10 | `LaunchShareButton` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/LaunchShareButton.kt:33` | leaf | koinInject AnalyticsManager; CompositionLocal | B | S7, M1 |
| 11 | `AgencyDetailsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/AgencyDetailsCard.kt:72` | section | stateless params | B | M1, P9 (minor) |
| 12 | `AgencyLaunchStatistics` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/AgencyLaunchStatistics.kt:29` | section | stateless params | B | M1 |
| 13 | `AlternateVideosCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/AlternateVideosCard.kt:53` | section | stateless params | A | |
| 14 | `AlternateVideoRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/AlternateVideosCard.kt:84` | list item | stateless params | A | |
| 15 | `VideoThumbnail` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/AlternateVideosCard.kt:157` | leaf | stateless; AsyncImage in fixed 96x54 slot | A | |
| 16 | `CombinedLaunchOverviewCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/CombinedLaunchOverviewCard.kt:81` | section | local remember (dialog flag); stateless Launch | B | P4, M1 |
| 17 | `CountryInfoRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/CountryInfoRow.kt:35` | section | stateless params | B | P1, M1 |
| 18 | `CrewInformationCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/CrewInformationCard.kt:39` | section | stateless params | A | (gets new lists from caller, see #58) |
| 19 | `CrewSectionWithLabel` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/CrewInformationCard.kt:124` | section | stateless | A | |
| 20 | `CrewSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/CrewInformationCard.kt:139` | section | stateless; short forEach | A | |
| 21 | `FlightClubCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/FlightClubCard.kt:52` | leaf | stateless | A | |
| 22 | `LandingDetailsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LandingDetailsCard.kt:71` | section | local remember (expanded) per stage | B | S3, M1 |
| 23 | `LandingStageGridContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LandingDetailsCard.kt:173` | section | stateless | B | M1 |
| 24 | `LaunchLocationCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LaunchLocationCard.kt:63` | section | stateless | B | M1, P9 (minor) |
| 25 | `PadQuickStatsRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LaunchLocationCard.kt:323` | leaf | stateless | B | M1 |
| 26 | `LaunchUpdatesSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LaunchUpdatesSection.kt:39` | section | local remember; remember(updates) sort | A | |
| 27 | `LaunchVehicleDetailsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LaunchVehicleDetailedStatistics.kt:143` | section | local remember (3 flags); LaunchedEffect(Unit) per row | C | M2, P4, M1 |
| 28 | `LaunchVehicleDetailedStatistics` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LaunchVehicleDetailedStatistics.kt:545` | section | stateless | B | M1 |
| 29 | `MissionDetailsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionDetailsCard.kt:56` | section | local remember (expanded) | B | M1, LazyRow for 2 fixed chips |
| 30 | `MissionTimelineSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:76` | section | stateless | A | |
| 31 | `MissionTimelineCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:91` | section | remember(rows, now) with `now` default `Clock.System.now()` | C | S3, S6, M1 |
| 32 | `MissionTimelineRowItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:113` | list item | stateless | A | |
| 33 | `MissionTimelineDetails` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:154` | leaf | stateless | A | |
| 34 | `MissionTimelineMarker` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:171` | leaf | stateless | A | |
| 35 | `MissionRowProgress.statusColor` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:225` | leaf (returns value) | theme read | A | |
| 36 | `rowTitle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:241` | leaf (returns value) | string resource | A | |
| 37 | `rowTimeText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:245` | leaf (returns value) | string resource | A | |
| 38 | `rowSubtitle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:252` | leaf (returns value) | string resource | A | |
| 39 | `rowClockTime` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:260` | leaf (returns value) | CompositionLocal | A | |
| 40 | `PrecisionInfoDialog` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/PrecisionInfoDialog.kt:32` | dialog | stateless params | A | |
| 41 | `mapNetPrecisionUi` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/PrecisionInfoDialog.kt:95` | leaf (returns value) | string resource | A | (style: 9 identical branches) |
| 42 | `QuickStatsGrid` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/QuickStatsGrid.kt:34` | section | stateless | B | P4, M1 |
| 43 | `RelatedEventsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedEventsCard.kt:68` | section | local remember (showAll); VM lists via params | B | M1 |
| 44 | `RelatedEventItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedEventsCard.kt:135` | list item | stateless | B | P9, P4, M1 |
| 45 | `RelatedEventsLoadingState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedEventsCard.kt:251` | leaf | stateless | B | M1 |
| 46 | `RelatedEventsErrorState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedEventsCard.kt:274` | leaf | stateless (ignores `error` param) | B | M1 |
| 47 | `RelatedNewsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedNewsCard.kt:60` | section | local remember (showAll); VM lists via params | B | M1 |
| 48 | `RelatedNewsItem` (Article) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedNewsCard.kt:120` | list item | maps Article to ArticleSummary in composition | B | P6, M1 |
| 49 | `RelatedNewsItem` (ArticleSummary) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedNewsCard.kt:129` | list item | stateless | B | P9, P4, M1 |
| 50 | `RelatedNewsLoadingState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedNewsCard.kt:245` | leaf | stateless | B | M1 |
| 51 | `RelatedNewsErrorState` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/RelatedNewsCard.kt:265` | leaf | stateless (ignores `error` param) | B | M1 |
| 52 | `SpacecraftDetailsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/SpacecraftDetailsCard.kt:85` | section | stateless | B | M1 |
| 53 | `SpacecraftDetailCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/SpacecraftDetailsCard.kt:101` | section | local remember (expanded) | C | M2, P4, M1 |
| 54 | `TimelineCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/TimelineCard.kt:51` | section | remember(net, relativeTime) per row; no time source | D | S3, M1 |
| 55 | `TimelineEventRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/TimelineCard.kt:106` | list item | stateless | B | M1 |
| 56 | `VideoPlayer` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/VideoPlayer.kt:23` | section | VideoPlayerState via params | A | |
| 57 | `VideoPlayerCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/VideoPlayerCard.kt:20` | section | VideoPlayerState via params | B | M1 |
| 58 | `PhoneLaunchDetailContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/phone/PhoneLaunchDetailContent.kt:62` | section | local `remember { mutableIntStateOf }` tab index; params | D | S4, P6, P4, M1 |
| 59 | `TabletLaunchDetailContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/tablet/TabletLaunchDetailContent.kt:73` | section | params; koinInject in body | B | S7, P4, M1 (borderline M2, ~247 lines) |
| 60 | `AgencyTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/tabs/AgencyTabContent.kt:32` | section | stateless | B | M1 |
| 61 | `MissionTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/tabs/MissionTabContent.kt:35` | section | stateless | B | M1 |
| 62 | `OverviewTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/tabs/OverviewTabContent.kt:52` | section | params; koinInject in body | B | S7, M1 |
| 63 | `RocketTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/tabs/RocketTabContent.kt:36` | section | stateless | B | M1 |
| 64 | `EventDetailScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailScreen.kt:20` | screen | VM StateFlow via `collectAsState` (4x) | C | S1 |
| 65 | `EventDetailView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:104` | section | stateless params | B | M1 |
| 66 | `EventDetailContentInBody` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:175` | section | params; CompositionLocal | A | |
| 67 | `EventFeatureImage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:286` | leaf | stateless | A | |
| 68 | `EventInfoCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:304` | section | stateless | A | |
| 69 | `EventLinksCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:368` | section | stateless; short forEach | A | |
| 70 | `AgenciesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:396` | section | stateless; short forEach | A | |
| 71 | `AgencyRowWithLogo` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:421` | list item | `koinViewModel<LaunchViewModel>()` + `collectAsState` inside the row | C | S2, S1, M3 |
| 72 | `AstronautsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:480` | section | stateless | A | |
| 73 | `SpaceStationsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:511` | section | stateless | A | |
| 74 | `ExpeditionsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:542` | section | stateless | A | |
| 75 | `RelatedLaunchesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:573` | section | stateless | A | |
| 76 | `RowWithImage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:604` | list item | stateless; AsyncImage 64dp | A | |
| 77 | `InfoRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:664` | leaf | stateless | A | |
| 78 | `ProgramsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:688` | section | stateless | B | P9, dead code (unused `useUtc`, TODO clickable) |
| 79 | `UpdatesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:784` | section | stateless; capped at 10 | A | |
| 80 | `EventDetailErrorView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:886` | section | stateless | B | M1 |
| 81 | `EventDetailLoadingView` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:948` | section | stateless | B | M1 |
| 82 | `EventDetailLoadingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:980` | leaf | stateless | A | |
| 83 | `FullscreenVideoScreen` (VideoLink) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/video/FullscreenVideoScreen.kt:67` | screen | rememberSaveable showControls; remember player host; LaunchedEffect auto-hide | B | E2, duplicate of #86 |
| 84 | `VideoSelectionControls` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/video/FullscreenVideoScreen.kt:272` | section | dead local remember (`isExpanded`) | B | dead state |
| 85 | `VideoSelectionButton` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/video/FullscreenVideoScreen.kt:311` | leaf | stateless | A | |
| 86 | `FullscreenVideoScreen` (String) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/video/FullscreenVideoScreen.kt:357` | screen | rememberSaveable showControls; remember(videoUrl) player host | B | E2, duplicate of #83 |

## Findings (C and D first, then notable B)

### Phone detail tab resets to Overview after back navigation — High — S4, P6, P4
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/phone/PhoneLaunchDetailContent.kt:84` (tab state), `:149-151` (crew lists), `:107-110` (clock read)
- What: `selectedTabIndex` is `remember { mutableIntStateOf(0) }`. The Rocket tab opens astronaut detail (`RocketTabContent` gets `onAstronautClick`, line 212). Navigation Compose disposes the detail composition, and only saveable state comes back. The crew card also gets three new `flatMap` lists on every pass.
- Why it matters: a user on the Rocket tab who taps an astronaut and presses Back lands on Overview, not Rocket. Process death has the same effect. Under strong skipping, `List` params compare by `===`, so `CrewInformationCard` re-runs each time this composable recomposes (each tab switch and each news/events/video-state emission).
- Fix: `var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }`. Build the crew lists once, `val crew = remember(launch) { Triple(launchCrew, onboardCrew, landingCrew) }`, or better, have the domain mapper expose them on `Launch`.

### Launch timeline never moves to "passed" while the screen is open — High — S3
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/TimelineCard.kt:68-76`
- What: `hasPassed = remember(net, event.relativeTime) { isTimelineEventPassed(...) }`. `isTimelineEventPassed` reads `Clock.System.now()` (`util/DateTimeUtil.kt:300`), but time is not a key, so the value is frozen at first composition. `nextHasPassed` is keyed on `displayItems`, and `timeline.take(4)` makes a new list on each pass, so it recomputes whenever the card recomposes.
- Why it matters: this is the timeline users watch during a launch (T-0, Max-Q, MECO). Dots stay hollow after the events happen until the user leaves and comes back. Because the two values have different keys, a connector can turn "passed" while its own dot stays hollow.
- Fix: give the card a time source and key on it. For example, `val now by produceState(Clock.System.now(), net) { while (true) { value = Clock.System.now(); delay(1.seconds) } }`, held inside `TimelineCard` so only the card recomposes. Then compute `val passed = remember(timeline, net, now) { timeline.map { isTimelineEventPassed(it.relativeTime, net) } }` once, outside the loop. A coarser tick (5–10 s) is enough.

### Mission timeline: `now` default defeats `remember` and never ticks — Medium — S3, S6
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/MissionTimelineCard.kt:91-92`
- What: `now: Instant = Clock.System.now()` is a default argument, so each recomposition passes a new instant and `remember(rows, now)` recalculates every time. Nothing drives recomposition over time, so the "Next" marker only moves when an unrelated parent change recomposes it.
- Why it matters: the `remember` does no work, and the live mission timeline (Terminus) shows stale progress.
- Fix: same pattern as TimelineCard. Keep the `now` param for previews, but default it from a ticking state, e.g. `now: Instant = rememberTickingNow(30.seconds)`. Consider sharing one helper between both cards.

### Event agency rows each look up a LaunchViewModel and fetch data — Medium — S2, S1, M3
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailView.kt:422-430`
- What: a private list row calls `koinViewModel<LaunchViewModel>()`, collects `agencyDataMap` with `collectAsState()`, and starts `fetchAgencyData` from a `LaunchedEffect`.
- Why it matters: the event screen builds a full `LaunchViewModel` in its back-stack entry just for logos. Each row reads the whole map, so one fetched agency recomposes every row. The row can't be previewed or reused, and data loading lives in UI.
- Fix: let `EventViewModel` resolve agency logos (or fetch them in `EventDetailScreen`) and pass `logoUrl: String?` into `AgencyRowWithLogo`.

### Detail screens use `collectAsState()` instead of `collectAsStateWithLifecycle()` — Medium — S1
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/LaunchDetailScreen.kt:62-78, :90` (12 flows); `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/event/EventDetailScreen.kt:28-31` (4 flows); `EventDetailView.kt:423`
- What: VM StateFlows are collected without lifecycle awareness.
- Why it matters: when the app is in the background, collection goes on and upstream `stateIn(WhileSubscribed)` flows never stop. The two most-visited detail screens keep work alive with no one watching.
- Fix: swap to `collectAsStateWithLifecycle()` (already used 79 times in commonMain). On the launch screen, consider merging the 12 flows into one `LaunchDetailUiState` StateFlow.

### LaunchVehicleDetailsCard is a ~400-line card — Medium — M2, P4
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/LaunchVehicleDetailedStatistics.kt:143-542`; spec list built at `:387-461`; `allSpecs.chunked(3).last()` inside the loop at `:489`
- What: one function holds the header, description, info grid, collapsible spec grid and links. The spec list (10 `NumberFormatUtil` calls) is built even when the section is collapsed. `chunked(3)` runs again for each row.
- Why it matters: it is hard to read and test, and it does formatting work on every recomposition (expand/collapse, read-more).
- Fix: split it into `RocketHeader`, `RocketInfoGrid` and `RocketSpecifications`. Build `allSpecs` inside the `AnimatedVisibility` content, or with `remember(rocketConfig)`, and hoist `val rows = allSpecs.chunked(3)`.

### SpacecraftDetailCard is a ~325-line card — Low — M2, P4
- Where: `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/detail/compose/components/SpacecraftDetailsCard.kt:101-427`
- What: image, chips, description, info tiles and docking events sit in one function. Five `parseIsoDurationToHumanReadable` calls and several date formats run in composition.
- Why it matters: it is a cold path (Rocket tab only), so the cost is small, but the size makes changes risky.
- Fix: extract `SpacecraftInfoGrid` and `DockingEventRow`. Wrap the tile list in `remember(spacecraftFlight, useUtc)` (string resources would need resolving outside, or keep it as-is after the split).

### Smaller B items worth fixing
- `koinInject` inside conditionals in screen sections, and in a leaf: `TabletLaunchDetailContent.kt:145`, `OverviewTabContent.kt:93`, `LaunchShareButton.kt:35`. Pass an `onReferralTracked` / `onShare` lambda from the screen instead (S7).
- `Clock.System.now()` read in composition for "Watch live / replay" and "window not announced": `PhoneLaunchDetailContent.kt:108`, `TabletLaunchDetailContent.kt:265`, `CombinedLaunchOverviewCard.kt:188`. The labels only update on recomposition. If the screen is open at T-0, the title stays "Watch live". Read from the same ticking source suggested above.
- `CombinedLaunchOverviewCard.kt:159-168` and `:269-277` both show the weather % tile when `probability` is set (the first only when > 0). The value is likely shown twice.
- `LandingDetailsCard.kt:127` and the description blocks use positional `remember` inside `forEachIndexed` without `key(stage.id)`. After a refresh changes the stage list, "expanded" can stick to the wrong stage (S3, minor).
- `CountryInfoRow.kt:62`: `LazyRow items(countries)` has no key (P1). `MissionDetailsCard.kt:129` uses a `LazyRow` for at most two fixed chips; a plain `Row`/`FlowRow` is cheaper.
- `RelatedNewsCard.kt:124`: `article.toDomainSummary()` makes a new object on each pass, so the inner item can't skip (P6). Map once in the VM. `RelatedEventItem` and `RelatedNewsItem` use `SubcomposeAsyncImage` in rows, and `ProgramsCard` does the same per program (P9). Prefer `AsyncImage` with `placeholder`/`error` painters.
- `FullscreenVideoScreen.kt:130, :137, :432, :439`: `log.v { }` in the composition body (E2). Move it into the effect or drop it. The two `FullscreenVideoScreen` overloads are near copies; make the String overload delegate to the VideoLink one. `VideoSelectionControls.kt:279`: `isExpanded` is never read.
- `RelatedEventsErrorState` and `RelatedNewsErrorState` take `error` but ignore it.

## Good patterns worth keeping
- `Launch` is `@Immutable`, so most detail cards skip by `equals` under strong skipping.
- The countdown ticks inside `LaunchCountdown` (`ui/compose/CountdownWidget.kt:303`), not at screen level, so only the countdown leaf recomposes each second (no P10).
- Screens hoist state well: `LaunchDetailView` and its children take plain values and lambdas, and VM method references (`viewModel::selectVideo`) are stable.
- `LaunchUpdatesSection` sorts with `remember(updates)`. Long lists are capped (updates 5/10, news and events 5) before being drawn with `forEach`, so the non-lazy columns stay short.
- `LaunchDetailScreen` prefers live VM state over the `remember(launchId)` cache snapshot, with a comment on why (it fixed a stale pull-to-refresh).
- `FullscreenVideoScreen` uses `rememberSaveable` for control visibility and a correctly keyed `LaunchedEffect(showControls, lastTapTime)` for auto-hide.
- Text expand/collapse uses `onTextLayout` overflow detection, not fixed guesses.
