package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.NavEngine
import com.headunit.launcher.RouteSync

/**
 * On the phone while Android Auto is connected: the car screen has the map and does the talking, so the phone shows the trip in brief
 * (no second live map drawing away, which saves battery and keeps the phone cool in a car mount). The map can still be opened here.
 */
@Composable
internal fun CarConnectedScreen(engine: NavEngine, onShowMap: () -> Unit, onSettings: () -> Unit) {
    val c = LocalVw.current
    val car = RouteSync.connectedCar
    val trip = car ?: engine
    val guiding = trip.driving()
    val play = com.headunit.launcher.BuildConfig.STORE == "play"
    val e = trip.eta
    var editing by remember(car) { mutableStateOf(false) }
    var consent by remember(car) { mutableStateOf(false) }

    // Not on Play: Google requires phone interaction to be off in driving mode (Auto App Quality, "Visual info on phone"),
    // and a passenger confirmation doesn't meet that. Stops are added on the car screen there.
    if (!play && editing && car != null && car.driving()) {
        PassengerStopsScreen(engine, car, onClose = { editing = false })
        return
    }
    if (!play && consent && car != null && car.driving()) {
        AlertDialog(
            onDismissRequest = { consent = false },
            title = { Text(L.t("Passenger route editor")) },
            text = { Text(L.t("Passengers only while driving. Drivers: use this screen only when safely parked.")) },
            confirmButton = { TextButton(onClick = { consent = false; editing = true }) { Text(L.t("Continue")) } },
            dismissButton = { TextButton(onClick = { consent = false }) { Text(L.t("Cancel")) } }
        )
    }

    Box(Modifier.fillMaxSize().background(c.bg).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(84.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = c.accent, modifier = Modifier.size(44.dp))
            }
            Text(if (guiding) L.t("Navigating on your car screen") else L.t("NexDrive is on your car screen"), color = c.text, fontSize = 24.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (guiding && e != null) {
                val dc = delayTint(e.delayMin, c.surface)
                Column(Modifier.panel(10.dp, RoundedCornerShape(24.dp), c.surface).padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(trip.dest?.name ?: L.t("Your destination"), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                        ImmStat(Geo.fmtDur(e.secs), if (e.delayMin >= 1) L.t("+{0} min traffic", e.delayMin) else L.t("time left"), dc)
                        ImmStat(e.arrive, "arrival", c.text)
                        ImmStat(Geo.fmtDist(e.dist, trip.imperial), L.t("to go"), c.text)
                    }
                }
                if (!play) ImmPill(L.t("End route"), { trip.endRoute() }, icon = Icons.Rounded.Close)
            } else {
                Text(if (play) androidx.compose.ui.res.stringResource(com.headunit.launcher.R.string.car_phone_locked) else L.t("Pick where to go on the car screen, or share a place to NexDrive from any app and it appears there."),
                    color = c.sub, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
            if (play && guiding && e != null) Text(androidx.compose.ui.res.stringResource(com.headunit.launcher.R.string.car_phone_locked), color = c.sub, fontSize = 15.sp, textAlign = TextAlign.Center)
            if (!play && car != null && car.driving()) {
                ImmPill(L.t("Passenger route editor"), { consent = true }, icon = Icons.Rounded.AddLocationAlt, filled = true)
            }
            if (!play) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ImmPill(L.t("Show the map here"), onShowMap, icon = Icons.Rounded.Map)
                ImmPill(L.t("Settings"), onSettings, icon = Icons.Rounded.Settings)
            }
        }
    }
}
