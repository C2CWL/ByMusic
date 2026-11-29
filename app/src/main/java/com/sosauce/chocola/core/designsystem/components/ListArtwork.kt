package com.sosauce.chocola.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.compose.rememberConstraintsSizeResolver
import coil3.request.ImageRequest

@Composable
internal fun ListArtwork(
    data: Any?,
    contentDescription: String?,
    modifier: Modifier,
    decodeSize: Dp? = null
) {
    val context = LocalContext.current
    val sizeResolver = if (decodeSize == null) rememberConstraintsSizeResolver() else null
    val pixels = decodeSize?.let { with(LocalDensity.current) { it.roundToPx().coerceAtLeast(1) } }
    val request = remember(context, data, pixels, sizeResolver) {
        ImageRequest.Builder(context).data(data).apply {
            if (sizeResolver != null) size(sizeResolver)
            else if (pixels != null) size(pixels, pixels)
        }.build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = if (sizeResolver == null) modifier else modifier.then(sizeResolver),
        contentScale = ContentScale.Crop
    )
}
