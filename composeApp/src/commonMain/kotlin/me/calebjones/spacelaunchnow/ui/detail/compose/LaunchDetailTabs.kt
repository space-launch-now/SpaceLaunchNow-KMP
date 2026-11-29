package me.calebjones.spacelaunchnow.ui.detail.compose

import me.calebjones.spacelaunchnow.ui.testing.TestTags
import org.jetbrains.compose.resources.StringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_agency
import spacelaunchnow_kmp.composeapp.generated.resources.common_mission
import spacelaunchnow_kmp.composeapp.generated.resources.common_overview
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_tab_rocket

/**
 * Sealed class representing the different tabs available in the launch detail view
 * for phone/small screen layouts.
 */
sealed class LaunchDetailTab(val titleRes: StringResource) {
    data object Overview : LaunchDetailTab(Res.string.common_overview)
    data object Mission : LaunchDetailTab(Res.string.common_mission)
    data object Agency : LaunchDetailTab(Res.string.common_agency)
    data object Rocket : LaunchDetailTab(Res.string.launch_detail_tab_rocket)

    companion object {
        /**
         * Get all tabs in the order they should be displayed
         */
        fun values(): List<LaunchDetailTab> = listOf(
            Overview,
            Mission,
            Agency,
            Rocket
        )

        /**
         * Get tab by index
         */
        fun fromIndex(index: Int): LaunchDetailTab = values()[index]
    }
}

/** Stable test tag of this tab's header in the tab row. */
val LaunchDetailTab.testTagName: String
    get() = when (this) {
        LaunchDetailTab.Overview -> TestTags.LAUNCH_DETAIL_TAB_OVERVIEW
        LaunchDetailTab.Mission -> TestTags.LAUNCH_DETAIL_TAB_MISSION
        LaunchDetailTab.Agency -> TestTags.LAUNCH_DETAIL_TAB_AGENCY
        LaunchDetailTab.Rocket -> TestTags.LAUNCH_DETAIL_TAB_ROCKET
    }
