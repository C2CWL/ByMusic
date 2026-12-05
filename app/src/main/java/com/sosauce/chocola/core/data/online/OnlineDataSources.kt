package com.sosauce.chocola.core.data.online

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.sosauce.chocola.core.data.plugin.PluginNetwork
import okhttp3.Call
import java.io.IOException

/**
 * Data source stack used by the player:
 *
 * ResolvingDataSource (bymusic-online: → real URL + headers; other URIs untouched)
 *   └ DefaultDataSource (file/content/asset/… handled exactly like before)
 *       └ remote (http/https only): LazyDataSource → CacheDataSource → OkHttpDataSource
 *
 * This is equivalent to ExoPlayer's default for local URIs; only http(s) traffic gains
 * the cache, and the network stack is created only when an http(s) URI is opened.
 */
@OptIn(UnstableApi::class)
object OnlineDataSources {

    private val supportedSchemes = setOf(
        null, "file", "content", "asset", "rawresource", "android.resource", "data", "http", "https",
    )

    fun create(
        context: Context,
        resolver: ResolvingDataSource.Resolver,
        cache: OnlinePlaybackCache,
        callFactory: () -> Call.Factory
    ): DataSource.Factory {
        val remote = DataSource.Factory {
            LazyDataSource { dataSpec ->
                val base = callFactory()
                val media = dataSpec.customData as? PluginNetwork.MediaRequest
                val upstream = if (media == null) base else PluginNetwork.mediaCalls(base, media)
                CacheDataSource.Factory()
                    .setCache(cache.get())
                    .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(upstream))
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                    .createDataSource()
            }
        }
        val guardedResolver = object : ResolvingDataSource.Resolver {
            override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
                val resolved = resolver.resolveDataSpec(dataSpec)
                // DefaultDataSource can open UDP directly, bypassing OkHttp.
                if (resolved.uri.scheme !in supportedSchemes) {
                    throw IOException("Unsupported media URI scheme")
                }
                return resolved
            }

            override fun resolveReportedUri(uri: Uri): Uri = resolver.resolveReportedUri(uri)
        }
        return ResolvingDataSource.Factory(DefaultDataSource.Factory(context, remote), guardedResolver)
    }
}
