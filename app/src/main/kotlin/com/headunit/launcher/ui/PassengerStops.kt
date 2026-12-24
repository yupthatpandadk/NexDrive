package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PassengerStopPolicy
import com.headunit.launcher.Place
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Handset only. The driver-facing Android Auto templates and their keyboard restrictions are untouched.
 * No prompts to open the phone are sent to the car. Search results and unsaved edits stay on the phone.
 */
@Composable
internal fun PassengerStopsScreen(phone: NavEngine, car: NavEngine, onClose: () -> Unit) {
    val destination = car.dest ?: return
    val current = car.via
    val c = LocalVw.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var draft by remember(destination, current) { mutableStateOf(current.toList()) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var category by remember { mutableStateOf<String?>(null) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var applying by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val editing = !applying && !car.busy

    BackHandler { onClose() }
    DisposableEffect(phone) {
        onDispose { phone.clearNearby() }
    }

    fun add(place: Place) {
        if (!editing) return
        if (!PassengerStopPolicy.canAdd(destination, draft, place)) {
            feedback = L.t("This stop is already on the list, is the destination, or the stop limit has been reached.")
            return
        }
        draft = draft + place
        feedback = null
        focus.clearFocus()
        query = ""
        results = emptyList()
        category = null
        searched = false
        phone.clearNearby()
    }

    fun search() {
        val q = query.trim()
        if (q.length < 2 || !editing) return
        searchJob?.cancel()
        category = null
        phone.clearNearby()
        results = emptyList()
        feedback = null
        searched = false
        searching = true
        focus.clearFocus()
        searchJob = scope.launch {
            try {
                results = phone.findPlaces(q).filterNot { it.web.startsWith("gpx:") || it.web.startsWith("folder:") }
                searched = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                searched = true
            } finally { searching = false }
        }
    }

    Column(Modifier.fillMaxSize().background(c.bg).imePadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L.t("Passenger route editor"), color = c.text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(L.t("Destination") + ": " + destination.name, color = c.sub, fontSize = 14.sp)
            }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, L.t("Close"), tint = c.text) }
        }
        Text(L.t("Passengers only while driving. Drivers: use this screen only when safely parked."),
            color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; searchJob?.cancel(); searching = false; searched = false; results = emptyList(); category = null; phone.clearNearby() },
                label = { Text(L.t("Search for a stop to add")) },
                enabled = editing,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search() }),
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { search() }, enabled = editing && query.trim().length >= 2 && !searching,
                modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = c.accent)) {
                Text(L.t("Search"), color = Color.White)
            }

            Text(L.t("Find along the route"), color = c.text, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((kind, title) in listOf("charging" to "Charging", "fuel" to "Fuel", "food" to "Food",
                    "coffee" to "Coffee", "services" to "Services", "toilets" to "Toilets")) {
                    OutlinedButton(onClick = {
                        searchJob?.cancel(); searching = false; searched = false; results = emptyList()
                        query = ""; feedback = null; focus.clearFocus(); category = kind
                        phone.loadNearby(kind, false, routeReference = car)
                    }, enabled = editing) { Text(L.t(title), color = if (category == kind) c.accent else c.text) }
                }
            }

            if (searching || (category != null && phone.nearbyBusy)) {
                CircularProgressIndicator(Modifier.size(24.dp), color = c.accent, strokeWidth = 2.dp)
            }
            if (searched && results.isEmpty()) Text(L.t("No matches. Try adding a town or postcode."), color = c.sub)
            for (p in results) PassengerResult(p, p.sub, editing) { add(p) }
            if (category != null && !phone.nearbyBusy && phone.nearby.isEmpty()) {
                Text(L.t("Nothing found along the route ahead"), color = c.sub)
            }
            if (category != null) for (n in phone.nearby) {
                val detail = listOf(n.place.sub, n.extra, n.free,
                    Geo.fmtDist(n.dist.coerceAtLeast(0.0), car.imperial),
                    if (n.detourMin >= 0) L.t("+{0} min", n.detourMin) else ""
                ).filter { it.isNotBlank() }.distinct().joinToString(" · ")
                PassengerResult(n.place, detail, editing) { add(n.place) }
            }

            Text(L.t("Stops on the way") + " (" + draft.size + ")", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (draft.isEmpty()) Text(L.t("No stops yet. Add one and the route goes through it on the way."), color = c.sub)
            draft.forEachIndexed { index, p ->
                Row(Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(14.dp)).padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${index + 1}. ${p.name}", color = c.text, fontWeight = FontWeight.SemiBold)
                        if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 12.sp)
                    }
                    IconButton(onClick = { draft = draft.toMutableList().also { l -> java.util.Collections.swap(l, index, index - 1) } },
                        enabled = editing && index > 0) { Icon(Icons.Rounded.KeyboardArrowUp, L.t("Earlier"), tint = c.text) }
                    IconButton(onClick = { draft = draft.toMutableList().also { l -> java.util.Collections.swap(l, index, index + 1) } },
                        enabled = editing && index < draft.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, L.t("Later"), tint = c.text) }
                    IconButton(onClick = { draft = draft.filterIndexed { i, _ -> i != index } }, enabled = editing) {
                        Icon(Icons.Rounded.Close, L.t("Remove"), tint = c.text)
                    }
                }
            }
            Text(L.t("Destination") + ": " + destination.name, color = c.text, fontWeight = FontWeight.SemiBold)
        }
        feedback?.let { Text(it, color = c.sub, modifier = Modifier.padding(top = 8.dp)) }
        Button(onClick = {
            focus.clearFocus()
            applying = true
            feedback = null
            car.updatePassengerStops(destination, current, draft) { ok ->
                applying = false
                if (ok) onClose()
                else feedback = L.t("Route was not updated. Check the connection or the current stops and try again.")
            }
        }, enabled = editing && draft != current && PassengerStopPolicy.valid(destination, draft),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp), colors = ButtonDefaults.buttonColors(containerColor = c.accent)) {
            Text(L.t(if (applying) "Updating route…" else "Update route"), color = Color.White)
        }
    }
}

@Composable
private fun PassengerResult(place: Place, detail: String, enabled: Boolean, onAdd: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(14.dp)).padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(place.name, color = c.text, fontWeight = FontWeight.SemiBold)
            if (detail.isNotBlank()) Text(detail, color = c.sub, fontSize = 12.sp)
        }
        TextButton(onClick = onAdd, enabled = enabled) { Text(L.t("Add stop"), color = c.accent) }
    }
}
