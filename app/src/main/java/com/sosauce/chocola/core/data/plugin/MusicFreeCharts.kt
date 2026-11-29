package com.sosauce.chocola.core.data.plugin

import com.sosauce.chocola.core.data.plugin.MusicFreeItems.string
import com.sosauce.chocola.core.domain.online.OnlineUrlPolicy
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

data class MusicFreeChart(val title: String, val artwork: String?, val item: JsonObject)
data class MusicFreeChartGroup(val title: String?, val charts: List<MusicFreeChart>)

internal object MusicFreeCharts {
    fun groups(result: JsonElement): List<MusicFreeChartGroup> {
        val entries = result as? JsonArray
            ?: (result as? JsonObject)?.array("data", "groups", "topLists")
            ?: return emptyList()
        val groups = mutableListOf<MusicFreeChartGroup>()
        val ungrouped = mutableListOf<MusicFreeChart>()
        for (entry in entries) {
            val item = entry as? JsonObject ?: continue
            val children = item.array("data", "items", "lists")
            if (children != null) {
                val charts = children.mapNotNull { (it as? JsonObject)?.toChart() }
                if (charts.isNotEmpty()) groups.add(MusicFreeChartGroup(item.string("title"), charts))
            } else {
                item.toChart()?.let(ungrouped::add)
            }
        }
        if (ungrouped.isNotEmpty()) groups.add(MusicFreeChartGroup(null, ungrouped))
        return groups
    }

    fun songs(result: JsonElement): List<JsonObject> {
        val container = result as? JsonObject
        val items = result as? JsonArray
            ?: container?.array("musicList", "data", "songs", "tracks", "musicItem")
            ?: (container?.get("data") as? JsonObject)?.array("musicList", "songs", "tracks")
        return items.orEmpty().filterIsInstance<JsonObject>()
    }

    private fun JsonObject.toChart(): MusicFreeChart? {
        val title = string("title") ?: string("name") ?: return null
        val artwork = sequenceOf("artwork", "coverImg", "cover")
            .mapNotNull { string(it) }
            .firstOrNull(OnlineUrlPolicy::isAllowed)
        return MusicFreeChart(title, artwork, this)
    }

    private fun JsonObject.array(vararg keys: String): JsonArray? =
        keys.firstNotNullOfOrNull { this[it] as? JsonArray }
}
