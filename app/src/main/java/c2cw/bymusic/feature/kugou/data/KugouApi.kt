package c2cw.bymusic.feature.kugou.data

import android.util.Base64
import c2cw.bymusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.resume
import c2cw.bymusic.core.data.plugin.PluginRedirects
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.math.BigInteger
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneId

private val JSON = "application/json".toMediaType()
internal fun kugouToday(): String = LocalDate.now(ZoneId.of("Asia/Shanghai")).toString()
internal fun errorCode(data: JSONObject) = data.optInt("error_code", data.optInt("errcode", 0))
private fun ok(data: JSONObject) = data.optInt("status") in listOf(1, 200) && errorCode(data) == 0
internal fun requireOk(data: JSONObject, operation: Int) {
    if (!ok(data)) throw KugouError(R.string.kugou_service_error, listOf(operation, errorCode(data)))
}

private const val WEB = "https://login-user.kugou.com"
internal const val GATEWAY = "https://gateway.kugou.com"
private const val WEB_SALT = "NVPh5oo715z5DIWAeQlhMDsWXXQV4hwt"
internal const val LITE_SALT = "LnT6xpN3khm36zse0QzvmgTZ3waWdRSA"
internal class KugouError(val resource: Int, val args: List<Any> = emptyList()) : Exception()
internal class KgSession(val user: String, val token: String) {
    init {
        if (!user.matches(Regex("[1-9][0-9]{0,29}")) || !token.matches(Regex("[A-Za-z0-9_.+/=-]{1,2048}"))) {
            throw KugouError(R.string.kugou_bad_session)
        }
    }
}
internal class QrTicket(val key: String, val png: ByteArray)

private fun md5(value: String) = MessageDigest.getInstance("MD5").digest(value.toByteArray())
private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
internal fun kugouSignature(query: Map<String, String>, body: String, web: Boolean): String {
    return kugouBinarySignature(query, body.toByteArray(), if (web) WEB_SALT else LITE_SALT)
}

internal fun kugouBinarySignature(query: Map<String, String>, body: ByteArray, salt: String = LITE_SALT): String {
    val hash = MessageDigest.getInstance("MD5")
    hash.update(salt.toByteArray())
    for ((key, value) in query.toSortedMap()) hash.update("$key=$value".toByteArray())
    hash.update(body)
    return hex(hash.digest(salt.toByteArray()))
}

internal class KugouApi(client: OkHttpClient) {
    private val client = client.newBuilder().callTimeout(15, java.util.concurrent.TimeUnit.SECONDS).build()
    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")
        .replace("+", "%20").replace("*", "%2A").replace("%7E", "~")

    internal suspend fun call(host: String, path: String, extra: Map<String, String>,
                     session: KgSession? = null, method: String = "GET",
                     body: JSONObject? = null, headers: Map<String, String> = emptyMap(),
                     pcm: ByteArray? = null, salt: String = if (host == WEB) WEB_SALT else LITE_SALT): JSONObject {
        val dfid = "-"
        val mid = BigInteger(1, md5(dfid)).toString()
        val user = session?.user ?: "0"
        val token = session?.token.orEmpty()
        val query = sortedMapOf("appid" to "3116", "clientver" to "11440", "dfid" to dfid,
            "mid" to mid, "uuid" to hex(md5(dfid + mid)), "userid" to user,
            "clienttime" to (System.currentTimeMillis() / 1000).toString())
        if (token.isNotEmpty()) query["token"] = token
        query.putAll(extra)
        val payload = pcm ?: body?.toString().orEmpty().toByteArray()
        query["signature"] = kugouBinarySignature(query, payload, salt)
        val qs = query.entries.joinToString("&") { "${encode(it.key)}=${encode(it.value)}" }
        val request = Request.Builder().url("$host$path?$qs")
            .tag(PluginRedirects::class.java, PluginRedirects(follow = false))
            .method(method, if (method == "POST") payload.toRequestBody(if (pcm == null) JSON else "application/octet-stream".toMediaType()) else null)
            .header("User-Agent", "Android15-1070-11083-46-0-DiscoveryDRADProtocol-wifi")
            .header("dfid", dfid).header("mid", mid).header("clienttime", query.getValue("clienttime"))
            .header("kg-rc", "1").header("kg-thash", "5d816a0").header("kg-rec", "1")
            .header("kg-rf", "B9EDA08A64250DEFFBCADDEE00F8F25F")
            .header("Cookie", "userid=$user; token=$token; vip_type=0; vip_token=")
            .apply { headers.forEach { (key, value) -> header(key, value) } }.build()
        val json = try {
            execute(request) { response ->
                if (!response.isSuccessful) throw KugouError(R.string.kugou_http_error, listOf(response.code))
                val source = response.body?.source() ?: throw KugouError(R.string.kugou_invalid_response)
                if (source.request(1_048_577L)) throw KugouError(R.string.kugou_invalid_response)
                JSONObject(source.readUtf8())
            }
        } catch (_: IOException) {
            throw KugouError(R.string.kugou_network_error)
        } catch (_: JSONException) {
            throw KugouError(R.string.kugou_invalid_response)
        }
        return json.optJSONObject("data")?.takeIf { ok(json) }?.let { data ->
            data.keys().forEach { key -> json.put(key, data.get(key)) }
            json
        } ?: json
    }

    private suspend fun <T> execute(request: Request, read: (Response) -> T): T =
        suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)
                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching { response.use(read) }
                    continuation.resumeWith(result)
                }
            })
        }

    suspend fun createQr() = withContext(Dispatchers.IO) {
        val data = call(WEB, "/v2/qrcode", mapOf("appid" to "1001", "clientver" to "11040", "type" to "1",
            "plat" to "4", "srcappid" to "2919",
            "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=3116&"))
        requireOk(data, R.string.kugou_get_qr)
        val key = data.optString("qrcode")
        val image = data.optString("qrcode_img")
        if (key.isBlank() || key.length > 512 || !image.startsWith("data:image/png;base64,") || image.length > 200_000) {
            throw KugouError(R.string.kugou_invalid_qr)
        }
        val png = try { Base64.decode(image.substringAfter(','), Base64.DEFAULT) } catch (e: IllegalArgumentException) {
            throw KugouError(R.string.kugou_invalid_qr)
        }
        QrTicket(key, png)
    }

    suspend fun checkQr(ticket: QrTicket): Pair<Int, KgSession?> = withContext(Dispatchers.IO) {
        val data = call(WEB, "/v2/get_userinfo_qrcode", mapOf("plat" to "4", "appid" to "3116",
            "srcappid" to "2919", "qrcode" to ticket.key))
        val status = data.optInt("status", -1)
        when (status) {
            0, 1, 2 -> status to null
            4 -> status to KgSession(data.optString("userid"), data.optString("token"))
            else -> throw KugouError(R.string.kugou_invalid_response)
        }
    }

    suspend fun claim(session: KgSession, date: String): Int = withContext(Dispatchers.IO) {
        val history = call(GATEWAY, "/youth/v1/activity/get_month_vip_record", mapOf("latest_limit" to "100"), session)
        requireOk(history, R.string.kugou_check_rewards)
        val records = history.optJSONArray("list") ?: throw KugouError(R.string.kugou_invalid_response)
        if ((0 until records.length()).any { records.optJSONObject(it)?.optString("day") == date }) {
            return@withContext R.string.kugou_already_claimed
        }
        ensureActive()
        val response = call(GATEWAY, "/youth/v1/recharge/receive_vip_listen_song",
            mapOf("source_id" to "90139", "receive_day" to date), session, "POST")
        requireOk(response, R.string.kugou_claim)
        R.string.kugou_claimed
    }
}
