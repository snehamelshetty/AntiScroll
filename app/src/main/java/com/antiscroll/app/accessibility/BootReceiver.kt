package com.antiscroll.app.accessibility

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Log.d("AntiScroll", "Boot/update received — starting services")
            // Start KeepAlive (which keeps accessibility service alive)
            val keepAlive = Intent(context, KeepAliveService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(keepAlive)
            } else {
                context.startService(keepAlive)
            }
            // Start quote service
            val quotes = Intent(context, QuoteNotificationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(quotes)
            } else {
                context.startService(quotes)
            }
        }
    }
}