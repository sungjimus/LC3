package dev.sonora.player.data.player

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.json.JSONArray
import org.json.JSONObject

class MusicPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    private val preferences by lazy {
        getSharedPreferences("sonora_playback", MODE_PRIVATE)
    }

    private val handler = Handler(Looper.getMainLooper())

    private val saveRunnable = object : Runnable {
        override fun run() {
            savePlaybackState()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()

        player = ExoPlayer.Builder(this).build()

        restorePlaybackState()

        mediaSession = MediaSession.Builder(this, player).build()

        handler.postDelayed(saveRunnable, 1000)
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo
    ): MediaSession? {
        return mediaSession
    }

    private fun savePlaybackState() {
        if (!::player.isInitialized || player.mediaItemCount == 0) {
            return
        }

        val playlist = JSONArray()

        for (index in 0 until player.mediaItemCount) {
            val item = player.getMediaItemAt(index)
            val uri = item.localConfiguration?.uri ?: continue
            val metadata = item.mediaMetadata

            val song = JSONObject().apply {
                put("uri", uri.toString())
                put("mediaId", item.mediaId)
                put("title", metadata.title?.toString() ?: "")
                put("artist", metadata.artist?.toString() ?: "")
                put("artworkUri", metadata.artworkUri?.toString() ?: "")
            }

            playlist.put(song)
        }

        if (playlist.length() == 0) return

        preferences.edit()
            .putString("playlist", playlist.toString())
            .putInt("currentIndex", player.currentMediaItemIndex)
            .putLong("position", player.currentPosition)
            .putInt("repeatMode", player.repeatMode)
            .putBoolean("shuffleEnabled", player.shuffleModeEnabled)
            .apply()
    }

    private fun restorePlaybackState() {
        val savedPlaylist = preferences.getString("playlist", null)
            ?: return

        runCatching {
            val playlistJson = JSONArray(savedPlaylist)
            val playlist = mutableListOf<MediaItem>()

            for (index in 0 until playlistJson.length()) {
                val song = playlistJson.getJSONObject(index)
                val uri = Uri.parse(song.getString("uri"))

                val artworkString = song.optString("artworkUri")
                val artworkUri = artworkString
                    .takeIf { it.isNotEmpty() }
                    ?.let { Uri.parse(it) }

                val metadata = MediaMetadata.Builder()
                    .setTitle(song.optString("title"))
                    .setArtist(song.optString("artist"))
                    .setArtworkUri(artworkUri)
                    .build()

                playlist.add(
                    MediaItem.Builder()
                        .setUri(uri)
                        .setMediaId(song.optString("mediaId", uri.toString()))
                        .setMediaMetadata(metadata)
                        .build()
                )
            }

            if (playlist.isEmpty()) return

            val savedIndex = preferences.getInt("currentIndex", 0)
                .coerceIn(0, playlist.lastIndex)

            val savedPosition = preferences.getLong("position", 0L)
                .coerceAtLeast(0L)

            player.setMediaItems(
                playlist,
                savedIndex,
                savedPosition
            )

            player.repeatMode = preferences.getInt(
                "repeatMode",
                Player.REPEAT_MODE_OFF
            )

            player.shuffleModeEnabled = preferences.getBoolean(
                "shuffleEnabled",
                false
            )

            player.prepare()
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        savePlaybackState()
        player.pause()
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(saveRunnable)

        savePlaybackState()

        mediaSession?.release()
        player.release()
        mediaSession = null

        super.onDestroy()
    }
}
