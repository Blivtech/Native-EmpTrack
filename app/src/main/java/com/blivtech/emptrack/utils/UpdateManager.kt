package com.blivtech.emptrack.utils

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Google Play In-App Update — IMMEDIATE (force/blocking) flow.
 *
 * IMMEDIATE = full-screen Google UI that blocks the app until the user updates.
 * Google checks the Play Store listing automatically — no backend/version number needed.
 *
 * Usage in an Activity (e.g. SplashActivity or HomeActivity):
 *   private lateinit var updateManager: UpdateManager
 *   override fun onCreate(...) {
 *       updateManager = UpdateManager(this, REQ_UPDATE)
 *       updateManager.checkForUpdate()
 *   }
 *   override fun onResume() { super.onResume(); updateManager.resumeIfUpdating() }
 *   override fun onActivityResult(requestCode, resultCode, data) {
 *       super.onActivityResult(...)
 *       updateManager.handleResult(requestCode, resultCode) { /* user cancelled a forced update */ }
 *   }
 */
class UpdateManager(
    private val activity: Activity,
    private val requestCode: Int = 1001
) {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(activity)

    /** Start a check; if an update exists → launch the IMMEDIATE (blocking) flow. */
    fun checkForUpdate() {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
            val canImmediate = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            if (available && canImmediate) {
                startImmediate(info)
            }
        }.addOnFailureListener { e ->
            Log.e("UpdateManager", "update check failed: ${e.message}")
        }
    }

    private fun startImmediate(info: com.google.android.play.core.appupdate.AppUpdateInfo) {
        try {
            appUpdateManager.startUpdateFlowForResult(
                info,
                activity,
                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
                requestCode
            )
        } catch (e: IntentSender.SendIntentException) {
            Log.e("UpdateManager", "startUpdateFlow failed: ${e.message}")
        }
    }

    /** In onResume: if an IMMEDIATE update was already in progress, resume it (Google requires this). */
    fun resumeIfUpdating() {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                startImmediate(info)
            }
        }
    }

    /**
     * In onActivityResult: for a FORCED update, if the user cancelled or it failed,
     * call onCancelledOrFailed() — typically re-check or close the app (can't let them in).
     */
    fun handleResult(reqCode: Int, resultCode: Int, onCancelledOrFailed: () -> Unit) {
        if (reqCode != requestCode) return
        if (resultCode != Activity.RESULT_OK) {
            // user cancelled / download failed — force flow: block
            onCancelledOrFailed()
        }
    }

    /** Open the Play Store listing manually (fallback button). */
    fun openPlayStore() {
        val pkg = activity.packageName
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW,
                android.net.Uri.parse("market://details?id=$pkg")))
        } catch (e: android.content.ActivityNotFoundException) {
            activity.startActivity(Intent(Intent.ACTION_VIEW,
                android.net.Uri.parse("https://play.google.com/store/apps/details?id=$pkg")))
        }
    }
}
