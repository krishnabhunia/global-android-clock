package com.krishna.globalclock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishna.globalclock.core.Convention
import com.krishna.globalclock.core.Logger
import com.krishna.globalclock.data.Prefs
import com.krishna.globalclock.data.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Settings accordion: which group is open. Opening one closes the others; tapping the open one closes it. */
object Accordion {
    fun toggle(open: String?, tapped: String): String? = if (open == tapped) null else tapped
}

/**
 * Settings — design 0.0.D1 frame 4. Five named groups, all collapsed whenever Settings opens,
 * one open at a time; About Me last and always expanded. Changes save immediately.
 */
@Composable
fun SettingsScreen(s: Settings, f: Fonts, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var openGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var cascadeNote by remember { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    fun toggle(g: String) { openGroup = Accordion.toggle(openGroup, g) }
    fun save(what: String, change: (Settings) -> Settings) = scope.launch {
        try { Prefs.updateSettings(ctx, change) }
        catch (e: Exception) {
            if (e is CancellationException) throw e
            Logger.e("Settings", "$what save failed", e); problem = "Could not save this setting. Try again."
        }
    }
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp, 10.dp, 12.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupBox("Display", f, openGroup == "Display", { toggle("Display") }, subtitle = "font sizes, collapsed cards") {
            val cur = Ladder.L(s.fontDisplay, s.fontHeader, s.fontSub, s.fontData)
            val names = listOf("Display" to "big clock time", "Header" to "titles", "Sub-header" to "city names, group headers",
                "Data" to "rows, cells, notes")
            names.forEachIndexed { tier, (n, hint) ->
                val v = listOf(cur.display, cur.header, cur.sub, cur.data)[tier]
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(n, fontSize = f.data)
                        Text(hint, fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (delta in listOf(-1, +1)) {
                            if (delta == +1) Text("$v", fontSize = f.data, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                            Stepper(if (delta < 0) "−" else "+", f, Ladder.canChange(cur, tier, delta)) {
                                Ladder.change(cur, tier, delta)?.let { o ->
                                    cascadeNote = o.cascadeNote
                                    save("font") { it.copy(fontDisplay = o.value.display, fontHeader = o.value.header,
                                        fontSub = o.value.sub, fontData = o.value.data) }
                                }
                            }
                        }
                    }
                }
            }
            cascadeNote?.let { Text(it, fontSize = f.data, color = Palette.yellow) }
            RowToggle("Sunrise & sunset on collapsed cards", s.sunOnCollapsed, f) { on ->
                save("sun on collapsed") { it.copy(sunOnCollapsed = on) } }
            Text(if (s.sunOnCollapsed) "On: collapsed cards also show sunrise\u2013sunset and daylight hours."
                 else "Off: collapsed cards show time and temperature only. Expand a card to see the Sun & Moon table.",
                fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { cascadeNote = null; save("font reset") { it.copy(fontDisplay = Ladder.DEFAULT.display,
                fontHeader = Ladder.DEFAULT.header, fontSub = Ladder.DEFAULT.sub, fontData = Ladder.DEFAULT.data) } }) {
                Text("Reset text sizes", fontSize = f.data)
            }
        }
        GroupBox("Sun & Moon", f, openGroup == "Sun & Moon", { toggle("Sun & Moon") }, subtitle = "rise/set convention") {
            Segmented(s.sunConvention, f) { c -> save("convention") { it.copy(sunConvention = c) } }
            Text(if (s.sunConvention == Convention.GEOMETRIC)
                    "Geometric: the Sun's centre on the horizon."
                else "Observational: the Sun's upper edge appears, allowing for refraction (a few minutes earlier rise, later set).",
                fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ClockBackupControls(f, openGroup == "Clock backup") { toggle("Clock backup") }
        UpdatesControls(f, openGroup == "App updates") { toggle("App updates") }
        GroupBox("Logs", f, openGroup == "Logs", { toggle("Logs") }, subtitle = "errors for bug reports") {
            var lines by remember { mutableStateOf(Logger.readAll().take(150)) }
            if (lines.isEmpty()) Text("No log entries.", fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else SelectionContainer {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    lines.forEach { Text(it, fontSize = f.data) }
                }
            }
            OutlinedButton(onClick = {
                if (Logger.clear()) lines = emptyList()
                else { Logger.e("Settings", "log clear failed"); problem = "Could not clear the logs." }
            }) { Text("Clear logs", fontSize = f.data) }
        }
        AboutMe(f)
    }
    problem?.let { MessageSheet(it, f) { problem = null } }
}
