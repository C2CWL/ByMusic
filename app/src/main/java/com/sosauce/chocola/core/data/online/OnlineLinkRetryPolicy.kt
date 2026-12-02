package com.sosauce.chocola.core.data.online

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo
import com.sosauce.chocola.core.domain.online.OnlinePlaybackUri

/** Refresh a rejected plugin link inside the existing Media3 load, without seeking or changing queues. */
@OptIn(UnstableApi::class)
internal class OnlineLinkRetryPolicy(
    private val invalidateLink: (placeholder: String, rejectedUrl: String) -> Unit,
) : DefaultLoadErrorHandlingPolicy() {
    private val retryBudget = OnlineLinkRetryBudget()

    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorInfo): Long {
        val load = loadErrorInfo.loadEventInfo
        if (loadErrorInfo.exception is OnlineMediaLoadException && retryBudget.wasUsed(load.loadTaskId)) {
            return C.TIME_UNSET
        }
        val response =
            loadErrorInfo.exception as? InvalidResponseCodeException
                ?: return super.getRetryDelayMsFor(loadErrorInfo)
        val placeholder = load.dataSpec.uri.toString()
        if (!shouldRefreshOnlineLink(placeholder, response.responseCode)) {
            return super.getRetryDelayMsFor(loadErrorInfo)
        }
        // Invalidating even after the last attempt lets a later manual retry start with a fresh link.
        invalidateLink(placeholder, response.dataSpec.uri.toString())
        return if (retryBudget.tryUse(load.loadTaskId)) 0L else C.TIME_UNSET
    }

    override fun onLoadTaskConcluded(loadTaskId: Long) {
        retryBudget.finish(loadTaskId)
    }
}

internal fun shouldRefreshOnlineLink(
    uri: String,
    status: Int,
): Boolean = (status == 401 || status == 403 || status == 410) && OnlinePlaybackUri.parse(uri) != null

internal class OnlineLinkRetryBudget {
    private val retriedLoads = HashSet<Long>()

    fun tryUse(loadId: Long): Boolean = retriedLoads.add(loadId)

    fun wasUsed(loadId: Long): Boolean = loadId in retriedLoads

    fun finish(loadId: Long) {
        retriedLoads.remove(loadId)
    }
}
