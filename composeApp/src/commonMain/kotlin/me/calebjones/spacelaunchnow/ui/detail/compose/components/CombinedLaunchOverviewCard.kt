package me.calebjones.spacelaunchnow.ui.detail.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.ui.components.InfoTile
import me.calebjones.spacelaunchnow.ui.compose.LaunchCountdown
import me.calebjones.spacelaunchnow.ui.testing.TestTags
import me.calebjones.spacelaunchnow.ui.compose.LaunchWindowNotAnnounced
import me.calebjones.spacelaunchnow.ui.compose.LaunchWindowSkyStrip
import me.calebjones.spacelaunchnow.ui.weather.LaunchWeatherSection
import me.calebjones.spacelaunchnow.util.DateTimeUtil
import me.calebjones.spacelaunchnow.util.resolve
import kotlin.time.Clock
import me.calebjones.spacelaunchnow.util.DateTimeUtil.formatLaunchTime
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_attempt
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_landing_success_count
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_precision_info_description
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_tile_landing
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_tile_launch_site
import spacelaunchnow_kmp.composeapp.generated.resources.common_mission
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_tile_weather
import spacelaunchnow_kmp.composeapp.generated.resources.common_tbd
import spacelaunchnow_kmp.composeapp.generated.resources.common_unknown
import spacelaunchnow_kmp.composeapp.generated.resources.launch_detail_landing_attempts_count

/**
 * A combined overview card that displays key launch information.
 *
 * This card is displayed above the tabs on phone layouts and at the top
 * of the left column on tablet layouts. It includes:
 * - Launch countdown timer
 * - Launch date and time
 * - Launch window as a sky strip, with the light at the pad
 * - Weather line from the Terminus weather route (if the launch has a reading), with its details sheet
 * - Launch Library GO % in the "Weather" tiles (if available)
 * - Mission and location quick info tiles
 * - Precision info dialog trigger
 *
 * @param launch The detailed launch information to display
 * @param onNavigateToWeatherPaywall opens the paywall from the locked weather sheet
 */
@Composable
fun CombinedLaunchOverviewCard(
    launch: Launch,
    onNavigateToWeatherPaywall: (() -> Unit)? = null
) {
    var showPrecisionDialog by remember { mutableStateOf(false) }
    val useUtc = LocalUseUtc.current

    Card(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.LAUNCH_DETAIL_OVERVIEW_CARD),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Countdown and status (if NET known)
                launch.net?.let { launchTime ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LaunchCountdown(
                            launchTime = launchTime,
                            status = launch.status,
                            precision = launch.netPrecision
                        )
                    }
                }

                // Major launch info summary (like LaunchInfoCardHeroContent)
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    // Date/time surface (matches old hero band)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    ) {
                        Box {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        launch.net?.let { net ->
                                            // Just the date part, without the time: "Today at"
                                            Text(
                                                text = DateTimeUtil.relativeLaunchDateLead(net, useUtc).resolve().trim(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Text(
                                            text = launch.net?.let { formatLaunchTime(it, useUtc) }
                                                ?: stringResource(Res.string.common_tbd),
                                            style = MaterialTheme.typography.headlineLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        launch.probability?.let { prob ->
                                            if (prob > 0) {
                                                InfoTile(
                                                    icon = Icons.Filled.WbCloudy,
                                                    label = stringResource(Res.string.launch_detail_tile_weather),
                                                    value = "$prob%",
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                }
                                val windowAllowed = launch.netPrecision?.id in 0..4

                                // Launch window as a sky strip (Tasks#1821), only when the date is set to the hour or finer
                                if (windowAllowed) {
                                    if (launch.windowStart != null && launch.windowEnd != null) {
                                        LaunchWindowSkyStrip(
                                            windowStart = launch.windowStart,
                                            windowEnd = launch.windowEnd,
                                            net = launch.net,
                                            latitude = launch.pad?.latitude,
                                            longitude = launch.pad?.longitude,
                                            padTimeZone = launch.pad?.location?.timezoneName,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                        )
                                    } else if (launch.net?.let { it > Clock.System.now() } == true) {
                                        // Only for a launch still to come; a past launch with no window shows nothing.
                                        LaunchWindowNotAnnounced(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                                    }
                                }

                                // Weather line (Tasks#1691): hidden until the weather route answers with a reading
                                LaunchWeatherSection(
                                    launch = launch,
                                    onNavigateToPaywall = onNavigateToWeatherPaywall
                                )
                            }

                            // Info icon in top-right corner of the surface
                            launch.netPrecision?.let {
                                IconButton(
                                    onClick = { showPrecisionDialog = true },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = stringResource(Res.string.launch_detail_precision_info_description),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Metrics grid below
                val tiles = buildList {
                    launch.mission?.name?.takeIf { it.isNotBlank() }
                        ?.let { add(Triple(Icons.Filled.Category, stringResource(Res.string.common_mission), it)) }
                    launch.pad?.let { pad ->
                        val site = pad.location?.name ?: pad.name ?: stringResource(Res.string.common_unknown)
                        add(
                            Triple(
                                Icons.Filled.LocationOn,
                                stringResource(Res.string.launch_detail_tile_launch_site),
                                site
                            )
                        )
                    }

                    // Landing information
                    val stages = launch.rocketDetail?.stages ?: emptyList()
                    val landingsWithAttempt = stages.filter { it.landingAttempt != null }
                    if (landingsWithAttempt.isNotEmpty()) {
                        val successfulLandings =
                            landingsWithAttempt.count { it.landingAttempt?.outcome == "Success" }
                        val totalAttempts = landingsWithAttempt.size

                        val landingText = buildString {
                            if (successfulLandings > 0) {
                                append(stringResource(Res.string.launch_detail_landing_success_count, successfulLandings, totalAttempts))
                            } else if (totalAttempts == 1) {
                                append(stringResource(Res.string.common_attempt))
                            } else {
                                append(pluralStringResource(Res.plurals.launch_detail_landing_attempts_count, totalAttempts, totalAttempts))
                            }
                            for (stage in landingsWithAttempt) {
                                stage.landingAttempt?.location?.let { location ->
                                    append("\n$location")
                                }
                            }
                        }

                        add(
                            Triple(
                                Icons.Filled.FlightLand,
                                stringResource(Res.string.launch_detail_tile_landing),
                                landingText
                            )
                        )
                    }

                    launch.probability?.let { prob ->
                        add(
                            Triple(
                                Icons.Filled.WbCloudy,
                                stringResource(Res.string.launch_detail_tile_weather),
                                "$prob%"
                            )
                        )
                    }
                }
                if (tiles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tiles.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { (icon, label, value) ->
                                    InfoTile(
                                        icon = icon,
                                        label = label,
                                        value = value,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Precision dialog
    if (showPrecisionDialog) {
        PrecisionInfoDialog(
            netPrecision = launch.netPrecision,
            onDismiss = { showPrecisionDialog = false }
        )
    }
}
