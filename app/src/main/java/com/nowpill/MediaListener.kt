package com.nowpill

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService

class MediaListener : NotificationListenerService() {

    companion object {
        @Volatile
        var controller: MediaController? = null
    }

    private var msm: MediaSessionManager? = null
    private var registered = false

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list ->
            pick(list)
        }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            val ctl = controller ?: return
            if (km.isKeyguardLocked &&
                ctl.playbackState?.state == PlaybackState.STATE_PLAYING
            ) {
                val i = Intent(context, PillActivity::class.java)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
            }
        }
    }

    private fun pick(list: List<MediaController>?) {
        controller = list?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: list?.firstOrNull()
    }

    override fun onListenerConnected() {
        val component = ComponentName(this, MediaListener::class.java)
        val m = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        msm = m
        m.addOnActiveSessionsChangedListener(sessionsListener, component)
        pick(m.getActiveSessions(component))
        if (!registered) {
            registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
            registered = true
        }
    }

    override fun onListenerDisconnected() {
        try {
            msm?.removeOnActiveSessionsChangedListener(sessionsListener)
            if (registered) {
                unregisterReceiver(screenReceiver)
                registered = false
            }
        } catch (e: Exception) {
        }
        controller = null
    }
}
