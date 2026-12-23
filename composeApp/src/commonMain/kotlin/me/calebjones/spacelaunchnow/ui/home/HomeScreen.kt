package me.calebjones.spacelaunchnow.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.api.extensions.launchUrl
import me.calebjones.spacelaunchnow.data.model.DataSource
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.navigation.NewsDetail
import me.calebjones.spacelaunchnow.ui.home.components.ResponsiveHomeContent
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import me.calebjones.spacelaunchnow.ui.viewmodel.EventsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.FeaturedLaunchViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.FeedViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.HistoryViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchesViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.StatsViewModel
import me.calebjones.spacelaunchnow.util.LaunchSharingService
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

private const val REFRESH_START_TIMEOUT_MS = 1_000L
private const val REFRESH_MAX_MS = 30_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(navController: NavController) {
    // Inject domain-specific ViewModels
    val launchesViewModel = koinViewModel<LaunchesViewModel>()
    val featuredLaunchViewModel = koinViewModel<FeaturedLaunchViewModel>()
    val feedViewModel = koinViewModel<FeedViewModel>()
    val eventsViewModel = koinViewModel<EventsViewModel>()
    val historyViewModel = koinViewModel<HistoryViewModel>()
    val statsViewModel = koinViewModel<StatsViewModel>()
    val sharingService = koinInject<LaunchSharingService>()
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    // Collect all ViewStates for offline detection AND to pass down as hoisted state
    val featuredLaunchState by featuredLaunchViewModel.featuredLaunchState.collectAsStateWithLifecycle()
    val additionalFeaturedLaunchesState by featuredLaunchViewModel.additionalFeaturedLaunches.collectAsStateWithLifecycle()
    val inFlightLaunchState by featuredLaunchViewModel.inFlightLaunchState.collectAsStateWithLifecycle()
    val pinnedContentState by featuredLaunchViewModel.pinnedContentState.collectAsStateWithLifecycle()
    val previousLaunchesState by launchesViewModel.previousLaunchesState.collectAsStateWithLifecycle()
    val updatesState by feedViewModel.updatesState.collectAsStateWithLifecycle()
    val articlesState by feedViewModel.articlesState.collectAsStateWithLifecycle()
    val eventsState by eventsViewModel.eventsState.collectAsStateWithLifecycle()
    val historyState by historyViewModel.historyState.collectAsStateWithLifecycle()

    // Collect stats
    val next24HoursCount by statsViewModel.next24HoursCount.collectAsStateWithLifecycle()
    val nextWeekCount by statsViewModel.nextWeekCount.collectAsStateWithLifecycle()
    val nextMonthCount by statsViewModel.nextMonthCount.collectAsStateWithLifecycle()

    // Check if user has ad-free premium feature
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)

    // Check if ANY view is loading
    val isAnyViewLoading = remember(
        featuredLaunchState,
        updatesState,
        articlesState,
        eventsState,
        historyState
    ) {
        listOf(
            featuredLaunchState,
            updatesState,
            articlesState,
            eventsState,
            historyState
        ).any { it.isLoading }
    }

    // Check if ANY data has an error AND is from stale cache (indicating network failure)
    val isOffline = remember(
        featuredLaunchState,
        updatesState,
        articlesState,
        eventsState,
        historyState
    ) {
        listOf(
            featuredLaunchState,
            updatesState,
            articlesState,
            eventsState,
            historyState
        ).any { it.error != null && it.dataSource == DataSource.STALE_CACHE }
    }

    // Get the oldest cache timestamp from all stale data that has errors
    val oldestCacheTimestamp = remember(
        featuredLaunchState,
        updatesState,
        articlesState,
        eventsState,
        historyState
    ) {
        listOfNotNull(
            featuredLaunchState.takeIf { it.error != null && it.dataSource == DataSource.STALE_CACHE }?.cacheTimestamp,
            updatesState.takeIf { it.error != null && it.dataSource == DataSource.STALE_CACHE }?.cacheTimestamp,
            articlesState.takeIf { it.error != null && it.dataSource == DataSource.STALE_CACHE }?.cacheTimestamp,
            eventsState.takeIf { it.error != null && it.dataSource == DataSource.STALE_CACHE }?.cacheTimestamp,
            historyState.takeIf { it.error != null && it.dataSource == DataSource.STALE_CACHE }?.cacheTimestamp
        ).minOrNull()
    }

    // Pull-to-refresh state: true from the request until the loaders it started finish.
    var isRefreshing by remember { mutableStateOf(false) }
    val isAnyViewLoadingState = rememberUpdatedState(isAnyViewLoading)
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            // Wait briefly for a loader to start, then for all of them to finish.
            withTimeoutOrNull(REFRESH_START_TIMEOUT_MS) {
                snapshotFlow { isAnyViewLoadingState.value }.first { it }
            }
            withTimeoutOrNull(REFRESH_MAX_MS) {
                snapshotFlow { isAnyViewLoadingState.value }.first { !it }
            }
            isRefreshing = false
        }
    }

    // Get current day/month for This Day in History refresh
    val currentDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    val currentDay = currentDate.day
    val currentMonth = currentDate.month.number

    val pullRefreshState = rememberPullToRefreshState()
    val onPullToRefresh: () -> Unit = {
        isRefreshing = true
        // Refresh all ViewModels
        featuredLaunchViewModel.refresh()
        featuredLaunchViewModel.loadPinnedContent(forceRefresh = true)
        launchesViewModel.refresh()
        feedViewModel.refreshAll()
        eventsViewModel.refresh()
        statsViewModel.refresh()
        historyViewModel.refresh(day = currentDay, month = currentMonth)
    }

    // Initial load of all sections
    LaunchedEffect(Unit) {
        featuredLaunchViewModel.loadFeaturedLaunch()
        featuredLaunchViewModel.loadInFlightLaunch()
        featuredLaunchViewModel.loadPinnedContent()
        launchesViewModel.loadUpcomingLaunches()
        feedViewModel.loadUpdates()
        feedViewModel.loadArticles()
        eventsViewModel.loadEvents()
        // Stats, history, and previous launches are deferred — they load when their sections scroll into view
    }

    // Load history launches based on current date
    // NOTE: kept here as a fallback for tablet layout (history section visible above fold on wide screens).
    // On phone, history is also lazily triggered from within ResponsiveHomeContent.
    LaunchedEffect(currentDay, currentMonth) {
        if (historyState.data.count == 0 && !historyState.isLoading && historyState.error == null) {
            historyViewModel.loadHistoryLaunches(day = currentDay, month = currentMonth)
        }
    }

    val onRetry: () -> Unit = {
        isRefreshing = true
        launchesViewModel.refresh()
        featuredLaunchViewModel.refresh()
        feedViewModel.refreshAll()
        eventsViewModel.refresh()
        statsViewModel.refresh()
        historyViewModel.refresh(day = currentDay, month = currentMonth)
    }

    // Simplified UI - single offline banner at top of content, each view handles its own loading/error states
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullToRefresh,
        state = pullRefreshState,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        ResponsiveHomeContent(
            navController = navController,
            additionalFeaturedLaunchesState = additionalFeaturedLaunchesState,
            previousLaunchesState = previousLaunchesState,
            historyState = historyState,
            featuredLaunchState = featuredLaunchState,
            inFlightLaunchState = inFlightLaunchState,
            pinnedContentState = pinnedContentState,
            updatesState = updatesState,
            articlesState = articlesState,
            eventsState = eventsState,
            next24HoursCount = next24HoursCount,
            nextWeekCount = nextWeekCount,
            nextMonthCount = nextMonthCount,
            isAnyViewLoading = isAnyViewLoading,
            hasAdFree = hasAdFree,
            onShareLaunch = { launchToShare ->
                feedViewModel.trackLaunchShared(launchToShare.id.toString())
                coroutineScope.launch {
                    sharingService.shareUrl(launchToShare.launchUrl)
                }
            },
            onArticleClick = { article ->
                feedViewModel.trackArticleClicked(article.id.toString(), article.newsSite)
                navController.navigate(NewsDetail(article.url, article.title))
            },
            onDismissPinnedContent = {
                featuredLaunchViewModel.dismissPinnedContent()
            },
            modifier = Modifier.fillMaxSize(),
            isOffline = isOffline,
            oldestCacheTimestamp = oldestCacheTimestamp,
            onRetry = onRetry,
            onStatsVisible = { statsViewModel.loadAllStats() },
            onPreviousLaunchesVisible = { launchesViewModel.loadPreviousLaunches() }
        )
    }
}
