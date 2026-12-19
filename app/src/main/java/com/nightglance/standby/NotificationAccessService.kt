package com.nightglance.standby

import android.service.notification.NotificationListenerService

/**
 * Empty listener service. Its only job is to give the app notification access,
 * which is what Android requires before an app may read the active media session
 * (title, artist, playback state) of another app such as YouTube Music.
 */
class NotificationAccessService : NotificationListenerService()
