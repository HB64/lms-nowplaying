package com.example.lmsnowplaying.composable

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import com.example.lmsnowplaying.settings.NavState

// While a text field of the Browse panel has the focus (the on-screen keyboard is up), Now Playing
// lifts the panel above the keyboard instead of Android pushing the whole screen up.
fun Modifier.panelTypingFocus(): Modifier = composed {
    DisposableEffect(Unit) { onDispose { NavState.typing = false } }
    onFocusChanged { NavState.typing = it.isFocused }
}
