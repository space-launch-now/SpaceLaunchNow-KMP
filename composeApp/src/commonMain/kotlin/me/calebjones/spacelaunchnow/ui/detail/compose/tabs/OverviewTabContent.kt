package me.calebjones.spacelaunchnow.ui.detail.compose.tabs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.domain.model.Event
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.api.snapi.models.Article
import me.calebjones.spacelaunchnow.ui.ads.AdPlacementType
import me.calebjones.spacelaunchnow.ui.ads.SmartBannerAd
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.ui.detail.compose.components.FlightClubCard
import me.calebjones.spacelaunchnow.ui.detail.compose.components.LaunchUpdatesSection
import me.calebjones.spacelaunchnow.ui.detail.compose.components.QuickStatsGrid
import me.calebjones.spacelaunchnow.ui.detail.compose.components.RelatedEventsCard
import me.calebjones.spacelaunchnow.ui.detail.compose.components.RelatedNewsCard
import me.calebjones.spacelaunchnow.ui.detail.compose.components.MissionTimelineSection
import me.calebjones.spacelaunchnow.ui.detail.compose.components.TimelineCard
import me.calebjones.spacelaunchnow.ui.state.VideoPlayerState
import org.koin.compose.koinInject
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_timeline
import spacelaunchnow_kmp.composeapp.generated.resources.common_updates
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_section_related_events
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_section_related_news

/**
 * Overview tab content for launch detail view.
 *
 * Displays:
 * - Quick stats grid
 * - Timeline (if available)
 * - Flight Club link (if available)
 * - Launch updates (if available)
 * - Related events (if available)
 * - Related news articles (if available)
 *
 * Note: Video player is now displayed above the tabs in PhoneLaunchDetailContent.
 *
 * Parent scaffold handles scrolling.
 */
@Composable
fun OverviewTabContent(
    launch: Launch,
    videoPlayerState: VideoPlayerState,
    relatedNews: List<Article> = emptyList(),
    isNewsLoading: Boolean = false,
    newsError: String? = null,
    relatedEvents: List<Event> = emptyList(),
    isEventsLoading: Boolean = false,
    eventsError: String? = null,
    onSetPlayerVisible: (Boolean) -> Unit,
    onNavigateToFullscreen: (String, String) -> Unit,
    onVideoSelected: (Int) -> Unit,
    onNavigateToSettings: (() -> Unit)? = null,
    onEventClick: ((Int) -> Unit)? = null,
    onArticleClick: ((url: String, title: String) -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Quick Stats Grid
        QuickStatsGrid(launch = launch)
        Spacer(Modifier.height(16.dp))

        // Mission timeline (Terminus only; empty elsewhere, so nothing shows)
        if (launch.missionTimeline.isNotEmpty()) {
            MissionTimelineSection(rows = launch.missionTimeline)
            Spacer(Modifier.height(16.dp))
        }

        // Timeline Card
        if (launch.timeline.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.common_timeline),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            TimelineCard(timeline = launch.timeline, net = launch.net)

            // Flight Club link
            launch.flightclubUrl?.let { url ->
                val analyticsManager: AnalyticsManager = koinInject()
                Spacer(Modifier.height(8.dp))
                FlightClubCard(
                    flightClubUrl = url,
                    onReferralTracked = { referralUrl ->
                        analyticsManager.track(AnalyticsEvent.ThirdPartyReferral(
                            provider = "flightclub",
                            url = referralUrl,
                            contentType = "flight_club",
                            contentId = launch.id.toString()
                        ))
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        // Launch Updates Section
        if (launch.updates.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.common_updates),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            LaunchUpdatesSection(updates = launch.updates)
            Spacer(Modifier.height(16.dp))
        }

        // Related Events Section
        if (relatedEvents.isNotEmpty() || isEventsLoading || eventsError != null) {
            Text(
                text = stringResource(Res.string.launch_detail_section_related_events),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            RelatedEventsCard(
                events = relatedEvents,
                isLoading = isEventsLoading,
                error = eventsError,
                onEventClick = { event -> onEventClick?.invoke(event.id) }
            )
            Spacer(Modifier.height(16.dp))
        }

        // Related News Section
        if (relatedNews.isNotEmpty() || isNewsLoading || newsError != null) {
            Text(
                text = stringResource(Res.string.launch_detail_section_related_news),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            RelatedNewsCard(
                articles = relatedNews,
                isLoading = isNewsLoading,
                error = newsError,
                onArticleClick = onArticleClick
            )
            Spacer(Modifier.height(16.dp))
        }

        // Bottom spacing for better scrolling
        Spacer(Modifier.height(100.dp))
    }
}

