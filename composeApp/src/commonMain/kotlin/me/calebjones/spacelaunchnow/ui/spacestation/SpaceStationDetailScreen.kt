package me.calebjones.spacelaunchnow.ui.spacestation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.calebjones.spacelaunchnow.ui.ads.InterstitialAdHandler
import me.calebjones.spacelaunchnow.ui.viewmodel.SpaceStationViewModel
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.compose.viewmodel.koinViewModel

/**
 * Space Station detail screen
 * Displays comprehensive information about a space station including:
 * - Station details and status
 * - Current crew and expedition
 * - ISS-specific: Live position map, orbit tracking, NASA live stream
 * - Related news reports
 */
@Composable
fun SpaceStationDetailScreen(
    stationId: Int,
    onNavigateBack: () -> Unit,
    onArticleClick: ((url: String, title: String) -> Unit)? = null
) {
    val log = SpaceLogger.getLogger("SpaceStationDetailScreen")
    val viewModel = koinViewModel<SpaceStationViewModel>()
    
    val stationDetails by viewModel.stationDetails.collectAsStateWithLifecycle()
    val activeExpeditions by viewModel.activeExpeditions.collectAsStateWithLifecycle()
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val videoPlayerState by viewModel.videoPlayerState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(stationId) {
        if (stationDetails?.id != stationId && !isLoading) {
            log.d { "Fetching station details for ID: $stationId" }
            viewModel.fetchStationDetails(stationId)
        }
    }

    // Lifecycle observer to pause/resume ISS tracking
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    log.d { "App paused, stopping ISS tracking" }
                    viewModel.pauseTracking()
                }
                Lifecycle.Event.ON_RESUME -> {
                    log.d { "App resumed, resuming ISS tracking" }
                    viewModel.resumeTracking()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Interstitial ad handler
    InterstitialAdHandler()

    when {
        error != null -> {
            SpaceStationDetailErrorView(
                errorMessage = error!!,
                onRetry = { viewModel.fetchStationDetails(stationId) },
                onNavigateBack = onNavigateBack
            )
        }

        stationDetails != null -> {
            SpaceStationDetailView(
                station = stationDetails!!,
                activeExpeditions = activeExpeditions,
                issPositionFlow = viewModel.issPosition,
                issPositionDataFlow = viewModel.issPositionData,
                orbitPathFlow = viewModel.orbitPath,
                articles = articles,
                videoPlayerState = videoPlayerState,
                onSetPlayerVisible = viewModel::setPlayerVisible,
                onVideoSelected = viewModel::selectVideo,
                onNavigateBack = onNavigateBack,
                onNavigateToFullscreen = { url, title ->
                    // TODO: Navigate to fullscreen video screen
                },
                onArticleClick = onArticleClick
            )
        }

        else -> {
            SpaceStationDetailLoadingView(onNavigateBack = onNavigateBack)
        }
    }
}
