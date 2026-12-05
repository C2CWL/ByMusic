package com.sosauce.chocola.core.data.audio

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory

/** Apply after choosing the non-decoder audio pipeline, such as EQ or a custom sink. */
@OptIn(UnstableApi::class)
internal fun <T : DefaultRenderersFactory> T.enableOptionalFfmpegFallback(): T = apply {
    // ON appends the extension behind Android's decoder. PREFER would reverse that order.
    if (OptionalFfmpegDecoder.available) {
        setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        setEnableDecoderFallback(true)
    }
}
