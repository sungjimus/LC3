package dev.sonora.player.ui.main

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun NowPlayingScreen(controller: MediaController) {
    var isPlaying by remember(controller) {
        mutableStateOf(controller.isPlaying)
    }

    var currentItem by remember(controller) {
        mutableStateOf(controller.currentMediaItem)
    }

    var hasPrevious by remember(controller) {
        mutableStateOf(controller.hasPreviousMediaItem())
    }

    var hasNext by remember(controller) {
        mutableStateOf(controller.hasNextMediaItem())
    }

    var progress by remember(controller) {
        mutableLongStateOf(controller.currentPosition)
    }

    var duration by remember(controller) {
        mutableLongStateOf(
            controller.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        )
    }

    var isSeeking by remember {
        mutableStateOf(false)
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                isPlaying = isPlayingNow
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                currentItem = mediaItem
                hasPrevious = controller.hasPreviousMediaItem()
                hasNext = controller.hasNextMediaItem()
                progress = 0L
                duration = controller.duration.takeIf {
                    it != C.TIME_UNSET
                } ?: 0L
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                currentItem = controller.currentMediaItem
            }

            override fun onTimelineChanged(
                timeline: androidx.media3.common.Timeline,
                reason: Int
            ) {
                hasPrevious = controller.hasPreviousMediaItem()
                hasNext = controller.hasNextMediaItem()
                duration = controller.duration.takeIf {
                    it != C.TIME_UNSET
                } ?: 0L
            }
        }

        controller.addListener(listener)

        onDispose {
            controller.removeListener(listener)
        }
    }

    LaunchedEffect(controller) {
        while (true) {
            if (!isSeeking) {
                progress = controller.currentPosition
                duration = controller.duration.takeIf {
                    it != C.TIME_UNSET
                } ?: 0L
            }
            delay(500)
        }
    }

    val metadata = currentItem?.mediaMetadata
    val title = metadata?.title?.toString() ?: "Unknown Title"
    val artist = metadata?.artist?.toString() ?: "Unknown Artist"
    val artworkUri = metadata?.artworkUri

    val context = LocalContext.current

    val artwork by produceState<Bitmap?>(
        initialValue = null,
        artworkUri
    ) {
        value = if (artworkUri == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver
                        .openInputStream(artworkUri)
                        ?.use {
                            BitmapFactory.decodeStream(it)
                        }
                }.getOrNull()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val landscape = maxWidth > maxHeight
        val artworkSize = if (landscape) {
            (maxHeight * 0.65f).coerceAtMost(220.dp)
        } else {
            (maxWidth * 0.65f).coerceIn(150.dp, 230.dp)
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF242424)
        ) {
            if (landscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtwork(
                        artwork = artwork,
                        size = artworkSize
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        TrackInfo(
                            title = title,
                            artist = artist
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        ProgressControls(
                            progress = progress,
                            duration = duration,
                            isSeeking = isSeeking,
                            onProgressChange = {
                                progress = it
                                isSeeking = true
                            },
                            onSeekFinished = {
                                controller.seekTo(progress)
                                isSeeking = false
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        PlayerControls(
                            isPlaying = isPlaying,
                            hasPrevious = hasPrevious,
                            hasNext = hasNext,
                            controller = controller
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 26.dp)
                        .padding(top = 30.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    AlbumArtwork(
                        artwork = artwork,
                        size = artworkSize
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    TrackInfo(
                        title = title,
                        artist = artist
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    ProgressControls(
                        progress = progress,
                        duration = duration,
                        isSeeking = isSeeking,
                        onProgressChange = {
                            progress = it
                            isSeeking = true
                        },
                        onSeekFinished = {
                            controller.seekTo(progress)
                            isSeeking = false
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    PlayerControls(
                        isPlaying = isPlaying,
                        hasPrevious = hasPrevious,
                        hasNext = hasNext,
                        controller = controller
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumArtwork(
    artwork: Bitmap?,
    size: androidx.compose.ui.unit.Dp
) {
    if (artwork != null) {
        Image(
            bitmap = artwork.asImageBitmap(),
            contentDescription = "Album Artwork",
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        Image(
            painter = painterResource(
                id = dev.sonora.player.R.drawable.album_art
            ),
            contentDescription = "Album Artwork",
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun TrackInfo(
    title: String,
    artist: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 19.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = artist,
            fontSize = 13.sp,
            color = Color.LightGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProgressControls(
    progress: Long,
    duration: Long,
    isSeeking: Boolean,
    onProgressChange: (Long) -> Unit,
    onSeekFinished: () -> Unit
) {
    if (duration > 0L) {
        Slider(
            value = progress.toFloat().coerceIn(0f, duration.toFloat()),
            onValueChange = {
                onProgressChange(it.toLong())
            },
            onValueChangeFinished = onSeekFinished,
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.Gray
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTime(progress),
                color = Color.LightGray,
                fontSize = 11.sp
            )

            Text(
                text = formatTime(duration),
                color = Color.LightGray,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun PlayerControls(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    controller: MediaController
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            enabled = hasPrevious,
            onClick = {
                controller.seekToPreviousMediaItem()
            }
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Previous",
                tint = if (hasPrevious) Color.White else Color.Gray,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.width(24.dp))

        IconButton(
            onClick = {
                if (controller.isPlaying) {
                    controller.pause()
                } else {
                    controller.play()
                }
            }
        ) {
            Icon(
                imageVector = if (isPlaying) {
                    Icons.Default.Pause
                } else {
                    Icons.Default.PlayArrow
                },
                contentDescription = "Play/Pause",
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.width(24.dp))

        IconButton(
            enabled = hasNext,
            onClick = {
                controller.seekToNextMediaItem()
            }
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Next",
                tint = if (hasNext) Color.White else Color.Gray,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%d:%02d".format(minutes, seconds)
}
