package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.datetime.TimeZone
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import me.calebjones.spacelaunchnow.analytics.FakeAnalyticsProvider
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManagerImpl
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.model.SubscriptionState
import me.calebjones.spacelaunchnow.data.model.SubscriptionType
import me.calebjones.spacelaunchnow.data.model.UnitPreference
import me.calebjones.spacelaunchnow.data.repository.FakeLaunchWeatherRepository
import me.calebjones.spacelaunchnow.data.repository.LaunchWeatherRepository
import me.calebjones.spacelaunchnow.data.repository.MockSubscriptionRepository
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.domain.model.WeatherState
import me.calebjones.spacelaunchnow.ui.settings.UnitsChoiceDialog
import me.calebjones.spacelaunchnow.platform.AppEnvironmentInfo
import me.calebjones.spacelaunchnow.ui.screens.ScreenFixtures
import me.calebjones.spacelaunchnow.ui.screens.ScreenKoin
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchWeatherViewModel
import me.calebjones.spacelaunchnow.util.TestSpaceLoggerInit
import org.koin.compose.KoinIsolatedContext
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The launch weather line, its details sheet and the Premium gate (Tasks#1691), drawn for real on
 * the desktop test host: the three states, the hidden cases, the Units setting, and what a free,
 * Premium, Lifetime, Legacy and 24 h unlocked user sees in the sheet.
 */
@OptIn(ExperimentalTestApi::class, KoinExperimentalAPI::class)
class LaunchWeatherUiTest {

    @BeforeTest
    fun setup() {
        TestSpaceLoggerInit.ensureInitialized()
    }

    private class Env(
        val weatherRepository: FakeLaunchWeatherRepository,
        val subscription: MockSubscriptionRepository,
        val temporaryAccess: TemporaryPremiumAccess,
        val preferences: AppPreferences,
        val analyticsProvider: FakeAnalyticsProvider
    ) {
        var paywallOpened = false
        val events get() = analyticsProvider.trackedEvents.filterIsInstance<AnalyticsEvent.WeatherDetailsAction>().map { it.action }
    }

    private fun newEnv(weather: me.calebjones.spacelaunchnow.domain.model.LaunchWeather?): Env {
        val provider = FakeAnalyticsProvider()
        val preferences = AppPreferences(ScreenKoin.newDataStore())
        // The desktop test host reports the US, so Device default would be imperial; pin metric.
        runBlocking { preferences.updateUnits(UnitPreference.METRIC) }
        return Env(
            weatherRepository = FakeLaunchWeatherRepository(weather),
            subscription = MockSubscriptionRepository(),
            temporaryAccess = TemporaryPremiumAccess(ScreenKoin.newDataStore()),
            preferences = preferences,
            analyticsProvider = provider
        )
    }

    private fun subscription(type: SubscriptionType) = SubscriptionState(
        isSubscribed = type != SubscriptionType.FREE,
        subscriptionType = type,
        features = PremiumFeature.getFeaturesForType(type)
    )

    @Composable
    private fun WithEnv(env: Env, content: @Composable () -> Unit) {
        val app = koinApplication {
            modules(
                module {
                    single<LaunchWeatherRepository> { env.weatherRepository }
                    single<SubscriptionRepository> { env.subscription }
                    single { env.temporaryAccess }
                    single { env.preferences }
                    single { AppEnvironmentInfo() }
                    viewModel { (launchId: String) -> LaunchWeatherViewModel(launchId, get(), get(), get(), get()) }
                    single<AnalyticsManager> {
                        AnalyticsManagerImpl(listOf(env.analyticsProvider), scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher()))
                    }
                }
            )
        }
        KoinIsolatedContext(context = app) {
            SpaceLaunchNowPreviewTheme { Surface { content() } }
        }
    }

    // -- The line -----------------------------------------------------------------------------

    @Test
    fun `the forecast line shows state, sky, temperature, wind, gusts and rain`() = runComposeUiTest {
        setContent { SpaceLaunchNowPreviewTheme { LaunchWeatherLine(previewWeather(), MeasurementSystem.METRIC, {}) } }
        onNodeWithText("FORECAST AT LIFTOFF", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Drizzle · 26°C", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("8 km/h ENE, gusts 20 · Rain 92%", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the now line and the liftoff line carry their own label`() = runComposeUiTest {
        setContent {
            SpaceLaunchNowPreviewTheme {
                Column {
                    LaunchWeatherLine(previewWeather(WeatherState.NOW, code = 0, precip = 5.0, cloud = 12.0), MeasurementSystem.METRIC, {})
                    LaunchWeatherLine(previewWeather(WeatherState.LIFTOFF, code = 3, precip = 0.0, cloud = 100.0), MeasurementSystem.METRIC, {})
                }
            }
        }
        onNodeWithText("NOW AT THE PAD", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Clear · 26°C", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("8 km/h ENE, gusts 20 · Clouds 12%", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("WEATHER AT LIFTOFF", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Overcast · 26°C", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the imperial line converts the temperature and the wind`() = runComposeUiTest {
        setContent { SpaceLaunchNowPreviewTheme { LaunchWeatherLine(previewWeather(), MeasurementSystem.IMPERIAL, {}) } }
        onNodeWithText("Drizzle · 79°F", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("5 mph ENE, gusts 12 · Rain 92%", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a thunderstorm reads Thunderstorm with no thunder percent`() = runComposeUiTest {
        setContent { SpaceLaunchNowPreviewTheme { LaunchWeatherLine(previewWeather(code = 96, precip = 70.0), MeasurementSystem.IMPERIAL, {}) } }
        onNodeWithText("Thunderstorm · 79°F", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("5 mph ENE, gusts 12 · Rain 70%", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the line is one button with a full spoken label and a 48 dp target`() = runComposeUiTest {
        var clicks = 0
        setContent { SpaceLaunchNowPreviewTheme { LaunchWeatherLine(previewWeather(), MeasurementSystem.METRIC, { clicks++ }) } }
        val line = onNodeWithContentDescription(
            "Forecast at liftoff. Drizzle, 26°C. Wind 8 km/h ENE, gusts 20. Rain 92%. Opens weather details."
        )
        line.assertHeightIsAtLeast(48.dp)
        line.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a missing sky or temperature still reads`() = runComposeUiTest {
        setContent {
            SpaceLaunchNowPreviewTheme {
                LaunchWeatherLine(previewWeather(code = null, temperatureC = null), MeasurementSystem.METRIC, {})
            }
        }
        onNodeWithText("FORECAST AT LIFTOFF", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("8 km/h ENE, gusts 20 · Rain 92%", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the line never shows the GO percent of the launch`() = runComposeUiTest {
        val env = newEnv(previewWeather())
        setContent { WithEnv(env) { LaunchWeatherSection(ScreenFixtures.launch, onNavigateToPaywall = null) } }
        waitForIdle()
        // ScreenFixtures.launch has probability 80; the line must not show it.
        onNodeWithText("80%", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the hour cards use the pad's clock when the pad names its zone`() = runComposeUiTest {
        setContent {
            SpaceLaunchNowPreviewTheme {
                Surface {
                    CompositionLocalProvider(LocalPadTimeZone provides TimeZone.of("America/Los_Angeles")) {
                        LaunchWeatherSheetContent(previewWeather(), null, MeasurementSystem.METRIC, {}) {
                            WeatherDetailsBody(previewWeather(), MeasurementSystem.METRIC)
                        }
                    }
                }
            }
        }
        onNodeWithText("Hour by hour, time at the pad").assertExists()
        // previewWeather's hours start at 13:00 UTC: 5 AM in Los Angeles, written as the platform writes a 5 AM.
        val fiveAm = shortHour(me.calebjones.spacelaunchnow.util.formatLocalTime(kotlinx.datetime.LocalDateTime(2025, 12, 10, 5, 0)))
        onNodeWithText(fiveAm).assertExists()
    }

    @Test
    fun `the subtitle names the user's zone and the time at the pad`() = runComposeUiTest {
        val previous = java.util.TimeZone.getDefault()
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/New_York"))
        try {
            val net = kotlinx.datetime.Instant.parse("2026-12-10T14:00:00Z")
            setContent {
                SpaceLaunchNowPreviewTheme {
                    androidx.compose.material3.Text(sheetWhenText(net, useUtc = false, padZone = TimeZone.of("America/Los_Angeles")).joinToString(" · "))
                }
            }
            onNodeWithText("9:00", substring = true).assertExists()
            onNodeWithText("EST", substring = true).assertExists()
            onNodeWithText("6:00", substring = true).assertExists()
            onNodeWithText("at the pad", substring = true).assertExists()
        } finally {
            java.util.TimeZone.setDefault(previous)
        }
    }

    @Test
    fun `a pad on the user's clock adds no second time`() = runComposeUiTest {
        val previous = java.util.TimeZone.getDefault()
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/New_York"))
        try {
            val net = kotlinx.datetime.Instant.parse("2026-12-10T14:00:00Z")
            setContent {
                SpaceLaunchNowPreviewTheme {
                    androidx.compose.material3.Text(sheetWhenText(net, useUtc = false, padZone = TimeZone.of("America/New_York")).joinToString(" · "))
                }
            }
            onNodeWithText("at the pad", substring = true).assertDoesNotExist()
        } finally {
            java.util.TimeZone.setDefault(previous)
        }
    }

    @Test
    fun `an unknown zone name gives no pad clock`() {
        assertEquals(null, padTimeZone("Not/AZone"))
        assertEquals(null, padTimeZone(" "))
        assertEquals(TimeZone.of("America/Los_Angeles"), padTimeZone("America/Los_Angeles"))
    }

    @Test
    fun `a whole hour of a 12 hour clock drops its minutes`() {
        assertEquals("1 PM", shortHour("1:00 PM"))
        assertEquals("12 AM", shortHour("12:00 AM"))
        assertEquals("1:30 PM", shortHour("1:30 PM"))
        assertEquals("13:00", shortHour("13:00"))
    }

    // -- The section on the card: hidden cases and Units ---------------------------------------

    @Test
    fun `no reading leaves the card without a line`() = runComposeUiTest {
        val env = newEnv(weather = null)
        setContent { WithEnv(env) { LaunchWeatherSection(ScreenFixtures.launch, onNavigateToPaywall = null) } }
        waitForIdle()
        onNodeWithText("FORECAST AT LIFTOFF", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(listOf(ScreenFixtures.launch.id), env.weatherRepository.requestedIds)
        assertTrue(env.events.isEmpty())
    }

    @Test
    fun `a reading shows the line and the Units setting changes it`() = runComposeUiTest {
        val env = newEnv(previewWeather())
        env.preferences.let { runBlocking { it.updateUnits(UnitPreference.IMPERIAL) } }
        setContent { WithEnv(env) { LaunchWeatherSection(ScreenFixtures.launch, onNavigateToPaywall = null) } }
        waitForIdle()
        onNodeWithText("Drizzle · 79°F", useUnmergedTree = true).assertIsDisplayed()

        runBlocking { env.preferences.updateUnits(UnitPreference.METRIC) }
        waitForIdle()
        onNodeWithText("Drizzle · 26°C", useUnmergedTree = true).assertIsDisplayed()
    }

    // -- The sheet and the Premium gate --------------------------------------------------------

    private fun sheetTest(
        env: Env,
        plan: SubscriptionType,
        unlock24h: Boolean = false,
        check: ComposeUiTest.() -> Unit
    ) = runComposeUiTest {
        env.subscription.mockSubscriptionState = subscription(plan)
        if (unlock24h) runBlocking { env.temporaryAccess.grantTemporaryAccess(PremiumFeature.WEATHER_DETAILS) }
        setContent { WithEnv(env) { LaunchWeatherSection(ScreenFixtures.launch, onNavigateToPaywall = { env.paywallOpened = true }) } }
        waitForIdle()
        onNodeWithContentDescription("Forecast at liftoff", substring = true).performClick()
        waitForIdle()
        check()
    }

    private fun ComposeUiTest.assertTopOfSheetIsFree() {
        onNodeWithText("Model forecast", substring = true).assertDoesNotExist()
        // The state, the sky, the temperature, the unit switch and the credit are open to everyone.
        onNodeWithText("Forecast at liftoff").assertIsDisplayed()
        onNodeWithText("Drizzle, overcast").assertIsDisplayed()
        onAllNodesWithText("26°").onFirst().assertIsDisplayed()
        onNodeWithText("°C").assertIsDisplayed()
        onNodeWithText("°F").assertIsDisplayed()
        // The credit is the last row of a scrolling sheet, so it exists in the tree even when scrolled off.
        onNodeWithText("Weather: Open-Meteo").assertExists()
    }

    private fun ComposeUiTest.assertDetailsShown() {
        onNodeWithText("Gusts").assertIsDisplayed()
        onNodeWithText("Rain chance").assertIsDisplayed()
        onNodeWithText("Low cloud").assertIsDisplayed()
        onNodeWithText("Mid cloud").assertIsDisplayed()
        onNodeWithText("High cloud").assertIsDisplayed()
        onNodeWithText("Hour by hour, your time").assertIsDisplayed()
        onNodeWithText("T-0").assertIsDisplayed()
        onNodeWithText("Updated ", substring = true).assertExists()
        onNodeWithText("Full weather at the pad").assertDoesNotExist()
    }

    private fun ComposeUiTest.assertDetailsLocked() {
        onNodeWithText("Full weather at the pad").assertIsDisplayed()
        onNodeWithText("Get Premium").assertIsDisplayed()
        onNodeWithText("Watch Ad for 24h Premium Access").assertIsDisplayed()
        // The blurred block is drawn, but a screen reader skips it.
        onNodeWithText("Gusts").assertDoesNotExist()
        onNodeWithText("Hour by hour, your time").assertDoesNotExist()
        onNodeWithText("Updated", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a free user sees the open top of the sheet and the locked details`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.FREE) {
            assertTopOfSheetIsFree()
            assertDetailsLocked()
            assertEquals(listOf("sheet_opened", "locked_viewed"), env.events)
        }
    }

    @Test
    fun `a legacy user sees the locked details`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.LEGACY) {
            assertTopOfSheetIsFree()
            assertDetailsLocked()
        }
    }

    @Test
    fun `a premium user sees the full sheet with a Premium chip`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.PREMIUM) {
            assertTopOfSheetIsFree()
            assertDetailsShown()
            onNodeWithText("Premium").assertIsDisplayed()
            assertEquals(listOf("sheet_opened"), env.events)
        }
    }

    @Test
    fun `a lifetime user sees the full sheet`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.LIFETIME) {
            assertTopOfSheetIsFree()
            assertDetailsShown()
        }
    }

    @Test
    fun `a 24 h unlock shows the full sheet with the time left and Extend`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.FREE, unlock24h = true) {
            assertTopOfSheetIsFree()
            assertDetailsShown()
            onNodeWithText("Premium access · 2", substring = true).assertIsDisplayed()
            onNodeWithText("Extend (+24h)").assertIsDisplayed()
            onNodeWithText("Get Premium").assertDoesNotExist()
        }
    }

    @Test
    fun `Get Premium logs the tap, closes the sheet and opens the paywall`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.FREE) {
            onNodeWithText("Get Premium").performClick()
            waitForIdle()
            assertTrue(env.paywallOpened)
            assertEquals(listOf("sheet_opened", "locked_viewed", "get_premium_tapped"), env.events)
            onNodeWithText("Full weather at the pad").assertDoesNotExist()
        }
    }

    @Test
    fun `Watch Ad logs the tap with feature weather_details`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.FREE) {
            onNodeWithText("Watch Ad for 24h Premium Access").performClick()
            waitForIdle()
            assertTrue("watch_ad_tapped" in env.events)
            assertTrue(env.analyticsProvider.trackedEvents.filterIsInstance<AnalyticsEvent.WeatherDetailsAction>().all { it.feature == "weather_details" })
        }
    }

    @Test
    fun `the unit switch in the sheet writes the Units setting`() {
        val env = newEnv(previewWeather())
        sheetTest(env, SubscriptionType.PREMIUM) {
            onNodeWithText("°F").performClick()
            waitForIdle()
            assertEquals(UnitPreference.IMPERIAL, runBlocking { env.preferences.unitsFlow.first() })
            onAllNodesWithText("79°").onFirst().assertIsDisplayed()

            onNodeWithText("°C").performClick()
            waitForIdle()
            assertEquals(UnitPreference.METRIC, runBlocking { env.preferences.unitsFlow.first() })
            onAllNodesWithText("26°").onFirst().assertIsDisplayed()
        }
    }

    @Test
    fun `the Units dialog returns the choice on OK only`() = runComposeUiTest {
        var picked: UnitPreference? = null
        setContent {
            SpaceLaunchNowPreviewTheme {
                UnitsChoiceDialog(UnitPreference.DEVICE, MeasurementSystem.METRIC, onSelect = { picked = it }, onDismiss = {})
            }
        }
        onNodeWithText("Metric on this device (°C, km/h)").assertIsDisplayed()
        onNodeWithText("Imperial").performClick()
        assertEquals(null, picked)
        onNodeWithText("OK").performClick()
        assertEquals(UnitPreference.IMPERIAL, picked)
    }
}
