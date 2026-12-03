package com.krishna.globalclock.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishna.globalclock.AppVersion
import com.krishna.globalclock.BuildConfig
import com.krishna.globalclock.core.Logger
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pure builders for the feedback mail (unit-tested). No personal data, only app and device facts. */
object AboutMail {
    val TYPES = listOf("Suggestion", "Feedback", "Bug", "Error")
    const val DEFAULT_TYPE = "Feedback"

    fun subject(app: String, versionName: String, type: String) = "[$app $versionName] $type"

    fun body(app: String, versionName: String, versionCode: Int, type: String, at: ZonedDateTime,
             manufacturer: String, model: String, androidRelease: String, apiLevel: Int, locale: Locale): String =
        "\n\n\n" + "-".repeat(28) + "\n" + listOf(
            "App: $app",
            "Version: $versionName ($versionCode)",
            "Report type: $type",
            "Date-time: " + at.format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm", Locale.ENGLISH)) + " " + at.zone.id,
            "Device: $manufacturer $model",
            "Android: $androidRelease (API $apiLevel)",
            "Locale: ${locale.toLanguageTag()}",
            "If you can, please attach a screenshot.").joinToString("\n")

    fun mailUri(address: String, subject: String, body: String): Uri =
        Uri.parse("mailto:$address?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body))
}

private const val LINKEDIN = "https://www.linkedin.com/in/krishnabhunia/"
private const val FACEBOOK = "https://www.facebook.com/kdbhunia/"

/** About Me — project standard ultra-compact-B: never collapsible, last in Settings. */
@Composable
fun AboutMe(f: Fonts) {
    val ctx = LocalContext.current
    var type by remember { mutableStateOf(AboutMail.DEFAULT_TYPE) }
    var problem by remember { mutableStateOf<String?>(null) }
    val line = MaterialTheme.colorScheme.outlineVariant
    fun open(url: String, what: String) {
        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (e: Exception) { Logger.e("About", "$what link failed", e); problem = "Could not open $what." }
    }
    fun send() {
        try {
            val subject = AboutMail.subject(AppVersion.APP_NAME, BuildConfig.VERSION_NAME, type)
            val body = AboutMail.body(AppVersion.APP_NAME, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, type,
                ZonedDateTime.now(), Build.MANUFACTURER ?: "", Build.MODEL ?: "", Build.VERSION.RELEASE ?: "",
                Build.VERSION.SDK_INT, Locale.getDefault())
            ctx.startActivity(Intent(Intent.ACTION_SENDTO, AboutMail.mailUri(AppVersion.CONTACT, subject, body)))
            Logger.e("About", "mail app opened ($type)")
        } catch (e: ActivityNotFoundException) {
            Logger.e("About", "no mail app", e)
            problem = "No mail app found. Write to ${AppVersion.CONTACT} (you can copy the address)."
        } catch (e: Exception) {
            Logger.e("About", "mail failed", e)
            problem = "Could not open your mail app. Write to ${AppVersion.CONTACT} (you can copy the address)."
        }
    }
    Column(Modifier.fillMaxWidth().border(1.dp, line, RoundedCornerShape(14.dp))) {
        Box(Modifier.fillMaxWidth().height(34.dp)
            .background(Palette.accentSoft, RoundedCornerShape(14.dp, 14.dp, 0.dp, 0.dp))
            .padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            Text("About Me", fontSize = f.data, fontWeight = FontWeight.SemiBold, color = Palette.accentInk)
        }
        Column(Modifier.padding(12.dp, 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(Palette.accent, CircleShape), contentAlignment = Alignment.Center) {
                    Text("KB", fontSize = f.data, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Krishna Dipayan Bhunia", fontSize = f.data, fontWeight = FontWeight.Bold)
                    Text("Developer", fontSize = f.data, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Social("in", f) { open(LINKEDIN, "LinkedIn") }
                Spacer(Modifier.width(6.dp))
                Social("f", f) { open(FACEBOOK, "Facebook") }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AboutMail.TYPES.forEach { t -> Chip(t, f, selected = t == type) { type = t } }
                Chip("✉ Send", f, selected = true) { send() }
            }
            Text("✉ opens your mail app · ${AppVersion.CONTACT}", fontSize = f.data,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${AppVersion.APP_NAME} · ${BuildConfig.VERSION_NAME}\nReleased on ${AppVersion.RELEASE_DATE}",
                fontSize = f.data, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth())
        }
    }
    problem?.let { msg ->
        EditorSheet(null, f, onDismiss = { problem = null }, dismissLabel = "OK") {
            SelectionContainer { Text(msg, fontSize = f.data) }
        }
    }
}

@Composable
private fun Social(label: String, f: Fonts, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        .clickable { onClick() }, contentAlignment = Alignment.Center) {
        Text(label, fontSize = f.data, fontWeight = FontWeight.Bold, color = Palette.accent)
    }
}

@Composable
private fun Chip(label: String, f: Fonts, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier
        .background(if (selected) Palette.accent else Color.Transparent, RoundedCornerShape(999.dp))
        .border(1.dp, if (selected) Palette.accent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
        .clickable { onClick() }.padding(10.dp, 4.dp)) {
        Text(label, fontSize = f.data, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}
