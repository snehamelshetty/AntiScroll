package com.antiscroll.app.accessibility

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON",     // HTC/some Samsung
            "com.htc.intent.action.QUICKBOOT_POWERON" -> { // HTC
                Log.d("AntiScroll", "Boot received — starting services")
                // Start KeepAlive service — this is the root of everything
                KeepAliveService.start(context)
                // Schedule the alarm ping for resilience
                KeepAliveService.scheduleAlarmPing(context)
                // Start quote notifications
                val quotes = Intent(context, QuoteNotificationService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(quotes)
                } else {
                    context.startService(quotes)
                }
            }
        }
    }
}