package me.calebjones.spacelaunchnow.ui.detail.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.time.Instant
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.domain.model.MissionRowKind
import me.calebjones.spacelaunchnow.domain.model.MissionRowPhase
import me.calebjones.spacelaunchnow.domain.model.MissionRowProgress
import me.calebjones.spacelaunchnow.domain.model.MissionRowStatus
import me.calebjones.spacelaunchnow.domain.model.MissionTimelineRow
import me.calebjones.spacelaunchnow.domain.model.progressAt
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.util.DateTimeUtil
import me.calebjones.spacelaunchnow.util.resolve
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_merged
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_next
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_not_scheduled
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_place_port
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_status_done
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_status_failed
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_status_partial
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_status_skipped
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_timeline_title

/** Test tags of the mission timeline, so UI tests find its nodes without touching this file. */
object MissionTimelineTags {
    const val SECTION = "mission_timeline_section"
    const val CARD = "mission_timeline_card"
    fun row(key: String) = "mission_timeline_row_$key"
    fun status(key: String) = "mission_timeline_status_$key"
}

/** The title and card of the mission timeline. Callers show it only when there are rows (none, or Terminus has the feature off, means no section). */
@Composable
fun MissionTimelineSection(rows: List<MissionTimelineRow>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag(MissionTimelineTags.SECTION),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(Res.string.launch_detail_mission_timeline_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        MissionTimelineCard(rows)
    }
}

@Composable
fun MissionTimelineCard(rows: List<MissionTimelineRow>, now: Instant? = null) {
    val liveNow by rememberMinuteNow()
    val effectiveNow = now ?: liveNow
    val progress = remember(rows, effectiveNow) { rows.progressAt(effectiveNow) }
    Card(
        modifier = Modifier.fillMaxWidth().testTag(MissionTimelineTags.CARD),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            rows.forEachIndexed { index, row ->
                MissionTimelineRowItem(
                    row = row,
                    progress = progress[index],
                    nextProgress = progress.getOrNull(index + 1),
                    isFirst = index == 0,
                    isLast = index == rows.lastIndex
                )
            }
        }
    }
}

@Composable
private fun MissionTimelineRowItem(
    row: MissionTimelineRow,
    progress: MissionRowProgress,
    nextProgress: MissionRowProgress?,
    isFirst: Boolean,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag(MissionTimelineTags.row(row.key)),
        verticalAlignment = Alignment.Top
    ) {
        MissionTimelineMarker(row.key, progress, nextProgress, isFirst, isLast)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(bottom = if (isLast) 4.dp else 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = rowTitle(row),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = rowTimeText(row),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (progress == MissionRowProgress.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            MissionTimelineDetails(row, progress)
        }
    }
}

@Composable
private fun MissionTimelineDetails(row: MissionTimelineRow, progress: MissionRowProgress) {
    val detailStyle = MaterialTheme.typography.bodySmall
    val detailColor = MaterialTheme.colorScheme.onSurfaceVariant
    rowSubtitle(row)?.let { Text(text = it, style = detailStyle, color = detailColor) }
    rowClockTime(row)?.let { Text(text = it, style = detailStyle, color = detailColor) }
    row.note?.let { Text(text = it, style = detailStyle, color = detailColor) }
    if (progress == MissionRowProgress.Next) {
        Text(
            text = stringResource(Res.string.launch_detail_mission_timeline_next),
            style = detailStyle.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** Dot and connectors of one row. A set status draws an icon; otherwise a filled dot (passed) or a hollow one (ahead). */
@Composable
private fun MissionTimelineMarker(
    key: String,
    progress: MissionRowProgress,
    nextProgress: MissionRowProgress?,
    isFirst: Boolean,
    isLast: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Box(modifier = Modifier.width(24.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        if (!isFirst) {
            Box(Modifier.width(2.dp).height(4.dp).align(Alignment.TopCenter).background(if (progress.isReached()) primary else outline))
        }
        if (!isLast) {
            Box(
                Modifier.width(2.dp).fillMaxHeight().padding(top = 16.dp).align(Alignment.TopCenter)
                    .background(if (nextProgress?.isReached() == true) primary else outline)
            )
        }
        val icon = progress.statusIcon()
        if (icon != null) {
            val description = stringResource(progress.statusText())
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = progress.statusColor(),
                modifier = Modifier
                    .size(16.dp)
                    .testTag(MissionTimelineTags.status(key))
                    .semantics { contentDescription = description }
            )
        } else if (progress == MissionRowProgress.Passed) {
            Box(Modifier.padding(top = 4.dp).size(12.dp).background(primary, CircleShape))
        } else {
            Box(Modifier.padding(top = 4.dp).size(12.dp).border(2.dp, primary, CircleShape))
        }
    }
}

/** A row the mission has reached: it has happened, or someone marked it done, partial or failed. */
private fun MissionRowProgress.isReached(): Boolean = when (this) {
    MissionRowProgress.Done, MissionRowProgress.Failed, MissionRowProgress.Partial, MissionRowProgress.Passed -> true
    MissionRowProgress.Skipped, MissionRowProgress.Next, MissionRowProgress.Upcoming, MissionRowProgress.Unscheduled -> false
}

private fun MissionRowProgress.statusIcon(): ImageVector? = when (this) {
    MissionRowProgress.Done -> Icons.Filled.CheckCircle
    MissionRowProgress.Failed -> Icons.Filled.Error
    MissionRowProgress.Partial -> Icons.Filled.Warning
    MissionRowProgress.Skipped -> Icons.Filled.Close
    else -> null
}

@Composable
private fun MissionRowProgress.statusColor(): Color = when (this) {
    MissionRowProgress.Failed -> MaterialTheme.colorScheme.error
    MissionRowProgress.Partial -> MaterialTheme.colorScheme.tertiary
    MissionRowProgress.Skipped -> MaterialTheme.colorScheme.outline
    else -> MaterialTheme.colorScheme.primary
}

private fun MissionRowProgress.statusText() = when (this) {
    MissionRowProgress.Failed -> Res.string.launch_detail_mission_timeline_status_failed
    MissionRowProgress.Partial -> Res.string.launch_detail_mission_timeline_status_partial
    MissionRowProgress.Skipped -> Res.string.launch_detail_mission_timeline_status_skipped
    else -> Res.string.launch_detail_mission_timeline_status_done
}

/** The row name, with the number of merged events when a row stands for several. */
@Composable
private fun rowTitle(row: MissionTimelineRow): String =
    if (row.count > 1) stringResource(Res.string.launch_detail_mission_timeline_merged, row.label, row.count) else row.label

@Composable
private fun rowTimeText(row: MissionTimelineRow): String {
    val offset = row.offset ?: return stringResource(Res.string.launch_detail_mission_timeline_not_scheduled)
    return DateTimeUtil.timelineRelativeTime(offset).resolve()
}

/** The place, with the port on a docking row. */
@Composable
private fun rowSubtitle(row: MissionTimelineRow): String? {
    val place = row.place ?: return null
    val port = row.port ?: return place
    return stringResource(Res.string.launch_detail_mission_timeline_place_port, place, port)
}

/** A clock time for a row with an exact time. A row with an approximate time shows its offset only. */
@Composable
private fun rowClockTime(row: MissionTimelineRow): String? {
    val at = row.at ?: return null
    if (row.approximate) return null
    return DateTimeUtil.formatLaunchDateTime(at, LocalUseUtc.current)
}

// region Previews

private fun sampleRow(
    key: String,
    label: String,
    seconds: Long?,
    kind: MissionRowKind = MissionRowKind.Event,
    status: MissionRowStatus? = null,
    place: String? = null,
    port: String? = null,
    note: String? = null
) = MissionTimelineRow(
    key = key,
    kind = kind,
    label = label,
    phase = if (kind == MissionRowKind.Liftoff) MissionRowPhase.Ascent else MissionRowPhase.InSpace,
    at = seconds?.let { Instant.fromEpochSeconds(1_700_000_000L + it) },
    offset = seconds?.let { "PT${it}S" },
    approximate = false,
    place = place,
    port = port,
    count = 1,
    status = status,
    note = note
)

private val sampleRows = listOf(
    sampleRow("liftoff", "Liftoff", 0, MissionRowKind.Liftoff, MissionRowStatus.Done),
    sampleRow("event:1", "Orion separation", 12_240, status = MissionRowStatus.Partial, note = "Late by 20 minutes"),
    sampleRow("docking:1", "Docked at ISS", 28_800, MissionRowKind.Docking, place = "ISS Harmony", port = "Forward"),
    sampleRow("event:2", "Translunar injection", 90_000, status = MissionRowStatus.Failed, note = "Burn cut short"),
    sampleRow("landing:1", "Splashdown", null, MissionRowKind.Landing, place = "Pacific Ocean")
)

// A fixed clock, one hour after liftoff, so the previews do not change from run to run.
private val previewNow = Instant.fromEpochSeconds(1_700_000_000L + 3_600)

@Preview
@Composable
private fun MissionTimelineCardPreview() {
    SpaceLaunchNowPreviewTheme {
        Surface(color = MaterialTheme.colorScheme.background) { MissionTimelineCard(sampleRows, previewNow) }
    }
}

@Preview
@Composable
private fun MissionTimelineCardDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        Surface(color = MaterialTheme.colorScheme.background) { MissionTimelineCard(sampleRows, previewNow) }
    }
}

// endregion
