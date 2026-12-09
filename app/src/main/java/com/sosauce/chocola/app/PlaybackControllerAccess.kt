package com.sosauce.chocola.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession

internal enum class PlaybackControllerAccess { DENIED, TRANSPORT, LIBRARY, APP }

@OptIn(UnstableApi::class)
internal fun Context.playbackControllerAccess(
    session: MediaSession,
    controller: MediaSession.ControllerInfo
): PlaybackControllerAccess {
    val uid = controller.uid
    if (uid == Process.myUid()) {
        return if (session.isMediaNotificationController(controller)) PlaybackControllerAccess.TRANSPORT
        else PlaybackControllerAccess.APP
    }
    if (uid == Process.SYSTEM_UID) return PlaybackControllerAccess.LIBRARY
    if (uid < 0) return PlaybackControllerAccess.DENIED

    val pm = packageManager
    val knownCarHost = (session.isAutoCompanionController(controller) || session.isAutomotiveController(controller)) &&
        controller.packageName in pm.getPackagesForUid(uid).orEmpty()
    if (pm.checkSignatures(uid, Process.SYSTEM_UID) == PackageManager.SIGNATURE_MATCH ||
        (knownCarHost && session.isAutoCompanionController(controller) &&
            pm.hasSigningCertificate(uid, ANDROID_AUTO_RELEASE_CERT, PackageManager.CERT_INPUT_SHA256)) ||
        (knownCarHost && controller.isTrusted)
    ) return PlaybackControllerAccess.LIBRARY

    // A notification listener/media remote can control playback, but does not need the library.
    return if (controller.isTrusted) PlaybackControllerAccess.TRANSPORT else PlaybackControllerAccess.DENIED
}

// Android Auto release certificate as published in android/uamp's allowed_media_browser_callers.xml.
private val ANDROID_AUTO_RELEASE_CERT =
    "fdb00c43dbde8b51cb312aa81d3b5fa17713adb94b28f598d77f8eb89daceedf"
        .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
