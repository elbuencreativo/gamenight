package com.gamenight.mobile.link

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
import android.util.Log
import com.gamenight.mobile.MainActivity
import com.gamenight.mobile.R

/**
 * Servicio en primer plano mientras el celular está enlazado con la TV: evita que Android congele la app (y corte
 * el WebSocket) cuando el usuario cambia de app para ver mensajes, tomar una foto o buscar una regla.
 */
class LinkService : Service() {
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val tv = intent?.getStringExtra(EXTRA_TV)?.also { lastTv = it } ?: lastTv ?: "la TV"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Conexión con la TV", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_gamenight)
            .setContentTitle("GameNight conectado a $tv")
            .setContentText("La TV sigue mostrando la herramienta aunque uses otras apps")
            .setContentIntent(open).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE) else startForeground(ID, n)
        if (wifiLock == null) {
            val wm = applicationContext.getSystemService(WifiManager::class.java)
            @Suppress("DEPRECATION")
            val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY else WifiManager.WIFI_MODE_FULL_HIGH_PERF
            wifiLock = wm.createWifiLock(mode, "gamenight:link").apply { setReferenceCounted(false); acquire() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        wifiLock?.release(); wifiLock = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "link"
        private const val ID = 1
        private const val EXTRA_TV = "tv"
        @Volatile private var lastTv: String? = null

        fun start(context: Context, tvName: String?) {
            try {
                context.startForegroundService(Intent(context, LinkService::class.java).putExtra(EXTRA_TV, tvName))
            } catch (e: Exception) {
                // Android no deja iniciarlo desde segundo plano; se reintenta al volver a la app.
                Log.w("GameNight", "No se pudo iniciar LinkService", e)
            }
        }

        fun stop(context: Context) { context.stopService(Intent(context, LinkService::class.java)) }
    }
}
