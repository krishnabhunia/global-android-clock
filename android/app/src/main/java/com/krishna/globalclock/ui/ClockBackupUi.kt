package com.krishna.globalclock.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.krishna.globalclock.AppVersion
import com.krishna.globalclock.core.Logger
import com.krishna.globalclock.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val BACKUP_FILE_NAME = "GlobalClock_clocks_backup.json"
private val BACKUP_TYPES = arrayOf("application/json", "text/plain", "application/octet-stream")

/**
 * Restore flow shared by Settings and the first-run screen: pick a file, validate all of it,
 * confirm with the clock count in a sheet, then replace the clocks in one transaction.
 * Accepts a Global Clock backup or a Kalam clock backup. Returns the function that opens the picker.
 */
@Composable
fun rememberClockRestore(f: Fonts, onBusy: (Boolean) -> Unit = {}): () -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<ClockArchive?>(null) }
    fun setBusy(b: Boolean) { busy = b; onBusy(b) }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            setBusy(true)
            try {
                pending = withContext(Dispatchers.IO) {
                    val stream = ctx.contentResolver.openInputStream(uri) ?: error("Cannot open backup")
                    stream.use { ClockBackup.read(it) }
                }
            } catch (t: Exception) {
                if (t is CancellationException) throw t
                Logger.e("ClockBackup", "backup read failed", t)
                message = "This file could not be restored. Choose a ${AppVersion.APP_NAME} or Kalam clock backup. Your clocks have not changed."
            } finally { setBusy(false) }
        } else Logger.e("ClockBackup", "restore picker cancelled")
    }
    pending?.let { archive ->
        EditorSheet("Restore ${archive.clocks.size} clocks?", f, onDismiss = { if (!busy) pending = null },
            confirmLabel = "Restore", confirmEnabled = !busy, onConfirm = { scope.launch {
                setBusy(true)
                try {
                    Prefs.restoreClocks(ctx, archive)
                    pending = null
                    message = "${archive.clocks.size} clocks restored."
                    Logger.e("ClockBackup", "restored ${archive.clocks.size} clocks")
                } catch (t: Exception) {
                    if (t is CancellationException) throw t
                    Logger.e("ClockBackup", "restore failed", t)
                    pending = null
                    message = "Restore failed. Your previous clocks have been kept."
                } finally { setBusy(false) }
            } }) {
            Text("This replaces your current clock list and restores names, aliases, locations, order and grouping. Other settings stay as they are.",
                fontSize = f.data)
            if (archive.clocks.size > Prefs.MAX_CLOCKS) Text(
                "This file has more than ${Prefs.MAX_CLOCKS} clocks. All are restored, but you cannot add more until some are removed.",
                fontSize = f.data, color = Palette.yellow)
        }
    }
    message?.let { text -> MessageSheet(text, f) { message = null } }
    return { if (!busy) restore.launch(BACKUP_TYPES) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockBackupControls(f: Fonts, expanded: Boolean, onToggle: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val openRestore = rememberClockRestore(f) { restoring = it }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val data = ClockBackup.encode(Prefs.clockArchive(ctx))
                withContext(Dispatchers.IO) {
                    val stream = ctx.contentResolver.openOutputStream(uri, "wt")
                        ?: error("Cannot open backup file")
                    stream.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                }
                message = "Clock backup saved. Keep this file in Downloads or another folder outside ${AppVersion.APP_NAME} before uninstalling."
                Logger.e("ClockBackup", "clock backup saved")
            } catch (t: Exception) {
                if (t is CancellationException) throw t
                Logger.e("ClockBackup", "backup failed", t)
                message = "Backup could not be saved. Try again before uninstalling."
            } finally { busy = false }
        } else Logger.e("ClockBackup", "backup picker cancelled")
    }
    GroupBox("Clock backup", f, expanded, onToggle, subtitle = "save or restore your clocks") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy && !restoring, onClick = { export.launch(BACKUP_FILE_NAME) }) {
                Text("Back up clocks", fontSize = f.data)
            }
            OutlinedButton(enabled = !busy && !restoring, onClick = openRestore) {
                Text("Restore clocks", fontSize = f.data)
            }
        }
        Text("Saves $BACKUP_FILE_NAME. Restore also accepts a Kalam clock backup (Kalam → Settings → Clock backup → Back up clocks).",
            fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Includes clock names, locations, aliases, order, grouping and expanded views. Weather refreshes after restore.",
            fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (busy || restoring) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    message?.let { text -> MessageSheet(text, f) { message = null } }
}
