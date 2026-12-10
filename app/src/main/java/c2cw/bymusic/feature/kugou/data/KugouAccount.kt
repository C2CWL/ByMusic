package c2cw.bymusic.feature.kugou.data

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.datastore.preferences.core.edit
import c2cw.bymusic.R
import c2cw.bymusic.core.data.datastore.PreferencesKeys
import c2cw.bymusic.core.data.datastore.dataStore
import c2cw.bymusic.core.data.network.AppNetworkAccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class KugouNotice(val resource: Int, val args: List<Any> = emptyList())

internal class KugouAccount(
    private val context: Context,
    private val access: AppNetworkAccess,
    private val api: KugouApi,
) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "kugou-session"))
    private val mutex = Mutex()
    private var initialized = false
    private var session: KgSession? = null
    private var claimedDay: String? = null
    private var retryAt = 0L
    private val _sessionState = MutableStateFlow(KugouSessionState())
    val sessionState = _sessionState.asStateFlow()

    // Called under mutex, only after a load/save/logout has succeeded.
    private fun publishSession() {
        _sessionState.value = _sessionState.value.replacedBy(session?.user)
    }
    private val _reward = MutableStateFlow<KugouNotice?>(null)
    val reward = _reward.asStateFlow()
    val auto = context.dataStore.data.map { it[PreferencesKeys.KUGOU_AUTO_CLAIM] ?: false }

    suspend fun setAuto(value: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.KUGOU_AUTO_CLAIM] = value }
    }

    private fun key(create: Boolean): SecretKey {
        val alias = "bymusic-kugou-session"
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (initialized) return@withLock
            if (file.baseFile.exists()) {
                try {
                    val bytes = file.readFully()
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
                    val data = JSONObject(cipher.doFinal(bytes, 12, bytes.size - 12).toString(Charsets.UTF_8))
                    session = KgSession(data.getString("user"), data.getString("token"))
                    publishSession()
                } catch (_: java.io.IOException) {
                    throw KugouError(R.string.kugou_storage_error)
                } catch (_: Exception) {
                    // An invalidated key or malformed encrypted session requires a fresh login.
                    _reward.value = KugouNotice(R.string.kugou_bad_session)
                }
            }
            initialized = true
        }
    }

    suspend fun currentSession(): KgSession? {
        load()
        return mutex.withLock { session }
    }

    suspend fun save(account: KgSession) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key(true)) }
            val data = JSONObject().put("user", account.user).put("token", account.token).toString().toByteArray()
            val bytes = cipher.iv + cipher.doFinal(data)
            val stream = file.startWrite()
            try {
                stream.write(bytes)
                file.finishWrite(stream)
            } catch (exception: Exception) {
                file.failWrite(stream)
                throw exception
            }
            session = account
            initialized = true
            claimedDay = null
            retryAt = 0L
            _reward.value = null
            publishSession()
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        mutex.withLock {
            file.delete()
            if (file.baseFile.exists()) throw KugouError(R.string.kugou_storage_error)
            session = null
            claimedDay = null
            retryAt = 0L
            publishSession()
            _reward.value = null
        }
    }

    suspend fun claim(automatic: Boolean = false) = mutex.withLock {
        val account = session ?: return@withLock
        val date = kugouToday()
        val now = SystemClock.elapsedRealtime()
        if (automatic && (date == claimedDay || now < retryAt || access.isBlocked() || !auto.first())) return@withLock
        if (access.isBlocked()) throw KugouError(R.string.app_network_blocked)
        retryAt = now + 900_000
        val result = api.claim(account, date)
        claimedDay = date
        _reward.value = KugouNotice(result)
    }

    suspend fun runForeground() {
        while (true) {
            try {
                if (auto.first()) {
                    load()
                    claim(automatic = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: KugouError) {
                _reward.value = KugouNotice(e.resource, e.args)
            } catch (_: Exception) {
                _reward.value = KugouNotice(R.string.kugou_storage_error)
            }
            delay(60_000)
        }
    }
}
