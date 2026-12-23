package me.calebjones.spacelaunchnow.ui.spacestation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import chaintech.videoplayer.model.VideoPlayerConfig
import kotlinx.coroutines.flow.StateFlow
import me.calebjones.spacelaunchnow.domain.model.ArticleSummary
import me.calebjones.spacelaunchnow.domain.model.ExpeditionDetailItem
import me.calebjones.spacelaunchnow.domain.model.SpaceStationDetail
import me.calebjones.spacelaunchnow.ui.ads.AdPlacementType
import me.calebjones.spacelaunchnow.ui.ads.SmartBannerAd
import me.calebjones.spacelaunchnow.ui.ads.rememberScreenVisitKey
import me.calebjones.spacelaunchnow.ui.compose.LocalDetailScaffoldCollapsed
import me.calebjones.spacelaunchnow.ui.compose.PlainShimmerCard
import me.calebjones.spacelaunchnow.ui.compose.SharedDetailScaffold
import me.calebjones.spacelaunchnow.ui.detail.compose.components.VideoPlayerCard
import me.calebjones.spacelaunchnow.ui.layout.rememberAdaptiveLayoutState
import me.calebjones.spacelaunchnow.ui.spacestation.components.DockingLocationsCard
import me.calebjones.spacelaunchnow.ui.spacestation.components.ExpeditionInfoCard
import me.calebjones.spacelaunchnow.ui.spacestation.components.OwnerAgenciesCard
import me.calebjones.spacelaunchnow.ui.spacestation.components.StationReportsCard
import me.calebjones.spacelaunchnow.ui.spacestation.components.StationSpecsCard
import me.calebjones.spacelaunchnow.ui.state.VideoPlayerState
import me.calebjones.spacelaunchnow.ui.viewmodel.IssPositionData
import me.calebjones.spacelaunchnow.util.LatLng

private val TitleHeight = 110.dp
private const val ISS_STATION_ID = 4

/**
 * Main view for Space Station details
 * Conditionally shows ISS-specific features (map, live video) when stationId == 4
 */
@Composable
fun SpaceStationDetailView(
    station: SpaceStationDetail,
    activeExpeditions: List<ExpeditionDetailItem>,
    issPositionFlow: StateFlow<LatLng?>,
    issPositionDataFlow: StateFlow<IssPositionData?>,
    orbitPathFlow: StateFlow<List<LatLng>>,
    articles: List<ArticleSummary>,
    videoPlayerState: VideoPlayerState,
    onSetPlayerVisible: (Boolean) -> Unit,
    onVideoSelected: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToFullscreen: (String, String) -> Unit,
    onArticleClick: ((url: String, title: String) -> Unit)? = null
) {
    val isIss = station.id == ISS_STATION_ID
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColors = remember(colorScheme) {
        listOf(
            colorScheme.secondary,
            colorScheme.secondaryContainer,
            colorScheme.onSecondaryContainer
        )
    }

    SharedDetailScaffold(
        titleText = station.name,
        taglineText = null,
        imageUrl = station.imageUrl,
        onNavigateBack = onNavigateBack,
        backgroundColors = backgroundColors
    ) {
        SpaceStationDetailContent(
            station = station,
            activeExpeditions = activeExpeditions,
            isIss = isIss,
            issPositionFlow = issPositionFlow,
            issPositionDataFlow = issPositionDataFlow,
            orbitPathFlow = orbitPathFlow,
            articles = articles,
            videoPlayerState = videoPlayerState,
            onSetPlayerVisible = onSetPlayerVisible,
            onVideoSelected = onVideoSelected,
            onNavigateToFullscreen = onNavigateToFullscreen,
            onArticleClick = onArticleClick
        )
    }
}

@Composable
private fun SpaceStationDetailContent(
    station: SpaceStationDetail,
    activeExpeditions: List<ExpeditionDetailItem>,
    isIss: Boolean,
    issPositionFlow: StateFlow<LatLng?>,
    issPositionDataFlow: StateFlow<IssPositionData?>,
    orbitPathFlow: StateFlow<List<LatLng>>,
    articles: List<ArticleSummary>,
    videoPlayerState: VideoPlayerState,
    onSetPlayerVisible: (Boolean) -> Unit,
    onVideoSelected: (Int) -> Unit,
    onNavigateToFullscreen: (String, String) -> Unit,
    onArticleClick: ((url: String, title: String) -> Unit)? = null
) {
    val isCollapsed = LocalDetailScaffoldCollapsed.current
    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger
    
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        if (!isCollapsed) {
            Spacer(Modifier.height(TitleHeight - 28.dp))
        }

        // ISS-specific: NASA live stream + Expedition info
        if (isIss) {
            val hasVideo = videoPlayerState.availableVideos.isNotEmpty()
            val hasExpeditions = activeExpeditions.isNotEmpty() || station.activeExpeditions.isNotEmpty()
            
            if (isLargeScreen && hasVideo && hasExpeditions) {
                // Tablet: Side-by-side video (60%) + expedition (40%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Video player - 60% width
                    Box(modifier = Modifier.weight(0.6f)) {
                        VideoPlayerCard(
                            videoPlayerState = videoPlayerState,
                            launchName = station.name,
                            onSetPlayerVisible = onSetPlayerVisible,
                            onNavigateToFullscreen = onNavigateToFullscreen,
                            onVideoSelected = onVideoSelected,
                            playerConfig = VideoPlayerConfig(
                                isSeekBarVisible = false,
                                isDurationVisible = false,
                                isFullScreenEnabled = false,
                                isLiveStream = true,
                                showControls = false,
                                isGestureVolumeControlEnabled = false,
                            )
                        )
                    }
                    
                    // Expedition info - 40% width (show first expedition)
                    Column(modifier = Modifier.weight(0.4f)) {
                        if (activeExpeditions.isNotEmpty()) {
                            ExpeditionInfoCard(expedition = activeExpeditions.first())
                        } else {
                            station.activeExpeditions.firstOrNull()?.let { expedition ->
                                ExpeditionInfoCard(expeditionMini = expedition)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                
                // Show remaining expeditions below (if more than one)
                if (activeExpeditions.size > 1) {
                    for (expedition in activeExpeditions.drop(1)) {
                        ExpeditionInfoCard(expedition = expedition)
                        Spacer(Modifier.height(16.dp))
                    }
                } else if (activeExpeditions.isEmpty() && station.activeExpeditions.size > 1) {
                    for (expedition in station.activeExpeditions.drop(1)) {
                        ExpeditionInfoCard(expeditionMini = expedition)
                        Spacer(Modifier.height(16.dp))
                    }
                }
            } else {
                // Phone: Vertical stacked layout (original)
                if (hasVideo) {
                    VideoPlayerCard(
                        videoPlayerState = videoPlayerState,
                        launchName = station.name,
                        onSetPlayerVisible = onSetPlayerVisible,
                        onNavigateToFullscreen = onNavigateToFullscreen,
                        onVideoSelected = onVideoSelected,
                        playerConfig = VideoPlayerConfig(
                            isSeekBarVisible = false,
                            isDurationVisible = false,
                            isFullScreenEnabled = false,
                            isLiveStream = true,
                            showControls = false,
                            isGestureVolumeControlEnabled = false,
                        )
                    )
                    Spacer(Modifier.height(16.dp))
                } else if (isIss) {
                    // Show loading placeholder while videos are loading
                    PlainShimmerCard(height = 200)
                    Spacer(Modifier.height(16.dp))
                }
                
                // Expedition cards - all stacked vertically
                if (activeExpeditions.isNotEmpty()) {
                    for (expedition in activeExpeditions) {
                        ExpeditionInfoCard(expedition = expedition)
                        Spacer(Modifier.height(16.dp))
                    }
                } else {
                    station.activeExpeditions.let { expeditions ->
                        for (expedition in expeditions) {
                            ExpeditionInfoCard(expeditionMini = expedition)
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        } else {
            // Non-ISS stations: Just show expedition info
            if (activeExpeditions.isNotEmpty()) {
                for (expedition in activeExpeditions) {
                    ExpeditionInfoCard(expedition = expedition)
                    Spacer(Modifier.height(16.dp))
                }
            } else {
                station.activeExpeditions.let { expeditions ->
                    for (expedition in expeditions) {
                        ExpeditionInfoCard(expeditionMini = expedition)
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

        // ISS-specific: Live map with orbit tracking and position info
        if (isIss) {
            IssPositionSection(
                issPositionFlow = issPositionFlow,
                issPositionDataFlow = issPositionDataFlow,
                orbitPathFlow = orbitPathFlow,
                orbit = station.orbit,
                isLargeScreen = isLargeScreen
            )
        }


        // Station statistics
        StationSpecsCard(station = station)
        Spacer(Modifier.height(16.dp))

        // Owner agencies
        if (station.owners.isNotEmpty()) {
            OwnerAgenciesCard(agencies = station.owners)
            Spacer(Modifier.height(16.dp))
        }

        // Docking locations - show what's docked and where
        if (station.dockingLocations.isNotEmpty()) {
            DockingLocationsCard(dockingLocations = station.dockingLocations)
            Spacer(Modifier.height(16.dp))
        }

        // Banner ad
        val visitKey = rememberScreenVisitKey()
        SmartBannerAd(
            modifier = Modifier.fillMaxWidth(),
            placementType = AdPlacementType.CONTENT,
            refreshKey = station.id to visitKey
        )
        Spacer(Modifier.height(16.dp))

        // Related news articles
        if (articles.isNotEmpty()) {
            StationReportsCard(articles = articles, onArticleClick = onArticleClick)
            Spacer(Modifier.height(16.dp))
        }

        // Bottom spacing
        Spacer(Modifier.height(32.dp))
    }
}
