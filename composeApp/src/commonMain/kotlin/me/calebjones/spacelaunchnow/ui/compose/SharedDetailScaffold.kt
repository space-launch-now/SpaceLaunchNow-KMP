package me.calebjones.spacelaunchnow.ui.compose

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset
import androidx.compose.ui.util.lerp
import coil3.compose.SubcomposeAsyncImage
import com.valentinilk.shimmer.shimmer
import me.calebjones.spacelaunchnow.ui.layout.phone.LocalNavAnimatedVisibilityScope
import me.calebjones.spacelaunchnow.ui.layout.phone.LocalSharedTransitionScope
import me.calebjones.spacelaunchnow.ui.layout.rememberAdaptiveLayoutState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import me.calebjones.spacelaunchnow.ui.testing.testTagOrNone
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_back
import spacelaunchnow_kmp.composeapp.generated.resources.common_image_placeholder
import org.jetbrains.compose.resources.stringResource

/**
 * CompositionLocal indicating whether the SharedDetailScaffold is in collapsed/tablet mode.
 * When true, content should skip its top spacer since the scaffold handles the header offset.
 */
val LocalDetailScaffoldCollapsed = compositionLocalOf { false }

// Shared Transition Layout Constants (scoped to this file)
private val TitleHeight = 128.dp
private val CompactTitleHeight = 88.dp // For landscape tablets
private val GradientScroll = 180.dp
private val ImageOverlap = 115.dp
private val MinTitleOffset = 64.dp
private val MinImageOffset = 12.dp
private val MaxTitleOffset = ImageOverlap + MinTitleOffset + GradientScroll
private val ExpandedImageSize = 300.dp
private val LargeScreenImageSize = 80.dp
private val CollapsedImageSize = 100.dp
private val HzPadding = 24.dp
private val LargeScreenActionButtonSize = 36.dp
private val ActionsGap = 8.dp
private val ActionsImageGap = 12.dp
private val ActionsReservedWidth = LargeScreenActionButtonSize + ActionsGap


/**
 * Shared detail scaffold with collapsing header for detail screens.
 *
 * IMPORTANT USAGE NOTES:
 * ----------------------
 * Content provided to this scaffold MUST include a top spacer to prevent overlap
 * with the collapsing header, but ONLY when not in collapsed/tablet mode.
 * Use [LocalDetailScaffoldCollapsed] to check:
 *
 * ```kotlin
 * private val TitleHeight = 128.dp  // Define in your view file
 *
 * SharedDetailScaffold(...) {
 *     val isCollapsed = LocalDetailScaffoldCollapsed.current
 *     Column(modifier = Modifier.padding(horizontal = 16.dp)) {
 *         if (!isCollapsed) {
 *             Spacer(Modifier.height(TitleHeight - 28.dp))  // Only on phone
 *         }
 *         // Your content here...
 *     }
 * }
 * ```
 *
 * The 28.dp offset accounts for internal padding/margins in the scaffold.
 *
 * Reference implementations:
 * - RocketDetailView.kt
 * - SpaceStationDetailView.kt
 * - AstronautDetailView.kt
 *
 * @param titleText Main title text displayed in the header
 * @param taglineText Optional subtitle/tagline text
 * @param imageUrl Optional image URL for the header
 * @param logoUrl Optional small logo shown to the left of the title/tagline
 * @param onNavigateBack Callback when back button is pressed
 * @param backgroundColors Optional custom gradient colors for background
 * @param scrollEnabled Whether scrolling is enabled (default: true)
 * @param actions Optional action buttons pinned at the top end of the header, left of the image on
 *   large screens. Null (default) shows nothing and reserves no title space.
 * @param content The scrollable content - MUST include top spacer as noted above
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedDetailScaffold(
    titleText: String,
    taglineText: String?,
    imageUrl: String?,
    logoUrl: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    backgroundColors: List<Color>? = null,
    scrollEnabled: Boolean = true,
    forcePhoneLayout: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    scrollTag: String? = null,
    backTag: String? = null,
    content: @Composable () -> Unit,
) {

    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger && !forcePhoneLayout

    // For tablets, always start collapsed and don't allow expansion
    val forceNoCollapse = isLargeScreen

    val bgColors = backgroundColors ?: listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.surfaceVariant
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        SharedDetailBackground(bgColors, forceNoCollapse)

        val scroll = rememberScrollState(0)

        // For tablets: force collapsed layout, for phones: original collapsing layout
        SharedDetailBody(scroll, scrollEnabled, forceNoCollapse, content, scrollTag)
        SharedDetailTitle(
            titleText,
            taglineText,
            scroll,
            logoUrl = logoUrl,
            forceNoCollapse = forceNoCollapse,
            showBackButton = onNavigateBack != null,
            hasActions = actions != null,
            forcePhoneLayout = forcePhoneLayout
        )
        SharedDetailImage(
            imageUrl,
            scroll,
            forceNoCollapse = forceNoCollapse,
            forcePhoneLayout = forcePhoneLayout
        )
        if (onNavigateBack != null) {
            SharedDetailUp(onNavigateBack, forcePhoneLayout = forcePhoneLayout, backTag = backTag)
        }
        if (actions != null) {
            SharedDetailActions(actions, forcePhoneLayout = forcePhoneLayout)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedDetailBackground(colors: List<Color>, forceNoCollapse: Boolean = false) {
    // forceNoCollapse == true means large screen (tablet/desktop)
    val isLargeScreen = forceNoCollapse

    val infiniteTransition = rememberInfiniteTransition(label = "background")
    val targetOffset = with(LocalDensity.current) { 5000.dp.toPx() }
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = targetOffset,
        animationSpec = infiniteRepeatable(
            tween(300000, easing = LinearEasing),
        ),
        label = "offset",
    )

    // For collapsed layout, use smaller background height
    val backgroundHeight = if (forceNoCollapse) {
        if (isLargeScreen) CompactTitleHeight else TitleHeight
    } else 280.dp

    Spacer(
        modifier = Modifier
            .height(backgroundHeight)
            .fillMaxWidth()
            .blur(40.dp)
            .drawWithCache {
                val brushSize = 1200f
                val brush = Brush.linearGradient(
                    colors = colors,
                    start = Offset(offset, offset),
                    end = Offset(offset + brushSize, offset + brushSize),
                    tileMode = TileMode.Mirror,
                )
                onDrawBehind { drawRect(brush) }
            },
    )

}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedDetailBody(
    scroll: ScrollState,
    scrollEnabled: Boolean,
    forceNoCollapse: Boolean,
    content: @Composable () -> Unit,
    scrollTag: String? = null
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
        ?: throw IllegalStateException("No scope found")
    // forceNoCollapse == true means large screen (tablet/desktop)
    val isLargeScreen = forceNoCollapse

    with(sharedTransitionScope) {
        Column {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(
                        if (forceNoCollapse) {
                            if (isLargeScreen) CompactTitleHeight else TitleHeight
                        } else MinTitleOffset
                    ),
            )

            Column(
                modifier = Modifier
                    .let { if (scrollEnabled) it.verticalScroll(scroll) else it }
                    .testTagOrNone(scrollTag)
            ) {
                // For collapsed layout, skip the gradient and image overlap space
                if (!forceNoCollapse) {
                    Spacer(Modifier.height(GradientScroll))
                    Spacer(Modifier.height(ImageOverlap))
                }
                Surface(
                    Modifier
                        .fillMaxWidth()
                ) {
                    CompositionLocalProvider(LocalDetailScaffoldCollapsed provides forceNoCollapse) {
                        Column {
                            // Common top spacing for collapsed (tablet/desktop) layout
                            Spacer(Modifier.height(24.dp))
                            content()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedDetailTitle(
    title: String,
    tagline: String?,
    scroll: ScrollState,
    logoUrl: String? = null,
    forceNoCollapse: Boolean = false,
    showBackButton: Boolean = true,
    hasActions: Boolean = false,
    forcePhoneLayout: Boolean = false,
) {
    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger && !forcePhoneLayout

    val maxOffset = with(LocalDensity.current) { MaxTitleOffset.toPx() }
    val minOffset = with(LocalDensity.current) { MinTitleOffset.toPx() }
    val collapseRange = with(LocalDensity.current) { (MaxTitleOffset - MinTitleOffset).toPx() }
    val imageMaxSize = with(LocalDensity.current) { ExpandedImageSize.toPx() }
    // Use smaller collapsed size for large screen devices
    val baseCollapsedSize = if (isLargeScreen) LargeScreenImageSize else CollapsedImageSize
    val imageMinSize = with(LocalDensity.current) { baseCollapsedSize.toPx() }
    val horizontalPaddingPx = with(LocalDensity.current) { HzPadding.toPx() }
    val backButtonSpacePx = with(LocalDensity.current) { 48.dp.toPx() }
    val actionsWidth = if (hasActions && isLargeScreen) ActionsReservedWidth else 0.dp
    val imageGapPx = with(LocalDensity.current) { (16.dp + actionsWidth).toPx() }

    // Padding that avoids the collapsed image and back button. It reads the scroll offset
    // in the layout phase, so scrolling does not recompose this composable.
    val scrollAwarePadding = Modifier.layout { measurable, constraints ->
        val collapseFraction =
            if (forceNoCollapse) 1f else (scroll.value / collapseRange).coerceIn(0f, 1f)
        val currentImageSize = lerp(imageMaxSize, imageMinSize, collapseFraction)
        val leftPx = if (forceNoCollapse && isLargeScreen && showBackButton) {
            horizontalPaddingPx + backButtonSpacePx
        } else {
            horizontalPaddingPx
        }.roundToInt()
        val rightPx = if (forceNoCollapse || collapseFraction > 0.5f) {
            horizontalPaddingPx + currentImageSize + imageGapPx
        } else {
            horizontalPaddingPx
        }.roundToInt()
        val horizontal = leftPx + rightPx
        val placeable = measurable.measure(constraints.offset(horizontal = -horizontal))
        layout(constraints.constrainWidth(placeable.width + horizontal), placeable.height) {
            placeable.placeRelative(leftPx, 0)
        }
    }

    Column(
        verticalArrangement = Arrangement.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(
                min = if (forceNoCollapse) {
                    if (isLargeScreen) CompactTitleHeight else TitleHeight
                } else TitleHeight
            )
            .statusBarsPadding()
            .let {
                if (forceNoCollapse) it else it.offset {
                    val offset = (maxOffset - scroll.value).coerceAtLeast(minOffset)
                    IntOffset(x = 0, y = offset.toInt())
                }
            }
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = scrollAwarePadding,
        ) {
            if (!logoUrl.isNullOrBlank()) {
                AgencyLogoBadge(
                    logoUrl = logoUrl,
                    size = if (isLargeScreen) 48.dp else 56.dp
                )
                Spacer(Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.wrapContentWidth(),
                )
                tagline?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedDetailImage(
    imageUrl: String?,
    scroll: ScrollState,
    forceNoCollapse: Boolean = false,
    forcePhoneLayout: Boolean = false,
) {

    val collapseRange = with(LocalDensity.current) { (MaxTitleOffset - MinTitleOffset).toPx() }
    val collapseFractionProvider =
        { if (forceNoCollapse) 1f else (scroll.value / collapseRange).coerceIn(0f, 1f) }

    CollapsingImageLayout(
        collapseFractionProvider = collapseFractionProvider,
        forcePhoneLayout = forcePhoneLayout,
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = HzPadding)
    ) {
        SubcomposeAsyncImage(
            model = imageUrl ?: "",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .clip(CircleShape)
                .border(4.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                .fillMaxSize(),
            loading = {
                // Use shimmer with gradient background matching the header theme
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        )
                        .shimmer(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f)
                    )
                }
            },
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = stringResource(Res.string.common_image_placeholder),
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedDetailUp(upPress: () -> Unit, forcePhoneLayout: Boolean = false, backTag: String? = null) {
    val animatedVisibilityScope = LocalNavAnimatedVisibilityScope.current
        ?: throw IllegalArgumentException("No Scope found")
    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger && !forcePhoneLayout

    with(animatedVisibilityScope) {
        IconButton(
            onClick = upPress,
            modifier = Modifier
                .statusBarsPadding()
                .let {
                    if (isLargeScreen) {
                        // For landscape tablets, position relative to the compact title height
                        it.offset(y = (CompactTitleHeight - LargeScreenActionButtonSize) / 2)
                    } else {
                        it
                    }
                }
                .padding(
                    horizontal = if (isLargeScreen) 12.dp else 16.dp,
                    vertical = if (isLargeScreen) 0.dp else 10.dp
                )
                .size(if (isLargeScreen) LargeScreenActionButtonSize else 48.dp)
                .clip(CircleShape)
                .background(
                    color = if (isLargeScreen)
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                    else
                        Color(0xff121212).copy(alpha = 0.32f),
                    shape = CircleShape
                )
                .testTagOrNone(backTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.common_back),
                tint = if (isLargeScreen)
                    MaterialTheme.colorScheme.onSurface
                else
                    Color.White,
                modifier = Modifier.size(if (isLargeScreen) 20.dp else 24.dp)
            )
        }
    }
}

/**
 * Pins [actions] at the top end of the header. On large screens the row sits left of the collapsed
 * image, vertically centered in the compact header like the back button.
 */
@Composable
private fun SharedDetailActions(
    actions: @Composable RowScope.() -> Unit,
    forcePhoneLayout: Boolean = false,
) {
    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger && !forcePhoneLayout
    // Image sits at the end with HzPadding; keep the buttons clear of it
    val endPadding = if (isLargeScreen) HzPadding + LargeScreenImageSize + ActionsImageGap else 16.dp
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .let {
                if (isLargeScreen) {
                    it.height(CompactTitleHeight)
                } else {
                    it.padding(vertical = 10.dp)
                }
            }
            .padding(end = endPadding),
        horizontalArrangement = Arrangement.spacedBy(ActionsGap, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = actions,
    )
}

@Composable
private fun CollapsingImageLayout(
    collapseFractionProvider: () -> Float,
    forcePhoneLayout: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLargeScreen = rememberAdaptiveLayoutState().isMediumOrLarger && !forcePhoneLayout

    Layout(
        modifier = modifier,
        content = content,
    ) { measurables, constraints ->
        check(measurables.size == 1)

        val collapseFraction = collapseFractionProvider()

        val imageMaxSize = min(ExpandedImageSize.roundToPx(), constraints.maxWidth)
        // Use smaller collapsed size for landscape tablets
        val baseCollapsedSize = if (isLargeScreen) LargeScreenImageSize else CollapsedImageSize
        val imageMinSize = max(baseCollapsedSize.roundToPx(), constraints.minWidth)
        val imageWidth =
            lerp(imageMaxSize.toFloat(), imageMinSize.toFloat(), collapseFraction).roundToInt()
        val imagePlaceable = measurables[0].measure(
            Constraints.fixed(
                imageWidth,
                imageWidth
            )
        )

        val imageY = if (isLargeScreen && collapseFraction == 1f) {
            // For landscape tablets in collapsed state, center the image in the compact title area
            val statusBarHeight = 0 // statusBarsPadding is handled by the parent
            val titleAreaHeight = CompactTitleHeight.roundToPx()
            statusBarHeight + (titleAreaHeight - imageWidth) / 2
        } else {
            lerp(
                MinTitleOffset.roundToPx().toFloat(),
                MinImageOffset.roundToPx().toFloat(),
                collapseFraction
            ).roundToInt()
        }

        val imageX = lerp(
            ((constraints.maxWidth - imageWidth) / 2).toFloat(),
            (constraints.maxWidth - imageWidth).toFloat(),
            collapseFraction,
        ).roundToInt()

        val layoutHeight = if (isLargeScreen && collapseFraction == 1f) {
            CompactTitleHeight.roundToPx()
        } else {
            imageY + imageWidth
        }

        layout(
            width = constraints.maxWidth,
            height = layoutHeight,
        ) {
            imagePlaceable.placeRelative(imageX, imageY)
        }
    }
}
