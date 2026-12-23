package me.calebjones.spacelaunchnow.ui.layout

import androidx.compose.foundation.clickable
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import me.calebjones.spacelaunchnow.data.storage.ThemePreferences
import me.calebjones.spacelaunchnow.navigation.Home
import me.calebjones.spacelaunchnow.navigation.LaunchDetail
import me.calebjones.spacelaunchnow.navigation.Schedule
import me.calebjones.spacelaunchnow.util.TestSpaceLoggerInit
import okio.Path.Companion.toPath
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import java.nio.file.Files
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tasks#2200: the navigation bar or rail shows on the tab routes and hides on detail routes.
 * Hiding it must not move the NavHost to a new composition position, because that throws away
 * the NavHost's saved state (scroll position, `rememberSaveable`) and any running transition.
 *
 * Each test counts how often the NavHost wrapper enters and leaves composition. It also keeps a
 * `rememberSaveable` counter on Home, the same kind of state as the Home scroll position.
 */
@OptIn(ExperimentalTestApi::class)
class AdaptiveAppScaffoldNavHostTest {

    @BeforeTest
    fun setup() {
        TestSpaceLoggerInit.ensureInitialized()
    }

    private class Probe {
        var entered = 0
        var left = 0
        var navHostSize = IntSize.Zero
    }

    private fun SkikoComposeUiTest.runRoundTrip(probe: Probe, width: Int, height: Int) {
        lateinit var nav: NavHostController
        val dir = Files.createTempDirectory("scaffold-navhost")
        val themePreferences = ThemePreferences(
            PreferenceDataStoreFactory.createWithPath(
                produceFile = { dir.resolve("theme.preferences_pb").toString().toPath() }
            )
        )
        setContent {
            nav = rememberNavController()
            KoinApplication(application = { modules(module { single { themePreferences } }) }) {
            AdaptiveAppScaffold(navController = nav) {
                DisposableEffect(Unit) {
                    probe.entered++
                    onDispose { probe.left++ }
                }
                NavHost(
                    navController = nav,
                    startDestination = Home,
                    modifier = Modifier.onSizeChanged { probe.navHostSize = it },
                ) {
                    composable<Home> {
                        var count by rememberSaveable { mutableStateOf(0) }
                        Text("home-$count", modifier = Modifier.clickable { count++ })
                    }
                    composable<Schedule> { Text("schedule") }
                    composable<LaunchDetail> { Text("detail") }
                }
            }
            }
        }
        waitForIdle()

        // Scroll Home: the counter stands in for the scroll position.
        onNodeWithText("home-0").performClick()
        waitForIdle()
        onNodeWithText("home-1").assertExists()

        // Open a launch: the bar or rail hides.
        runOnUiThread { nav.navigate(LaunchDetail("launch-1")) }
        waitForIdle()
        onNodeWithText("detail").assertExists()
        // Detail screens fill the window: the NavHost gets tight constraints, as it did before.
        assertEquals(IntSize(width, height), probe.navHostSize, "NavHost must fill the window on a detail route")

        // Press Back.
        runOnUiThread { nav.popBackStack() }
        waitForIdle()
        onNodeWithText("home-1").assertExists()
        assertEquals(0, probe.left, "NavHost wrapper must not leave composition during the round trip")
    }

    @Test
    fun `phone width keeps the NavHost and Home state across a detail round trip`() {
        val probe = Probe()
        runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
            runRoundTrip(probe, width = 400, height = 800)
        }
        assertEquals(1, probe.entered, "NavHost wrapper must enter composition once")
    }

    @Test
    fun `wide width keeps the NavHost and Home state across a detail round trip`() {
        val probe = Probe()
        runSkikoComposeUiTest(size = Size(1200f, 800f), density = Density(1f)) {
            runRoundTrip(probe, width = 1200, height = 800)
        }
        assertEquals(1, probe.entered, "NavHost wrapper must enter composition once")
    }
}
