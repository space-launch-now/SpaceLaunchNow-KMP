package me.calebjones.spacelaunchnow.ui.starship.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import me.calebjones.spacelaunchnow.domain.mapper.launchStatusLabel
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.ui.components.StatusChip
import me.calebjones.spacelaunchnow.ui.layout.rememberAdaptiveLayoutState
import me.calebjones.spacelaunchnow.ui.viewmodel.ViewState
import me.calebjones.spacelaunchnow.util.DateTimeUtil.formatLaunchDate
import me.calebjones.spacelaunchnow.util.LaunchFormatUtil
import me.calebjones.spacelaunchnow.util.StatusColorUtil.getLaunchStatusColor
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.starship_launch_fail_reason
import spacelaunchnow_kmp.composeapp.generated.resources.starship_launch_image_description
import spacelaunchnow_kmp.composeapp.generated.resources.starship_timeline_error
import spacelaunchnow_kmp.composeapp.generated.resources.starship_timeline_show_more
import spacelaunchnow_kmp.composeapp.generated.resources.starship_timeline_title
import spacelaunchnow_kmp.composeapp.generated.resources.starship_timeline_upcoming

/**
 * Timeline view displaying the complete Starship program history
 * Shows next launch (highlighted) at top, then previous launches in reverse chronological order
 *
 * Used on tablet and desktop, inside a scrolling parent. It draws a Column, so it shows only
 * [TABLET_TIMELINE_INITIAL_ROWS] launches until the user taps "Show more". Phone uses
 * [starshipHistoryTimelineItems], which feeds a LazyColumn.
 */
@Composable
fun StarshipHistoryTimeline(
    nextLaunch: Launch?,
    historyLaunchesState: ViewState<List<Launch>>,
    onLaunchClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger

    // On tablets, constrain timeline width and center it for better readability
    val timelineModifier = if (isLargeScreen) {
        Modifier.widthIn(max = 600.dp) // Max width for timeline on tablets
    } else {
        Modifier.fillMaxWidth()
    }

    var showAll by rememberSaveable { mutableStateOf(false) }
    val history = historyLaunchesState.data
    val maxRows = if (showAll) Int.MAX_VALUE else TABLET_TIMELINE_INITIAL_ROWS
    val entries = remember(history, maxRows) { buildTimelineEntries(history, maxRows) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (isLargeScreen) Alignment.Center else Alignment.TopStart
    ) {
        Column(
            modifier = timelineModifier
        ) {
            TimelineTitle()

            if (nextLaunch != null) {
                NextLaunchRow(nextLaunch = nextLaunch, onLaunchClick = onLaunchClick)
            }

            if (historyLaunchesState.showsLoading) {
                TimelineLoading()
            }

            if (historyLaunchesState.showsError) {
                TimelineError(message = historyLaunchesState.error.orEmpty())
            }

            entries.forEach { entry ->
                key(entry.key) {
                    TimelineEntryContent(entry = entry, onLaunchClick = onLaunchClick)
                }
            }

            if (!showAll && history.size > TABLET_TIMELINE_INITIAL_ROWS) {
                TextButton(
                    onClick = { showAll = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = stringResource(Res.string.starship_timeline_show_more))
                }
            }
        }
    }
}

/**
 * Phone version of the timeline: every entry is its own lazy item with a stable key.
 *
 * The caller's LazyColumn must not use `verticalArrangement = spacedBy(...)`, because a gap
 * between items would break the connector lines. Each item here spaces itself like the
 * Column version does. [modifier] is applied to every item (for horizontal padding).
 */
internal fun LazyListScope.starshipHistoryTimelineItems(
    nextLaunch: Launch?,
    historyLaunchesState: ViewState<List<Launch>>,
    onLaunchClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val history = historyLaunchesState.data

    item(key = "starship-timeline-title", contentType = "timeline-title") {
        TimelineTitle(modifier = modifier)
    }

    if (nextLaunch != null) {
        item(key = "starship-next-launch", contentType = "timeline-next") {
            NextLaunchRow(
                nextLaunch = nextLaunch,
                onLaunchClick = onLaunchClick,
                modifier = modifier
            )
        }
    }

    if (historyLaunchesState.showsLoading) {
        item(key = "starship-timeline-loading", contentType = "timeline-loading") {
            TimelineLoading(modifier = modifier)
        }
    }

    if (historyLaunchesState.showsError) {
        item(key = "starship-timeline-error", contentType = "timeline-error") {
            TimelineError(message = historyLaunchesState.error.orEmpty(), modifier = modifier)
        }
    }

    items(
        items = buildTimelineEntries(history),
        key = { it.key },
        contentType = { it::class }
    ) { entry ->
        TimelineEntryContent(entry = entry, onLaunchClick = onLaunchClick, modifier = modifier)
    }
}

private val ViewState<List<Launch>>.showsLoading: Boolean
    get() = isLoading && data.isEmpty()

private val ViewState<List<Launch>>.showsError: Boolean
    get() = error != null && data.isEmpty()

@Composable
private fun TimelineTitle(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.starship_timeline_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(bottom = 16.dp)
    )
}

@Composable
private fun NextLaunchRow(
    nextLaunch: Launch,
    onLaunchClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NextLaunchTimelineCard(
            launch = nextLaunch,
            onClick = { onLaunchClick(nextLaunch.id) },
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TimelineLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator()
    }
}

@Composable
private fun TimelineError(message: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.starship_timeline_error, message),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier.padding(16.dp)
    )
}

@Composable
private fun TimelineEntryContent(
    entry: TimelineEntry,
    onLaunchClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (entry) {
        is TimelineEntry.YearHeader -> YearDivider(
            year = entry.year,
            isFirst = entry.isFirst,
            isLast = false,
            modifier = modifier
        )

        is TimelineEntry.LaunchRow -> Row(
            modifier = modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Timeline connector outside card - fills full height of row
            TimelineConnector(
                showTopLine = true,
                showBottomLine = !entry.isLast
            )

            HistoryTimelineCard(
                launch = entry.launch,
                onClick = { onLaunchClick(entry.launch.id) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Next launch card with highlighted "UPCOMING" badge and accent border
 */
@Composable
private fun NextLaunchTimelineCard(
    launch: Launch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // "UPCOMING" badge
            StatusChip(
                text = stringResource(Res.string.starship_timeline_upcoming),
                color = MaterialTheme.colorScheme.primary
            )

            // Launch image
            if (launch.imageUrl != null) {
                AsyncImage(
                    model = launch.imageUrl,
                    contentDescription = stringResource(Res.string.starship_launch_image_description),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            // Launch name
            launch.name?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Launch date
            launch.net?.let { net ->
                val useUtc = LocalUseUtc.current
                Text(
                    text = formatLaunchDate(net, useUtc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Status
            launch.status?.let { status ->
                StatusChip(
                    text = launchStatusLabel(status),
                    color = getLaunchStatusColor(status.id)
                )
            }

            // Mission description (if available)
            if (!launch.mission?.description.isNullOrBlank()) {
                Text(
                    text = launch.mission.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


/**
 * History launch card with image, status, and failure reason
 */
@Composable
private fun HistoryTimelineCard(
    launch: Launch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = remember(launch) {
        LaunchFormatUtil.formatLaunchTitle(launch)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Launch image
            if (launch.imageUrl != null) {
                AsyncImage(
                    model = launch.imageUrl,
                    contentDescription = stringResource(Res.string.starship_launch_image_description),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            // Launch name
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Launch date
            launch.net?.let { net ->
                val useUtc = LocalUseUtc.current
                Text(
                    text = formatLaunchDate(net, useUtc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Status chip
            launch.status?.let { status ->
                StatusChip(
                    text = launchStatusLabel(status),
                    color = getLaunchStatusColor(status.id)
                )
            }

            // Failure reason (if applicable)
            if (!launch.failreason.isNullOrBlank()) {
                Text(
                    text = stringResource(Res.string.starship_launch_fail_reason, launch.failreason),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Mission description (if available)
            if (!launch.mission?.description.isNullOrBlank()) {
                Text(
                    text = launch.mission.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Year divider label with integrated timeline connector
 */
@Composable
private fun YearDivider(
    year: Int,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier
) {
    // Dot is centered vertically in the row
    val dotSize = 16.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Timeline connector column - same width as card connectors for alignment
        Box(
            modifier = Modifier
                .width(32.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            // Top line - from top to center (above dot)
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(3.dp)
                        .fillMaxHeight(0.5f)
                        .background(
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(1.5.dp)
                        )
                )
            }

            // Bottom line - from center to bottom (below dot)
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(3.dp)
                        .fillMaxHeight(0.5f)
                        .background(
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(1.5.dp)
                        )
                )
            }

            // Year dot - larger and primary colored, on top of lines
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
            )
        }

        // Year text
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Divider line
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(1.dp)
                )
        )
    }
}

/**
 * Timeline connector with vertical line and dot - positioned outside cards
 * Dot is at the top, line extends to connect to adjacent cards
 */
@Composable
private fun TimelineConnector(
    showTopLine: Boolean,
    showBottomLine: Boolean
) {
    // Dot position: 12dp from top, 14dp diameter, so center is at 19dp, bottom at 26dp
    val dotTopPadding = 12.dp
    val dotSize = 14.dp

    Box(
        modifier = Modifier
            .width(32.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Top line - from top of container to top of dot
        if (showTopLine) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(3.dp)
                    .height(dotTopPadding)
                    .background(
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(1.5.dp)
                    )
            )
        }

        // Bottom line - from bottom of dot to bottom of container
        if (showBottomLine) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = dotTopPadding + dotSize)
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(1.5.dp)
                    )
            )
        }

        // Dot - positioned at top, aligned with card content
        Box(
            modifier = Modifier
                .padding(top = dotTopPadding)
                .size(dotSize)
                .background(
                    color = MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
        )
    }
}
