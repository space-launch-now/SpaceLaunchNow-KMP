package me.calebjones.spacelaunchnow.ui.agencies

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import me.calebjones.spacelaunchnow.ui.ads.InterstitialAdHandler
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import me.calebjones.spacelaunchnow.ui.agencies.compose.AgencyDetailErrorView
import me.calebjones.spacelaunchnow.ui.agencies.compose.AgencyDetailLoadingView
import me.calebjones.spacelaunchnow.ui.agencies.compose.AgencyDetailView
import me.calebjones.spacelaunchnow.ui.viewmodel.AgencyViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AgencyDetailScreen(
    agencyId: Int,
    onNavigateBack: () -> Unit,
    onNavigateToSchedule: ((Int) -> Unit)? = null
) {
    val log = SpaceLogger.getLogger("AgencyDetailScreen")
    val viewModel = koinViewModel<AgencyViewModel>()
    val agencyDetails by viewModel.agencyDetails.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(agencyId) {
        if (agencyDetails?.id != agencyId && !isLoading) {
            viewModel.fetchAgencyDetails(agencyId)
        }
    }

    // 🎯 INTERSTITIAL AD: Show every 4th detail view visit
    InterstitialAdHandler()

    when {
        error != null -> {
            AgencyDetailErrorView(
                errorMessage = error!!,
                onRetry = { viewModel.fetchAgencyDetails(agencyId) },
                onNavigateBack = onNavigateBack
            )
        }

        agencyDetails != null -> {
            AgencyDetailView(
                agency = agencyDetails!!,
                onNavigateBack = onNavigateBack,
                onNavigateToSchedule = onNavigateToSchedule
            )
        }

        else -> {
            AgencyDetailLoadingView(onNavigateBack = onNavigateBack)
        }
    }
}
