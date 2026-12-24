package me.calebjones.spacelaunchnow.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.data.storage.HomeUpgradeRowPreferences
import me.calebjones.spacelaunchnow.ui.viewmodel.HomeUpgradeRowViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.home_upgrade_row_action
import spacelaunchnow_kmp.composeapp.generated.resources.home_upgrade_row_close
import spacelaunchnow_kmp.composeapp.generated.resources.home_upgrade_row_title

/** The row shows for free users only, when the remote flag is on and the user has not closed it. */
internal fun shouldShowHomeUpgradeRow(flagEnabled: Boolean, isPremium: Boolean, dismissed: Boolean): Boolean =
    flagEnabled && !isPremium && !dismissed

/**
 * Quiet inline upgrade row for Home. Opens the paywall through [onClick]; the close button
 * hides it for good (persisted in [HomeUpgradeRowPreferences]). Gets its state from
 * [HomeUpgradeRowViewModel] and draws it with [HomeUpgradeRowContent].
 */
@Composable
fun HomeUpgradeRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<HomeUpgradeRowViewModel>()
    val visible by viewModel.visible.collectAsStateWithLifecycle()
    HomeUpgradeRowContent(
        visible = visible,
        onClick = onClick,
        onDismiss = viewModel::dismiss,
        modifier = modifier,
    )
}

/** The stateless row: draws nothing unless [visible]. */
@Composable
fun HomeUpgradeRowContent(
    visible: Boolean,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.home_upgrade_row_title),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClick) {
                Text(stringResource(Res.string.home_upgrade_row_action))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.home_upgrade_row_close),
                )
            }
        }
    }
}
