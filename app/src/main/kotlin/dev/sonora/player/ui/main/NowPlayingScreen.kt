package dev.sonora.player.ui.main

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import dev.sonora.player.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val BackgroundColor = Color(0xFF08110F)
private val TextColor = Color(0xFFE8F0E9)
private val SecondaryTextColor = Color(0xFFA5B5AA)
private val AccentColor = Color(0xFFA6D98B)
private val TrackColor = Color(0xFF34483C)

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

    var repeatMode by remember(controller) {
        mutableIntStateOf(controller.repeatMode)
    }

    var shuffleEnabled by remember(controller) {
        mutableStateOf(controller.shuffleModeEnabled)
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

            override fun onRepeatModeChanged(mode: Int) {
                repeatMode = mode
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                shuffleEnabled = shuffleModeEnabled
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
            color = BackgroundColor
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
                        TrackInfo(title, artist)

                        Spacer(modifier = Modifier.height(16.dp))

                        ProgressControls(
                            progress = progress,
                            duration = duration,
                            onProgressChange = {
                                progress = it
                                isSeeking = true
                            },
                            onSeekFinished = {
                                controller.seekTo(progress)
                                isSeeking = false
                            }
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        PlayerControls(
                            isPlaying = isPlaying,
                            hasPrevious = hasPrevious,
                            hasNext = hasNext,
                            repeatMode = repeatMode,
                            shuffleEnabled = shuffleEnabled,
                            controller = controller,
                            landscape = true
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

                    TrackInfo(title, artist)

                    Spacer(modifier = Modifier.height(22.dp))

                    ProgressControls(
                        progress = progress,
                        duration = duration,
                        onProgressChange = {
                            progress = it
                            isSeeking = true
                        },
                        onSeekFinished = {
                            controller.seekTo(progress)
                            isSeeking = false
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    PlayerControls(
                        isPlaying = isPlaying,
                        hasPrevious = hasPrevious,
                        hasNext = hasNext,
                        repeatMode = repeatMode,
                        shuffleEnabled = shuffleEnabled,
                        controller = controller,
                        landscape = false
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
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Image(
            painter = painterResource(R.drawable.albumart_1),
            contentDescription = "Album Artwork",
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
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
            color = TextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = artist,
            fontSize = 13.sp,
            color = SecondaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProgressControls(
    progress: Long,
    duration: Long,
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
                thumbColor = AccentColor,
                activeTrackColor = AccentColor,
                inactiveTrackColor = TrackColor
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTime(progress),
                color = SecondaryTextColor,
                fontSize = 11.sp
            )

            Text(
                text = formatTime(duration),
                color = SecondaryTextColor,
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
    repeatMode: Int,
    shuffleEnabled: Boolean,
    controller: MediaController,
    landscape: Boolean
) {
    Surface(
        modifier = if (landscape) {
            Modifier.fillMaxWidth()
        } else {
            Modifier.wrapContentWidth()
        },
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF9BB89F)
    ) {
        Row(
            modifier = if (landscape) {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            } else {
                Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
            },
            horizontalArrangement = if (landscape) {
                Arrangement.SpaceEvenly
            } else {
                Arrangement.spacedBy(2.dp)
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = {
                    controller.shuffleModeEnabled = !controller.shuffleModeEnabled
                }
            ) {
                Image(
                    painter = painterResource(
                        if (shuffleEnabled) R.drawable.shuffle_on
                        else R.drawable.shuffle_icon
                    ),
                    contentDescription = "Shuffle",
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                modifier = Modifier.size(60.dp),
                enabled = hasPrevious,
                onClick = {
                    controller.seekToPreviousMediaItem()
                }
            ) {
                Image(
                    painter = painterResource(R.drawable.previous_song),
                    contentDescription = "Previous",
                    modifier = Modifier.size(48.dp)
                )
            }

            IconButton(
                modifier = Modifier.size(100.dp),
                onClick = {
                    if (controller.isPlaying) {
                        controller.pause()
                    } else {
                        controller.play()
                    }
                }
            ) {
                Image(
                    painter = painterResource(
                        if (isPlaying) R.drawable.pause_icon
                        else R.drawable.play_icon
                    ),
                    contentDescription = "Play/Pause",
                    modifier = Modifier.size(88.dp)
                )
            }

            IconButton(
                modifier = Modifier.size(60.dp),
                enabled = hasNext,
                onClick = {
                    controller.seekToNextMediaItem()
                }
            ) {
                Image(
                    painter = painterResource(R.drawable.next_song),
                    contentDescription = "Next",
                    modifier = Modifier.size(48.dp)
                )
            }

            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = {
                    controller.repeatMode = when (controller.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                }
            ) {
                val repeatIcon = when (repeatMode) {
                    Player.REPEAT_MODE_ALL -> R.drawable.repeat_o
                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_same_song
                    else -> R.drawable.repeat_icon
                }

                Image(
                    painter = painterResource(repeatIcon),
                    contentDescription = "Repeat",
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%d:%02d".format(minutes, seconds)
}
