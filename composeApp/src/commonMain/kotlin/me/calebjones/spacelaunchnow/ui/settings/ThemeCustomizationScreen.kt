package me.calebjones.spacelaunchnow.ui.settings

import me.calebjones.spacelaunchnow.analytics.events.PaywallSource
import me.calebjones.spacelaunchnow.ui.ads.AdCoveringExposedDropdownMenu
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.abs
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.Primary
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.preferences.WidgetPreferences
import me.calebjones.spacelaunchnow.data.preferences.WidgetThemeSource
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.data.storage.ThemePreferences
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.navigation.SupportUs
import me.calebjones.spacelaunchnow.ui.subscription.PremiumBadge
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.ui.subscription.PremiumPromptCard
import me.calebjones.spacelaunchnow.ui.subscription.TemporaryPremiumCard
import me.calebjones.spacelaunchnow.ui.viewmodel.ThemeOption
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_24h_premium_access
import spacelaunchnow_kmp.composeapp.generated.resources.common_back
import spacelaunchnow_kmp.composeapp.generated.resources.common_premium_feature
import spacelaunchnow_kmp.composeapp.generated.resources.common_upgrade_to_premium
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_appearance_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_hex
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_hue
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_content
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_custom
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_expressive
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_fidelity
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_fruit_salad
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_monochrome
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_neutral
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_rainbow
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_scheme_content
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_tonal_spot
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_palette_vibrant
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_preview_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_reset
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_reset_premium
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_role_primary
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_role_secondary
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_role_tertiary
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_section_appearance
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_section_palette
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_section_preview
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_section_seed
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_section_widget
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_seed_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_selected
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_tab_label
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_trial_body
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_unlock_body
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_unlock_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_applied
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_apply
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_changes_applied
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_changes_pending
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_changes_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_dynamic_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_dynamic_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_follow_app_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_follow_app_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_follow_system_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_follow_system_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_locked_body
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_radius_hint
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_radius_title
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_subtitle
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_transparency_hint
import spacelaunchnow_kmp.composeapp.generated.resources.settings_theme_widget_transparency_title

/**
 * Platform-specific widget update composable.
 * Android: Triggers widget updates when settings change.
 * iOS/Desktop: No-op.
 */
@Composable
expect fun WidgetUpdateSideEffect()

/**
 * Theme Customization Screen
 * - Free users: Can change Light/Dark/System theme
 * - Premium users: Can also customize colors and palette styles
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCustomizationScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val viewModel = koinViewModel<ThemeCustomizationViewModel>()
    val hasCustomTheme by viewModel.hasCustomTheme.collectAsStateWithLifecycle()
    val hasWidgetCustomization by viewModel.hasWidgetCustomization.collectAsStateWithLifecycle()
    val hasPermanentPremium by viewModel.hasPermanentPremium.collectAsStateWithLifecycle()
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val selectedPrimaryColor by viewModel.selectedPrimaryColor.collectAsStateWithLifecycle()
    val selectedPaletteStyle by viewModel.selectedPaletteStyle.collectAsStateWithLifecycle()
    val applyToWidgets by viewModel.applyToWidgets.collectAsStateWithLifecycle()
    val hasUnappliedWidgetChanges by viewModel.hasUnappliedWidgetChanges.collectAsStateWithLifecycle()

    // Platform-specific widget updates (triggers when user applies changes)
    WidgetUpdateSideEffect()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.settings_theme_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.common_back))
                    }
                },
                actions = {
                    if (!hasCustomTheme) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = stringResource(Res.string.common_premium_feature),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme Selection (FREE - Available to all users)
            item {
                SectionHeaderText(stringResource(Res.string.settings_theme_section_appearance))
                SectionSubHeaderText(stringResource(Res.string.settings_theme_appearance_subtitle))
                SettingsCardRow {
                    ThemeSettingRow(
                        selected = selectedTheme,
                        onSelected = viewModel::updateTheme,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Premium Prompt (only show if no premium access at all)
            if (!hasCustomTheme) {
                item {
                    PremiumPromptCard(
                        title = stringResource(Res.string.settings_theme_unlock_title),
                        description = stringResource(Res.string.settings_theme_unlock_body),
                        icon = Icons.Default.Palette,
                        onUpgradeClick = {
                            navController.navigate(SupportUs(PaywallSource.THEME_PROMPT.value))
                        }
                    )
                }
            }

            // Temporary Premium Access via Rewarded Ads (always show)
            item {
                TemporaryPremiumCard(
                    temporaryPremiumAccess = viewModel.temporaryPremiumAccess,
                    source = "theme_settings",
                    features = listOf(
                        PremiumFeature.CUSTOM_THEMES,
                        PremiumFeature.ADVANCED_WIDGETS,
                        PremiumFeature.WIDGETS_CUSTOMIZATION
                    ),
                    title = stringResource(Res.string.common_24h_premium_access),
                    description = stringResource(Res.string.settings_theme_trial_body),
                    icon = Icons.Default.LockClock,
                    hasPermanentPremium = hasPermanentPremium
                )
            }

            // Live preview — renders Primary/Secondary/Tertiary swatches derived from
            // the current MaterialTheme. Because SpaceLaunchNowTheme reactively reads
            // the saved primary color + palette style, this preview updates the moment
            // the user picks a different swatch or palette.
            item {
                SectionHeaderText(stringResource(Res.string.settings_theme_section_preview))
                SectionSubHeaderText(stringResource(Res.string.settings_theme_preview_subtitle))
                SettingsCardRow {
                    LiveThemePreview(modifier = Modifier.fillMaxWidth())
                }
            }

            // Color Customization (PREMIUM - Disabled for free users)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderText(stringResource(Res.string.settings_theme_section_seed))
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(4.dp))
                        if (!hasCustomTheme) {
                            PremiumBadge()
                        }
                    }
                    SectionSubHeaderText(stringResource(Res.string.settings_theme_seed_subtitle))
                }
                SettingsCardRow {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SeedColorPicker(
                            initialColor = selectedPrimaryColor ?: Primary,
                            onColorChange = { if (hasCustomTheme) viewModel.updatePrimaryColor(it) },
                            enabled = hasCustomTheme,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(16.dp))
                        ColorPalette(
                            selectedColor = selectedPrimaryColor,
                            onColorSelected = if (hasCustomTheme) {
                                { viewModel.updatePrimaryColor(it) }
                            } else {
                                { /* Disabled */ }
                            },
                            enabled = hasCustomTheme,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                SectionHeaderText(stringResource(Res.string.settings_theme_section_palette))
                SectionSubHeaderText(
                    stringResource(Res.string.settings_theme_palette_subtitle)
                )
                SettingsCardRow {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreferences.AVAILABLE_PALETTE_STYLES.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { style ->
                                    PaletteStyleItem(
                                        name = style,
                                        description = getPaletteStyleDescription(style),
                                        isSelected = selectedPaletteStyle == style,
                                        onClick = if (hasCustomTheme) {
                                            { viewModel.updatePaletteStyle(style) }
                                        } else {
                                            { /* Disabled */ }
                                        },
                                        enabled = hasCustomTheme,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                // // Fill remaining space if odd number of items in last row
                                // if (rowItems.size < 2) {
                                //     Spacer(Modifier.weight(1f))
                                // }
                            }
                        }
                    }
                }
            }

            // Widget Appearance Customization (Show all controls, disable for non-premium)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderText(stringResource(Res.string.settings_theme_section_widget))
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(4.dp))
                        if (!hasWidgetCustomization) {
                            PremiumBadge()
                        }
                    }
                    SectionSubHeaderText(stringResource(Res.string.settings_theme_widget_subtitle))
                }
            }

            // Widget Theme Source Selection (Android only - iOS doesn't support Material 3 dynamic colors)
            if (getPlatform().type.isAndroid) {
                item {
                    SettingsCardRow {
                        val widgetThemeSource by viewModel.widgetThemeSource.collectAsStateWithLifecycle()
                        WidgetThemeSourceSelector(
                            selectedSource = widgetThemeSource,
                            onSourceSelected = {
                                if (hasCustomTheme) viewModel.updateWidgetThemeSource(
                                    it
                                )
                            },
                            enabled = hasWidgetCustomization,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Widget Background Transparency (Android only - iOS WidgetKit controls background)
            if (getPlatform().type.isAndroid) {
                item {
                    val widgetBackgroundAlpha by viewModel.widgetBackgroundAlpha.collectAsStateWithLifecycle()
                    SettingsCardRow {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(Res.string.settings_theme_widget_transparency_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (hasWidgetCustomization) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    // i18n-ignore: number with a unit, no words
                                    "${(widgetBackgroundAlpha * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (hasWidgetCustomization) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                stringResource(Res.string.settings_theme_widget_transparency_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasWidgetCustomization) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = widgetBackgroundAlpha,
                                onValueChange = {
                                    if (hasWidgetCustomization) viewModel.updateWidgetBackgroundAlpha(
                                        it
                                    )
                                },
                                valueRange = 0f..1f,
                                enabled = hasWidgetCustomization,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Widget Corner Radius
                item {
                    val widgetCornerRadius by viewModel.widgetCornerRadius.collectAsStateWithLifecycle()
                    SettingsCardRow {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(Res.string.settings_theme_widget_radius_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (hasWidgetCustomization) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    // i18n-ignore: number with a unit, no words
                                    "${widgetCornerRadius}dp",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (hasWidgetCustomization) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                stringResource(Res.string.settings_theme_widget_radius_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasWidgetCustomization) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = widgetCornerRadius.toFloat(),
                                onValueChange = {
                                    if (hasWidgetCustomization) {
                                        // Round to nearest multiple of 4
                                        val roundedValue = ((it / 4f).toInt() * 4).coerceIn(0, 40)
                                        viewModel.updateWidgetCornerRadius(roundedValue)
                                    }
                                },
                                valueRange = 0f..40f,
                                steps = 9, // 0, 4, 8, 12, 16, 20, 24, 28, 32, 36, 40 = 11 positions, so 9 steps between them
                                enabled = hasWidgetCustomization,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Apply to Widgets Button (Android only - iOS WidgetKit controls appearance)
            if (getPlatform().type.isAndroid) {
                item {
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasUnappliedWidgetChanges && hasWidgetCustomization) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            if (hasWidgetCustomization) Icons.Default.Palette else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (hasUnappliedWidgetChanges && hasWidgetCustomization) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            },
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (hasWidgetCustomization) {
                                stringResource(Res.string.settings_theme_widget_changes_title)
                            } else {
                                stringResource(Res.string.common_premium_feature)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (hasWidgetCustomization) {
                                if (hasUnappliedWidgetChanges) {
                                    stringResource(Res.string.settings_theme_widget_changes_pending)
                                } else {
                                    stringResource(Res.string.settings_theme_widget_changes_applied)
                                }
                            } else {
                                stringResource(Res.string.settings_theme_widget_locked_body)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (hasWidgetCustomization) {
                                    viewModel.applyWidgetChanges()
                                } else {
                                    navController.navigate(SupportUs(PaywallSource.THEME_WIDGET_APPLY.value))
                                }
                            },
                            enabled = if (hasWidgetCustomization) hasUnappliedWidgetChanges else true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                if (hasWidgetCustomization) Icons.Default.Check else Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (hasWidgetCustomization) {
                                    if (hasUnappliedWidgetChanges) {
                                        stringResource(Res.string.settings_theme_widget_apply)
                                    } else {
                                        stringResource(Res.string.settings_theme_widget_applied)
                                    }
                                } else {
                                    stringResource(Res.string.common_upgrade_to_premium)
                                }
                            )
                        }
                    }
                }
            }
            } // end isAndroid gate for widget customization controls

            // Reset Button (Show for all, but disable for non-premium)
            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        if (hasCustomTheme) {
                            viewModel.resetToDefaults()
                        } else {
                            navController.navigate(SupportUs(PaywallSource.THEME_RESET.value))
                        }
                    },
                    enabled = hasCustomTheme,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    if (!hasCustomTheme) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (hasCustomTheme) stringResource(Res.string.settings_theme_reset) else stringResource(Res.string.settings_theme_reset_premium))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSettingRow(
    selected: ThemeOption,
    onSelected: (ThemeOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = stringResource(selected.label),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.settings_theme_tab_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        AdCoveringExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            ThemeOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PremiumFeaturePrompt(
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Palette,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(Res.string.common_premium_feature),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.settings_theme_unlock_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onUpgradeClick) {
            Text(stringResource(Res.string.common_upgrade_to_premium))
        }
    }
}

@Composable
private fun ColorPalette(
    selectedColor: Color?,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = listOf(
        Primary,
        Color(0xFFE91E63), // Pink
        Color(0xFF9C27B0), // Purple
        Color(0xFF673AB7), // Deep Purple
        Color(0xFF3F51B5), // Indigo
        Color(0xFF2196F3), // Blue
        Color(0xFF00BCD4), // Cyan
        Color(0xFF009688), // Teal
        Color(0xFF4CAF50), // Green
        Color(0xFF8BC34A), // Light Green
        Color(0xFFCDDC39), // Lime
        Color(0xFFFFEB3B), // Yellow
        Color(0xFFFFC107), // Amber
        Color(0xFFFF9800), // Orange
        Color(0xFFFF5722), // Deep Orange
        Color(0xFFF44336), // Red
    )

    Column(modifier = modifier) {
        colors.chunked(8).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { color ->
                    ColorCircle(
                        color = color,
                        isSelected = selectedColor == color,
                        onClick = { onColorSelected(color) },
                        modifier = Modifier.weight(1f),
                        enabled = enabled
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Renders three swatches showing the current MaterialTheme's primary, secondary, and
 * tertiary colors. Updates live as the user changes the primary color or palette style,
 * because `SpaceLaunchNowTheme` collects those preferences from a Flow and rebuilds
 * `MaterialTheme.colorScheme` reactively.
 */
@Composable
private fun LiveThemePreview(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier.padding(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeRoleSwatch(label = stringResource(Res.string.settings_theme_role_primary), color = cs.primary, modifier = Modifier.weight(1f))
            ThemeRoleSwatch(label = stringResource(Res.string.settings_theme_role_secondary), color = cs.secondary, modifier = Modifier.weight(1f))
            ThemeRoleSwatch(label = stringResource(Res.string.settings_theme_role_tertiary), color = cs.tertiary, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ThemeRoleSwatch(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Rectangular saturation x value plane + hue slider + hex readout, modelled after
 * the standard Material seed-colour picker UI. Built on Compose Canvas (no extra
 * dependency, fully commonMain). Updates [onColorChange] every time the user
 * touches or drags the SV plane or hue track. When [enabled] is false the controls
 * stop responding to touch and the current colour renders dimmed.
 */
@Composable
private fun SeedColorPicker(
    initialColor: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    // hue/saturation/value are read only inside draw lambdas, the hex readout and
    // effects, never in this body, so a drag frame does not recompose the picker.
    val initial = remember { initialColor.toHsv() }
    var hue by remember { mutableStateOf(initial.h) }
    var saturation by remember { mutableStateOf(initial.s) }
    var value by remember { mutableStateOf(initial.v) }
    var isDragging by remember { mutableStateOf(false) }
    var userTouched by remember { mutableStateOf(false) }

    // Follow colour changes from outside (saved colour after open, palette tap,
    // Reset). Skipped when the colour is what the picker itself committed.
    LaunchedEffect(initialColor) {
        if (shouldResyncSeedColor(initialColor, hue, saturation, value, isDragging)) {
            val hsv = initialColor.toHsv()
            hue = hsv.h
            saturation = hsv.s
            value = hsv.v
        }
    }

    // Commit only on pointer release. During a drag the gesture handlers update
    // local hue/saturation/value (cheap), but we never push the color up to the
    // ViewModel/DataStore/MaterialTheme until the user lifts their finger —
    // otherwise every drag frame triggers a full app-wide theme rebuild and
    // recomposes the whole screen, which causes the flicker.
    LaunchedEffect(isDragging) {
        if (userTouched && !isDragging) onColorChange(Color.hsv(hue, saturation, value))
    }

    val contentAlpha = if (enabled) 1f else 0.4f
    Column(modifier = modifier.alpha(contentAlpha)) {
        SatValPlane(
            hue = { hue },
            saturation = { saturation },
            value = { value },
            enabled = enabled,
            onDragStart = {
                isDragging = true
                userTouched = true
            },
            onChange = { s, v ->
                saturation = s
                value = v
            },
            onDragEnd = { isDragging = false },
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        )

        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(Res.string.settings_theme_hue),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        HueSlider(
            hue = { hue },
            enabled = enabled,
            onDragStart = {
                isDragging = true
                userTouched = true
            },
            onHueChange = { hue = it },
            onDragEnd = { isDragging = false },
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )

        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(Res.string.settings_theme_hex),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        HexReadout(color = { Color.hsv(hue, saturation, value) })
    }
}

/** Reads the colour itself, so only this small composable recomposes while dragging. */
@Composable
private fun HexReadout(color: () -> Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = color().toHexString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

/**
 * Decides whether the picker should reset its hue/saturation/value from [initialColor].
 * True when the user is not dragging and [initialColor] differs from the colour the
 * picker already shows by more than one 8-bit step per channel (saved values are
 * quantised). A colour the picker committed itself matches, so hue is not reset
 * when saturation or value is 0.
 */
internal fun shouldResyncSeedColor(
    initialColor: Color,
    hue: Float,
    saturation: Float,
    value: Float,
    isDragging: Boolean
): Boolean {
    if (isDragging) return false
    val shown = Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    val tolerance = 1f / 255f + 1e-4f
    return abs(initialColor.red - shown.red) > tolerance ||
        abs(initialColor.green - shown.green) > tolerance ||
        abs(initialColor.blue - shown.blue) > tolerance
}

@Composable
private fun SatValPlane(
    hue: () -> Float,
    saturation: () -> Float,
    value: () -> Float,
    onChange: (sat: Float, value: Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            currentOnDragStart()
                            try {
                                fun update(pos: Offset) {
                                    val s = (pos.x / size.width).coerceIn(0f, 1f)
                                    val v = (1f - pos.y / size.height).coerceIn(0f, 1f)
                                    currentOnChange(s, v)
                                }
                                update(down.position)
                                drag(down.id) { change ->
                                    update(change.position)
                                    change.consume()
                                }
                            } finally {
                                currentOnDragEnd()
                            }
                        }
                    }
                } else Modifier
            )
    ) {
        val pureHue = Color.hsv(hue(), 1f, 1f)
        val saturation = saturation()
        val value = value()
        // White-to-pure-hue horizontal gradient (saturation 0 → 1 at value=1)
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.White, pureHue)),
            size = Size(size.width, size.height)
        )
        // Transparent-to-black vertical overlay (value 1 → 0)
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
            size = Size(size.width, size.height)
        )
        // Indicator
        val ix = saturation * size.width
        val iy = (1f - value) * size.height
        val ringRadius = 10.dp.toPx()
        drawCircle(
            color = Color.White,
            radius = ringRadius,
            center = Offset(ix, iy),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.5f),
            radius = ringRadius,
            center = Offset(ix, iy),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun HueSlider(
    hue: () -> Float,
    onHueChange: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val hueColors = remember {
        listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { Color.hsv(it, 1f, 1f) }
    }
    val currentOnHueChange by rememberUpdatedState(onHueChange)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    Canvas(
        modifier = modifier.then(
            if (enabled) {
                Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        currentOnDragStart()
                        try {
                            fun update(pos: Offset) {
                                val frac = (pos.x / size.width).coerceIn(0f, 1f)
                                currentOnHueChange(frac * 360f)
                            }
                            update(down.position)
                            drag(down.id) { change ->
                                update(change.position)
                                change.consume()
                            }
                        } finally {
                            currentOnDragEnd()
                        }
                    }
                }
            } else Modifier
        )
    ) {
        val hue = hue()
        val trackHeight = size.height * 0.5f
        val trackTop = (size.height - trackHeight) / 2f
        val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        drawRoundRect(
            brush = Brush.horizontalGradient(hueColors),
            topLeft = Offset(0f, trackTop),
            size = Size(size.width, trackHeight),
            cornerRadius = corner
        )
        // Thumb
        val thumbX = ((hue / 360f) * size.width).coerceIn(size.height / 2f, size.width - size.height / 2f)
        val thumbY = size.height / 2f
        val thumbRadius = size.height / 2f
        drawCircle(
            color = Color.hsv(hue, 1f, 1f),
            radius = thumbRadius,
            center = Offset(thumbX, thumbY)
        )
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(thumbX, thumbY),
            style = Stroke(width = 3.dp.toPx())
        )
    }
}

internal data class Hsv(val h: Float, val s: Float, val v: Float)

internal fun Color.toHsv(): Hsv {
    val r = red
    val g = green
    val b = blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val v = max
    val s = if (max == 0f) 0f else delta / max
    var h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    if (h < 0f) h += 360f
    return Hsv(h, s, v)
}

private fun Color.toHexString(): String {
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return "#" + r.toHex2() + g.toHex2() + b.toHex2()
}

private fun Int.toHex2(): String = toString(16).padStart(2, '0').uppercase()

@Composable
private fun ColorCircle(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color.copy(alpha = if (enabled) 1f else 0.4f))
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f),
                shape = CircleShape
            )
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = stringResource(Res.string.settings_theme_selected),
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun PaletteStyleItem(
    name: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (enabled) 1f else 0.4f)
            else
                MaterialTheme.colorScheme.surface.copy(alpha = if (enabled) 1f else 0.6f)
        ),
        border = if (isSelected)
            BorderStroke(
                2.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.4f)
            )
        else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            val titleTextColor = if (enabled) {
                if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            }

            val secondaryTextColor = if (enabled) {
                if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryFixedVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = titleTextColor,
                    maxLines = 1
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
            }
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(Res.string.settings_theme_selected),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun getPaletteStyleDescription(style: String): String = when (style) {
    "TonalSpot" -> stringResource(Res.string.settings_theme_palette_tonal_spot)
    "Neutral" -> stringResource(Res.string.settings_theme_palette_neutral)
    "Vibrant" -> stringResource(Res.string.settings_theme_palette_vibrant)
    "Expressive" -> stringResource(Res.string.settings_theme_palette_expressive)
    "Rainbow" -> stringResource(Res.string.settings_theme_palette_rainbow)
    "FruitSalad" -> stringResource(Res.string.settings_theme_palette_fruit_salad)
    "Monochrome" -> stringResource(Res.string.settings_theme_palette_monochrome)
    "Fidelity" -> stringResource(Res.string.settings_theme_palette_fidelity)
    "Content" -> stringResource(Res.string.settings_theme_palette_content)
    "SchemeContent" -> stringResource(Res.string.settings_theme_palette_scheme_content)
    else -> stringResource(Res.string.settings_theme_palette_custom)
}

class ThemeCustomizationViewModel(
    private val themePreferences: ThemePreferences,
    private val appPreferences: AppPreferences,
    private val widgetPreferences: WidgetPreferences,
    private val subscriptionRepository: SubscriptionRepository,
    val temporaryPremiumAccess: TemporaryPremiumAccess,
    private val analyticsManager: AnalyticsManager
) : ViewModel() {
    private val log = logger()

    private val _hasCustomTheme = MutableStateFlow(false)
    val hasCustomTheme: StateFlow<Boolean> = _hasCustomTheme.asStateFlow()

    private val _hasWidgetCustomization = MutableStateFlow(false)
    val hasWidgetCustomization: StateFlow<Boolean> = _hasWidgetCustomization.asStateFlow()

    private val _hasPermanentPremium = MutableStateFlow(false)
    val hasPermanentPremium: StateFlow<Boolean> = _hasPermanentPremium.asStateFlow()

    private val _selectedTheme = MutableStateFlow(ThemeOption.System)
    val selectedTheme: StateFlow<ThemeOption> = _selectedTheme.asStateFlow()

    private val _selectedPrimaryColor = MutableStateFlow<Color?>(null)
    val selectedPrimaryColor: StateFlow<Color?> = _selectedPrimaryColor.asStateFlow()

    private val _selectedPaletteStyle = MutableStateFlow<String?>(null)
    val selectedPaletteStyle: StateFlow<String?> = _selectedPaletteStyle.asStateFlow()

    private val _applyToWidgets = MutableStateFlow(false)
    val applyToWidgets: StateFlow<Boolean> = _applyToWidgets.asStateFlow()

    // Widget appearance preferences
    private val _widgetThemeSource = MutableStateFlow(WidgetThemeSource.FOLLOW_APP_THEME)
    val widgetThemeSource: StateFlow<WidgetThemeSource> = _widgetThemeSource.asStateFlow()

    private val _widgetBackgroundAlpha = MutableStateFlow(0.95f)
    val widgetBackgroundAlpha: StateFlow<Float> = _widgetBackgroundAlpha.asStateFlow()

    private val _widgetCornerRadius = MutableStateFlow(16)
    val widgetCornerRadius: StateFlow<Int> = _widgetCornerRadius.asStateFlow()

    // Track unapplied widget changes
    private val _hasUnappliedWidgetChanges = MutableStateFlow(false)
    val hasUnappliedWidgetChanges: StateFlow<Boolean> = _hasUnappliedWidgetChanges.asStateFlow()

    // Event counter to trigger widget updates (increments each time apply is clicked)
    private val _widgetApplyTrigger = MutableStateFlow(0)
    val widgetApplyTrigger: StateFlow<Int> = _widgetApplyTrigger.asStateFlow()

    // Last applied values to track changes
    private var lastAppliedThemeSource: WidgetThemeSource? = null
    private var lastAppliedAlpha: Float? = null
    private var lastAppliedRadius: Int? = null

    init {
        viewModelScope.launch {
            // Combine subscription state and temporary access changes
            kotlinx.coroutines.flow.combine(
                subscriptionRepository.state,
                temporaryPremiumAccess.accessChangeTrigger
            ) { subscriptionState, _ ->
                val isPremium = subscriptionState.isSubscribed && !subscriptionState.isExpired()
                // IMPORTANT: Call subscriptionRepository.hasFeature() instead of state.hasFeature()
                // This ensures widget access cache gets updated properly and includes temporary access
                val hasCustomTheme = subscriptionRepository.hasFeature(PremiumFeature.CUSTOM_THEMES)
                val hasWidgetCustomization =
                    subscriptionRepository.hasFeature(PremiumFeature.ADVANCED_WIDGETS)
                log.d { "State changed - isSubscribed=${subscriptionState.isSubscribed}, isExpired=${subscriptionState.isExpired()}, isPremium=$isPremium, hasCustomTheme=$hasCustomTheme, hasWidgetCustomization=$hasWidgetCustomization" }
                _hasCustomTheme.value = hasCustomTheme
                _hasWidgetCustomization.value = hasWidgetCustomization
                _hasPermanentPremium.value =
                    isPremium  // Set permanent premium status based on subscription
            }.collect { }
        }

        viewModelScope.launch {
            // Load theme selection
            appPreferences.themeFlow.collect { theme ->
                _selectedTheme.value = theme
            }
        }

        viewModelScope.launch {
            // Load saved preferences
            themePreferences.customPrimaryColorFlow.collect { color ->
                _selectedPrimaryColor.value = color?.let { Color(it.toULong()) }
            }
        }

        viewModelScope.launch {
            themePreferences.paletteStyleFlow.collect { style ->
                _selectedPaletteStyle.value = style
            }
        }

        viewModelScope.launch {
            themePreferences.applyToWidgetsFlow.collect { apply ->
                _applyToWidgets.value = apply
            }
        }

        // Load widget preferences ONCE on init, don't continuously collect
        // This prevents DataStore updates from overwriting local state while user is editing
        viewModelScope.launch {
            val source = widgetPreferences.widgetThemeSourceFlow.first()
            _widgetThemeSource.value = source
            lastAppliedThemeSource = source
        }

        viewModelScope.launch {
            val alpha = widgetPreferences.widgetBackgroundAlphaFlow.first()
            _widgetBackgroundAlpha.value = alpha
            lastAppliedAlpha = alpha
        }

        viewModelScope.launch {
            val radius = widgetPreferences.widgetCornerRadiusFlow.first()
            _widgetCornerRadius.value = radius
            lastAppliedRadius = radius
        }
    }

    fun checkForUnappliedChanges() {
        val hasChanges =
            _widgetThemeSource.value != lastAppliedThemeSource ||
                    _widgetBackgroundAlpha.value != lastAppliedAlpha ||
                    _widgetCornerRadius.value != lastAppliedRadius

        if (_hasUnappliedWidgetChanges.value != hasChanges) {
            log.d { "checkForUnappliedChanges() - changing from ${_hasUnappliedWidgetChanges.value} to $hasChanges" }
        }

        _hasUnappliedWidgetChanges.value = hasChanges
    }

    fun updateTheme(theme: ThemeOption) {
        viewModelScope.launch {
            _selectedTheme.value = theme
            appPreferences.updateTheme(theme)
            analyticsManager.track(AnalyticsEvent.ThemeChanged(theme = theme.name))
        }
    }

    fun updatePrimaryColor(color: Color) {
        viewModelScope.launch {
            _selectedPrimaryColor.value = color
            themePreferences.updateCustomPrimaryColor(color)
        }
    }

    fun updatePaletteStyle(style: String) {
        viewModelScope.launch {
            _selectedPaletteStyle.value = style
            themePreferences.updatePaletteStyle(style)
        }
    }

    fun updateWidgetThemeSource(source: WidgetThemeSource) {
        _widgetThemeSource.value = source
        checkForUnappliedChanges()
    }

    fun updateWidgetBackgroundAlpha(alpha: Float) {
        _widgetBackgroundAlpha.value = alpha
        checkForUnappliedChanges()
    }

    fun updateWidgetCornerRadius(radius: Int) {
        _widgetCornerRadius.value = radius
        checkForUnappliedChanges()
    }

    fun applyWidgetChanges() {
        viewModelScope.launch {
            log.d { "applyWidgetChanges() called - Theme Source: ${_widgetThemeSource.value}, Alpha: ${_widgetBackgroundAlpha.value}, Radius: ${_widgetCornerRadius.value}" }

            try {
                // Save to DataStore - these are suspend functions, so they execute sequentially
                // and this coroutine waits for each to complete before continuing
                log.v { "Writing theme source to DataStore..." }
                widgetPreferences.updateWidgetThemeSource(_widgetThemeSource.value)
                log.v { "Theme source written" }

                log.v { "Writing background alpha to DataStore..." }
                widgetPreferences.updateWidgetBackgroundAlpha(_widgetBackgroundAlpha.value)
                log.v { "Background alpha written" }

                log.v { "Writing corner radius to DataStore..." }
                widgetPreferences.updateWidgetCornerRadius(_widgetCornerRadius.value)
                log.v { "Corner radius written" }

                log.i { "All DataStore writes completed successfully" }

                // Update last applied values AFTER DataStore writes complete
                lastAppliedThemeSource = _widgetThemeSource.value
                lastAppliedAlpha = _widgetBackgroundAlpha.value
                lastAppliedRadius = _widgetCornerRadius.value

                log.v { "Updated last applied values" }

                // Clear unapplied changes flag
                log.v { "Setting hasUnappliedWidgetChanges = false" }
                _hasUnappliedWidgetChanges.value = false

                // Trigger widget update by incrementing counter
                // This happens AFTER all DataStore writes are confirmed complete
                val newTriggerValue = _widgetApplyTrigger.value + 1
                log.d { "Incrementing widget apply trigger: ${_widgetApplyTrigger.value} -> $newTriggerValue" }
                _widgetApplyTrigger.value = newTriggerValue
                log.i { "Widget apply trigger emitted successfully" }
            } catch (e: Exception) {
                log.e(e) { "ERROR in applyWidgetChanges(): ${e.message}" }
                e.printStackTrace()
                // Reset unapplied changes flag even on error to prevent stuck state
                _hasUnappliedWidgetChanges.value = false
            }
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            themePreferences.resetToDefaults()
            widgetPreferences.resetToDefaults()
            _selectedPrimaryColor.value = null
            _selectedPaletteStyle.value = null
        }
    }
}

@Composable
private fun WidgetThemeSourceSelector(
    selectedSource: WidgetThemeSource,
    onSourceSelected: (WidgetThemeSource) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Follow App Theme
        ThemeSourceOption(
            title = stringResource(Res.string.settings_theme_widget_follow_app_title),
            description = stringResource(Res.string.settings_theme_widget_follow_app_subtitle),
            icon = "🎨",
            isSelected = selectedSource == WidgetThemeSource.FOLLOW_APP_THEME,
            onClick = { onSourceSelected(WidgetThemeSource.FOLLOW_APP_THEME) },
            enabled = enabled
        )

        Spacer(Modifier.height(8.dp))

        // Follow System Theme
        ThemeSourceOption(
            title = stringResource(Res.string.settings_theme_widget_follow_system_title),
            description = stringResource(Res.string.settings_theme_widget_follow_system_subtitle),
            icon = "⚙️",
            isSelected = selectedSource == WidgetThemeSource.FOLLOW_SYSTEM,
            onClick = { onSourceSelected(WidgetThemeSource.FOLLOW_SYSTEM) },
            enabled = enabled
        )

        Spacer(Modifier.height(8.dp))

        // Dynamic Colors (Material You)
        ThemeSourceOption(
            title = stringResource(Res.string.settings_theme_widget_dynamic_title),
            description = stringResource(Res.string.settings_theme_widget_dynamic_subtitle),
            icon = "🌈",
            isSelected = selectedSource == WidgetThemeSource.DYNAMIC_COLORS,
            onClick = { onSourceSelected(WidgetThemeSource.DYNAMIC_COLORS) },
            enabled = enabled
        )
    }
}

@Composable
private fun ThemeSourceOption(
    title: String,
    description: String,
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected && enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else if (enabled) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        border = if (isSelected && enabled) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        onClick = { if (enabled) onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Text(
                text = icon,
                style = MaterialTheme.typography.headlineMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                },
                modifier = Modifier.size(40.dp)
            )

            Spacer(Modifier.width(16.dp))

            // Title and Description
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected && enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    }
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected && enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    }
                )
            }

            // Checkmark or Lock
            if (isSelected && enabled) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(Res.string.settings_theme_selected),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            } else if (!enabled) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = stringResource(Res.string.common_premium_feature),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}