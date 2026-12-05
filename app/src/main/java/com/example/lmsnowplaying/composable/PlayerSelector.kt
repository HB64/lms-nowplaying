package com.example.lmsnowplaying.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lmsnowplaying.network.logitechmediaserver.LMS
import com.example.lmsnowplaying.settings.AppConfig
import com.example.lmsnowplaying.settings.NavState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PlayerSelector(pn: String){

    val _playerName by LMS.playerNameFlow.collectAsState()
    // Re-read the sync groups whenever the player list refreshes
    val _playersVersion by LMS.playersVersion.collectAsState()

    // The alarm of the selected player: read now, after a change of player, and every 15 seconds
    // The alarm icon only shows when the alarm goes off within 24 hours (like the Boom); nowMs moves it along
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(_playerName) {
        while (true) {
            if (LMS.playerMac != "00:00:00:00:00:00") withContext(Dispatchers.IO) { LMS.refreshAlarms(LMS.playerMac) }
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    //println("LMS PLAYER NAME: " + LMS.playerName)

    //modifier = Modifier.width(800.dp).padding(start = 80.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End
    // zIndex: the floating ⋮ menu must be drawn above the rest of the screen
    Row(modifier = Modifier.zIndex(10f).width(800.dp).padding(start = 80.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End)
    {

        Surface(color = Color.Transparent) {
            val models = LMS.playerModels[LMS.playerMac]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = playerIcon(models?.first ?: "", models?.second ?: ""),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(text = _playerName, color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                // The selected player has an alarm that is on (display only, like Material)
                if (_playersVersion >= 0 && LMS.nextAlarm[LMS.playerMac]?.let { it - nowMs <= 24 * 3600 * 1000L } == true) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = AlarmIcon,
                        contentDescription = "Alarm",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                // The selected player is synchronized with another one
                if (_playersVersion >= 0 && LMS.syncGroups.any { LMS.playerMac in it }) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = "Synced",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        // Info view (artist, album, lyrics), just left of the ⋮ menu
        if (!AppConfig.current.titleInfo) FocusIconButton(
            onClick = {
                NavState.showBrowse = false
                NavState.showQueue = false
                NavState.showInfo = !NavState.showInfo
            },
            size = 30.dp,
            modifier = Modifier
                .padding(start = 8.dp, top = 2.dp)
                .focusProperties { canFocus = NavState.menuFocused || NavState.infoFocused }
                .onFocusChanged { NavState.infoFocused = it.isFocused }
        ) {
            Icon(
                imageVector = if (NavState.showInfo) InfoOverviewFilledIcon else InfoOverviewIcon,
                contentDescription = "Info",
                tint = Color.LightGray,
                modifier = Modifier.size(18.dp)
            )
        }
        MyUI()
    }

}



