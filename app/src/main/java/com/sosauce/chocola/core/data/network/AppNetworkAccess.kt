package com.sosauce.chocola.core.data.network

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.work.WorkManager
import com.sosauce.chocola.R
import com.sosauce.chocola.core.data.datastore.PreferencesKeys
import com.sosauce.chocola.core.data.datastore.dataStore
import com.sosauce.chocola.core.data.plugin.PluginNetwork
import com.sosauce.chocola.core.data.download.OnlineDownloadWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient

internal class AppNetworkAccess(context: Context) {
    private val gate = NetworkGate { context.getString(R.string.app_network_blocked) }
    private val controls = NetworkAccessController(
        gate = gate,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        readBlocked = { context.dataStore.data.first()[PreferencesKeys.BLOCK_APP_NETWORK] ?: false },
        cancelOnlineWork = {
            // Restrict cancellation to online downloads; never cancel local backup or library work.
            runCatching { WorkManager.getInstance(context).cancelAllWorkByTag(OnlineDownloadWorker.TAG) }
        },
        writeBlocked = { blocked ->
            context.dataStore.edit { it[PreferencesKeys.BLOCK_APP_NETWORK] = blocked }
        },
    )

    val status = controls.status

    suspend fun isBlocked(): Boolean = status.first { !it.busy }.blocked

    fun setBlocked(blocked: Boolean) = controls.setBlocked(blocked)

    fun createClient(builder: OkHttpClient.Builder = OkHttpClient.Builder()): OkHttpClient =
        PluginNetwork.client(gate.configure(builder).build(), protectDns = gate::protectDns)
}
