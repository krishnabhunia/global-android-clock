package com.krishna.globalclock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.krishna.globalclock.AppVersion
import com.krishna.globalclock.core.Logger
import com.krishna.globalclock.data.Prefs
import com.krishna.globalclock.data.Settings
import com.krishna.globalclock.update.DailyUpdateSchedule
import com.krishna.globalclock.update.UpdateChecks
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw under the system bars so sheets can measure the real nav-bar height.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { GlobalClockTheme { Root() } }
    }
}

@Composable
fun Root() {
    val ctx = LocalContext.current
    val s by Prefs.settingsFlow(ctx).collectAsState(initial = Settings())
    val f = fontsOf(s)
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {   // update check on every start; the daily check is a WorkManager job
        try {
            DailyUpdateSchedule.apply(ctx)
            UpdateChecks.restoreHistory(ctx)
            UpdateChecks.check(ctx, Prefs.includeBeta(ctx))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Logger.e("Updates", "start-up check failed", e)
        }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            TopBar(if (settingsOpen) "←  Settings" else AppVersion.APP_NAME, f,
                showGear = !settingsOpen,
                onTitle = { if (settingsOpen) settingsOpen = false },
                onGear = { settingsOpen = true })
            Box(Modifier.weight(1f).navigationBarsPadding()) {
                if (settingsOpen) SettingsScreen(s, f) { settingsOpen = false }
                else ClocksTab(s, f)
            }
        }
    }
}

@Composable
private fun TopBar(title: String, f: Fonts, showGear: Boolean, onTitle: () -> Unit, onGear: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Palette.accent).statusBarsPadding().height(52.dp)
        .padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = f.header, fontWeight = FontWeight.SemiBold, color = Color.White,
            modifier = Modifier.weight(1f).clickable { onTitle() })
        if (showGear) Text("⚙", fontSize = 22.sp, color = Color.White,
            modifier = Modifier.clickable { onGear() }.padding(8.dp))
    }
}
