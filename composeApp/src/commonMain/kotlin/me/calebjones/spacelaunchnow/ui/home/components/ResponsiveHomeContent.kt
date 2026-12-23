package me.calebjones.spacelaunchnow.ui.home.components

import me.calebjones.spacelaunchnow.analytics.events.PaywallSource
import me.calebjones.spacelaunchnow.ui.ads.AdCoveringAlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import me.calebjones.spacelaunchnow.domain.model.Event
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.model.Update
import me.calebjones.spacelaunchnow.api.snapi.models.Article
import me.calebjones.spacelaunchnow.data.model.DataSource
import me.calebjones.spacelaunchnow.navigation.NewsEvents
import me.calebjones.spacelaunchnow.navigation.SupportUs
import me.calebjones.spacelaunchnow.ui.ads.AdPlacementType
import me.calebjones.spacelaunchnow.ui.ads.SmartBannerAd
import me.calebjones.spacelaunchnow.ui.ads.rememberScreenVisitKey
import me.calebjones.spacelaunchnow.ui.components.OfflineBanner
import me.calebjones.spacelaunchnow.ui.layout.rememberAdaptiveLayoutState
import me.calebjones.spacelaunchnow.ui.preview.PreviewData
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.ui.viewmodel.HistoryViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.PinnedContentData
import me.calebjones.spacelaunchnow.ui.viewmodel.PinnedLaunchContent
import me.calebjones.spacelaunchnow.ui.viewmodel.ViewState
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.home_events_title
import spacelaunchnow_kmp.composeapp.generated.resources.home_history_title
import spacelaunchnow_kmp.composeapp.generated.resources.common_latest_news
import spacelaunchnow_kmp.composeapp.generated.resources.home_updates_info_confirm
import spacelaunchnow_kmp.composeapp.generated.resources.home_updates_info_title
import spacelaunchnow_kmp.composeapp.generated.resources.home_updates_title
import spacelaunchnow_kmp.composeapp.generated.resources.home_updates_info_body

// Tab indices for the News & Events screen (mirrors NewsEventsTab ordinals).
private const val NEWS_TAB_INDEX = 0
private const val EVENTS_TAB_INDEX = 1

/**
 * Navigates to the News & Events screen on the requested tab, behaving like
 * tapping the News tab: it reuses the destination if already on the back stack
 * and preserves/restores its state.
 */
private fun NavController.navigateToNewsEventsTab(tabIndex: Int) {
    navigate(NewsEvents(initialTab = tabIndex)) {
        popUpTo(graph.startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ResponsiveHomeContent(
    navController: NavController,
    additionalFeaturedLaunchesState: ViewState<List<Launch>>,
    previousLaunchesState: ViewState<List<Launch>>,
    historyState: ViewState<HistoryViewModel.HistoryData>,
    featuredLaunchState: ViewState<Launch?>,
    inFlightLaunchState: ViewState<Launch?> = ViewState(data = null),
    pinnedContentState: ViewState<PinnedContentData?> = ViewState(data = null),
    updatesState: ViewState<List<Update>>,
    articlesState: ViewState<List<Article>>,
    eventsState: ViewState<List<Event>>,
    next24HoursCount: Int,
    nextWeekCount: Int,
    nextMonthCount: Int,
    isAnyViewLoading: Boolean,
    hasAdFree: Boolean,
    onShareLaunch: (Launch) -> Unit = {},
    onArticleClick: (Article) -> Unit = {},
    onDismissPinnedContent: () -> Unit = {},
    onStatsVisible: () -> Unit = {},
    onPreviousLaunchesVisible: () -> Unit = {},
    modifier: Modifier = Modifier,
    isOffline: Boolean = false,
    oldestCacheTimestamp: Long? = null,
    onRetry: () -> Unit = {}
) {
    val layoutState = rememberAdaptiveLayoutState()
    val isTabletOrDesktop = layoutState.isExpanded

    // Deduplication: If pinned launch is same as featured hero, don't show in featured section
    // Priority order: Pinned > In-Flight > Featured
    // Only dedupe if pinned content is a launch (not an event)
    val pinnedLaunchId = (pinnedContentState.data as? PinnedLaunchContent)?.launch?.id
    val dedupedInFlightLaunch = if (pinnedLaunchId != null && 
        inFlightLaunchState.data?.id == pinnedLaunchId) {
        null // Don't show in-flight if it's already pinned
    } else {
        inFlightLaunchState.data
    }
    val dedupedFeaturedLaunch = if (pinnedLaunchId != null && 
        featuredLaunchState.data?.id == pinnedLaunchId) {
        // Replace hero with second launch from additional if available
        additionalFeaturedLaunchesState.data.firstOrNull()
    } else if (inFlightLaunchState.data?.id != null && 
        featuredLaunchState.data?.id == inFlightLaunchState.data?.id) {
        // Don't show in featured if it's already in-flight
        additionalFeaturedLaunchesState.data.firstOrNull()
    } else {
        featuredLaunchState.data
    }
    // Create modified state for deduped featured launch
    val dedupedFeaturedState = featuredLaunchState.copy(data = dedupedFeaturedLaunch)
    
    // One-shot loaders for the deferred sections. They run once per screen composition,
    // not per lazy item, so scrolling a section back into view does not reload it.
    LaunchedEffect(Unit) { onStatsVisible() }
    LaunchedEffect(isTabletOrDesktop) {
        // The last-launch card only shows on tablet/desktop layouts.
        if (isTabletOrDesktop) onPreviousLaunchesVisible()
    }

    // Dialog state for Updates info
    var showUpdatesInfoDialog by remember { mutableStateOf(false) }
    
    // Updates info dialog
    if (showUpdatesInfoDialog) {
        AdCoveringAlertDialog(
            onDismissRequest = { showUpdatesInfoDialog = false },
            title = { Text(stringResource(Res.string.home_updates_info_title)) },
            text = {
                Text(stringResource(Res.string.home_updates_info_body))
            },
            confirmButton = {
                TextButton(onClick = { showUpdatesInfoDialog = false }) {
                    Text(stringResource(Res.string.home_updates_info_confirm))
                }
            }
        )
    }

    BoxWithConstraints(modifier = if (isTabletOrDesktop) modifier.fillMaxSize() else modifier) {
    val useWideHeroLayout = isTabletOrDesktop && maxWidth >= 1000.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "top_bar") { HomeTopBar(navController = navController) }

        // Single offline banner when any data is stale
        if (isOffline) {
            item(key = "offline_banner") {
                OfflineBanner(
                    modifier = Modifier.padding(bottom = 16.dp),
                    dataSource = DataSource.STALE_CACHE,
                    cacheTimestamp = oldestCacheTimestamp,
                    onRetry = onRetry
                )
            }
        }

        // Show loading indicator when any view is loading
        if (isAnyViewLoading) {
            item(key = "loading_indicator") {
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
        }

        // Pinned/Featured content card at the very top (from Remote Config)
        item(key = "pinned_content") {
            PinnedContentSection(
                pinnedContent = pinnedContentState.data,
                navController = navController,
                onDismiss = onDismissPinnedContent
            )
        }

        // LIVE launch card at top (if in-flight launch exists)
        item(key = "live_launch") {
            LiveLaunchSection(
                launch = dedupedInFlightLaunch,
                navController = navController
            )
        }

        if (isTabletOrDesktop) {
            // Desktop/Tablet: Hero cards row
            if (useWideHeroLayout) {
                // Wide layout: Last Launch + History (left) + Next Up (right)
                item(key = "hero_cards_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(0.4f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LastLaunchCard(
                                previousLaunch = previousLaunchesState.data.firstOrNull(),
                                navController = navController
                            )

                            TabletHistoryCard(
                                historyState = historyState,
                                navController = navController
                            )
                        }

                        Box(modifier = Modifier.weight(0.6f)) {
                            NextLaunchView(
                                state = dedupedFeaturedState,
                                navController = navController,
                                onShare = onShareLaunch
                            )
                        }
                    }
                }
            } else {
                // Medium expanded (e.g. foldable): Single column, full width
                item(key = "next_launch_view") {
                    NextLaunchView(
                        state = dedupedFeaturedState,
                        navController = navController,
                        onShare = onShareLaunch
                    )
                }
                item(key = "last_launch_card") {
                    LastLaunchCard(
                        previousLaunch = previousLaunchesState.data.firstOrNull(),
                        navController = navController,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        } else {
            // Phone: Next launch hero
            item(key = "next_launch_view") {
                NextLaunchView(
                    state = dedupedFeaturedState,
                    navController = navController,
                    onShare = onShareLaunch
                )
            }
        }

        // Featured Launches Row
        item(key = "featured_launches_row") {
            FeaturedLaunchesRow(
                launchesState = additionalFeaturedLaunchesState,
                navController = navController
            )
        }

        // Quick Stats — loaded once by the effect at the top of this composable
        item(key = "quick_stats") {
            QuickStatsSection(
                next24HoursCount = next24HoursCount,
                nextWeekCount = nextWeekCount,
                nextMonthCount = nextMonthCount,
                historyCount = historyState.data.count,
                isTabletLayout = isTabletOrDesktop,
                modifier = Modifier.padding(
                    horizontal = if (isTabletOrDesktop) 8.dp else 16.dp,
                    vertical = 8.dp
                )
            )
        }

        // This Day in History (shown separately when not using wide hero layout)
        if (!useWideHeroLayout) {
            item(key = "history_section") {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = stringResource(Res.string.home_history_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ThisDayInHistorySection(
                        historyState = historyState,
                        navController = navController
                    )
                }
            }
        }

        item(key = "upgrade_row") {
            HomeUpgradeRow(
                onClick = { navController.navigate(SupportUs(PaywallSource.HOME_UPGRADE_ROW.value)) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Ad placement (non-premium users only)
        if (!hasAdFree) {
            item(key = "ad_banner") {
                val visitKey = rememberScreenVisitKey()
                SmartBannerAd(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    placementType = AdPlacementType.FEED,
                    showRemoveAdsButton = true,
                    onRemoveAdsClick = { navController.navigate(SupportUs(PaywallSource.HOME_REMOVE_ADS.value)) },
                    refreshKey = visitKey
                )
            }
        }

        item(key = "updates_title") {
            SectionTitle(
                title = stringResource(Res.string.home_updates_title),
                hasAction = false,
                showInfoButton = true,
                onInfoClick = { showUpdatesInfoDialog = true }
            )
        }
        item(key = "updates_view") {
            LatestUpdatesView(
                state = updatesState,
                navController = navController
            )
        }
        item(key = "news_title") {
            SectionTitle(
                title = stringResource(Res.string.common_latest_news),
                hasAction = true,
                onActionClick = { navController.navigateToNewsEventsTab(NEWS_TAB_INDEX) }
            )
        }
        item(key = "news_view") { ArticlesView(state = articlesState, onArticleClick = onArticleClick) }
        item(key = "events_title") {
            SectionTitle(
                title = stringResource(Res.string.home_events_title),
                hasAction = true,
                onActionClick = { navController.navigateToNewsEventsTab(EVENTS_TAB_INDEX) }
            )
        }
        item(key = "events_view") { EventsView(state = eventsState, navController = navController) }
        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(if (isTabletOrDesktop) 64.dp else 32.dp))
        }
    }
    } // BoxWithConstraints
}

/**
 * Tablet-specific "This Day in History" card with a header row,
 * wrapping the shared [ThisDayInHistorySection].
 */
@Composable
private fun TabletHistoryCard(
    historyState: ViewState<HistoryViewModel.HistoryData>,
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp, start = 8.dp)
            ) {
                Icon(
                    Icons.Default.History,
                    contentDescription = stringResource(Res.string.home_history_title),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.home_history_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            ThisDayInHistorySection(
                historyState = historyState,
                navController = navController
            )
        }
    }
}

// ========================================
// Previews
// ========================================

@Preview
@Composable
private fun ResponsiveHomeContentPreview() {
    SpaceLaunchNowPreviewTheme {
        val launches = listOf(
            PreviewData.domainLaunchSpaceX,
            PreviewData.domainLaunchULA,
            PreviewData.domainLaunchCrewMission
        )
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(data = launches),
            previousLaunchesState = ViewState(data = launches),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(
                    count = 5,
                    launches = launches
                )
            ),
            featuredLaunchState = ViewState(data = launches.first()),
            updatesState = ViewState(data = emptyList()),
            articlesState = ViewState(data = emptyList()),
            eventsState = ViewState(data = emptyList()),
            next24HoursCount = 2,
            nextWeekCount = 8,
            nextMonthCount = 24,
            isAnyViewLoading = false,
            hasAdFree = true
        )
    }
}

@Preview
@Composable
private fun ResponsiveHomeContentDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        val launches = listOf(
            PreviewData.domainLaunchSpaceX,
            PreviewData.domainLaunchULA,
            PreviewData.domainLaunchCrewMission
        )
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(data = launches),
            previousLaunchesState = ViewState(data = launches),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(
                    count = 5,
                    launches = launches
                )
            ),
            featuredLaunchState = ViewState(data = launches.first()),
            updatesState = ViewState(data = emptyList()),
            articlesState = ViewState(data = emptyList()),
            eventsState = ViewState(data = emptyList()),
            next24HoursCount = 2,
            nextWeekCount = 8,
            nextMonthCount = 24,
            isAnyViewLoading = false,
            hasAdFree = true
        )
    }
}

@Preview
@Composable
private fun ResponsiveHomeContentLoadingPreview() {
    SpaceLaunchNowPreviewTheme {
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(data = emptyList(), isLoading = true),
            previousLaunchesState = ViewState(data = emptyList(), isLoading = true),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(count = 0, launches = emptyList()),
                isLoading = true
            ),
            featuredLaunchState = ViewState(data = null, isLoading = true),
            updatesState = ViewState(data = emptyList(), isLoading = true),
            articlesState = ViewState(data = emptyList(), isLoading = true),
            eventsState = ViewState(data = emptyList(), isLoading = true),
            next24HoursCount = 0,
            nextWeekCount = 0,
            nextMonthCount = 0,
            isAnyViewLoading = true,
            hasAdFree = true
        )
    }
}

@Preview
@Composable
private fun ResponsiveHomeContentOfflinePreview() {
    SpaceLaunchNowPreviewTheme {
        val launches = listOf(PreviewData.domainLaunchSpaceX)
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(
                data = launches,
                dataSource = DataSource.STALE_CACHE,
                error = "Network unavailable"
            ),
            previousLaunchesState = ViewState(data = launches),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(count = 1, launches = launches)
            ),
            featuredLaunchState = ViewState(data = launches.first()),
            updatesState = ViewState(data = emptyList()),
            articlesState = ViewState(data = emptyList()),
            eventsState = ViewState(data = emptyList()),
            next24HoursCount = 1,
            nextWeekCount = 3,
            nextMonthCount = 10,
            isAnyViewLoading = false,
            hasAdFree = true,
            isOffline = true,
            oldestCacheTimestamp = 1710000000000L
        )
    }
}

@Preview
@Composable
private fun ResponsiveHomeContentErrorPreview() {
    SpaceLaunchNowPreviewTheme {
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(data = emptyList()),
            previousLaunchesState = ViewState(data = emptyList()),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(count = 0, launches = emptyList())
            ),
            featuredLaunchState = ViewState(data = null),
            updatesState = ViewState(data = emptyList()),
            articlesState = ViewState(data = emptyList()),
            eventsState = ViewState(data = emptyList()),
            next24HoursCount = 0,
            nextWeekCount = 0,
            nextMonthCount = 0,
            isAnyViewLoading = false,
            hasAdFree = true
        )
    }
}

@Preview
@Composable
private fun ResponsiveHomeContentLivePreview() {
    SpaceLaunchNowPreviewTheme {
        val launches = listOf(
            PreviewData.domainLaunchSpaceX,
            PreviewData.domainLaunchULA
        )
        // Create an in-flight launch copy
        val inFlightLaunch = PreviewData.domainLaunchSpaceX.copy(
            status = PreviewData.domainStatusInFlight
        )
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(data = launches),
            previousLaunchesState = ViewState(data = launches),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(
                    count = 3,
                    launches = launches
                )
            ),
            featuredLaunchState = ViewState(data = launches.first()),
            inFlightLaunchState = ViewState(data = inFlightLaunch),
            updatesState = ViewState(data = emptyList()),
            articlesState = ViewState(data = emptyList()),
            eventsState = ViewState(data = emptyList()),
            next24HoursCount = 1,
            nextWeekCount = 5,
            nextMonthCount = 15,
            isAnyViewLoading = false,
            hasAdFree = true
        )
    }
}

@Preview
@Composable
private fun ResponsiveHomeContentLiveDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        val launches = listOf(
            PreviewData.domainLaunchSpaceX,
            PreviewData.domainLaunchULA
        )
        // Create an in-flight launch copy
        val inFlightLaunch = PreviewData.domainLaunchSpaceX.copy(
            status = PreviewData.domainStatusInFlight
        )
        ResponsiveHomeContent(
            navController = rememberNavController(),
            additionalFeaturedLaunchesState = ViewState(data = launches),
            previousLaunchesState = ViewState(data = launches),
            historyState = ViewState(
                data = HistoryViewModel.HistoryData(
                    count = 3,
                    launches = launches
                )
            ),
            featuredLaunchState = ViewState(data = launches.first()),
            inFlightLaunchState = ViewState(data = inFlightLaunch),
            updatesState = ViewState(data = emptyList()),
            articlesState = ViewState(data = emptyList()),
            eventsState = ViewState(data = emptyList()),
            next24HoursCount = 1,
            nextWeekCount = 5,
            nextMonthCount = 15,
            isAnyViewLoading = false,
            hasAdFree = true
        )
    }
}
