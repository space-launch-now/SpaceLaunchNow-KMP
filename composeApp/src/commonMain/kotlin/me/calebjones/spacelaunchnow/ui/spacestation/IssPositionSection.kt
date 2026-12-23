package me.calebjones.spacelaunchnow.ui.spacestation

import me.calebjones.spacelaunchnow.ui.ads.AdCoveringDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import me.calebjones.spacelaunchnow.ui.spacestation.components.IssMapView
import me.calebjones.spacelaunchnow.ui.viewmodel.IssPositionData
import me.calebjones.spacelaunchnow.util.LatLng
import me.calebjones.spacelaunchnow.util.NumberFormatUtil
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.common_location
import spacelaunchnow_kmp.composeapp.generated.resources.common_value_kilometers
import spacelaunchnow_kmp.composeapp.generated.resources.station_exit_fullscreen_description
import spacelaunchnow_kmp.composeapp.generated.resources.station_fullscreen_map_description
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_altitude
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_degrees
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_latitude
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_longitude
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_orbit
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_speed_value
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_title
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_velocity
import spacelaunchnow_kmp.composeapp.generated.resources.station_position_visibility
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import me.calebjones.spacelaunchnow.ui.compose.PlainShimmerCard

/**
 * ISS live position section. Collects the position flows here so a position tick
 * recomposes only this section, not the whole station detail screen.
 */
@Composable
internal fun IssPositionSection(
    issPositionFlow: StateFlow<LatLng?>,
    issPositionDataFlow: StateFlow<IssPositionData?>,
    orbitPathFlow: StateFlow<List<LatLng>>,
    orbit: String?,
    isLargeScreen: Boolean
) {
    val issPosition = issPositionFlow.collectAsStateWithLifecycle().value
    val issPositionData = issPositionDataFlow.collectAsStateWithLifecycle().value
    val orbitPath = orbitPathFlow.collectAsStateWithLifecycle().value

    // Show shimmer if position data is still loading
        // Show shimmer if position data is still loading
        if (issPosition == null || issPositionData == null) {
            PlainShimmerCard(height = if (isLargeScreen) 320 else 400)
            Spacer(Modifier.height(16.dp))
        } else {
            var isMapFullscreen by remember { mutableStateOf(false) }
            
            // Tablet: Side-by-side layout; Phone: Stacked layout
            if (isLargeScreen) {
                // Tablet landscape: Map (60%) + Position info (40%) side by side
                Row(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Map card - 60% width
                    Card(
                        modifier = Modifier.weight(0.6f).fillMaxHeight(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            IssMapView(
                                currentPosition = issPosition,
                                orbitPath = orbitPath,
                                modifier = Modifier.fillMaxSize(),
                                isInteractive = false
                            )
                            FloatingActionButton(
                                onClick = { isMapFullscreen = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = stringResource(Res.string.station_fullscreen_map_description)
                                )
                            }
                        }
                    }
                    
                    // Position info card - 40% width
                    Card(
                        modifier = Modifier.weight(0.4f).fillMaxHeight(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        IssPositionInfoSection(
                            issPositionData = issPositionData,
                            orbit = orbit,
                            modifier = Modifier.fillMaxSize().padding(16.dp)
                        )
                    }
                }
            } else {
                // Phone: Vertical stacked layout (original)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column {
                        // Map section
                        Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                            IssMapView(
                                currentPosition = issPosition,
                                orbitPath = orbitPath,
                                modifier = Modifier.fillMaxSize(),
                                isInteractive = false
                            )
                            FloatingActionButton(
                                onClick = { isMapFullscreen = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = stringResource(Res.string.station_fullscreen_map_description)
                                )
                            }
                        }
                        
                        // Position info section (inside same card)
                        IssPositionInfoSection(
                            issPositionData = issPositionData,
                            orbit = orbit,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // Fullscreen dialog
            if (isMapFullscreen) {
                AdCoveringDialog(
                    onDismissRequest = { isMapFullscreen = false },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        IssMapView(
                            currentPosition = issPosition,
                            orbitPath = orbitPath,
                            modifier = Modifier.fillMaxSize(),
                            isInteractive = true
                        )

                        // Close button
                        FloatingActionButton(
                            onClick = { isMapFullscreen = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(Res.string.station_exit_fullscreen_description)
                            )
                        }
                    }
                }
            }
        }

    Spacer(Modifier.height(16.dp))
}

/**
 * Extracted composable for ISS position information display.
 * Used in both phone (vertical) and tablet (side-by-side) layouts.
 */
@Composable
private fun IssPositionInfoSection(
    issPositionData: IssPositionData,
    orbit: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.station_position_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        val position = issPositionData.position
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = stringResource(Res.string.common_location),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = stringResource(Res.string.station_position_latitude),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(Res.string.station_position_degrees, NumberFormatUtil.formatDecimal(position.latitude, 4)),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = stringResource(Res.string.common_location),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = stringResource(Res.string.station_position_longitude),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(Res.string.station_position_degrees, NumberFormatUtil.formatDecimal(position.longitude, 4)),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        // Altitude and velocity
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.station_position_altitude),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(Res.string.common_value_kilometers, NumberFormatUtil.formatDecimal(issPositionData.altitude, 1)),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = stringResource(Res.string.station_position_velocity),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = stringResource(Res.string.station_position_velocity),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        issPositionData.velocity?.let {
                            Text(
                                text = stringResource(Res.string.station_position_speed_value, NumberFormatUtil.formatDecimal(it, 0)),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Visibility status
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Column {
                Text(
                    text = stringResource(Res.string.station_position_visibility),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                issPositionData.visibility?.replaceFirstChar { it.uppercase() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (issPositionData.visibility == "daylight")
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Orbit info
        orbit?.let { orbitInfo ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Column {
                    Text(
                        text = stringResource(Res.string.station_position_orbit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = orbitInfo,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
