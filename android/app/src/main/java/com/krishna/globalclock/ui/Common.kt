package com.krishna.globalclock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishna.globalclock.core.Convention
import kotlin.math.max

fun fmtHM(mins: Long): String = "%dh %02dm".format(mins / 60, mins % 60)

/** Project standard: every sheet keeps the bottom quarter of the screen clear. Pure and total. */
object SheetSpace {
    const val SHEET_CLEAR_PCT = 0.25f
    const val KEYBOARD_DP = 24f

    fun bottomDp(screenHeightDp: Float, navBarDp: Float, keyboardOpen: Boolean): Float =
        if (keyboardOpen) KEYBOARD_DP
        else max(screenHeightDp.coerceAtLeast(0f) * SHEET_CLEAR_PCT, navBarDp.coerceAtLeast(0f) + KEYBOARD_DP)
}

/** The clear space at the foot of every sheet: max(25% of screen height, nav bar + 24 dp); 24 dp with the keyboard open. */
@Composable
fun SheetBottomSpace() {
    val density = LocalDensity.current
    val navDp = WindowInsets.navigationBars.getBottom(density) / density.density
    val keyboard = WindowInsets.ime.getBottom(density) > 0
    val h = SheetSpace.bottomDp(LocalConfiguration.current.screenHeightDp.toFloat(), navDp, keyboard)
    Spacer(Modifier.fillMaxWidth().height(h.dp))
}

/**
 * Shared sheet: title, content, then one row of equal-width 50 dp buttons
 * (Cancel outlined, the main action filled, an optional third slot), then the bottom clearance.
 * Insets are zero except the keyboard, because [SheetBottomSpace] already allows for the nav bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSheet(
    title: String?, f: Fonts, onDismiss: () -> Unit,
    confirmLabel: String? = null, onConfirm: () -> Unit = {}, confirmEnabled: Boolean = true,
    danger: Boolean = false, dismissLabel: String = "Cancel",
    extraLabel: String? = null, onExtra: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        windowInsets = WindowInsets.ime) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            if (title != null) Text(title, fontSize = f.header, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val mod = Modifier.weight(1f).height(50.dp)
                OutlinedButton(onClick = onDismiss, modifier = mod) { Text(dismissLabel, fontSize = f.data) }
                if (extraLabel != null) OutlinedButton(onClick = onExtra, modifier = mod) {
                    Text(extraLabel, fontSize = f.data, color = MaterialTheme.colorScheme.error) }
                if (confirmLabel != null) Button(onClick = onConfirm, enabled = confirmEnabled, modifier = mod,
                    colors = if (danger) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                             else ButtonDefaults.buttonColors()) { Text(confirmLabel, fontSize = f.data) }
            }
        }
        SheetBottomSpace()
    }
}

/** A message with one OK button, as a sheet (replaces Kalam's centred alert dialogs). */
@Composable
fun MessageSheet(text: String, f: Fonts, title: String? = null, onDismiss: () -> Unit) =
    EditorSheet(title, f, onDismiss, dismissLabel = "OK") { Text(text, fontSize = f.data) }

/** Named accordion group in Settings: header band, arrow, body only when open. */
@Composable
fun GroupBox(title: String, f: Fonts, open: Boolean, onToggle: () -> Unit,
             subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))) {
        Row(Modifier.fillMaxWidth()
            .background(Palette.blueBand, if (open) RoundedCornerShape(14.dp, 14.dp, 0.dp, 0.dp)
                                          else RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .padding(12.dp, 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = f.sub, fontWeight = FontWeight.SemiBold, color = Palette.blueText)
            if (subtitle != null && !open) Text(" · $subtitle", fontSize = f.data, color = Palette.blueText.copy(alpha = .7f),
                modifier = Modifier.weight(1f), maxLines = 1)
            else Spacer(Modifier.weight(1f))
            Text(if (open) "▾" else "▸", fontSize = f.sub, color = Palette.accent)
        }
        if (open) Column(Modifier.padding(10.dp, 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun RowToggle(k: String, v: Boolean, f: Fonts, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(k, fontSize = f.data, modifier = Modifier.weight(1f))
        Switch(checked = v, onCheckedChange = onChange)
    }

@Composable
fun Segmented(v: Convention, f: Fonts, onChange: (Convention) -> Unit) {
    Row(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(9.dp))) {
        for (c in Convention.entries) {
            val on = c == v
            Box(Modifier.weight(1f).clickable { onChange(c) }
                .background(if (on) MaterialTheme.colorScheme.primary.copy(alpha = .12f) else Color.Transparent)
                .padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text(if (c == Convention.GEOMETRIC) "Geometric" else "Observational",
                    fontSize = f.data,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Stepper(label: String, f: Fonts, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(34.dp)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
        .clickable(enabled = enabled) { onClick() }, contentAlignment = Alignment.Center) {
        Text(label, fontSize = f.sub, textAlign = TextAlign.Center,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    }
}
