package com.headunit.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/** NexDrive's brand blue and cyan (the logo's gradient): the turn card runs from one to the other. */
val NexBlue = Color(0xFF2D74E8)
val NexCyan = Color(0xFF4CC3F7)
/** The turn card's main colour (and a deeper blue for its lane and "then" rows). */
val GmGreen = NexBlue
val GmGreenDeep = Color(0xFF1B4C9E)
/** The brand gradient, for the turn card and other highlighted cards. */
val NexGradient: androidx.compose.ui.graphics.Brush get() = androidx.compose.ui.graphics.Brush.linearGradient(listOf(NexBlue, NexCyan))

/** True while the Modern map colours are selected. */
val NavEngine.immersive: Boolean get() = prefs.s(PreferenceKeys.MAP_THEME, "immersive") == "immersive"

/** Surface of floating pills and chips: near-black at night, white by day. */
@Composable
fun immSurface(): Color = if (LocalVw.current.dark) Color(0xFF121A29) else Color(0xFFFFFFFF)

/**
 * The palette shared by the map screen and the settings: soft charcoal-blue at night, clean white by day,
 * with a Google-like blue accent.
 */
fun navVw(c: Vw): Vw =
    if (c.dark) c.copy(
        bg = Color(0xFF0B111C), panel = Color(0xFF0D1421),
        surface = Color(0xFF121A29), surface2 = Color(0xFF162238), tile = Color(0xFF172338),
        text = Color(0xFFEAF2FF), sub = Color(0xFF8FA6C8), accent = Color(0xFF5BD3FA), line = Color(0x2E8FA6C8),
        onBg = Color(0xFFEAF2FF), onBgSub = Color(0xFF8FA6C8),
    ) else c.copy(
        bg = Color(0xFFEEF1F7), panel = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF), surface2 = Color(0xFFF2F4FA), tile = Color(0xFFEDF0F7),
        text = Color(0xFF1C2130), sub = Color(0xFF5E667A), accent = Color(0xFF2D74E8), line = Color(0x14000000),
        onBg = Color(0xFF1C2130), onBgSub = Color(0xFF5E667A),
    )

/**
 * Glass panels: the cards turn see-through and pick up the colours of the map under them, with a slightly brighter edge.
 * Real blur is too slow for a head unit, so this is a tinted see-through look; text keeps full contrast.
 */
fun glassVw(c: Vw): Vw =
    if (c.dark) c.copy(surface = Color(0xB8121A29), tile = Color(0x99172338), line = Color(0x338FA6C8))
    else c.copy(surface = Color(0xC7FFFFFF), tile = Color(0xB3EEF1F8), line = Color(0x26000000))

/**
 * A floating card: clipped to its shape and filled. Solid cards get a soft drop shadow; see-through (glass) cards don't,
 * because the shadow would show through the fill as a faint ring and corner lines.
 */
fun Modifier.panel(elev: Dp, shape: Shape, fill: Color): Modifier =
    (if (fill.alpha >= 0.99f) this.shadow(elev, shape) else this).clip(shape).background(fill)
