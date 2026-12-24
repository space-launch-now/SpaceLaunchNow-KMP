package me.calebjones.spacelaunchnow.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter

/**
 * Image for list and grid items: a plain [AsyncImage] with a placeholder drawn behind it.
 *
 * `SubcomposeAsyncImage` opens a subcomposition for every image, which is costly in a list.
 * This composable keeps the same look without it: the image fills [modifier], and the
 * [loading] or [error] slot shows on top of it while the image is not ready, as the
 * subcompose slots did. The slots are plain composables, so they can still animate (shimmer).
 *
 * Give [modifier] a size or bounded constraints; the image loads at the size of the box.
 *
 * @param loading Shown while the image loads (and before the request starts).
 * @param error Shown when the request fails or the model is null. When null, nothing is shown.
 */
@Composable
fun PlaceholderAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    loading: (@Composable BoxScope.() -> Unit)? = null,
    error: (@Composable BoxScope.() -> Unit)? = null,
) {
    var state by remember(model) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }

    // propagateMinConstraints matches SubcomposeAsyncImage: a slot's direct child gets the box
    // size as its minimum size, so `Modifier.size(n)` fills the box as it did in the old slots.
    Box(modifier = modifier, contentAlignment = Alignment.Center, propagateMinConstraints = true) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = contentScale,
            onState = { state = it },
        )
        when (state) {
            is AsyncImagePainter.State.Empty,
            is AsyncImagePainter.State.Loading -> loading?.invoke(this)
            is AsyncImagePainter.State.Error -> error?.invoke(this)
            is AsyncImagePainter.State.Success -> Unit
        }
    }
}
