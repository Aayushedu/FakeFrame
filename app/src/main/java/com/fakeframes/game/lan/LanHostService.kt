package com.fakeframes.game.lan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.fakeframes.game.MainActivity
import com.fakeframes.game.R

/**
 * Lightweight ForegroundService keeping Host TLS sockets alive during brief screen dimming
 * or phone calls without dropping connected LAN players.
 */
class LanHostService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val roomName = intent?.getStringExtra(EXTRA_ROOM_NAME) ?: "FakeFrames Party Room"
        ensureChannel()
        val notification = buildNotification(roomName)
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            // Gracefully degrade if foreground promotion is disallowed on newer background start rules
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "LAN Room Host",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps your hosted FakeFrames Party LAN room active while playing."
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun buildNotification(roomName: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(this, 0, launchIntent, piFlags)
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("Hosting LAN Room")
            .setContentText("$roomName is active · Tap to return")
            .setContentIntent(pendingIntent)
            .setSmallIcon(R.drawable.ic_lan_host_notif)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "fakeframe_lan_host"
        private const val NOTIFICATION_ID = 4102
        const val EXTRA_ROOM_NAME = "room_name"
        const val ACTION_STOP = "com.fakeframes.game.lan.STOP_HOST"

        fun start(context: Context, roomName: String) {
            val intent = Intent(context, LanHostService::class.java).putExtra(EXTRA_ROOM_NAME, roomName)
            runCatching {
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                val stopIntent = Intent(context, LanHostService::class.java).setAction(ACTION_STOP)
                context.startService(stopIntent)
            }
        }
    }
}
