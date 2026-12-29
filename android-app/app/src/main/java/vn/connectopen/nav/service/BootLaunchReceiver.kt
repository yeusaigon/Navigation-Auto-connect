package vn.connectopen.nav.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Marks fresh head-unit cold boot so CarNavAccessibilityService can trigger
 * Pair 1 split-screen launch once ignition/boot completes.
 */
class BootLaunchReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            NavServiceState.markBootBroadcastReceived()
        }
    }
}
