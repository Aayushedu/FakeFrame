package com.fakeframes.game.lan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.fakeframes.game.MainActivity
import com.fakeframes.game.R

/**
 * Lightweight ForegroundService keeping LAN Host/Client sockets alive while the phone is locked
 * for 5+ minutes using a bounded partial WakeLock + WifiLock.
 */
class LanHostService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            releaseLocks()
            stopSelf()
            return START_NOT_STICKY
        }
        val roomName = intent?.getStringExtra(EXTRA_ROOM_NAME) ?: "FakeFrames Party Room"
        val isHost = intent?.getBooleanExtra(EXTRA_IS_HOST, true) ?: true
        ensureChannel()
        val notification = buildNotification(roomName, isHost)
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
            // Gracefully degrade if foreground promotion is disallowed on strict background rules
        }
        acquireLocks()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseLocks()
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun acquireLocks() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (wakeLock == null && pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "fakeframe:lan_session").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                // Keep alive for up to 15 minutes while a game/lobby is open
                wakeLock?.acquire(15L * 60L * 1000L)
            }
        }
        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiLock == null && wm != null) {
                val mode = if (Build.VERSION.SDK_INT >= 29) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "fakeframe:lan_wifi").apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
        wakeLock = null
        wifiLock = null
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "LAN Room Session",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps your active FakeFrames Party LAN session connected while locked."
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun buildNotification(roomName: String, isHost: Boolean): Notification {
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
            .setContentTitle(if (isHost) "Hosting LAN Room" else "Connected to LAN Room")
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
        const val EXTRA_IS_HOST = "is_host"
        const val ACTION_STOP = "com.fakeframes.game.lan.STOP_HOST"

        fun start(context: Context, roomName: String, isHost: Boolean = true) {
            val intent = Intent(context, LanHostService::class.java)
                .putExtra(EXTRA_ROOM_NAME, roomName)
                .putExtra(EXTRA_IS_HOST, isHost)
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
