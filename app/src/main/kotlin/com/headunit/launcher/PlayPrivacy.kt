package com.headunit.launcher

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** User-visible disclosure before sensitive permission prompts; policy text is bundled for offline access. */
object PlayPrivacy {
    const val supportUri = "mailto:yupthatpanda@gmail.com"

    private var activeDisclosure: AlertDialog? = null

    fun dismissDisclosure() {
        activeDisclosure?.dismiss()
        activeDisclosure = null
    }

    private fun explain(context: Context, title: Int, message: Int, onContinue: () -> Unit) {
        if (BuildConfig.STORE == "play" && RouteSync.phoneRestricted) return
        dismissDisclosure()
        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(R.string.privacy_decline, null)
            .setPositiveButton(R.string.privacy_continue) { _, _ ->
                if (BuildConfig.STORE != "play" || !RouteSync.phoneRestricted) onContinue()
            }.create()
        activeDisclosure = dialog
        dialog.setOnDismissListener { if (activeDisclosure === dialog) activeDisclosure = null }
        dialog.show()
    }

    fun explainLocation(context: Context, onContinue: () -> Unit) =
        explain(context, R.string.privacy_location_title, R.string.privacy_location_message, onContinue)

    fun explainMic(context: Context, onContinue: () -> Unit) =
        explain(context, R.string.privacy_mic_title, R.string.privacy_mic_message, onContinue)

    fun explainMedia(context: Context, onContinue: () -> Unit) =
        explain(context, R.string.privacy_media_title, R.string.privacy_media_message, onContinue)

    fun explainBattery(context: Context, onContinue: () -> Unit) =
        explain(context, R.string.privacy_battery_title, R.string.privacy_battery_message, onContinue)

    fun showPolicy(context: Context) {
        if (BuildConfig.STORE == "play" && RouteSync.phoneRestricted) return
        dismissDisclosure()
        val content = try {
            context.assets.open("PRIVACY.md").bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            context.getString(R.string.privacy_unavailable)
        }
        val dialog = AlertDialog.Builder(context).setTitle(R.string.privacy_title)
            .setMessage(content)
            .setNegativeButton(android.R.string.ok, null).create()
        activeDisclosure = dialog
        dialog.setOnDismissListener { if (activeDisclosure === dialog) activeDisclosure = null }
        dialog.show()
    }

    fun openSupport(context: Context) {
        try {
            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(supportUri)))
        } catch (_: Exception) {
            Toast.makeText(context, "yupthatpanda@gmail.com", Toast.LENGTH_LONG).show()
        }
    }
}
