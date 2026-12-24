package me.calebjones.spacelaunchnow.ui.rockets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.calebjones.spacelaunchnow.ui.ads.InterstitialAdHandler
import me.calebjones.spacelaunchnow.ui.rockets.compose.RocketDetailErrorView
import me.calebjones.spacelaunchnow.ui.rockets.compose.RocketDetailLoadingView
import me.calebjones.spacelaunchnow.ui.rockets.compose.RocketDetailView
import me.calebjones.spacelaunchnow.ui.viewmodel.RocketDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RocketDetailScreen(
    rocketId: Int,
    onNavigateBack: () -> Unit
) {
    val viewModel = koinViewModel<RocketDetailViewModel> { parametersOf(rocketId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Interstitial ad handler (shows every 4th detail view visit)
    InterstitialAdHandler()

    val error = uiState.error
    val rocket = uiState.rocket
    when {
        error != null -> {
            RocketDetailErrorView(
                errorMessage = error,
                onRetry = viewModel::retry,
                onNavigateBack = onNavigateBack
            )
        }

        rocket != null -> {
            RocketDetailView(
                rocket = rocket,
                onNavigateBack = onNavigateBack
            )
        }

        else -> {
            RocketDetailLoadingView(onNavigateBack = onNavigateBack)
        }
    }
}
