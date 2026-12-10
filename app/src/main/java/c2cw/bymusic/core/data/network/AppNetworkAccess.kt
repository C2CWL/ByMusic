package c2cw.bymusic.core.data.network

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.work.WorkManager
import c2cw.bymusic.R
import c2cw.bymusic.core.data.datastore.PreferencesKeys
import c2cw.bymusic.core.data.datastore.dataStore
import c2cw.bymusic.core.data.plugin.PluginNetwork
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
        // Preserve explicit choices from earlier versions; otherwise start offline.
        readBlocked = { context.dataStore.data.first()[PreferencesKeys.BLOCK_APP_NETWORK] ?: true },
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
