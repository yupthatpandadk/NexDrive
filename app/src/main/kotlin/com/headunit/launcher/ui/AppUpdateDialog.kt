package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.AppUpdateOffer
import com.headunit.launcher.BuildConfig
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Phone-only, non-blocking update offer, visually aligned with the What's new modal. */
@Composable
internal fun AppUpdateDialog(engine: NavEngine, offer: AppUpdateOffer, dark: Boolean, onClosed: () -> Unit = {}) {
    val c = if (dark) DarkVw else LightVw
    val conf = LocalConfiguration.current
    val short = conf.screenHeightDp < 520
    val noteHeight = (conf.screenHeightDp.dp * (if (short) 0.30f else 0.34f)).coerceAtLeast(92.dp)
    val maxHeight = (conf.screenHeightDp.dp - 32.dp).coerceAtLeast(160.dp)
    var notes by remember(offer.versionCode, offer.releaseNotes) { mutableStateOf(offer.releaseNotes) }

    // Loading reviewed notes must never delay the confirmed update offer.
    // Play notes come only from the exact version code; GitHub APK notes are separate.
    LaunchedEffect(offer.versionCode) {
        val more = try {
            if (offer.githubUpdate == null) com.headunit.launcher.PlayUpdateSource.notes(offer.versionCode)
            else withContext(Dispatchers.IO) { Updater.installedReleaseNotes(offer.version, BuildConfig.VERSION_NAME, null) }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { "" }
        if (more.isNotBlank()) notes = more
    }

    val dismiss = { if (!engine.updateBusy) { engine.snoozeAppUpdate(); onClosed() } }
    val shape = RoundedCornerShape(28.dp)
    val textButton = if (dark) Color(0xFF102039) else Color.White
    val iconColor = Color.White
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !engine.updateBusy, dismissOnClickOutside = !engine.updateBusy)) {
        Column(
            Modifier.widthIn(max = 530.dp).fillMaxWidth(0.94f).heightIn(max = maxHeight)
                .clip(shape).background(c.surface).border(1.dp, c.line, shape)
                .verticalScroll(rememberScrollState()).padding(if (short) 14.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (short) 7.dp else 12.dp),
        ) {
            Box(Modifier.size(if (short) 48.dp else 64.dp).clip(RoundedCornerShape(if (short) 15.dp else 20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF10BDEB), Color(0xFF1264D4)))), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = iconColor, modifier = Modifier.size(if (short) 26.dp else 34.dp))
            }
            Text(L.t("Update available"), color = c.text, fontSize = if (short) 21.sp else 25.sp, fontWeight = FontWeight.Bold,
                lineHeight = 29.sp, textAlign = TextAlign.Center)
            Text(L.t("A new version of NexDrive is ready."), color = c.sub, fontSize = 14.sp, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(BuildConfig.VERSION_NAME, color = c.text, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(c.tile).padding(horizontal = 16.dp, vertical = 7.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = c.sub, modifier = Modifier.size(22.dp))
                Text(offer.version, color = c.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    modifier = Modifier.border(1.5.dp, c.accent, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 7.dp))
            }
            if (notes.isNotBlank()) {
                Text(L.t("What's new?"), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                WhatsNewList(notes, dark, columns = 1, maxHeight = noteHeight)
            } else {
                Text(L.t(if (offer.githubUpdate == null) "See release notes in Google Play" else "Release notes aren't available yet."),
                    color = c.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            Text(L.t("Your settings and places are kept"), color = c.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
            if (engine.updateStatus.isNotBlank() && (engine.updateBusy || offer.githubUpdate != null)) {
                Text(engine.updateStatus, color = c.sub, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            Button(onClick = { engine.installAppUpdate(); if (BuildConfig.STORE == "play") onClosed() }, enabled = !engine.updateBusy, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = textButton),
                shape = RoundedCornerShape(16.dp)) {
                if (engine.updateBusy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = c.accent)
                else Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(22.dp))
                Text(L.t(if (engine.updateBusy) "Updating…" else "Update now"), modifier = Modifier.padding(start = 9.dp, top = 5.dp, bottom = 5.dp),
                    fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            TextButton(onClick = dismiss, enabled = !engine.updateBusy) {
                Text(L.t("Later"), color = c.sub, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
