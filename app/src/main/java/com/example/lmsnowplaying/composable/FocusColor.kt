package com.example.lmsnowplaying.composable

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.lmsnowplaying.settings.AppConfig
import com.example.lmsnowplaying.settings.NavState

// Fill of a focused row or button: white, or (setting "Cover colour in menus") the colour of the cover.
fun focusFill(alpha: Float): Color =
    (if (AppConfig.current.coverColor) NavState.accentColor else Color.White).copy(alpha = alpha)

// Background of a menu or panel: the dark base colour, with (setting "Cover colour in menus") a faint tint of the cover colour.
fun menuBackground(base: Color): Color {
    if (!AppConfig.current.coverColor) return base
    val accent = NavState.accentColor
    if (accent == Color.White) return base
    return lerp(base, accent.copy(alpha = base.alpha), 0.10f)
}
