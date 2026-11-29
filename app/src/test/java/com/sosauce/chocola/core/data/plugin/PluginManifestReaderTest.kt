package com.sosauce.chocola.core.data.plugin

import com.sosauce.chocola.core.data.plugin.PluginTestSupport.fictionalPlugin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginManifestReaderTest {

    @Test
    fun readsFictionalPluginWithoutEvaluating() {
        val m = PluginManifestReader.read(fictionalPlugin)
        assertEquals("虚构音源", m.platform)
        assertEquals("1.2.0", m.version)
        assertEquals("ByMusic tests", m.author)
        assertEquals("https://plugins.example.com/fictional.js", m.srcUrl)
        assertEquals(listOf("id"), m.primaryKey)
        assertEquals(listOf("music", "album"), m.supportedSearchType)
        assertEquals(1, m.userVariables.size)
        assertEquals("token", m.userVariables.single().key)
        assertTrue(m.has("search"))
        assertTrue(m.has("getMediaSource"))
        assertTrue(m.has("getLyric"))
        assertTrue("webdav" in m.missingModules)
        assertTrue("axios" in m.requiredModules)
        // Must not need a runtime: no network, no QuickJS.
        assertFalse(m.has("recognizeSong"))
    }

    @Test
    fun objectAssignExportIsAccepted() {
        val code = """
            'use strict';
            Object.assign(module.exports, {
              platform: "指派",
              version: "0.1",
              async search() {}
            });
        """.trimIndent()
        val m = PluginManifestReader.read(code)
        assertEquals("指派", m.platform)
        assertEquals("0.1", m.version)
        assertTrue(m.has("search"))
    }

    @Test
    fun readsIdentifierExports() {
        for (target in listOf("module.exports", "exports", "module['exports']", "module[\"exports\"]")) {
            val manifest = PluginManifestReader.read(
                """
                // const plugin = { platform: '假声明' };
                const plugin = { platform: '演示', description: `} {`, /* } */ version: '1.0' };
                $target = plugin;
                """.trimIndent()
            )
            assertEquals(target, "演示", manifest.platform)
            assertEquals(target, "1.0", manifest.version)
        }
    }

    @Test
    fun readsComputedExportWithoutDecodingFields() {
        val manifest = PluginManifestReader.read(
            """
            function decode(value) { return value; }
            var plugin = { 'platform': 'qq', version: decode('1.9.27') };
            module[decode(['exports', ']'][0])] = plugin;
            """.trimIndent()
        )
        assertEquals("qq", manifest.platform)
        assertNull(manifest.version)
    }

    @Test
    fun rejectsMissingPlatformAndNonObjectExport() {
        for (code in listOf(
            "module.exports = 42;",
            "module.exports = { version: '1' };",
            "module.exports = { platform: '本地' };",
            "module.exports = missing;",
            "const plugin = { platform: 'demo' }; module.exports = plugin.extra;",
            "const plugin = { platform: 'd' + 'emo' }; module.exports = plugin;",
            "const plugin = { nested: { platform: 'qq' } }; module.exports = plugin;",
            "const plugin = { platform: 'demo' }; // module['exports'] = plugin;",
            ""
        )) {
            try {
                PluginManifestReader.read(code)
                throw AssertionError("should reject: $code")
            } catch (e: PluginException) {
                assertEquals(PluginErrorType.LOAD, e.type)
            }
        }
    }
}
