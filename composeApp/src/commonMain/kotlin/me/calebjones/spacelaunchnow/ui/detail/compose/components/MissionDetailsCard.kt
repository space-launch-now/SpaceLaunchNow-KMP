package me.calebjones.spacelaunchnow.ui.detail.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.valentinilk.shimmer.shimmer
import me.calebjones.spacelaunchnow.domain.mapper.missionTypeLabel
import me.calebjones.spacelaunchnow.domain.mapper.orbitLabel
import me.calebjones.spacelaunchnow.domain.model.Mission
import me.calebjones.spacelaunchnow.ui.components.InfoChip
import me.calebjones.spacelaunchnow.ui.testing.TestTags
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_mission
import spacelaunchnow_kmp.composeapp.generated.resources.common_mission_patch
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_mission_unknown_name
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_read_less
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_read_more

@Composable
fun MissionDetailsCard(mission: Mission, missionPatchUrl: String?) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.LAUNCH_DETAIL_MISSION_CARD),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Centered agency logo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                ) {
                    missionPatchUrl?.let { imageUrl ->
                        SubcomposeAsyncImage(
                            model = imageUrl,
                            contentDescription = stringResource(Res.string.common_mission_patch),
                            modifier = Modifier
                                .size(200.dp)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit,
                            loading = {
                                Box(
                                    modifier = Modifier.fillMaxSize().shimmer(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    )
                                }
                            },
                            error = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Error,
                                        contentDescription = stringResource(Res.string.common_mission),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Text(
                text = mission.name ?: stringResource(Res.string.launch_detail_mission_unknown_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Tag chips row for type and orbit
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mission.type?.takeIf { it.isNotBlank() }?.let { type ->
                        item { InfoChip(icon = Icons.Filled.Category, text = missionTypeLabel(type)) }
                    }
                    mission.orbit?.takeIf { it.name.isNotBlank() }?.let { orbit ->
                        item { InfoChip(icon = Icons.Filled.Public, text = orbitLabel(orbit)) }
                    }
                }

                // Collapsible description
                mission.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    var expanded by remember { mutableStateOf(false) }
                    var hasOverflow by remember { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = if (expanded) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 20.sp,
                            onTextLayout = { result ->
                                // Only update overflow state when not expanded to avoid flicker
                                if (!expanded) hasOverflow = result.hasVisualOverflow
                            }
                        )
                        if (hasOverflow || expanded) {
                            TextButton(onClick = { expanded = !expanded }) {
                                Text(if (expanded) stringResource(Res.string.launch_detail_read_less) else stringResource(Res.string.launch_detail_read_more))
                            }
                        }
                    }
                }
            }
        }
    }
}
