package com.sosauce.chocola.core.data.plugin

import com.sosauce.chocola.core.data.plugin.MusicFreeItems.string
import com.sosauce.chocola.core.domain.online.OnlineUrlPolicy
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/** A tag object passed back to the plugin's `getRecommendSheetsByTag`. */
data class MusicFreeSheetTag(
    val id: String,
    val title: String,
    val item: JsonObject,
)

/** One recommendation group (the `data` of `getRecommendSheetTags`). */
data class MusicFreeSheetTagGroup(
    val title: String?,
    val tags: List<MusicFreeSheetTag>,
)

/** A sheet item that can be opened with `getMusicSheetInfo`. */
data class MusicFreeSheetItem(
    val title: String,
    val artwork: String?,
    val item: JsonObject,
)

/** `getRecommendSheetTags` result, normalized for the discovery screen. */
data class MusicFreeRecommendations(
    val pinned: List<MusicFreeSheetItem> = emptyList(),
    val groups: List<MusicFreeSheetTagGroup> = emptyList(),
)

/** Sheet list page and its pagination flag. */
data class MusicFreeSheetPage(
    val sheets: List<MusicFreeSheetItem>,
    val isEnd: Boolean,
)

internal object MusicFreeRecommendationParser {

    fun tags(result: JsonElement): MusicFreeRecommendations {
        val root = result as? JsonObject ?: return MusicFreeRecommendations()
        val pinned = root.array("pinned")?.mapNotNull { it.asSheet() }.orEmpty()
        val groups = root.array("data", "groups")
            ?.mapNotNull { entry -> entry.asTagGroup() }
            .orEmpty()
            .filter { it.tags.isNotEmpty() }
        return MusicFreeRecommendations(pinned, groups)
    }

    fun sheets(result: JsonElement): MusicFreeSheetPage {
        val root = result as? JsonObject
        val items = result as? JsonArray
            ?: root?.array("data", "sheets", "musicSheets")
            ?: (root?.get("data") as? JsonObject)?.array("data", "sheets", "musicSheets")
            ?: return MusicFreeSheetPage(emptyList(), true)
        val sheets = items.mapNotNull { it.asSheet() }
        val isEnd = (root?.get("isEnd") as? JsonPrimitive)?.booleanOrNull
            ?: (root?.get("data") as? JsonObject)?.let { (it["isEnd"] as? JsonPrimitive)?.booleanOrNull }
            ?: true
        return MusicFreeSheetPage(sheets, isEnd || sheets.isEmpty())
    }

    private fun JsonElement.asTagGroup(): MusicFreeSheetTagGroup? {
        if (this !is JsonObject) return null
        val children = array("data", "tags", "items")
        if (children != null) {
            return MusicFreeSheetTagGroup(firstString("title", "name"), children.mapNotNull { it.asTag() })
        }
        return asTag()?.let { MusicFreeSheetTagGroup(null, listOf(it)) }
    }

    private fun JsonElement.asTag(): MusicFreeSheetTag? {
        if (this !is JsonObject) return null
        val id = firstString("id", "tagId", "key", "name", "title") ?: return null
        return MusicFreeSheetTag(
            id = id,
            title = firstString("title", "name").orEmpty().ifBlank { id },
            item = this,
        )
    }

    private fun JsonElement.asSheet(): MusicFreeSheetItem? {
        if (this !is JsonObject) return null
        if (string("id").isNullOrBlank()) return null
        val title = firstString("title", "name").orEmpty().ifBlank { return null }
        val artwork = sequenceOf("artwork", "coverImg", "cover")
            .mapNotNull { string(it) }
            .firstOrNull(OnlineUrlPolicy::isAllowed)
        return MusicFreeSheetItem(title, artwork, this)
    }

    private fun JsonObject.array(vararg keys: String): JsonArray? =
        keys.firstNotNullOfOrNull { this[it] as? JsonArray }

    private fun JsonObject.firstString(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { string(it) }
}
