package c2cw.bymusic.core.data.plugin

import okhttp3.Authenticator
import okhttp3.Call
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.Proxy
import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/** Shared by every transport that consumes a plugin-controlled URL. */
object PluginNetwork {
    fun parseUrl(raw: String?): HttpUrl? = parseUrl(raw, allowCleartext = false)

    internal fun parseMediaUrl(raw: String?, fromGetMediaSource: Boolean): HttpUrl? =
        parseUrl(raw, allowCleartext = fromGetMediaSource)

    // Old MusicFree scripts still construct these Tencent URLs with an HTTP scheme.
    // Upgrade before making any request; never retry over HTTP or broaden the cleartext policy.
    internal fun upgradeLegacyQqApi(raw: String): String = upgradeLegacyQqUrl(raw) { host, path ->
        when (host) {
            "u.y.qq.com" -> path == "/cgi-bin/musicu.fcg"
            "c.y.qq.com" -> path == "/lyric/fcgi-bin/fcg_query_lyric_new.fcg" ||
                path == "/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg"
            else -> false
        }
    }

    internal fun upgradeLegacyQqAudio(raw: String): String = upgradeLegacyQqUrl(raw) { host, _ ->
        host.endsWith(".stream.qqmusic.qq.com")
    }

    private inline fun upgradeLegacyQqUrl(raw: String, matches: (String, String) -> Boolean): String {
        if (!raw.startsWith("http://", ignoreCase = true) || raw.length > 8192) return raw
        val uri = try {
            URI(raw)
        } catch (_: URISyntaxException) {
            return raw
        }
        val host = uri.host?.lowercase(java.util.Locale.ROOT) ?: return raw
        if (uri.rawUserInfo != null || uri.port != -1 || !matches(host, uri.rawPath.orEmpty())) {
            return raw
        }
        // Don't decode or rebuild a possibly signed query.
        return "https" + raw.substring(4)
    }

    private fun parseUrl(raw: String?, allowCleartext: Boolean): HttpUrl? {
        if (raw == null || raw.length > 8192) return null
        val uri = try {
            URI(raw)
        } catch (_: URISyntaxException) {
            return null
        }
        // OkHttp normalizes some malformed URLs, so check the original authority first.
        if (uri.host == null || uri.rawUserInfo != null) return null
        if (!uri.scheme.equals("https", ignoreCase = true) && !uri.scheme.equals("http", ignoreCase = true)) return null
        return raw.toHttpUrlOrNull()?.takeIf { isAllowed(it, allowCleartext) }
    }

    // Approved cleartext audio CDNs. The host comes from a trusted source resolver
    // (plugin getMediaSource or a built-in source), never from plugin axios requests.
    // Suffix match only, because the server supplies the host.
    private val CLEARTEXT_MEDIA_CDNS = listOf(
        "music.126.net", // Netease CDN used by the pinned plugin
        "kugou.com", // KuGou's own CDN serves cleartext audio; HTTPS has no matching certificate
    )

    private fun isApprovedCleartextMediaCdn(host: String): Boolean =
        CLEARTEXT_MEDIA_CDNS.any { cdn -> host == cdn || host.endsWith(".$cdn") }

    private fun isAllowed(url: HttpUrl, allowCleartext: Boolean): Boolean =
        (url.isHttps || (allowCleartext && isApprovedCleartextMediaCdn(url.host))) &&
            url.toString().length <= 8192 &&
            url.username.isEmpty() && url.password.isEmpty() && !PluginHttpPolicy.isBlockedHostName(url.host)

    internal fun client(
        base: OkHttpClient,
        protectDns: (Dns) -> Dns = { it },
    ): OkHttpClient = base.newBuilder()
        .dns(protectDns(PublicOnlyDns))
        .proxy(Proxy.NO_PROXY)
        .cookieJar(CookieJar.NO_COOKIES)
        .authenticator(Authenticator.NONE)
        .proxyAuthenticator(Authenticator.NONE)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .apply { interceptors().add(0, Interceptor(::intercept)) }
        .build()

    internal enum class MediaRequest { SOURCE, FALLBACK }

    internal fun mediaCalls(base: Call.Factory, media: MediaRequest): Call.Factory = Call.Factory { request ->
        base.newCall(request.newBuilder().tag(MediaRequest::class.java, media).build())
    }

    /**
     * Old provider gateways can return a web error page with HTTP 200. Reject it before
     * Media3 sniffs (and the playback/download cache saves) non-audio bytes.
     */
    private fun rejectNonAudio(request: Request, response: Response) {
        if (request.method != "GET" || !response.isSuccessful || response.code == 204) return
        val type = response.body?.contentType()
        if (type?.subtype?.lowercase(Locale.ROOT) in setOf("html", "xhtml+xml", "json", "problem+json")) {
            throw OnlineSourceNotAudioException("non_audio_response")
        }
        val range = request.header("Range")
        if (range != null && !range.startsWith("bytes=0-")) return
        val prefix = response.peekBody(128).string().trimStart('\uFEFF', ' ', '\t', '\r', '\n')
            .lowercase(Locale.ROOT)
        if (prefix.startsWith("<!doctype html") || prefix.startsWith("<html") ||
            prefix.startsWith("<head") || prefix.startsWith("<body")
        ) {
            throw OnlineSourceNotAudioException("html_response")
        }
    }

    private val redirectCodes = setOf(301, 302, 303, 307, 308)

    private fun redirectHeaders(request: Request, media: Boolean): Headers {
        val allowed = if (media) mediaRedirectHeaders else transportRedirectHeaders
        val headers = Headers.Builder()
        for (name in allowed) {
            request.header(name)?.let { headers.addUnsafeNonAscii(name, it) }
        }
        return headers.build()
    }

    // Credentials and custom headers stay on their original origin.
    private val transportRedirectHeaders = listOf("Range")
    private val mediaRedirectHeaders = transportRedirectHeaders + listOf("User-Agent", "Referer")

    private fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val media = original.tag(MediaRequest::class.java)
        val redirects = original.tag(PluginRedirects::class.java)
        var request = original.newBuilder()
            .headers(PluginHttpPolicy.sanitizeHeaders(original.headers.toMultimap().mapValues { it.value.last() }))
            .build()
        repeat(6) { hop ->
            if (!isAllowed(request.url, allowCleartext = media == MediaRequest.SOURCE)) {
                throw IOException("请求地址不符合网络访问规则")
            }
            val response = chain.proceed(request)
            val location = response.header("Location")
            if (redirects?.follow == false || response.code !in redirectCodes || location == null) {
                if (media != null) try {
                    rejectNonAudio(request, response)
                } catch (e: IOException) {
                    response.close()
                    throw e
                }
                return response
            }
            response.close()
            if (hop == 5) throw IOException("重定向次数过多")
            val redirect = request.url.resolve(location) ?: throw IOException("重定向地址无效")
            if (media != null && request.url.host == "music.163.com" &&
                request.url.encodedPath == "/song/media/outer/url" &&
                redirect.host == request.url.host && redirect.encodedPath == "/404"
            ) {
                throw OnlineSourceNotAudioException("provider_has_no_stream")
            }
            val target = if (media != null) {
                upgradeLegacyQqAudio(redirect.toString()).toHttpUrlOrNull() ?: redirect
            } else {
                redirect
            }
            val sameOrigin = target.host == request.url.host && target.port == request.url.port &&
                target.scheme == request.url.scheme
            val toGet = (response.code == 303 && request.method != "HEAD") ||
                (response.code in 301..302 && request.method == "POST")
            if (!sameOrigin && !toGet && request.body != null) throw IOException("拒绝跨域转发请求正文")
            request = request.newBuilder().url(target).apply {
                if (!sameOrigin) {
                    headers(redirectHeaders(request, media != null))
                }
                if (toGet) {
                    get()
                    removeHeader("Content-Type")
                    removeHeader("Content-Encoding")
                }
            }.build()
        }
        error("unreachable")
    }
}

internal class OnlineSourceNotAudioException(reason: String) : IOException(reason)

internal data class PluginRedirects(val follow: Boolean)
