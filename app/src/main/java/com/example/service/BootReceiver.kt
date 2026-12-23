package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.BatteryPreferences

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = BatteryPreferences(context).load()
            if (prefs.notificationEnabled || prefs.overlayEnabled) {
                BatteryMonitorService.sync(context, prefs)
            }
        }
    }
}
