package me.calebjones.spacelaunchnow.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil3.compose.SubcomposeAsyncImage
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.domain.mapper.launchStatusAbbrevLabel
import me.calebjones.spacelaunchnow.domain.mapper.launchStatusLabel
import me.calebjones.spacelaunchnow.domain.mapper.missionTypeLabel
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.model.LaunchStatus
import me.calebjones.spacelaunchnow.domain.model.Mission
import me.calebjones.spacelaunchnow.domain.model.ProgramSummary
import me.calebjones.spacelaunchnow.navigation.LaunchDetail
import me.calebjones.spacelaunchnow.ui.icons.CustomIcons
import me.calebjones.spacelaunchnow.ui.icons.RocketLaunch
import me.calebjones.spacelaunchnow.ui.preview.PreviewData
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.util.DateTimeUtil
import me.calebjones.spacelaunchnow.util.LaunchFormatUtil
import me.calebjones.spacelaunchnow.util.StatusColorUtil.getLaunchStatusColor
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_launch_placeholder
import spacelaunchnow_kmp.composeapp.generated.resources.home_launch_image_description

// Constants for layout dimensions
private val CARD_HEIGHT = 200.dp

@Composable
fun LaunchItemView(
    launch: Launch,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    // Format the launch title using the standard utility
    val title = remember(launch) {
        LaunchFormatUtil.formatLaunchTitle(launch)
    }
    
    // Format the date/time
    val dateTime = remember(launch.net) {
        launch.net?.let { DateTimeUtil.formatLaunchDateTime(it) } ?: "TBD"
    }

    Card(
        modifier = modifier
            .clickable {
                navController.navigate(LaunchDetail(launch.id))
            },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box {
            // Background Image with proper error, placeholder, and loading states
            launch.imageUrl?.let { url ->
                SubcomposeAsyncImage(
                    model = url,
                    contentDescription = stringResource(Res.string.home_launch_image_description),
                    modifier = Modifier
                        .fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    loading = {
                        // NOTE: Use shimmer instead of CircularProgressIndicator for better
                        // warm start performance on memory-constrained devices (3-4GB RAM)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shimmer()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CustomIcons.RocketLaunch,
                                contentDescription = null,
                                modifier = Modifier.size(72.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CustomIcons.RocketLaunch,
                                contentDescription = stringResource(Res.string.common_launch_placeholder),
                                modifier = Modifier.size(72.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            )
                        }
                    }
                )
            } ?: run {
                // No image URL - show placeholder with gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CustomIcons.RocketLaunch,
                        contentDescription = stringResource(Res.string.common_launch_placeholder),
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                }
            }
            
            // Gradient scrim overlay for text readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.4f to Color.Transparent,
                                0.6f to Color.Black.copy(alpha = 0.3f),
                                0.8f to Color.Black.copy(alpha = 0.7f),
                                1.0f to Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Bottom-aligned content with launch info
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                // Rocket configuration (title)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                // Mission name (if available)
                launch.mission?.name?.let { missionName ->
                    Text(
                        text = missionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                // Date/time and status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Date/time on the left
                    Text(
                        text = dateTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                    
                    // Status chip on the right
                    LaunchStatusChip(
                        status = launch.status
                    )
                }
            }
        }
    }
}

@Composable
fun LaunchStatusChip(
    status: LaunchStatus?,
    modifier: Modifier = Modifier
) {
    if (status != null) {
        val statusColor = getLaunchStatusColor(status.id)

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = statusColor.copy(),
            contentColor = Color.White
        ) {
            Text(
                text = (launchStatusAbbrevLabel(status) ?: launchStatusLabel(status)).uppercase(),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun MissionTypeChip(
    mission: Mission?,
    modifier: Modifier = Modifier
) {
    if (mission != null) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Text(
                text = mission.type?.let { missionTypeLabel(it) } ?: "Mission",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProgramChip(
    programs: List<ProgramSummary>?,
    modifier: Modifier = Modifier
) {
    val program = programs?.firstOrNull()
    if (program != null) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        ) {
            Text(
                text = program.name,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

// ========================================
// Previews
// ========================================

@Preview
@Composable
private fun LaunchItemViewPreview() {
    SpaceLaunchNowPreviewTheme {
        LaunchItemView(
            launch = PreviewData.domainLaunchSpaceX,
            navController = rememberNavController(),
            modifier = Modifier.size(width = 320.dp, height = CARD_HEIGHT)
        )
    }
}

@Preview
@Composable
private fun LaunchItemViewDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        LaunchItemView(
            launch = PreviewData.domainLaunchSpaceX,
            navController = rememberNavController(),
            modifier = Modifier.size(width = 320.dp, height = CARD_HEIGHT)
        )
    }
}

@Preview
@Composable
private fun LaunchItemViewNoImagePreview() {
    SpaceLaunchNowPreviewTheme {
        LaunchItemView(
            launch = PreviewData.domainLaunchULA,
            navController = rememberNavController(),
            modifier = Modifier.size(width = 320.dp, height = CARD_HEIGHT)
        )
    }
}

@Preview
@Composable
private fun LaunchItemViewNoImageDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        LaunchItemView(
            launch = PreviewData.domainLaunchULA,
            navController = rememberNavController(),
            modifier = Modifier.size(width = 320.dp, height = CARD_HEIGHT)
        )
    }
}

