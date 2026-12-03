package com.krishna.globalclock.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.krishna.globalclock.data.Settings

/** Colours carried over from Kalam's Clocks tab, plus Global Clock's violet accent. */
object Palette {
    val accent = Color(0xFF5B21B6)
    val accentSoft = Color(0xFFEDE9FE)
    val accentInk = Color(0xFF3B1680)
    val blueBand = Color(0xFFE9EEF9); val blueText = Color(0xFF123472)
    val red = Color(0xFF993C1D); val redSoft = Color(0xFFFAECE7)
    val rkBorder = Color(0xFF993C1D)
    val tempSoft = Color(0xFFC98F7A)   // "Updated" caption beside the temperature
    val green = Color(0xFF0F6E56); val greenSoft = Color(0xFFE1F5EE)
    val yellow = Color(0xFF8A6D00); val yellowSoft = Color(0xFFFAF3D9)
}

/** The four font tiers, threaded through every screen. */
data class Fonts(val display: TextUnit, val header: TextUnit, val sub: TextUnit, val data: TextUnit)
fun fontsOf(s: Settings) = Fonts(s.fontDisplay.sp, s.fontHeader.sp, s.fontSub.sp, s.fontData.sp)

/** Zebra stripe that works in light and dark mode. */
@Composable fun zebra(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)

@Composable
fun GlobalClockTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme())
        darkColorScheme(primary = Color(0xFFC4B5FD), onPrimary = Color(0xFF2E1065))
    else lightColorScheme(primary = Palette.accent, onPrimary = Color.White)
    MaterialTheme(colorScheme = scheme, content = content)
}
