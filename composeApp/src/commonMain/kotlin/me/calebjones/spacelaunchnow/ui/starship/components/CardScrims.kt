package me.calebjones.spacelaunchnow.ui.starship.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private fun bottomScrim(alpha: Float) = Brush.verticalGradient(
    colors = listOf(Color.Transparent, Color.Black.copy(alpha = alpha))
)

/** Scrim behind the title of a vehicle grid card. Built once, not on every recomposition. */
internal val VehicleGridCardScrim = bottomScrim(alpha = 0.7f)

/** Scrim behind the title of a vehicle config card. Built once, not on every recomposition. */
internal val VehicleConfigCardScrim = bottomScrim(alpha = 0.8f)
