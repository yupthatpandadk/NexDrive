package com.headunit.launcher.ui

import com.headunit.launcher.L

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.togetherWith
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OfflineRouter
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.mapSource
import com.headunit.launcher.setApiKey
import kotlinx.coroutines.delay

private class SetupStep(val title: String, val sub: String, val icon: ImageVector)

private val setupSteps = listOf(
    SetupStep(L.t("Welcome to NexDrive"), L.t("A few quick steps and you're ready to drive"), Icons.Rounded.Navigation),
    SetupStep(L.t("Map keys"), L.t("Mapbox for the map and routes, TomTom for search"), Icons.Rounded.VpnKey),
    SetupStep(L.t("Home and work"), L.t("One tap to either from the map"), Icons.Rounded.Home),
    SetupStep(L.t("Offline pack"), L.t("Routes and search with no signal"), Icons.Rounded.CloudDownload),
    SetupStep(L.t("Permissions"), L.t("Your position and the guidance notification"), Icons.Rounded.Shield),
)

/** First-run setup: map key, home and work, the offline pack and permissions, one step at a time. Every step can be skipped. */
@Composable
fun SetupScreen(prefs: Prefs, engine: NavEngine, onDone: () -> Unit) {
    val base = LocalVw.current
    val v = remember(base) { navVw(base) }
    CompositionLocalProvider(LocalVw provides v) { SetupBody(prefs, engine, onDone) }
}

@Composable
private fun SetupBody(prefs: Prefs, engine: NavEngine, onDone: () -> Unit) {
    val c = LocalVw.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    val last = setupSteps.size - 1
    // the keys step is left out when the app has its own Mapbox key (unless it's the choice of Plus or the free version)
    val noKeys = com.headunit.launcher.MapboxRest.builtIn && !com.headunit.launcher.Plus.offered
    fun beside(from: Int, by: Int) = (from + by).let { if (it == 1 && noKeys) it + by else it }
    fun finish() { engine.results = emptyList(); prefs.put(PreferenceKeys.SETUP_DONE, true); prefs.put(PreferenceKeys.FORCESETUP, false); onDone() }
    // a soft glow of the brand blue behind everything
    val glow = androidx.compose.ui.graphics.Brush.radialGradient(listOf(NexBlue.copy(alpha = 0.22f), Color.Transparent), radius = 1400f,
        center = androidx.compose.ui.geometry.Offset(0f, 0f))
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(c.bg).background(glow), contentAlignment = Alignment.Center) {
        // phones: the whole screen; wide head units: a card in the middle
        val wide = maxWidth >= 600.dp
        val outer = if (wide) Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(24.dp).shadow(16.dp, RoundedCornerShape(32.dp))
            .clip(RoundedCornerShape(32.dp)).background(c.panel).border(1.dp, c.line, RoundedCornerShape(32.dp)).padding(28.dp)
        else Modifier.fillMaxSize().androidxSafe().padding(horizontal = 22.dp, vertical = 16.dp)
        Column(outer) {
            // progress, and Skip
            Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                setupSteps.indices.filter { !(it == 1 && noKeys) }.forEach { i ->
                    val w by androidx.compose.animation.core.animateDpAsState(if (i == step) 26.dp else 8.dp, androidx.compose.animation.core.tween(220), label = "dot")
                    Box(Modifier.height(8.dp).width(w).clip(RoundedCornerShape(50))
                        .then(if (i <= step) Modifier.background(NexGradient) else Modifier.background(c.tile)))
                }
                Box(Modifier.weight(1f))
                if (step < last) Text(L.t("Skip setup"), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { finish() }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            androidx.compose.animation.AnimatedContent(
                targetState = step,
                modifier = if (wide) Modifier else Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60)) +
                        androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(260)) { dir * it / 12 }) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
                label = "setup",
            ) { s ->
                Column(Modifier.fillMaxWidth().padding(top = 18.dp).then(if (wide) Modifier.heightIn(min = 300.dp, max = 470.dp) else Modifier.fillMaxSize())
                    .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (s == 0) WelcomeStep()
                    else {
                        // (NexDrive on Play: the keys step is the choice between Plus and the free version)
                        val plusStep = s == 1 && com.headunit.launcher.Plus.offered
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(NexGradient), contentAlignment = Alignment.Center) {
                            Icon(setupSteps[s].icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Column {
                            Text(if (plusStep) L.t("How you'd like to navigate") else setupSteps[s].title, color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                            Text(if (plusStep) L.t("NexDrive Plus or the free version") else setupSteps[s].sub, color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                        when (s) {
                            1 -> if (com.headunit.launcher.Plus.offered) PlusStep() else KeyStep(prefs, engine)
                            2 -> HomeWorkStep(engine)
                            3 -> PackStep(prefs, engine)
                            else -> PermissionStep()
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) Box(Modifier.height(56.dp).clip(RoundedCornerShape(50)).background(c.tile).clickable { engine.results = emptyList(); step = beside(step, -1) }
                    .padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
                    Text(L.t("Back"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                val label = if (step == 0) L.t("Get started") else if (step < last) L.t("Next") else L.t("Start driving")
                Box(Modifier.weight(1f).height(56.dp).shadow(10.dp, RoundedCornerShape(50), ambientColor = NexBlue, spotColor = NexBlue)
                    .clip(RoundedCornerShape(50)).background(NexGradient)
                    .clickable { engine.results = emptyList(); if (step < last) step = beside(step, 1) else finish() }, contentAlignment = Alignment.Center) {
                    Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/** Keeps the setup clear of the status bar and the navigation bar on phones. */
private fun Modifier.androidxSafe(): Modifier = this.then(Modifier.statusBarsPadding().navigationBarsPadding())

@Composable
private fun SetupPoint(text: String) {
    val c = LocalVw.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(20.dp))
        Text(text, color = c.text, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
    }
}

/** NexDrive's N, in the logo's blue-to-cyan gradient. */
@Composable
internal fun NexLogo(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        // the mark's outline, in a 40 x 56 box
        val pts = listOf(0f to 6.5f, 23.2f to 33.4f, 40.2f to 0f, 40.2f to 37.1f, 23.2f to 56f, 9.6f to 32.8f, 9.6f to 44.7f, 0f to 44.7f)
        val k = minOf(size.width / 40.2f, size.height / 56f)
        val ox = (size.width - 40.2f * k) / 2f; val oy = (size.height - 56f * k) / 2f
        val path = androidx.compose.ui.graphics.Path().apply {
            pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(ox + x * k, oy + y * k) else lineTo(ox + x * k, oy + y * k) }
            close()
        }
        drawPath(path, androidx.compose.ui.graphics.Brush.linearGradient(listOf(NexBlue, Color(0xFF5BD3FA)),
            start = androidx.compose.ui.geometry.Offset(ox, oy + 44.7f * k), end = androidx.compose.ui.geometry.Offset(ox + 40.2f * k, oy)))
    }
}

/** One thing NexDrive does, on its own card with an icon. */
@Composable
private fun FeatureCard(icon: ImageVector, tint: Color, text: String) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.tile).border(1.dp, c.line, RoundedCornerShape(18.dp))
        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(23.dp))
        }
        Text(text, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, modifier = Modifier.padding(start = 14.dp))
    }
}

@Composable
private fun WelcomeStep() {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = 6.dp).size(96.dp).shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = NexBlue, spotColor = NexBlue)
            .clip(RoundedCornerShape(28.dp)).background(c.panel).border(1.dp, c.line, RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
            NexLogo(Modifier.size(width = 44.dp, height = 58.dp))
        }
        Text(L.t("Welcome to NexDrive"), color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 20.dp))
        val slogan = com.headunit.launcher.BuildConfig.APP_SLOGAN
        if (slogan.isNotBlank()) Text(slogan.uppercase(), color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
            modifier = Modifier.padding(top = 6.dp))
        Text(L.t("A few quick steps and you're ready to drive"), color = c.sub, fontSize = 15.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
    }
    Spacer(Modifier.height(4.dp))
    FeatureCard(Icons.Rounded.Traffic, Color(0xFF5BD3FA), L.t("Live traffic and faster routes as you drive"))
    FeatureCard(Icons.Rounded.ForkRight, Color(0xFFB79CFF), L.t("Lane guidance, junction signs and speed warnings"))
    FeatureCard(Icons.Rounded.CloudOff, Color(0xFF6FE3A0), L.t("Offline routes and search for when signal drops"))
    Text(L.t("Everything here can be changed later in Settings."), color = c.sub, fontSize = 13.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun KeyStep(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    Text(L.t("NexDrive uses Mapbox for the map, live traffic, search and routes. It needs your own free Mapbox access token, so the map runs on your Mapbox account (it's free for personal use)."), color = c.text, fontSize = 15.sp)
    Text(L.t("1. Go to account.mapbox.com and sign up or log in\n2. Open Tokens and copy your Default public token (it starts pk.)\n3. Paste it here"), color = c.sub, fontSize = 14.sp)
    var k by remember { mutableStateOf(prefs.s(PreferenceKeys.MAPBOX_TOKEN, "")) }
    SField(k, { k = it; prefs.put(PreferenceKeys.MAPBOX_TOKEN, com.headunit.launcher.MapboxRest.clean(it)) }, placeholder = L.t("Mapbox access token (pk.…)"), width = 560.dp, fill = true)
    val t = k.trim()
    when {
        t.isEmpty() -> Text(L.t("Without a token the map stays blank; routes can still come from the offline pack."), color = c.sub, fontSize = 13.sp)
        t.startsWith("sk.") -> Text(L.t("That's a secret token: use the public one (pk.) here."), color = Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        !com.headunit.launcher.MapboxRest.looksValid(t) -> Text(L.t("That doesn't look like a whole token yet: it's a long code starting pk."), color = Warn, fontSize = 13.sp)
        !com.headunit.launcher.MapboxRest.looksWhole(com.headunit.launcher.MapboxRest.clean(t)) -> Text(L.t("Part of that token looks missing or mistyped. Copy it again with the copy button at account.mapbox.com › Tokens."), color = Warn, fontSize = 13.sp)
        else -> SetupPoint(L.t("Token added: the map shows as soon as you finish setup"))
    }
    Spacer(Modifier.height(10.dp))
    Text(L.t("TomTom key"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    Text(L.t("Address search uses TomTom, as NexDrive always has: it finds house numbers, postcodes and businesses most accurately. TomTom is also the backup for routes and traffic. The key is free."), color = c.text, fontSize = 15.sp)
    Text(L.t("1. Go to developer.tomtom.com and sign up or log in\n2. Open your Dashboard (Keys) and copy your API key\n3. Paste it here"), color = c.sub, fontSize = 14.sp)
    var tk by remember { mutableStateOf(prefs.s(PreferenceKeys.API_KEY, "")) }
    SField(tk, { tk = it; prefs.setApiKey(it) }, placeholder = L.t("TomTom API key"), width = 560.dp, fill = true)
    if (tk.isBlank()) Text(L.t("Without it, search uses Mapbox and OpenStreetMap instead, which miss more house numbers. You can add it later in Settings › Keys & accounts."), color = c.sub, fontSize = 13.sp)
    else SetupPoint(L.t("TomTom key added: search uses TomTom"))
}

/** NexDrive on Play: Plus (opens the subscribe screen) or the free OpenStreetMap version (a country pack, next steps). */
@Composable
private fun PlusStep() {
    val c = LocalVw.current
    var open by remember { mutableStateOf(false) }
    if (open) PlusDialog { open = false }
    PlusChoice(onPlus = { open = true }, onFree = {})
    Text(if (com.headunit.launcher.Plus.active) L.t("Plus is on: everything's ready, with no keys to set up.")
        else L.t("With the free version, download your country in the Offline pack step: it's what plans your routes."), color = c.sub, fontSize = 13.sp)
}

@Composable
private fun HomeWorkStep(engine: NavEngine) {
    val c = LocalVw.current
    var which by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    var rev by remember { mutableIntStateOf(0) }
    LaunchedEffect(q) { if (q.length >= 3) { delay(450); engine.search(q, typed = true) } else engine.results = emptyList() }
    @Suppress("UNUSED_VARIABLE") val r = rev
    // where to look: the country you're in (worked out from the GPS) or anywhere
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(L.t("Search in"), color = c.sub, fontSize = 14.sp)
        Segmented(searchCountryOptions(engine), searchCountryValue(engine.prefs)) { engine.prefs.put(PreferenceKeys.COUNTRY, it); if (q.length >= 3) engine.search(q) }
    }
    for ((slot, label, icon) in listOf(Triple("home", L.t("Home"), Icons.Rounded.Home), Triple("work", L.t("Work"), Icons.Rounded.Work))) {
        val cur = engine.places.slot(slot)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (which == slot) c.accent.copy(alpha = 0.14f) else c.tile)
                .clickable { which = slot; q = "" }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = if (cur != null) c.accent else c.sub, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(label, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(cur?.let { it.name + if (it.sub.isNotBlank()) ", " + it.sub else "" } ?: L.t("Not set · tap to search"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (cur != null) Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(22.dp))
        }
        if (which == slot) {
            SField(q, { q = it }, placeholder = L.t(if (slot == "work") "Search for your work address or postcode" else "Search for your home address or postcode"), width = 640.dp, fill = true)
            engine.results.take(5).forEach { p ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                        engine.places.setSlot(slot, p); which = null; q = ""; engine.results = emptyList(); rev++
                    }.padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Column {
                        Text(p.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PackStep(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val rev = engine.packRev
    @Suppress("UNUSED_VARIABLE") val pick = prefs.s(PreferenceKeys.PACK_REGION, "")
    val region = engine.chosenPack()
    var picking by remember { mutableStateOf(false) }
    val installed = region.id in engine.installedPacks()
    Text(L.t("Download the pack once on Wi-Fi and routes, search, speed limits and cameras keep working with no signal. It's a large download (a few GB), so it's best done at home."), color = c.text, fontSize = 15.sp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(region.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        SButton(L.t("Change area")) { picking = true }
    }
    if (picking) PackPickerDialog(region, { prefs.put(PreferenceKeys.PACK_REGION, it.id) }, engine.fix?.pos ?: engine.map.center()) { picking = false }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (installed && !engine.packBusy) SetupPoint(L.t("Offline pack installed"))
        else SButton(if (engine.packBusy) L.t("Downloading…") else L.t("Download now"), primary = true) {
            engine.downloadRegion(region)
        }
        if (!engine.onWifi() && !installed) Text(L.t("You're not on Wi-Fi"), color = Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    if (engine.packBusy) LinearProgressIndicator(color = c.accent, trackColor = c.tile, modifier = Modifier.fillMaxWidth())
    if (engine.packStatus.isNotBlank()) Text(engine.packStatus + if (engine.packBusy) L.t(" · it carries on if you continue") else "", color = c.sub, fontSize = 13.sp)
    Text(L.t("You can do this later in Settings › Offline maps."), color = c.sub, fontSize = 13.sp)
}

@Composable
private fun PermissionStep() {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    @Suppress("UNUSED_VARIABLE") val t = tick
    fun has(p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    val loc = has(Manifest.permission.ACCESS_FINE_LOCATION)
    val notif = android.os.Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS)
    @Composable
    fun row(title: String, sub: String, ok: Boolean, perms: Array<String>) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.tile).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(sub, color = c.sub, fontSize = 13.sp)
            }
            if (ok) Icon(Icons.Rounded.Check, L.t("Allowed"), tint = Good, modifier = Modifier.size(24.dp))
            else SButton(L.t("Allow"), primary = true) { try { ask.launch(perms) } catch (e: Exception) { } }
        }
    }
    row(L.t("Location"), L.t("Needed to show where you are and guide you"), loc, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    if (android.os.Build.VERSION.SDK_INT >= 33) row(L.t("Notifications"), L.t("So guidance keeps going when you switch apps"), notif, arrayOf(Manifest.permission.POST_NOTIFICATIONS))
    if (!loc) Text(L.t("If the Allow button does nothing, the permission was turned down before: allow it in Settings › About & backup › App permissions."), color = c.sub, fontSize = 13.sp)
}
