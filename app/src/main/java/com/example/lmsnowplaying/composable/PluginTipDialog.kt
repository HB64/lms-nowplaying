package com.example.lmsnowplaying.composable

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lmsnowplaying.R
import com.example.lmsnowplaying.settings.NavState
import kotlinx.coroutines.delay

// One-time onboarding tip shown on the very first launch, pointing new users
// at SugarCube/RandomFlow and Don't Stop The Music - the "replace next
// track" button works best with one of those installed, but is fully usable
// without them too.
@Composable
fun PluginTipDialog(
    onDismiss: () -> Unit,
    titleRes: Int = R.string.plugin_tip_title,
    bodyRes: Int = R.string.plugin_tip_body,
    titleText: String? = null,
    bodyText: String? = null,
    okRes: Int = R.string.plugin_tip_ok,
) {

    val okInteractionSource = remember { MutableInteractionSource() }
    val okFocused by okInteractionSource.collectIsFocusedAsState()
    val okFocusRequester = remember { FocusRequester() }

    // Keep asking until the button really has focus: the screen underneath can
    // grab it back (layout swaps, its own focus handling), which left this
    // tip open with nothing able to dismiss it.
    var okHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            if (!okHasFocus) {
                try { okFocusRequester.requestFocus() } catch (_: Exception) { }
            }
            delay(150)
        }
    }

    // While this tip is open the screen underneath leaves the focus alone.
    DisposableEffect(Unit) {
        NavState.tipOpen = true
        onDispose { NavState.tipOpen = false }
    }

    // Back closes the tip instead of exiting the app.
    BackHandler(enabled = true) { onDismiss() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (event.key == Key.Back || event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
    ) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(menuBackground(Color(0xEE222222)))
                .padding(24.dp)
        ) {
            Text(
                text = titleText ?: stringResource(titleRes),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = bodyText ?: stringResource(bodyRes),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 20.dp)
                    .focusRequester(okFocusRequester)
                    .onFocusChanged { okHasFocus = it.isFocused }
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (okFocused) focusFill(0.3f) else Color.Transparent)
                    .clickable(interactionSource = okInteractionSource, indication = null, onClick = onDismiss)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(okRes),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
