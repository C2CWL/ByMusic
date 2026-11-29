package com.sosauce.chocola.core.data.plugin

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicFreeChartsTest {
    @Test
    fun parsesGroupsAndCoverAliasesAndPreservesPluginFields() {
        val groups = MusicFreeCharts.groups(Json.parseToJsonElement("""
            [
              {"title":"Official","data":[
                {"id":1,"title":"Daily","artwork":"https://example.com/a","token":"keep"},
                {"id":2,"title":"Weekly","coverImg":"https://example.com/b"}
              ]},
              {"title":"Genres","data":[{"id":"r","title":"Rock","cover":"https://example.com/c"}]}
            ]
        """.trimIndent()))

        assertEquals(listOf("Official", "Genres"), groups.map { it.title })
        val charts = groups.flatMap { it.charts }
        assertEquals(listOf("Daily", "Weekly", "Rock"), charts.map { it.title })
        assertEquals(listOf("a", "b", "c").map { "https://example.com/$it" }, charts.map { it.artwork })
        assertEquals(JsonPrimitive(1), charts.first().item["id"])
        assertEquals(JsonPrimitive("keep"), charts.first().item["token"])
    }

    @Test
    fun parsesSongArraysAndNestedData() {
        for (payload in listOf(
            """{"musicList":[{"id":"1","title":"Song"},null,42]}""",
            """{"data":[{"id":"1","title":"Song"}]}""",
            """{"data":{"musicList":[{"id":"1","title":"Song"}]}}""",
            """{"musicItem":[{"id":"1","title":"Song"}]}"""
        )) {
            val songs = MusicFreeCharts.songs(Json.parseToJsonElement(payload))
            assertEquals(JsonPrimitive("1"), songs.single()["id"])
        }
    }

    @Test
    fun toleratesMissingFieldsAndEmptyLists() {
        for (payload in listOf("null", "{}", "[]", """{"data":[]}""")) {
            val result = Json.parseToJsonElement(payload)
            assertTrue(MusicFreeCharts.groups(result).isEmpty())
            assertTrue(MusicFreeCharts.songs(result).isEmpty())
        }
        val groups = MusicFreeCharts.groups(Json.parseToJsonElement("""
            [{"data":[{},null,{"id":"a","name":"Alternate"}]}, {"title":"Empty","data":[]}]
        """.trimIndent()))
        val group = groups.single()
        assertNull(group.title)
        assertEquals("Alternate", group.charts.single().title)
        assertNull(group.charts.single().artwork)
        assertTrue(MusicFreeCharts.songs(Json.parseToJsonElement("""{"musicList":[]}""")).isEmpty())
    }
}
