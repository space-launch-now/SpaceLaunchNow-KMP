# Slice E: ui/settings (incl. DebugSettingsScreen, ThemeCustomizationScreen, Diagnostics, Calendar, Units, wear settings) and ui/onboarding

## Summary
- Composables reviewed: 93 (plus 49 previews, not graded). Slice fixes: `LiveThemePreview` (ThemeCustomizationScreen.kt:767) is a real composable that the script flagged as a preview. The script's `loc` values for `DebugSettingsScreen`, `SettingsScreen`, `NotificationSettingsScreen` and the `expect WidgetUpdateSideEffect` are wrong (it measured 2–3 lines, or 471 lines for the expect). The real bodies are ~210, ~630, ~760 and 0 lines.
- Grades: A 54 / B 28 / C 8 / D 3
- Overall quality: The leaf rows, dialogs and onboarding pages are small, stateless and well hoisted. The risk sits in the stateful entry points. Two screens get a ViewModel through `koinInject()` instead of `koinViewModel()`. The onboarding paywall can lose its "completed" write. The seed colour picker ignores colour changes that come from outside it. About 20 sites collect a Flow with `collectAsState()` instead of `collectAsStateWithLifecycle()`, and several screens collect flows they never read.

## Inventory
| # | Composable | Location | Kind | State source | Grade | Issues |
|---|---|---|---|---|---|---|
| 1 | `WidgetUpdateSideEffect` (actual) | `composeApp/src/androidMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/AndroidWidgetUpdateSideEffect.kt:20` | effect | `koinViewModel` lookup, StateFlow counter via collectAsStateWithLifecycle | B | S2, S8 |
| 2 | `WidgetUpdateSideEffect` (expect) | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:162` | effect | declaration only | A | |
| 3 | `WidgetUpdateSideEffect` (actual) | `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/WidgetUpdateSideEffect.desktop.kt:9` | effect | no-op | A | |
| 4 | `WidgetUpdateSideEffect` (actual) | `composeApp/src/iosMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/WidgetUpdateSideEffect.ios.kt:11` | effect | no-op | A | |
| 5 | `CalendarSyncScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/CalendarSyncScreen.kt:90` | screen | VM StateFlow via collectAsStateWithLifecycle | A | |
| 6 | `InstructionsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/CalendarSyncScreen.kt:174` | section | static | A | |
| 7 | `CalendarUrlsSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/CalendarSyncScreen.kt:216` | section | stateless params | A | |
| 8 | `CalendarUrlCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/CalendarSyncScreen.kt:265` | leaf | stateless params | B | style: `icon: Any?` + cast; `Modifier.weight` inside `SelectionContainer` has no effect |
| 9 | `GoogleCalendarSetupCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/CalendarSyncScreen.kt:345` | section | static | A | |
| 10 | `SetupStep` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/CalendarSyncScreen.kt:411` | leaf | stateless params | A | |
| 11 | `DebugSettingsScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DebugSettingsScreen.kt:95` | screen | 2 VMs via `koinInject()`; mix of collectAsStateWithLifecycle and collectAsState; local remember | D | S2 (VM via koinInject), S1, S7, S3, M3, dead collections |
| 12 | `SystemTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DebugSettingsScreen.kt:306` | section | VM param + koinInject AppPreferences + collectAsState | C | S2, S7, S1, M3, M2 (~370 lines) |
| 13 | `DataSourceCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DebugSettingsScreen.kt:683` | section | VM param; reads non-state VM fields | B | S2 |
| 14 | `ClearAllCachesCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DebugSettingsScreen.kt:768` | section | local remember (dialog flag) | A | |
| 15 | `NotificationsTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DebugSettingsScreen.kt:840` | section | VM param, 3× collectAsState, koinInject repo, local remember | C | S1, S2, S7, E4, M2 (~650 lines), P4 (minor) |
| 16 | `BillingTabContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DebugSettingsScreen.kt:1495` | section | koinInject repo + collectAsState; scope.launch repo writes | C | S1, S7, M3, E4, M2 (~460 lines) |
| 17 | `DiagnosticsScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DiagnosticsScreen.kt:72` | screen | no VM; 4× koinInject; collectAsState on a new Flow; produceState | C | S7, S1, S3, S5, M3 |
| 18 | `DiagnosticsCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DiagnosticsScreen.kt:272` | leaf | slot | A | |
| 19 | `DiagRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/DiagnosticsScreen.kt:286` | leaf | stateless params | A | |
| 20 | `LoggingSettingsSection` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/LoggingSettingsSection.kt:42` | section | repository param; collectAsState on a new Flow per call | B | S2, S1, S3, M3 |
| 21 | `NotificationSettingsScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/NotificationSettingsScreen.kt:141` | screen | VM StateFlow via collectAsStateWithLifecycle; koinInject RemoteConfig + produceState | B | M2 (~760 lines), S7 (minor) |
| 22 | `AgencyCheckboxItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/NotificationSettingsScreen.kt:902` | leaf | stateless params | A | |
| 23 | `LocationCheckboxItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/NotificationSettingsScreen.kt:927` | leaf | stateless params | A | |
| 24 | `NotificationTopicToggle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/NotificationSettingsScreen.kt:952` | leaf | stateless params | A | |
| 25 | `SettingsScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:161` | screen | VM via collectAsStateWithLifecycle + 2× collectAsState; koinInject prefs; local remember | C | S1, S5, S7, M3, M2 (~630 lines), dropped error (TODO) |
| 26 | `SectionHeaderText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:791` | leaf | stateless | B | style: caller `modifier` is chained after internal padding |
| 27 | `SectionSubHeaderText` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:802` | leaf | stateless | B | same as #26 |
| 28 | `SettingsCardRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:813` | leaf | slot | B | M1 |
| 29 | `SettingsToggleRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:834` | leaf | stateless params | A | |
| 30 | `SettingsNavigationRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:875` | leaf | stateless params | A | |
| 31 | `ThemeSettingRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/SettingsScreen.kt:934` | leaf | local remember | B | dead code (no caller; duplicate of ThemeCustomizationScreen.kt:636) |
| 32 | `TestLoggingButtons` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/TestLoggingButtons.kt:31` | section | local remember, own SnackbarHost | B | M1 |
| 33 | `ThemeCustomizationScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:171` | screen | koinViewModel + collectAsStateWithLifecycle (per-item collection for sliders) | C | M2 (~460 lines), M3 (entitlement mismatch), hosts #39 defect |
| 34 | `ThemeSettingRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:636` | leaf | local remember (expanded) | A | |
| 35 | `PremiumFeaturePrompt` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:676` | section | stateless | B | dead code (no caller) |
| 36 | `ColorPalette` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:714` | section | stateless params | B | P4 (16-colour list rebuilt per recomposition; cold) |
| 37 | `LiveThemePreview` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:767` | section | reads MaterialTheme | A | (the script flagged this as a preview by mistake) |
| 38 | `ThemeRoleSwatch` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:782` | leaf | stateless | A | |
| 39 | `SeedColorPicker` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:815` | leaf (stateful) | local remember HSV, commit on release | D | S3, S5 |
| 40 | `SatValPlane` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:904` | leaf (Canvas) | stateless params | B | P5, P7 |
| 41 | `HueSlider` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:973` | leaf (Canvas) | stateless params; remembered colour list | B | P5 |
| 42 | `ColorCircle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:1067` | leaf | stateless | A | |
| 43 | `PaletteStyleItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:1105` | leaf | stateless | A | |
| 44 | `getPaletteStyleDescription` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:1191` | value-returning | stringResource | A | |
| 45 | `WidgetThemeSourceSelector` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:1435` | section | stateless | A | |
| 46 | `ThemeSourceOption` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/ThemeCustomizationScreen.kt:1479` | leaf | stateless | A | |
| 47 | `unitsRowSubtitle` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/UnitsSetting.kt:48` | value-returning | stringResource | A | |
| 48 | `UnitsChoiceDialog` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/UnitsSetting.kt:61` | dialog | `remember(selected)` pending choice | A | |
| 49 | `UnitsOption` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/settings/UnitsSetting.kt:117` | leaf | stateless | A | |
| 50 | `SettingsScreen` (wear) | `wearApp/src/main/kotlin/me/calebjones/spacelaunchnow/wear/ui/settings/SettingsScreen.kt:22` | screen | static; TransformingLazyColumn state | A | (nit, not Compose: `getAppVersion()` returns a hard-coded "1.0.0") |
| 51 | `DeviceFrame` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/DeviceFrame.kt:77` | leaf (frame) | local ticking clock (60 s) | B | P10 (minor, contained), clock not aligned to minute |
| 52 | `StatusBar` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/DeviceFrame.kt:138` | leaf | stateless | A | |
| 53 | `LiveOnboardingScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/LiveOnboardingScreen.kt:79` | screen | 2 VMs via koinViewModel, 7× collectAsState; produceState for variant; koinInject prefs + remote config | C | S1, S7, M3, unused collections + wasted fetches |
| 54 | `LiveOnboardingScreenPreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/LiveOnboardingScreen.kt:268` | preview helper | pager state + animateFloatAsState | B | P5 (preview-only, no runtime cost) |
| 55 | `OnboardingPage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPage.kt:86` | section | adaptive layout state | A | |
| 56 | `OnboardingPageWide` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPage.kt:126` | section | stateless | A | |
| 57 | `OnboardingPageCompact` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPage.kt:222` | section | stateless | A | |
| 58 | `OnboardingPaywallScreen` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:134` | screen | SubscriptionViewModel via `koinInject()`, 4× collectAsState, koinInject prefs | D | S2 (VM via koinInject), E4 (write cancelled), S1, M3, wasted fetch |
| 59 | `OnboardingContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:224` | section (stateless screen body) | stateless params | B | M1, M2 (~320 lines), P7 (minor), unused params `nextLaunch`/`lifetimeProduct` |
| 60 | `OnboardingPerkRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:568` | leaf | stateless | B | dead code |
| 61 | `OnboardingPerkCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:586` | leaf | stateless | A | |
| 62 | `OnboardingPricingCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:642` | leaf | stateless | B | dead code |
| 63 | `OnboardingNextLaunchCard` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:743` | leaf | stateless (domain `Launch`) | B | M1, P9 (minor: SubcomposeAsyncImage, single card, fixed 200 dp) |
| 64 | `OnboardingTrackingFeatureRow` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/OnboardingPaywallScreen.kt:834` | leaf | static list | B | M1, P4 (trivial) |
| 65 | `WavyProgressBar` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/WavyProgressBar.kt:43` | leaf (Canvas) | stateless params | B | P5 (offset taken by value), P7 (Path per draw); used only in previews |
| 66 | `ExplorePage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/ExplorePage.kt:51` | section | stateless list params | B | dead code (previews only) |
| 67 | `ExplorePreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/ExplorePage.kt:73` | section (lazy list) | stateless list params | B | P1, P2 (dead code) |
| 68 | `SectionHeader` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/ExplorePage.kt:153` | leaf | stateless | A | |
| 69 | `LaunchCardPage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/LaunchCardPage.kt:26` | section | stateless | A | |
| 70 | `NewsEventsPage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NewsEventsPage.kt:37` | section | stateless list param | A | |
| 71 | `NewsPreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NewsEventsPage.kt:53` | section (lazy list) | stateless list param | B | P1; spinner never ends if the article list stays empty |
| 72 | `NotificationFiltersPage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NotificationFiltersPage.kt:44` | section | static | B | dead code (previews only) |
| 73 | `NotificationFiltersPreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NotificationFiltersPage.kt:58` | section | static | A | (short fixed Column + verticalScroll is fine) |
| 74 | `SectionHeader` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NotificationFiltersPage.kt:100` | leaf | stateless | A | |
| 75 | `CheckboxItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NotificationFiltersPage.kt:111` | leaf | stateless | A | |
| 76 | `ToggleItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NotificationFiltersPage.kt:130` | leaf | stateless | A | |
| 77 | `NotificationPermissionPage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/NotificationPermissionPage.kt:76` | section (pager page) | local remember; LaunchedEffect + lifecycle observer | C | S3, double callback, S4 (minor) |
| 78 | `SchedulePage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/SchedulePage.kt:46` | section | stateless list params | B | dead code (previews only) |
| 79 | `SchedulePreviewContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/SchedulePage.kt:67` | section (lazy list) | `mutableIntStateOf` tab | B | P1 (dead code) |
| 80 | `WelcomePage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WelcomePage.kt:57` | section | adaptive layout state | A | |
| 81 | `WelcomePageWide` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WelcomePage.kt:73` | section | stateless | A | |
| 82 | `WelcomePageCompact` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WelcomePage.kt:105` | section | stateless | A | |
| 83 | `WelcomeCardContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WelcomePage.kt:138` | leaf | static | A | |
| 84 | `NextLaunchContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WelcomePage.kt:193` | section | stateless | A | |
| 85 | `IOSWidgetShowcaseContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:55` | section | static | A | |
| 86 | `AndroidWidgetShowcaseContent` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:68` | section | static | A | |
| 87 | `SectionLabel` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:78` | leaf | static | A | |
| 88 | `LockScreenWidgetMockup` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:93` | leaf | static | A | (no caller) |
| 89 | `HomeScreenWidgetSmallMockup` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:144` | leaf | static | A | (no caller) |
| 90 | `HomeScreenWidgetMediumMockup` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:204` | leaf | static | A | |
| 91 | `AndroidLaunchListWidgetMockup` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:325` | leaf | static | A | |
| 92 | `AndroidWidgetLaunchItem` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetShowcaseContent.kt:382` | leaf | stateless | A | |
| 93 | `WidgetsPage` | `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/ui/onboarding/pages/WidgetsPage.kt:26` | section | stateless | A | |

## Findings (C and D first, then notable B)

### Seed colour picker ignores colour changes from outside it — High — S3, S5
- Where: `ThemeCustomizationScreen.kt:821-826` (caller at `ThemeCustomizationScreen.kt:297-302`)
- What: `initial` is keyed on `initialColor`. But `hue`, `saturation` and `value` are `remember { mutableStateOf(initial.x) }` with no key, so they take the first value and never change after that.
- Why it matters: `selectedPrimaryColor` starts as `null` in the ViewModel (`MutableStateFlow<Color?>(null)`, line 1227) and loads from DataStore after the first frame. The picker therefore shows the default `Primary` instead of the user's saved colour. It also does not move when the user taps a `ColorPalette` swatch or presses Reset. The picker and the hex readout then disagree with the theme in use. The picker shows the right colour again only if the LazyColumn item scrolls out of view and back in.
- Fix: key the state on the input and use the float-specialised holders:
  ```kotlin
  val initial = remember(initialColor) { initialColor.toHsv() }
  var hue by remember(initial) { mutableFloatStateOf(initial.h) }
  var saturation by remember(initial) { mutableFloatStateOf(initial.s) }
  var value by remember(initial) { mutableFloatStateOf(initial.v) }
  ```
  (The commit on release writes back the same HSV, so the re-key does not cause a visible jump.)

### Onboarding paywall can lose its "completed" write after a purchase — High — E4, M3
- Where: `OnboardingPaywallScreen.kt:177-185`
- What: On `successMessage`, the code launches the `setOnboardingCompleted` / `setOnboardingPaywallV1Shown` writes on the composition's `rememberCoroutineScope` and then calls `onComplete()` at once. `onComplete` navigates to Home and pops this destination, which cancels that scope.
- Why it matters: The DataStore writes can be cancelled before they finish. Then the user who just subscribed sees onboarding or the paywall again on the next cold start. The `onDismiss` path (lines 207-214) does this the right way: it waits for the writes, then calls `onComplete`.
- Fix: do the writes in the ViewModel (`viewModelScope`) or wait for them before navigating: `LaunchedEffect(uiState.successMessage) { if (it != null) { appPreferences.setOnboardingCompleted(true); appPreferences.setOnboardingPaywallV1Shown(true); onComplete() } }`. Better: give the ViewModel a `completeOnboarding()` and send a one-shot navigation event.

### ViewModels obtained with `koinInject()` instead of `koinViewModel()` — High — S2
- Where: `OnboardingPaywallScreen.kt:135` (`SubscriptionViewModel`); `DebugSettingsScreen.kt:98-99` (`DebugSettingsViewModel`, `SettingsViewModel`). All three are registered as ViewModels in `di/AppModule.kt` (`viewModelOf(::SubscriptionViewModel)` :457, `viewModelOf(::SettingsViewModel)` :460, `viewModel { DebugSettingsViewModel(...) }` :493).
- What: `koinInject()` resolves the definition as a plain factory. The instance is not stored in the nav entry's `ViewModelStore`.
- Why it matters: Each new composition of the destination (rotation, process restore, return from the back stack) builds a new ViewModel, and `onCleared()` never runs. So `viewModelScope` work leaks, and in-flight state such as `isProcessing` is lost during a purchase. Each `DebugSettingsScreen` open also leaks a `SettingsViewModel`.
- Fix: `viewModel: SubscriptionViewModel = koinViewModel()`, and the same for both debug-screen ViewModels.

### `collectAsState()` used for ViewModel and repository flows — Medium — S1
- Where: `LiveOnboardingScreen.kt:104-111` (7×); `OnboardingPaywallScreen.kt:141-144` (4×); `DebugSettingsScreen.kt:103,122,126,315,847-849,1502`; `SettingsScreen.kt:173,179`; `DiagnosticsScreen.kt:81-82`; `LoggingSettingsSection.kt:47-48`
- What: These are flows from a ViewModel or repository collected without lifecycle awareness. `collectAsStateWithLifecycle` is available in commonMain and the same files already use it on other lines.
- Why it matters: Collection goes on while the app is in the background. On the paywall this includes the billing and subscription flows.
- Fix: replace with `collectAsStateWithLifecycle()` (keep `initialValue` for cold flows).

### Flows collected but never read, and data fetched for nothing — Medium — P6, M3
- Where: `LiveOnboardingScreen.kt:106-111` (`upcomingLaunches`, `previousLaunches`, `astronauts`, `rockets`, `agencies`) and `LiveOnboardingScreen.kt:120-124` (`fetchScheduleData`, `fetchExploreData`); `OnboardingPaywallScreen.kt:143,149` (`nextLaunch` fetched and collected, but `OnboardingContent` never shows it); `DebugSettingsScreen.kt:121,122,126` (`uiState`, `subscriptionState`, `debugShortCacheTtl` unused at screen level)
- What: `pagesFor()` has no Schedule or Explore page any more (`OnboardingPages.kt`), but the screen still collects and fetches their data.
- Why it matters: Each emission recomposes the whole onboarding screen (pager, progress bar, buttons) for no visible change. The fetches cost cache and network work during first launch, which is the most sensitive startup path.
- Fix: delete the unused collections and fetch calls, and remove the unused `nextLaunch`/`lifetimeProduct` parameters from `OnboardingContent`.

### Notification permission page can report success twice and holds a stale callback — Medium — S3, S4
- Where: `NotificationPermissionPage.kt:83-112, 225-233`
- What: When the request grants permission, the button handler sets `hasPermission = true` and calls `onPermissionResult(true)`. That state change also starts `LaunchedEffect(hasPermission)`, which calls `onPermissionResult(true)` again after 3 s. That effect captures `onPermissionResult` without `rememberUpdatedState`. The ON_RESUME observer (which fires after the system dialog closes) also sets `hasPermission`.
- Why it matters: If navigation away takes longer than 3 s, `completeOnboarding()` and `trackNotificationPermissionResult(true)` run twice (a duplicate analytics event and a double navigate). A late call uses whatever lambda was current when the effect started. `hasAttemptedRequest` is a plain `remember`, so after a rotation the page shows the "Enable" button again instead of "Open settings".
- Fix: `val onResult by rememberUpdatedState(onPermissionResult)`; keep a `completed` guard (or let only one path, the effect, call the callback); use `rememberSaveable` for `hasAttemptedRequest`.

### Debug screen tabs reach into DI and repositories directly — Medium — S2, S7, M3, M2, E4
- Where: `DebugSettingsScreen.kt:306-316, 840-851, 1495-1503, 1598-1603, 1626-1780`
- What: Each tab takes the ViewModel as a parameter. Each also `koinInject`s `AppPreferences`, `NotificationRepository` or `SubscriptionRepository`, writes to them from `rememberCoroutineScope`, and casts `subscriptionRepo as? SimpleSubscriptionRepository` to drive debug subscription states. The tabs are 370, 650 and 460 lines long.
- Why it matters: The scope is cold (debug-only), but these tabs cannot be previewed with fakes. The work is cancelled if the user swipes the tab away mid-write. The repository cast puts entitlement logic in the UI.
- Fix: move the prefs and repository actions into `DebugSettingsViewModel`. Pass state and lambdas into the tabs. Split each tab into section composables.

### SettingsScreen: errors dropped, prefs written from the UI, monolith — Medium — S1, S5, S7, M3, M2
- Where: `SettingsScreen.kt:172-192, 231-236, 518, 733-746`
- What: `uiState.errorMessage` is cleared in a `LaunchedEffect` that has a `// TODO: Show snackbar` and never shows it. The debug-unlock password check and the `appPreferences.setDebugMenuUnlocked` write run in the UI. `tapCount` uses `mutableStateOf(0)`. `AppPreferences`, `AppEnvironmentInfo` and `LoggingPreferences` are `koinInject`ed into the screen. The body is about 630 lines.
- Why it matters: Settings errors (for example a failed preference write) vanish without a trace. The screen cannot be previewed or tested without Koin.
- Fix: show the snackbar (`NotificationSettingsScreen.kt:191-206` already does this correctly). Move debug unlock and `debugMenuUnlocked` into `SettingsViewModel`. Use `mutableIntStateOf`. Split the screen into section composables.

### DiagnosticsScreen and LoggingSettingsSection re-subscribe to DataStore — Low — S1, S3, S7, S5
- Where: `DiagnosticsScreen.kt:75-90`; `LoggingSettingsSection.kt:47-48` (and `SettingsScreen.kt:518-525` passes the repository in)
- What: `loggingPreferences.getDiagnosticSettings()` / `getDiagnosticLevel()` return a new `dataStore.data.map{}` Flow on each call (`LoggingPreferences.kt:69,100`). `collectAsState` keys on the Flow instance, so every recomposition cancels the collector and starts a new one. `subsRefresh` uses `mutableStateOf(0)`.
- Why it matters: The DataStore collector restarts each time these composables recompose. The cost is small but not needed, and the work belongs in a ViewModel.
- Fix: `val levelFlow = remember(loggingPreferences) { loggingPreferences.getDiagnosticLevel() }`, or better, expose a StateFlow from a ViewModel. Use `mutableIntStateOf`. Pass `level` and `onLevelChange` into `LoggingSettingsSection` instead of the repository.

### ThemeCustomizationScreen: entitlement mismatch and size — Low — M3, M2
- Where: `ThemeCustomizationScreen.kt:380-388` (also 171-632 for size)
- What: The widget theme-source selector is enabled by `hasWidgetCustomization`, but its callback only acts `if (hasCustomTheme)`. The body is about 460 lines.
- Why it matters: A user who has widget customization but not custom themes sees an enabled control that does nothing. Gating in two places invites drift.
- Fix: let the ViewModel decide (`updateWidgetThemeSource` checks the entitlement) and pass a single `enabled`. Split widget controls into a `WidgetAppearanceSection`.

### ThemeCustomizationViewModel (in-file ViewModel) — Low — S8
- Where: `ThemeCustomizationScreen.kt:1205-1432`; consumer `AndroidWidgetUpdateSideEffect.kt:20-38`
- What: The ViewModel exposes only `StateFlow`; it holds no Compose `mutableStateOf`, which is good. But `widgetApplyTrigger` is an `Int` counter in a StateFlow that models a one-shot "apply" event. A side-effect composable looks it up through `koinViewModel()` inside a non-screen composable.
- Why it matters: It works, but the event is modelled as state, and the effect calls `WidgetUpdater.updateAllWidgets` from the UI layer. The widgets update only while the screen is composed.
- Fix: call `WidgetUpdater` from the ViewModel or repository after the DataStore writes, or emit a `SharedFlow` event and collect it in a `LaunchedEffect`. Move the ViewModel to `ui/viewmodel/`.

### Colour picker drag recomposes the picker each frame — Low — P5, P7
- Where: `ThemeCustomizationScreen.kt:828, 841-879, 904-970, 973-1034`
- What: `hue`, `saturation` and `value` are read in composition and passed as plain Floats into the Canvas composables. `Brush.horizontalGradient(listOf(White, pureHue))` and `Color.hsv` are allocated in every draw.
- Why it matters: During a drag, `SeedColorPicker`, `SatValPlane`, `HueSlider` and the hex `Text` recompose every frame. The subtree is small and the commit-on-release design already prevents the costly full-theme rebuild, so this is minor.
- Fix (optional): pass `() -> Float` providers and read them inside `Canvas {}` so only the draw phase reruns. Use `drawWithCache` for the gradients.

### Lazy lists without keys in onboarding preview pages — Low — P1, P2
- Where: `pages/NewsEventsPage.kt:84`, `pages/ExplorePage.kt:104,123,142`, `pages/SchedulePage.kt:108`
- What: `items(list)` has no `key`. `ExplorePreviewContent` mixes headers and three card types with no `contentType`.
- Why it matters: The lists are short and not interactive. Only `NewsEventsPage` is reachable (the control variant). Low impact.
- Fix: `items(articles, key = { it.id })`; add `contentType` in Explore if the page comes back.

### Dead composables — Low — (structure)
- Where: `SettingsScreen.kt:934` (`ThemeSettingRow`), `ThemeCustomizationScreen.kt:676` (`PremiumFeaturePrompt`), `OnboardingPaywallScreen.kt:568,642` (`OnboardingPerkRow`, `OnboardingPricingCard`), `WavyProgressBar.kt:43`, `pages/SchedulePage.kt`, `pages/ExplorePage.kt`, `pages/NotificationFiltersPage.kt`, `WidgetShowcaseContent.kt:93,144`
- What: These have no production caller; some are used only by their own previews.
- Fix: delete them, or note why they are kept.

### Smaller B items
- `SettingsCardRow` (`SettingsScreen.kt:813`), `TestLoggingButtons` (`TestLoggingButtons.kt:31`), `OnboardingContent` (`OnboardingPaywallScreen.kt:224`), `OnboardingNextLaunchCard` (`:743`), `OnboardingTrackingFeatureRow` (`:834`): public or internal, with no `modifier` parameter (M1).
- `SectionHeaderText` / `SectionSubHeaderText` (`SettingsScreen.kt:791,802`): the caller's `modifier` comes after internal padding. Put it first in the chain.
- `DeviceFrame` (`DeviceFrame.kt:84-91`): the clock ticks every 60 s from first composition, not at the minute boundary, so it can show the wrong minute for up to 59 s. Compute the delay to the next minute. The tick recomposes only `DeviceFrame` and `StatusBar`; content skips.
- `DebugSettingsScreen.kt:175-183`: `detailedMessage` is read inside `LaunchedEffect(statusMessage)`. If the ViewModel sets the two messages in separate emissions, the dialog never opens. Key on both, or emit one object.

## Good patterns worth keeping
- `SeedColorPicker` commits colour to the ViewModel only on pointer release, so dragging does not rebuild the app-wide theme each frame (`ThemeCustomizationScreen.kt:830-837`).
- Slider values are collected inside their own `item {}` scope (`ThemeCustomizationScreen.kt:379,397,454`), so a drag recomposes one card, not the screen.
- `ThemeCustomizationViewModel` exposes only `StateFlow` and loads widget prefs once with `.first()` so DataStore echoes do not fight the user's edits.
- `UnitsChoiceDialog` uses `remember(selected)` for its pending choice, which is correctly keyed (`UnitsSetting.kt:67`).
- `NotificationSettingsScreen` shows one-shot error and snackbar messages via a keyed `LaunchedEffect` and clears them in the ViewModel (`NotificationSettingsScreen.kt:193-206`).
- `LiveOnboardingScreen` passes progress to `LinearWavyProgressIndicator` as a lambda, so pager offset is read in draw, not in composition (`LiveOnboardingScreen.kt:220-225`).
- The lifecycle observers in `SettingsScreen`, `NotificationSettingsScreen` and `NotificationPermissionPage` use `DisposableEffect(lifecycleOwner)` and remove the observer in `onDispose`. No leaks.
- `OnboardingPaywallScreen` separates a stateful entry point from the stateless `OnboardingContent`, which has 10 previews; `remember(availableProducts)` caches product lookups.
- `DiagnosticsScreen` runs its repository reads off the main thread through `produceState` + `withContext(Dispatchers.Default)`.
