package com.headunit.launcher.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.TimeToGreenFeed
import com.headunit.launcher.TimeToGreenPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Non-interactive advisory in the existing speed-information area. Never replaces turn/ETA/limit. */
@Composable
internal fun timeToGreenSeconds(engine: NavEngine, allowed: Boolean): Int? {
    if (!allowed || !TimeToGreenFeed.configured || !engine.signalDisplayAllowed()) return null
    val route = engine.route ?: return null
    var tick by remember(engine, route) { mutableStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(engine, route) {
        while (true) { delay(250L); tick = SystemClock.elapsedRealtime() }
    }
    val stopped = TimeToGreenPolicy.stopped(engine.signalVehicle, maxOf(tick, SystemClock.elapsedRealtime()))
    if (!stopped) return null
    var snapshot by remember(engine, route) { mutableStateOf<TimeToGreenPolicy.Snapshot?>(null) }
    LaunchedEffect(engine, route) {
        while (true) {
            if (!engine.signalDisplayAllowed() || !TimeToGreenPolicy.stopped(engine.signalVehicle, SystemClock.elapsedRealtime())) {
                snapshot = null
                delay(700L)
                continue
            }
            snapshot = withContext(Dispatchers.IO) { TimeToGreenFeed.fetch() }
            delay(700L)
        }
    }
    return TimeToGreenPolicy.seconds(engine.signalVehicle, snapshot, System.currentTimeMillis(), SystemClock.elapsedRealtime())
}

@Composable
internal fun TimeToGreenChip(seconds: Int) {
    val c = LocalVw.current
    Text(L.t("Est. green in {0} s", seconds.toString()), color = c.text,
        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.panel(6.dp, RoundedCornerShape(14.dp), c.surface).padding(horizontal = 10.dp, vertical = 6.dp))
}
