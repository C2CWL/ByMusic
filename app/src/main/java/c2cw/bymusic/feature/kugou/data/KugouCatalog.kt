package c2cw.bymusic.feature.kugou.data

import c2cw.bymusic.R
import c2cw.bymusic.core.data.diagnostics.DiagLogger
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.online.OnlineResolveException
import c2cw.bymusic.core.domain.online.OnlineTracks
import c2cw.bymusic.core.domain.online.OnlineUrlPolicy
import c2cw.bymusic.core.domain.online.QualityRequest
import c2cw.bymusic.core.domain.online.QualityTier
import c2cw.bymusic.core.domain.online.tryInOrder
import c2cw.bymusic.core.domain.online.ResolvedMedia
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.security.MessageDigest

internal const val KUGOU_SOURCE = "bymusic.kugou"
private const val FM_SALT = "OIlwieks28dk2k092lksi2UIkp"
private fun digest(value: String) = MessageDigest.getInstance("MD5").digest(value.toByteArray())
private fun md5Hex(value: String) = digest(value).joinToString("") { "%02x".format(it.toInt() and 255) }
private val mid = BigInteger(1, digest("-")).toString()
private val hashPattern = Regex("[0-9a-fA-F]{32}")
private val numberPattern = Regex("[0-9]{1,20}")
private fun JSONObject(vararg fields: Pair<String, Any>): JSONObject = JSONObject(fields.toMap())
internal fun JSONObject.kgText(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
    if (isNull(key)) null else when (val value = opt(key)) {
        is String -> value.trim().takeIf { it.isNotEmpty() }
        is Number -> value.toString()
        else -> null
    }
}

internal enum class KugouShelf(val label: Int) {
    DAILY(R.string.online_daily_recommendations), PERSONAL(R.string.kugou_personal),
    PLAYLISTS(R.string.online_recommended_sheets), NEW(R.string.kugou_new_music),
    CARD_1(R.string.kugou_card_1), CARD_2(R.string.kugou_card_2), CARD_3(R.string.kugou_card_3),
    CARD_4(R.string.kugou_card_4), CARD_5(R.string.kugou_card_5), CARD_6(R.string.kugou_card_6),
    CHARTS(R.string.online_charts), RADIO(R.string.kugou_radio);

    val needsLogin get() = this == DAILY || this == PERSONAL || this in CARD_1..CARD_6
}

internal data class KugouCollection(val id: String, val title: String, val cover: String?, val variant: String)
internal data class KugouShelfContent(val songs: List<CuteTrack> = emptyList(), val collections: List<KugouCollection> = emptyList())

internal class KugouCatalog(private val api: KugouApi, private val account: KugouAccount) {
    private suspend fun request(path: String, query: Map<String, String> = emptyMap(),
        body: JSONObject? = null, router: String? = null, session: KgSession? = null,
        headers: Map<String, String> = emptyMap(), salt: String = LITE_SALT): JSONObject {
        val response = api.call(GATEWAY, path, query, session, if (body == null) "GET" else "POST", body,
            headers + if (router == null) emptyMap() else mapOf("x-router" to router), salt = salt)
        val code = errorCode(response)
        val status = response.optInt("status", -1)
        val stage = when (path) {
            "/v5/url" -> "playback_resolve"
            "/v2/personal_recommend" -> "personal_fm"
            else -> null
        }
        if (stage != null && (code != 0 || (status != 1 && status != 200))) {
            DiagLogger.w("KugouCatalog", "stage=$stage status=$status errorCode=$code")
        }
        if (path == "/v2/personal_recommend" && code == 200103) {
            throw KugouError(R.string.kugou_personal_rejected)
        }
        if (path == "/v5/url" && code == 20028) {
            throw KugouError(R.string.kugou_play_verification)
        }
        requireOk(response, R.string.kugou_load_catalog)
        return response
    }

    suspend fun shelf(category: KugouShelf): KugouShelfContent {
        val session = if (category.needsLogin) account.currentSession() ?: throw KugouError(R.string.kugou_catalog_sign_in) else null
        val user = session?.user ?: "0"
        val seconds = System.currentTimeMillis() / 1000
        val ms = System.currentTimeMillis()
        fun key(time: Long) = md5Hex("3116${LITE_SALT}11440$time")
        val response = when (category) {
            KugouShelf.DAILY -> request("/everyday_song_recommend", body = JSONObject("platform" to "android", "userid" to user),
                router = "everydayrec.service.kugou.com", session = session)
            KugouShelf.PERSONAL -> request("/v2/personal_recommend", body = JSONObject(
                "appid" to 3116, "clienttime" to ms, "mid" to mid, "action" to "start", "recommend_source_locked" to 0,
                "song_pool_id" to 0, "callerid" to 0, "m_type" to 1, "platform" to "android", "area_code" to 1,
                "remain_songcnt" to 0, "clientver" to 11440, "is_overplay" to 0, "mode" to "normal", "userid" to personalFmUserId(user),
                "kguid" to personalFmUserId(user), "token" to requireNotNull(session).token, "fakem" to "ca981cfc583a4c37f28d2d49000013c16a0a",
                "key" to key(ms)), router = "persnfm.service.kugou.com", session = session)
            KugouShelf.PLAYLISTS -> request("/v2/special_recommend", body = JSONObject(
                "appid" to 3116, "mid" to md5Hex("-"), "clientver" to 11440, "platform" to "android", "clienttime" to seconds,
                "userid" to user, "module_id" to 1, "page" to 1, "pagesize" to 30, "key" to key(seconds),
                "special_recommend" to JSONObject("withtag" to 1, "withsong" to 0, "sort" to 1, "ugc" to 1,
                    "is_selected" to 0, "withrecommend" to 1, "area_code" to 1, "categoryid" to 0),
                "req_multi" to 1, "retrun_min" to 5, "return_special_falg" to 1), router = "specialrec.service.kugou.com")
            KugouShelf.NEW -> request("/musicadservice/container/v1/newsong_publish", body = JSONObject(
                "rank_id" to 0, "userid" to user, "page" to 1, "pagesize" to 30, "tags" to JSONArray()))
            KugouShelf.CHARTS -> request("/ocean/v6/rank/list", mapOf("plat" to "2", "withsong" to "0", "parentid" to "0"))
            KugouShelf.RADIO -> fm("/v1/rcmd_list", JSONObject("rcmdsongcount" to 1, "level" to 0, "area_code" to 1,
                "get_tracker" to 1, "uid" to 0))
            else -> {
                val cardId = category.ordinal - KugouShelf.CARD_1.ordinal + 1
                val device = "60f7ebf1f812edbac3c63a7310001701760f"
                request("/singlecardrec.service/v1/single_card_recommend",
                    mapOf("card_id" to "$cardId", "fakem" to device, "area_code" to "1", "platform" to "ios"),
                    JSONObject("appid" to 3116, "clientver" to 11440, "platform" to "android", "clienttime" to ms,
                        "userid" to user, "key" to key(ms), "fakem" to device, "area_code" to 1, "mid" to mid,
                        "uuid" to "-", "client_playlist" to JSONArray(), "u_info" to "a0c35cd40af564444b5584c2754dedec"),
                    session = session)
            }
        }
        val collections = when (category) {
            KugouShelf.CHARTS -> objects(response).mapNotNull { it.collection("rankid", "rankname", "rank_cid") }
            KugouShelf.PLAYLISTS -> objects(response).mapNotNull { it.collection("global_collection_id", "specialname", null) }
            KugouShelf.RADIO -> objects(response).mapNotNull { it.collection("fmid", "fmname", "fmtype") }
            else -> emptyList()
        }.distinctBy { it.id }
        return if (category in listOf(KugouShelf.CHARTS, KugouShelf.PLAYLISTS, KugouShelf.RADIO)) {
            KugouShelfContent(collections = collections)
        } else KugouShelfContent(songs = tracks(response))
    }

    suspend fun collection(kind: KugouShelf, item: KugouCollection): List<CuteTrack> = tracks(when (kind) {
        KugouShelf.CHARTS -> request("/openapi/kmr/v2/rank/audio", body = JSONObject("rank_id" to item.id.toLong(),
            "rank_cid" to (item.variant.toLongOrNull() ?: 0), "area_code" to 1, "type" to 1, "page" to 1,
            "pagesize" to 50, "show_portrait_mv" to 1, "show_type_total" to 1, "filter_original_remarks" to 1),
            headers = mapOf("kg-tid" to "369"))
        KugouShelf.PLAYLISTS -> request("/pubsongs/v2/get_other_list_file_nofilt", mapOf("area_code" to "1",
            "begin_idx" to "0", "plat" to "1", "type" to "1", "mode" to "1", "personal_switch" to "1",
            "pagesize" to "50", "global_collection_id" to item.id))
        KugouShelf.RADIO -> fm("/v1/app_song_list_offset", JSONObject("area_code" to 1, "get_tracker" to 1, "uid" to 0,
            "data" to JSONArray().put(JSONObject("fmid" to item.id, "fmtype" to (item.variant.toIntOrNull() ?: 1),
                "offset" to 0, "size" to 30, "singername" to ""))))
        else -> error("Unsupported KuGou collection category")
    })

    private suspend fun fm(path: String, body: JSONObject): JSONObject {
        val time = System.currentTimeMillis()
        body.put("appid", 1005).put("clienttime", time).put("clientver", 20489)
            .put("key", md5Hex("1005${FM_SALT}20489$time")).put("mid", mid)
        return request(path, mapOf("appid" to "1005", "clientver" to "20489"), body,
            "fm.service.kugou.com", salt = FM_SALT)
    }

    suspend fun search(query: String): List<CuteTrack> = tracks(request("/v3/search/song",
        mapOf("keyword" to query, "page" to "1", "pagesize" to "40", "platform" to "AndroidFilter", "iscorrection" to "1"),
        router = "complexsearch.kugou.com"))

    suspend fun resolve(id: OnlineMediaId, quality: QualityRequest = kugouDefaultQuality()): ResolvedMedia {
        val fields = id.trackId.split(':')
        val hash = fields.firstOrNull()?.takeIf(hashPattern::matches) ?: throw OnlineResolveException("Invalid KuGou track")
        val session = account.currentSession()
        val album = fields.getOrNull(1)?.takeIf(numberPattern::matches) ?: "0"
        val audio = fields.getOrNull(2)?.takeIf(numberPattern::matches) ?: "0"
        val outcome = quality.tryInOrder<String> { tier -> resolveTier(hash, album, audio, session, tier) }
            ?: run {
                DiagLogger.w("KugouCatalog", "stage=playback_resolve result=no_usable_url signedIn=${session != null} tiers=${quality.chain.joinToString(",")}")
                throw KugouError(R.string.kugou_play_no_stream)
            }
        // The URL comes from KuGou's own resolver, so treat it like a trusted getMediaSource
        // result: approved cleartext CDNs stay usable for playback, download and redirects.
        return ResolvedMedia(outcome.value, servedTier = outcome.tier, attempts = outcome.attempts, fromGetMediaSource = true)
    }

    private suspend fun resolveTier(hash: String, album: String, audio: String, session: KgSession?, tier: QualityTier): String? {
        val response = request("/v5/url", mapOf("hash" to hash.lowercase(), "album_id" to album, "album_audio_id" to audio,
            "area_code" to "1", "ssa_flag" to "is_fromtrack", "version" to "11430", "page_id" to "967177915",
            "quality" to tier.kugouQuality(), "behavior" to "play", "pid" to "411", "cmd" to "26", "pidversion" to "3001",
            "IsFreePart" to "0", "ppage_id" to "356753938,823673182,967485191", "cdnBackup" to "1", "module" to "",
            "clientver" to "11430", "key" to md5Hex("${hash.lowercase()}185672dd44712f60bb1736df5a377e823116$mid${session?.user ?: "0"}")),
            router = "trackercdn.kugou.com", session = session)
        val candidates = kugouStreamCandidates(response.toString())
        val url = candidates.firstOrNull { OnlineUrlPolicy.isAllowedMedia(it, fromGetMediaSource = true) } ?: run {
            val https = candidates.count { it.startsWith("https://", ignoreCase = true) }
            val http = candidates.count { it.startsWith("http://", ignoreCase = true) }
            DiagLogger.w("KugouCatalog", "stage=playback_resolve result=no_usable_url tier=${tier.name} signedIn=${session != null} candidates=${candidates.size} https=$https http=$http")
            null
        } ?: return null
        // A tier can answer with a lower-quality file; trust the response only when it is
        // at least the tier we asked for, otherwise let the chain try the next one.
        return url.takeIf { response.toString().kugouServedTierAtLeast(tier) }
    }
}

internal fun personalFmUserId(user: String): Long = user.toLongOrNull()?.takeIf { it > 0 }
    ?: throw KugouError(R.string.kugou_bad_session)

/** KuGou has no quality-discovery endpoint; keep the known-good 128k as the default. */
internal fun kugouDefaultQuality(): QualityRequest = QualityRequest.preferred(QualityTier.LOSSY_128, allowDowngrade = false)

/** KuGou /v5/url quality values; aligned with the tiers used by playback and download. */
internal fun QualityTier.kugouQuality(): String = when (this) {
    QualityTier.LOSSY_LOW -> "64"
    QualityTier.LOSSY_128 -> "128"
    QualityTier.LOSSY_192 -> "192"
    QualityTier.LOSSY_320 -> "320"
    QualityTier.LOSSLESS -> "flac"
    QualityTier.HIRES -> "hires"
    QualityTier.SPATIAL -> "spatial"
}

/** A response may omit quality metadata; in that case keep the requested tier. */
internal fun String.kugouServedTierAtLeast(tier: QualityTier): Boolean {
    val served = kugouServedTier() ?: return true
    return served >= tier
}

/** Reads the tier actually reported by /v5/url, if present. */
internal fun String.kugouServedTier(): QualityTier? {
    val raw = Regex("""(?:quality|bitrate|format)"\s*:\s*"?([0-9a-zA-Z_]+)""").find(this)?.groupValues?.get(1)
        ?: return null
    return when (raw.lowercase()) {
        "64" -> QualityTier.LOSSY_LOW
        "128" -> QualityTier.LOSSY_128
        "192" -> QualityTier.LOSSY_192
        "320" -> QualityTier.LOSSY_320
        "flac", "lossless" -> QualityTier.LOSSLESS
        "hires", "hi_res" -> QualityTier.HIRES
        "spatial" -> QualityTier.SPATIAL
        else -> null
    }
}

internal fun kugouTrack(hash: String?, title: String?, artist: String?, album: String? = null,
    artwork: String? = null, duration: Long = 0, albumId: String? = null, audioId: String? = null): CuteTrack? {
    val normalized = hash?.takeIf(hashPattern::matches)?.lowercase() ?: return null
    val name = title?.takeIf(String::isNotBlank) ?: return null
    val identity = listOf(normalized, albumId?.takeIf(numberPattern::matches) ?: "0", audioId?.takeIf(numberPattern::matches) ?: "0")
    return OnlineTracks.create(OnlineMediaId(KUGOU_SOURCE, identity.joinToString(":")), name, artist.orEmpty(),
        album.orEmpty(), OnlineUrlPolicy.normalizeArtwork(artwork?.replace("{size}", "400")), duration)
}

private fun tracks(root: JSONObject) = objects(root).mapNotNull {
    val file = it.kgText("filename", "FileName", "name")
    kugouTrack(it.kgText("hash", "FileHash", "filehash", "hash_128", "audio_hash"),
        it.kgText("songname", "SongName", "OriSongName", "song_name", "audio_name", "name") ?: file?.substringAfter(" - "),
        it.kgText("singername", "SingerName", "author_name", "singer_name") ?: file?.substringBefore(" - ", ""),
        it.kgText("albumname", "AlbumName", "album_name"), it.kgText("img", "Image", "AlbumImage", "sizable_cover", "album_sizable_cover", "album_img", "cover"),
        it.kgText("timelength", "time_length", "TimeLength")?.toLongOrNull()
            ?: (it.kgText("duration", "Duration")?.toLongOrNull() ?: 0) * 1000L,
        it.kgText("album_id", "AlbumID", "albumid"), it.kgText("album_audio_id", "AlbumAudioID", "Audioid", "audio_id", "MixSongID", "mixsongid"))
}.distinctBy { it.mediaId }.take(100)

private fun JSONObject.collection(idKey: String, titleKey: String, variant: String?): KugouCollection? {
    val id = kgText(idKey, "specialid", "special_id", "listid", "fm_id") ?: return null
    if (id.length > 100 || !id.matches(Regex("[0-9A-Za-z_-]+"))) return null
    if (idKey == "rankid" && id.toLongOrNull() == null) return null
    val title = kgText(titleKey, "rank_name", "special_name", "fm_name", "title", "name") ?: return null
    return KugouCollection(id, title, OnlineUrlPolicy.normalizeArtwork(kgText("imgurl", "img", "sizable_cover", "cover", "banner7url")
        ?.replace("{size}", "400")), variant?.let { kgText(it) }.orEmpty())
}

/** Walks only content containers, not arbitrary user metadata or URL objects. */
private fun objects(root: JSONObject): List<JSONObject> = buildList {
    fun visit(value: Any?, depth: Int) {
        if (depth == 0 || size >= 1200) return
        when (value) {
            is JSONArray -> for (index in 0 until minOf(value.length(), 250)) visit(value.opt(index), depth - 1)
            is JSONObject -> {
                add(value)
                for (key in listOf("data", "info", "lists", "list", "songs", "song_list", "songlist", "items",
                    "special_list", "special_recommend", "recommend_list", "class_list", "fm_list", "ranklist", "ranks", "audio_list",
                    "song", "audio", "base", "children", "files", "file_list", "recommend", "recommend_song_list", "mixin_list")) {
                    visit(value.opt(key), depth - 1)
                }
            }
        }
    }
    visit(root, 8)
}
