package com.gamenight.tv.spotify

import android.service.notification.NotificationListenerService

/**
 * Vacío a propósito: Android solo deja leer las sesiones de medios (qué suena) a una app con acceso a notificaciones.
 * GameNight no lee ni guarda ninguna notificación.
 *
 * El acceso se concede una vez por ADB en cada TV:
 *   adb -s <ip>:5555 shell cmd notification allow_listener com.gamenight.tv/com.gamenight.tv.spotify.NowPlayingListener
 */
class NowPlayingListener : NotificationListenerService()
