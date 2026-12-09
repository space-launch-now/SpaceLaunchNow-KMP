package me.calebjones.spacelaunchnow.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.UnitPreference
import me.calebjones.spacelaunchnow.ui.ads.AdCoveringAlertDialog
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_cancel
import spacelaunchnow_kmp.composeapp.generated.resources.common_ok
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_body
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_device
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_device_imperial
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_device_metric
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_imperial
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_imperial_detail
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_metric
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_metric_detail
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_row_device_imperial
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_row_device_metric
import spacelaunchnow_kmp.composeapp.generated.resources.settings_units_title

/** The second line of the Units row in Settings: what the current choice means. */
@Composable
fun unitsRowSubtitle(units: UnitPreference, deviceSystem: MeasurementSystem): String = stringResource(
    when (units) {
        UnitPreference.METRIC -> Res.string.settings_units_metric
        UnitPreference.IMPERIAL -> Res.string.settings_units_imperial
        UnitPreference.DEVICE -> when (deviceSystem) {
            MeasurementSystem.METRIC -> Res.string.settings_units_row_device_metric
            MeasurementSystem.IMPERIAL -> Res.string.settings_units_row_device_imperial
        }
    }
)

/** Device default, Metric or Imperial. [onSelect] runs on OK only. */
@Composable
fun UnitsChoiceDialog(
    selected: UnitPreference,
    deviceSystem: MeasurementSystem,
    onSelect: (UnitPreference) -> Unit,
    onDismiss: () -> Unit
) {
    var pending by remember(selected) { mutableStateOf(selected) }
    AdCoveringAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_units_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(Res.string.settings_units_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Column(Modifier.selectableGroup()) {
                    UnitsOption(
                        title = Res.string.settings_units_device,
                        detail = when (deviceSystem) {
                            MeasurementSystem.METRIC -> Res.string.settings_units_device_metric
                            MeasurementSystem.IMPERIAL -> Res.string.settings_units_device_imperial
                        },
                        selected = pending == UnitPreference.DEVICE,
                        onClick = { pending = UnitPreference.DEVICE }
                    )
                    UnitsOption(
                        title = Res.string.settings_units_metric,
                        detail = Res.string.settings_units_metric_detail,
                        selected = pending == UnitPreference.METRIC,
                        onClick = { pending = UnitPreference.METRIC }
                    )
                    UnitsOption(
                        title = Res.string.settings_units_imperial,
                        detail = Res.string.settings_units_imperial_detail,
                        selected = pending == UnitPreference.IMPERIAL,
                        onClick = { pending = UnitPreference.IMPERIAL }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelect(pending)
                onDismiss()
            }) { Text(stringResource(Res.string.common_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_cancel)) }
        }
    )
}

@Composable
private fun UnitsOption(
    title: StringResource,
    detail: StringResource,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun UnitsChoiceDialogPreviewLight() {
    SpaceLaunchNowPreviewTheme {
        UnitsChoiceDialog(UnitPreference.DEVICE, MeasurementSystem.METRIC, onSelect = {}, onDismiss = {})
    }
}

@Preview
@Composable
private fun UnitsChoiceDialogPreviewDark() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        UnitsChoiceDialog(UnitPreference.IMPERIAL, MeasurementSystem.IMPERIAL, onSelect = {}, onDismiss = {})
    }
}
