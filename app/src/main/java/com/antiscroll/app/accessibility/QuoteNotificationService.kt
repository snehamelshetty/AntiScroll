package com.antiscroll.app.accessibility

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.antiscroll.app.MainActivity
import com.antiscroll.app.data.QuoteRepository
import kotlinx.coroutines.*

class QuoteNotificationService : Service() {

    companion object {
        const val FG_NOTIF_ID   = 1001
        const val QUOTE_NOTIF_ID = 1002
        const val CH_FOREGROUND = "antiscroll_fg"
        const val CH_QUOTES     = "antiscroll_quotes"
        const val INTERVAL_MS   = 9 * 60 * 1000L // 9 minutes
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var quoteIndex = 0

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForeground(FG_NOTIF_ID, buildForegroundNotification())
        scope.launch {
            delay(60_000)
            while (isActive) {
                showQuote(QuoteRepository.ALL_QUOTES[quoteIndex % QuoteRepository.ALL_QUOTES.size].text)
                quoteIndex++
                delay(INTERVAL_MS)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { super.onDestroy(); scope.cancel() }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH_FOREGROUND, "AntiScroll Protection",
                NotificationManager.IMPORTANCE_MIN).apply { setSound(null, null) })
            nm.createNotificationChannel(NotificationChannel(CH_QUOTES, "Focus Quotes",
                NotificationManager.IMPORTANCE_DEFAULT).apply { lightColor = 0xFFFF4500.toInt(); enableLights(true) })
        }
    }

    private fun buildForegroundNotification(): Notification {
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CH_FOREGROUND)
            .setContentTitle("AntiScroll Active")
            .setContentText("Protecting you from Shorts")
            .setSmallIcon(android.R.drawable.ic_menu_close_clear_cancel)
            .setContentIntent(pi).setOngoing(true).setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN).build()
    }

    private fun showQuote(text: String) {
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, CH_QUOTES)
            .setContentTitle("Focus Reminder")
            .setContentText("\"$text\"")
            .setStyle(NotificationCompat.BigTextStyle().bigText("\"$text\""))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pi).setAutoCancel(true)
            .setColor(0xFFFF4500.toInt())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
        (getSystemService(NotificationManager::class.java)).notify(QUOTE_NOTIF_ID, n)
    }
}
