package com.headunit.launcher.car

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.ParkedOnlyOnClickListener
import androidx.car.app.model.Template
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.headunit.launcher.R

/**
 * No phone interaction while driving: the Android Auto host, not GPS speed or a guessed driving
 * state, enforces the parked-only permission action. Do not start the map or location service until
 * precise location has been granted.
 */
internal class CarLocationPermissionScreen(
    carContext: CarContext,
    private val navigationScreen: () -> Screen,
) : Screen(carContext) {
    private val handler = Handler(Looper.getMainLooper())
    private var transitioned = false
    private var requestFailed = false

    // A user can also grant permission in Android settings while parked. Recheck when visible,
    // including after the host's permission dialog; do not make a second phone request automatically.
    private val checkPermission = object : Runnable {
        override fun run() {
            if (transitioned || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
            if (hasPreciseLocation(carContext)) continueToNavigation()
            else handler.postDelayed(this, 1000L)
        }
    }

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                handler.removeCallbacks(checkPermission)
                handler.post(checkPermission)
            }
            override fun onStop(owner: LifecycleOwner) {
                handler.removeCallbacks(checkPermission)
            }
            override fun onDestroy(owner: LifecycleOwner) {
                handler.removeCallbacks(checkPermission)
            }
        })
    }

    private fun continueToNavigation() {
        if (transitioned || lifecycle.currentState == Lifecycle.State.DESTROYED ||
            !hasPreciseLocation(carContext)) return
        transitioned = true
        // Push before removing: the ScreenManager cannot remove its only screen. Navigation
        // becomes the root so Back and popToRoot no longer return to the permission screen.
        screenManager.push(navigationScreen())
        screenManager.remove(this)
    }

    private fun requestLocationWhileParked() {
        if (transitioned) return
        if (hasPreciseLocation(carContext)) {
            continueToNavigation()
            return
        }
        try {
            // Android 12+ requires requesting coarse and fine together for precise location.
            // CarContext itself also refuses requests whenever the host considers them unsafe.
            carContext.requestPermissions(
                listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            ) { _, _ ->
                if (lifecycle.currentState == Lifecycle.State.DESTROYED) return@requestPermissions
                if (hasPreciseLocation(carContext)) continueToNavigation()
                else {
                    requestFailed = true
                    invalidate()
                }
            }
        } catch (_: Exception) {
            requestFailed = true
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        if (hasPreciseLocation(carContext)) {
            return MessageTemplate.Builder(carContext.getString(R.string.car_location_ready))
                .setTitle(carContext.getString(R.string.car_location_title))
                .addAction(Action.Builder().setTitle(carContext.getString(R.string.privacy_continue))
                    .setOnClickListener { continueToNavigation() }.build())
                .build()
        }
        val message = if (requestFailed) R.string.car_location_denied else R.string.car_location_parked_notice
        return MessageTemplate.Builder(carContext.getString(message))
            .setTitle(carContext.getString(R.string.car_location_title))
            .setHeaderAction(Action.APP_ICON)
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.car_location_allow))
                    .setOnClickListener(ParkedOnlyOnClickListener.create { requestLocationWhileParked() })
                    .build()
            )
            .build()
    }

    companion object {
        fun hasPreciseLocation(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    }
}
