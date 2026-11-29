package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.ChargeProviders
import com.headunit.launcher.L
import com.headunit.launcher.Prefs

/** Pick the charging networks you use (none picked: every charger is shown). */
@Composable
internal fun ChargeProviderDialog(prefs: Prefs, onClose: () -> Unit) {
    val c = LocalVw.current
    var sel by remember { mutableStateOf(ChargeProviders.selected(prefs)) }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(c.panel).border(1.dp, c.line, RoundedCornerShape(26.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(L.t("Charging providers"), color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(L.t("Pick the networks you charge with: charger searches and charging stops then only show theirs. Pick none to see every charger."),
                color = c.sub, fontSize = 14.sp)
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (p in ChargeProviders.all) {
                    val on = p.id in sel
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) c.accent.copy(alpha = 0.16f) else c.tile)
                        .clickable { sel = if (on) sel - p.id else sel + p.id }.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(p.name, color = c.text, fontSize = 16.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                        Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(if (on) c.accent else Color.Transparent)
                            .border(2.dp, if (on) c.accent else c.sub, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                            if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                if (sel.isNotEmpty()) SButton(L.t("Clear")) { sel = emptySet() }
                SButton(L.t("Cancel")) { onClose() }
                SButton(L.t("Save"), primary = true) { ChargeProviders.setSelected(prefs, sel); onClose() }
            }
        }
    }
}
