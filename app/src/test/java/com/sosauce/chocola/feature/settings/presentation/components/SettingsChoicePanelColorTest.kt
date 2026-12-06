package com.sosauce.chocola.feature.settings.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsChoicePanelColorTest {
    @Test
    fun translucentWhiteTintStaysDarkAndOpaqueOnOled() {
        val result = settingsChoicePanelColor(Color(0x33FFFFFF), Color.Black)

        assertEquals(0xFF333333.toInt(), result.toArgb())
    }

    @Test
    fun translucentDarkTintStaysLightAndOpaqueOnLightSurface() {
        val result = settingsChoicePanelColor(Color(0x33000000), Color.White)

        assertEquals(0xFFCCCCCC.toInt(), result.toArgb())
    }

    @Test
    fun opaqueThemeCardKeepsItsOriginalColor() {
        val tint = Color(0xFF203040)

        assertEquals(tint, settingsChoicePanelColor(tint, Color.Black))
    }

    @Test
    fun transparentTintFallsBackToAnOpaqueThemeSurface() {
        val result = settingsChoicePanelColor(Color.Transparent, Color(0x80203040))

        assertEquals(0xFF203040.toInt(), result.toArgb())
    }
}
