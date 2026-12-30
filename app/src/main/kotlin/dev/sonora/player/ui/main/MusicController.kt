package dev.sonora.player.data.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

fun createMediaController(
    context: Context
): ListenableFuture<MediaController> {

    val sessionToken = SessionToken(
        context,
        ComponentName(context, MusicPlaybackService::class.java)
    )

    return MediaController.Builder(context, sessionToken)
        .buildAsync()
}
