package com.example.lmsnowplaying.composable

import com.example.lmsnowplaying.R
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.lmsnowplaying.network.logitechmediaserver.LMS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Button next to the "next track" preview that replaces it - mirrors
// SugarCube's/RandomFlow's own "Replace This Track" button (whichever is
// picked in Settings): tries that plugin's music-similarity pick first, and
// silently falls back to a random library track if it isn't installed/
// enabled or didn't change anything.
@Composable
// focusRequester lets the caller move the focus here; onUp (when given) is run on Up instead of the normal focus move.
fun QueueButton(focusRequester: FocusRequester? = null, onUp: (() -> Unit)? = null) {

    val contextForToast = LocalContext.current.applicationContext

    val buttonFocusRequester = focusRequester ?: remember { FocusRequester() }

    FocusIconButton(
        size = 30.dp,
        modifier = Modifier.focusRequester(buttonFocusRequester).onPreviewKeyEvent { e ->
            if (onUp != null && e.key == Key.DirectionUp) {
                if (e.type == KeyEventType.KeyDown) onUp()
                true
            } else false
        },
        onClick = {
            val mac = LMS.playerMac
            CoroutineScope(Dispatchers.IO).launch {
                val result = LMS.replaceNextSmart(mac)
                val message = when (result) {
                    LMS.ReplaceResult.SUGARCUBE -> contextForToast.getString(R.string.replace_via, "SugarCube")
                    LMS.ReplaceResult.MIPSTER -> contextForToast.getString(R.string.replace_via, "MIPster")
                    LMS.ReplaceResult.RANDOMFLOW -> contextForToast.getString(R.string.replace_via, "Random Flow")
                    LMS.ReplaceResult.DSTM -> contextForToast.getString(R.string.replace_via, "Don't Stop The Music")
                    LMS.ReplaceResult.RANDOM -> contextForToast.getString(R.string.replace_random)
                    LMS.ReplaceResult.NO_NEXT -> contextForToast.getString(R.string.replace_no_next)
                    LMS.ReplaceResult.SKIPPED_QUEUE -> contextForToast.getString(R.string.replace_skipped_queue)
                }
                // The plugin chosen in LMSNP's settings didn't react: say so
                // clearly (this replaces the normal message), since the usual
                // cause is its Auto Mix/Chain being off in the plugin itself.
                val declined = LMS.lastDeclinedPlugin
                val finalMessage = if (declined != null) {
                    contextForToast.getString(R.string.replace_declined, declined)
                } else message
                withContext(Dispatchers.Main) {
                    Toast.makeText(contextForToast, finalMessage, Toast.LENGTH_LONG).show()
                }
            }
        }
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Vervang volgende track",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
