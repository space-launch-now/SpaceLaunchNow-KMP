package me.calebjones.spacelaunchnow.ui.detail.compose.phone

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.domain.model.Event
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.api.snapi.models.Article
import me.calebjones.spacelaunchnow.ui.ads.AdPlacementType
import me.calebjones.spacelaunchnow.ui.ads.SmartBannerAd
import me.calebjones.spacelaunchnow.ui.detail.compose.LaunchDetailTab
import me.calebjones.spacelaunchnow.ui.detail.compose.testTagName
import me.calebjones.spacelaunchnow.ui.detail.compose.components.AlternateVideosCard
import me.calebjones.spacelaunchnow.ui.detail.compose.components.CombinedLaunchOverviewCard
import me.calebjones.spacelaunchnow.ui.detail.compose.components.CrewInformationCard
import me.calebjones.spacelaunchnow.ui.detail.compose.components.VideoPlayerCard
import me.calebjones.spacelaunchnow.ui.detail.compose.tabs.AgencyTabContent
import me.calebjones.spacelaunchnow.ui.detail.compose.tabs.MissionTabContent
import me.calebjones.spacelaunchnow.ui.detail.compose.tabs.OverviewTabContent
import me.calebjones.spacelaunchnow.ui.detail.compose.tabs.RocketTabContent
import me.calebjones.spacelaunchnow.ui.state.VideoPlayerState
import me.calebjones.spacelaunchnow.ui.testing.TestTags
import me.calebjones.spacelaunchnow.util.VideoUtil
import me.calebjones.spacelaunchnow.util.openUriSafely
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_launch_fallback_name
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_watch_launch
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_watch_live
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_watch_replay

/**
 * Phone-specific layout for launch detail view.
 *
 * Displays a tabbed interface with tab content switching.
 * Content is laid out vertically - parent scaffold handles scrolling.
 *
 * The CombinedLaunchOverviewCard and video player (if available) are
 * always visible above the tabs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneLaunchDetailContent(
    launch: Launch,
    videoPlayerState: VideoPlayerState,
    relatedNews: List<Article>,
    isNewsLoading: Boolean,
    newsError: String?,
    relatedEvents: List<Event> = emptyList(),
    isEventsLoading: Boolean = false,
    eventsError: String? = null,
    onSelectVideo: (Int) -> Unit,
    onSetPlayerVisible: (Boolean) -> Unit,
    onNavigateToFullscreen: (String, String) -> Unit,
    onVideoSelected: (Int) -> Unit,
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateToWeatherPaywall: (() -> Unit)? = null,
    onEventClick: ((Int) -> Unit)? = null,
    onAstronautClick: ((Int) -> Unit)? = null,
    onArticleClick: ((url: String, title: String) -> Unit)? = null,
    openUrl: (String) -> Unit,
    onExternalVideoOpened: ((String, String) -> Unit)? = null
) {
    val tabs = LaunchDetailTab.values()
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val uriHandler = LocalUriHandler.current

    // Read the clock once per net change, not on every recomposition.
    val isUpcoming = remember(launch.net) { launch.net?.let { it > Clock.System.now() } }

    // Build the crew lists once per spacecraft flight change.
    val spacecraftFlights = launch.rocketDetail?.spacecraftFlights
    val launchCrew = remember(spacecraftFlights) { spacecraftFlights?.flatMap { it.launchCrew } ?: emptyList() }
    val onboardCrew = remember(spacecraftFlights) { spacecraftFlights?.flatMap { it.onboardCrew } ?: emptyList() }
    val landingCrew = remember(spacecraftFlights) { spacecraftFlights?.flatMap { it.landingCrew } ?: emptyList() }

    Column {
        // Combined Launch Overview Card at the top (always visible above tabs)
        CombinedLaunchOverviewCard(
            launch = launch,
            onNavigateToWeatherPaywall = onNavigateToWeatherPaywall
        )
        Spacer(Modifier.height(16.dp))

        // Ad Banner above video
        SmartBannerAd(
            modifier = Modifier.fillMaxWidth(),
            placementType = AdPlacementType.INTERSTITIAL,
            showRemoveAdsButton = true,
            onRemoveAdsClick = onNavigateToSettings,
            refreshKey = launch.id
        )
        Spacer(Modifier.height(16.dp))

        // Video Player Card (above tabs, only shown if videos are available)
        if (videoPlayerState.availableVideos.isNotEmpty()) {
            val videoTitle = when (isUpcoming) {
                true -> stringResource(Res.string.launch_detail_watch_live)
                false -> stringResource(Res.string.launch_detail_watch_replay)
                null -> stringResource(Res.string.launch_detail_watch_launch)
            }

            Text(
                text = videoTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            VideoPlayerCard(
                videoPlayerState = videoPlayerState,
                launchName = launch.mission?.name ?: stringResource(Res.string.launch_detail_launch_fallback_name),
                onSetPlayerVisible = onSetPlayerVisible,
                onNavigateToFullscreen = onNavigateToFullscreen,
                onVideoSelected = { /* Alternate videos open externally via AlternateVideosCard below */ },
                showVideoPicker = false,
                onExternalVideoOpened = onExternalVideoOpened
            )
            Spacer(Modifier.height(16.dp))

            // Alternate videos as cards (only show if there are multiple videos)
            if (videoPlayerState.availableVideos.size > 1) {
                AlternateVideosCard(
                    videos = videoPlayerState.availableVideos,
                    currentlyPlayingIndex = videoPlayerState.selectedVideoIndex,
                    launchName = launch.mission?.name ?: stringResource(Res.string.launch_detail_launch_fallback_name),
                    onOpenExternal = { video ->
                        onExternalVideoOpened?.invoke(
                            video.url,
                            VideoUtil.getVideoSourceName(video)
                        )
                        uriHandler.openUriSafely(video.url)
                    }
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        // Crew Information Card (if crewed launch)
        CrewInformationCard(
            launchCrew = launchCrew,
            onboardCrew = onboardCrew,
            landingCrew = landingCrew,
            onAstronautClick = onAstronautClick
        )
        Spacer(Modifier.height(16.dp))

        // Tab Row for tab selection
        PrimaryTabRow(
            selectedTabIndex = selectedTabIndex,
            modifier = Modifier.testTag(TestTags.LAUNCH_DETAIL_TABS)
        ) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    modifier = Modifier.testTag(tab.testTagName),
                    text = { Text(stringResource(tab.titleRes), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Tab content based on selected tab
        when (LaunchDetailTab.fromIndex(selectedTabIndex)) {
            LaunchDetailTab.Overview -> {
                OverviewTabContent(
                    launch = launch,
                    videoPlayerState = videoPlayerState,
                    relatedNews = relatedNews,
                    isNewsLoading = isNewsLoading,
                    newsError = newsError,
                    relatedEvents = relatedEvents,
                    isEventsLoading = isEventsLoading,
                    eventsError = eventsError,
                    onSetPlayerVisible = onSetPlayerVisible,
                    onNavigateToFullscreen = onNavigateToFullscreen,
                    onVideoSelected = onVideoSelected,
                    onNavigateToSettings = onNavigateToSettings,
                    onEventClick = onEventClick,
                    onArticleClick = onArticleClick
                )
            }

            LaunchDetailTab.Mission -> {
                MissionTabContent(
                    launch = launch,
                    openUrl = openUrl
                )
            }

            LaunchDetailTab.Agency -> {
                AgencyTabContent(
                    launch = launch,
                    openUrl = openUrl
                )
            }

            LaunchDetailTab.Rocket -> {
                RocketTabContent(
                    launch = launch,
                    openUrl = openUrl,
                    onAstronautClick = onAstronautClick
                )
            }
        }
    }
}
