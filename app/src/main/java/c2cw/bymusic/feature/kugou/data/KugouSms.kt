package c2cw.bymusic.feature.kugou.data

import android.util.Base64
import c2cw.bymusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val HOST = "https://loginserviceretry.kugou.com"
private const val ROUTER = "login.user.kugou.com"
private const val PUBLIC_KEY = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDECi0Np2UR87scwrvTr72L6oO01rBbbBPriSDFPxr3Z5sy" +
    "ug0O24QyQO8bg27+0+4kBzTBTBOZ/WWU0WryL1JSXRTXLgFVxtzIY41Pe7lPOgsfTCn5kZcvKhYKJesKnn" +
    "JDNr5/abvTGf+rHG3YRwsCHcQ08/q6ifSioBszvb3QiwIDAQAB"

internal fun validMobile(value: String) = value.matches(Regex("1[3-9][0-9]{9}"))
internal fun validSmsCode(value: String) = value.matches(Regex("[0-9]{4,8}"))
private fun validUser(value: String) = value.matches(Regex("[1-9][0-9]{0,29}"))

internal sealed interface SmsResult {
    class LoggedIn(val session: KgSession) : SmsResult
    class SelectAccount(val users: List<String>) : SmsResult
}

internal class KugouSms(private val api: KugouApi) {
    private val random = SecureRandom()
    private val guid = randomHex(16)
    private val mac = randomHex(16)
    private val dev = randomHex(8)

    suspend fun send(mobile: String) = withContext(Dispatchers.IO) {
        if (!validMobile(mobile)) throw KugouError(R.string.kugou_invalid_phone)
        val body = JSONObject().put("businessid", 5).put("mobile", mobile).put("plat", 3)
        val response = api.call(HOST, "/v7/send_mobile_code", emptyMap(), method = "POST",
            body = body, headers = mapOf("x-router" to ROUTER))
        requireOk(response, R.string.kugou_send_code)
    }

    suspend fun login(mobile: String, code: String, user: String?): SmsResult = withContext(Dispatchers.IO) {
        if (!validMobile(mobile) || !validSmsCode(code)) throw KugouError(R.string.kugou_invalid_sms)
        if (user != null && !validUser(user)) throw KugouError(R.string.kugou_bad_session)
        val ts = System.currentTimeMillis()
        val temp = randomHex(8)
        val key = md5(temp)
        val body = JSONObject()
            .put("plat", 1).put("support_multi", 1).put("clienttime_ms", ts)
            .put("mobile", mobile.take(2) + "*****" + mobile.last())
            .put("t1", encrypt("|$ts", "5e4ef500e9597fe004bd09a46d8add98", "04bd09a46d8add98"))
            .put("t2", encrypt("$guid|0f607264fc6318a92b9e13c65db7cd3c|$mac|$dev|$ts",
                "fd14b35e3f81af3817a20ae7adae7020", "17a20ae7adae7020"))
            .put("key", md5("3116${LITE_SALT}11440$ts"))
            .put("pk", rsa(JSONObject().put("clienttime_ms", ts).put("key", temp).toString()))
            .put("params", encrypt(JSONObject().put("mobile", mobile).put("code", code).toString(), key, key.takeLast(16)))
            .put("dfid", "-").put("dev", dev).put("gitversion", "5f0b7c4")
        if (user != null) body.put("userid", user)
        val response = api.call(HOST, "/v7/login_by_verifycode", emptyMap(), method = "POST", body = body,
            headers = mapOf("x-router" to ROUTER, "support-calm" to "1"))
        val root = decode(response, key)
        val nested = decode(response.optJSONObject("data") ?: JSONObject(), key)
        fun error(obj: JSONObject) = obj.optInt("error_code", obj.optInt("errcode", 0))
        if (error(response) == 34175 || error(nested) == 34175) {
            val list = root.optJSONArray("info_list") ?: nested.optJSONArray("info_list")
            val users = (0 until (list?.length() ?: 0)).mapNotNull { i ->
                val account = list?.optJSONObject(i) ?: return@mapNotNull null
                listOf("userid", "userId", "user_id", "id").map { account.optString(it) }.firstOrNull(::validUser)
            }.distinct()
            if (users.isEmpty()) throw KugouError(R.string.kugou_no_account_choices)
            return@withContext SmsResult.SelectAccount(users)
        }
        requireOk(response, R.string.kugou_sms_login)
        SmsResult.LoggedIn(KgSession(root.optString("userid").ifEmpty { nested.optString("userid") },
            root.optString("token").ifEmpty { nested.optString("token") }))
    }

    private fun randomHex(length: Int) = hex(ByteArray(length).apply { random.nextBytes(this) })
    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun md5(text: String) = hex(MessageDigest.getInstance("MD5").digest(text.toByteArray()))
    private fun aes(mode: Int, key: String, iv: String) = Cipher.getInstance("AES/CBC/PKCS5Padding").apply {
        init(mode, SecretKeySpec(key.toByteArray(), "AES"), IvParameterSpec(iv.toByteArray()))
    }
    private fun encrypt(text: String, key: String, iv: String) = hex(aes(Cipher.ENCRYPT_MODE, key, iv).doFinal(text.toByteArray()))

    private fun decode(data: JSONObject, key: String): JSONObject {
        val encoded = data.optString("secu_params")
        if (encoded.isEmpty() || encoded.length % 2 != 0) return data
        val decoded = try {
            val bytes = ByteArray(encoded.length / 2) { encoded.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
            JSONObject(aes(Cipher.DECRYPT_MODE, key, key.takeLast(16)).doFinal(bytes).toString(Charsets.UTF_8))
        } catch (_: IllegalArgumentException) {
            return data
        } catch (_: java.security.GeneralSecurityException) {
            return data
        } catch (_: org.json.JSONException) {
            return data
        }
        val merged = JSONObject(data.toString())
        decoded.keys().forEach { merged.put(it, decoded.get(it)) }
        return merged
    }

    private fun rsa(text: String): String {
        // Protocol compatibility only: the server expects right zero padding inside HTTPS.
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(PUBLIC_KEY, Base64.DEFAULT)))
        val cipher = Cipher.getInstance("RSA/ECB/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        return hex(cipher.doFinal(text.toByteArray().copyOf(128))).uppercase()
    }
}
