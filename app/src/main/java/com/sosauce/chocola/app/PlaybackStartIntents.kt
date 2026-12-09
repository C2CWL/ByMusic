package com.sosauce.chocola.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaButtonReceiver
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.PlaybackPendingIntentBuilder
import c2cw.bymusic.R
import com.google.common.collect.ImmutableList
import java.util.UUID

/** The exported service is discoverable for binding, not an open transport-command endpoint. */
internal object PlaybackStartIntents {
    private const val EXTRA_AUTHORIZATION = "c2cw.bymusic.playback.START_AUTHORIZATION"
    private val authorization = UUID.randomUUID().toString()

    fun extras() = Bundle().apply { putString(EXTRA_AUTHORIZATION, authorization) }

    fun isAuthorized(intent: Intent): Boolean = try {
        intent.getStringExtra(EXTRA_AUTHORIZATION) == authorization
    } catch (_: RuntimeException) {
        false // A caller of the exported service may attach malformed extras.
    }

    fun startWidgetAction(context: Context, action: String) {
        context.startService(Intent(context, PlaybackService::class.java).setAction(action).putExtras(extras()))
    }
}

/** Android sends to this private receiver directly or via the app-created media button PendingIntent. */
@OptIn(UnstableApi::class)
class PlaybackButtonReceiver : MediaButtonReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_MEDIA_BUTTON) {
            super.onReceive(context, Intent(intent).putExtras(PlaybackStartIntents.extras()))
        }
    }
}

@OptIn(UnstableApi::class)
internal class PlaybackNotificationProvider(private val context: Context) : MediaNotification.Provider {
    private val delegate = DefaultMediaNotificationProvider.Builder(context).build().apply {
        setSmallIcon(R.drawable.bymusic_notification_mark)
    }

    override fun createNotification(
        session: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChanged: MediaNotification.Provider.Callback
    ): MediaNotification = delegate.createNotification(
        session,
        mediaButtonPreferences,
        object : MediaNotification.ActionFactory by actionFactory {
            override fun createMediaAction(
                session: MediaSession, icon: IconCompat, title: CharSequence, @Player.Command command: Int
            ) = NotificationCompat.Action(icon, title, createMediaActionPendingIntent(session, command))

            override fun createMediaActionPendingIntent(session: MediaSession, @Player.Command command: Int) =
                createPendingIntent(session, command, !session.player.playWhenReady, PlaybackStartIntents.extras())

            override fun createNotificationDismissalIntent(session: MediaSession) =
                createPendingIntent(session, Player.COMMAND_STOP, false, PlaybackStartIntents.extras().apply {
                    putBoolean(MediaNotification.NOTIFICATION_DISMISSED_EVENT_KEY, true)
                })
        },
        onNotificationChanged
    )

    private fun createPendingIntent(session: MediaSession, command: Int, foreground: Boolean, extras: Bundle): PendingIntent =
        PlaybackPendingIntentBuilder(context, command, PlaybackService::class.java)
            .setSessionId(session.id)
            .setStartAsForegroundService(foreground)
            .setExtras(extras)
            .build()

    override fun handleCustomCommand(session: MediaSession, action: String, extras: Bundle): Boolean =
        delegate.handleCustomCommand(session, action, extras)

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        delegate.notificationChannelInfo
}
