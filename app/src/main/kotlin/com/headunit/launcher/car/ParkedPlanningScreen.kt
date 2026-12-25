package com.headunit.launcher.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.OnClickListener
import androidx.car.app.model.ParkedOnlyOnClickListener
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.Lifecycle
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.R
import com.headunit.launcher.RouteSync
import com.headunit.launcher.SharedTarget
import com.headunit.launcher.ExternalLinks
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Android Auto offers a parked-only click guard, not a continuous vehicle-park signal.
 * Use that guard for every planning action; never grant a persistent phone unlock.
 */
internal fun parkedClick(only: Boolean, action: () -> Unit): OnClickListener =
    if (only) ParkedOnlyOnClickListener.create { action() } else OnClickListener { action() }

internal fun parkedResult(ctx: CarContext, ok: Boolean) {
    try {
        CarToast.makeText(ctx, ctx.getString(if (ok) R.string.car_parked_updated else R.string.car_parked_update_failed),
            CarToast.LENGTH_SHORT).show()
    } catch (_: Exception) { }
}

internal fun commitCarStop(ctx: CarContext, e: NavEngine, place: Place, next: Boolean = false, result: (Boolean) -> Unit) {
    val dest = e.dest
    if (dest == null || e.route == null || (next && !e.driving())) {
        parkedResult(ctx, false)
        result(false)
        return
    }
    val current = e.via.toList()
    val stops = if (next) listOf(place) + current else current + place
    e.updateCarTemplateStops(dest, current, stops) { ok ->
        parkedResult(ctx, ok)
        result(ok)
    }
}

/** Keep all actions available even if a particular host permits only a short list. */
internal abstract class ParkedListScreen(ctx: CarContext) : Screen(ctx) {
    private var page = 0

    protected fun buildList(title: String, rows: List<Row>, empty: String = ""): Template {
        val max = try {
            carContext.getCarService(ConstraintManager::class.java).getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        } catch (_: Exception) { 6 }
        val cap = max.coerceIn(1, 12)
        val pages = ((rows.size + cap - 1) / cap).coerceAtLeast(1)
        page = page.coerceIn(0, pages - 1)
        val list = ItemList.Builder()
        if (empty.isNotBlank()) list.setNoItemsMessage(empty)
        for (row in rows.drop(page * cap).take(cap)) list.addItem(row)
        val builder = ListTemplate.Builder().setTitle(title).setHeaderAction(Action.BACK).setSingleList(list.build())
        if (pages > 1) builder.setActionStrip(ActionStrip.Builder().addAction(Action.Builder()
            .setTitle(carContext.getString(R.string.car_parked_more))
            .setOnClickListener(parkedClick(true) { page = (page + 1) % pages; invalidate() }).build()).build())
        return builder.build()
    }

    protected fun row(title: String, subtitle: String? = null, action: () -> Unit): Row {
        val builder = Row.Builder().setTitle(title)
        if (!subtitle.isNullOrBlank()) builder.addText(subtitle)
        return builder.setOnClickListener(parkedClick(true, action)).build()
    }
}

/** Full route planning on the host's supported templates while parked. */
internal class ParkedPlanningScreen(ctx: CarContext, private val holder: CarHolder) : ParkedListScreen(ctx) {
    override fun onGetTemplate(): Template {
        val e = holder.engine
        val rows = ArrayList<Row>()
        val route = e != null && e.route != null && e.dest != null
        rows += row(carContext.getString(R.string.car_parked_destination), L.t("Type or say where to")) {
            screenManager.push(SearchScreen(carContext, holder, parkedOnly = true))
        }
        if (route) {
            rows += row(carContext.getString(R.string.car_parked_add_stop), e?.dest?.name) {
                if (holder.engine?.route != null) screenManager.push(SearchScreen(carContext, holder, mode = "stop", parkedOnly = true))
                else parkedResult(carContext, false)
            }
            rows += row(carContext.getString(R.string.car_parked_edit_stops), e?.via?.joinToString(" › ") { it.name }) {
                if (holder.engine?.route != null) screenManager.push(ParkedStopsScreen(carContext, holder))
                else parkedResult(carContext, false)
            }
        }
        for ((kind, title) in listOf(
            "charging" to L.t("Charging"), "fuel" to L.t("Fuel"), "food" to L.t("Food"), "coffee" to L.t("Coffee"),
            "parking" to L.t("Parking"), "services" to L.t("Services")
        )) {
            rows += row(title, if (route) carContext.getString(R.string.car_parked_add_stop) else L.t("Nearby")) {
                screenManager.push(NearbyScreen(carContext, holder, kind, parkedOnly = true, addAsStop = holder.engine?.route != null))
            }
        }
        return buildList(carContext.getString(R.string.car_parked_planner), rows)
    }
}

private class ParkedStopsScreen(ctx: CarContext, private val holder: CarHolder) : ParkedListScreen(ctx) {
    override fun onGetTemplate(): Template {
        val e = holder.engine
        val dest = e?.dest
        val stops = e?.via?.toList().orEmpty()
        val rows = if (e == null || dest == null || e.route == null || e.busy) emptyList() else stops.mapIndexed { index, p ->
            row("${index + 1}. ${p.name}", p.sub) {
                val current = holder.engine
                if (current != null && current.dest == dest && current.via == stops && current.route != null && !current.busy) {
                    screenManager.push(ParkedStopOptions(carContext, current, dest, stops, index))
                } else { parkedResult(carContext, false); invalidate() }
            }
        }
        return buildList(carContext.getString(R.string.car_parked_edit_stops), rows, carContext.getString(R.string.car_parked_no_stops))
    }
}

/** Each operation requires the host to certify that it may execute now, not merely when this screen was opened. */
private class ParkedStopOptions(ctx: CarContext, private val engine: NavEngine, private val dest: Place,
    private val original: List<Place>, private val index: Int) : ParkedListScreen(ctx) {
    private var applying = false
    private fun apply(stops: List<Place>) {
        if (applying) return
        applying = true
        engine.updateCarTemplateStops(dest, original, stops) { ok ->
            applying = false
            parkedResult(carContext, ok)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                if (ok) screenManager.popToRoot() else invalidate()
            }
        }
    }

    override fun onGetTemplate(): Template {
        val rows = ArrayList<Row>()
        if (index > 0) rows += row(carContext.getString(R.string.car_parked_move_up)) {
            apply(original.toMutableList().apply { add(index - 1, removeAt(index)) })
        }
        if (index < original.lastIndex) rows += row(carContext.getString(R.string.car_parked_move_down)) {
            apply(original.toMutableList().apply { add(index + 1, removeAt(index)) })
        }
        rows += row(carContext.getString(R.string.car_parked_remove_stop)) {
            apply(original.toMutableList().apply { removeAt(index) })
        }
        return buildList(original[index].name, rows)
    }
}

/** A user-initiated share from the phone is only a pending destination. The host controls when it may be acted on. */
internal class SharedDestinationScreen(ctx: CarContext, private val holder: CarHolder,
    private val handoff: RouteSync.PhoneHandoff) : ParkedListScreen(ctx) {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var target: SharedTarget? = null
    private var loading = true
    private val worker = Thread {
        val parsed = try { ExternalLinks.parse(handoff.text) } catch (_: Exception) { null }
        handler.post {
            if (lifecycle.currentState == Lifecycle.State.DESTROYED) return@post
            target = parsed
            loading = false
            invalidate()
        }
    }.apply { isDaemon = true }
    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) { worker.interrupt(); handler.removeCallbacksAndMessages(null) }
        })
        worker.start()
    }

    private fun select(asStop: Boolean) {
        val e = holder.engine ?: return
        val t = target ?: return
        if (!RouteSync.consumePhoneHandoff(handoff)) { parkedResult(carContext, false); invalidate(); return }
        val coords = t.pos
        val query = t.query?.trim().orEmpty()
        if (coords != null && coords.lat in -90.0..90.0 && coords.lon in -180.0..180.0) {
            val p = Place(t.name.take(120).ifBlank { L.t("Destination") }, L.t("Shared from another app"), coords)
            if (asStop) commitCarStop(carContext, e, p) { if (it && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) screenManager.popToRoot() else invalidate() }
            else { e.startRoute(p); screenManager.popToRoot() }
        } else if (query.isNotBlank()) {
            screenManager.pop()
            screenManager.push(SearchScreen(carContext, holder, initial = query.take(120), mode = if (asStop) "stop" else "", parkedOnly = true))
        } else { parkedResult(carContext, false); invalidate() }
    }

    override fun onGetTemplate(): Template {
        val title = carContext.getString(R.string.car_shared_destination)
        if (RouteSync.pendingPhoneHandoff() !== handoff) return buildList(title, emptyList(), carContext.getString(R.string.car_shared_expired))
        if (loading) return ListTemplate.Builder().setTitle(title).setHeaderAction(Action.BACK).setLoading(true).build()
        val t = target
        val rows = ArrayList<Row>()
        if (t != null && (t.pos != null || !t.query.isNullOrBlank())) {
            rows += row(carContext.getString(R.string.car_parked_destination), t.name.take(120)) { select(false) }
            if (holder.engine?.route != null) rows += row(carContext.getString(R.string.car_parked_add_stop), t.name.take(120)) { select(true) }
        }
        rows += row(carContext.getString(R.string.car_shared_dismiss)) { RouteSync.consumePhoneHandoff(handoff); screenManager.pop() }
        return buildList(title, rows)
    }
}
