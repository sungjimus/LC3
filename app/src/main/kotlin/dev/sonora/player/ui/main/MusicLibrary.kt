package dev.sonora.player.ui.main

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import dev.sonora.player.data.local.SonoraDatabase
import dev.sonora.player.data.local.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MusicLibraryScreen(
    controller: MediaController,
    onSongSelected: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val database = remember {
        SonoraDatabase.getDatabase(context)
    }

    val songs by database.songDao()
        .retrieve()
        .collectAsState(initial = emptyList())

    var currentItem by remember(controller) {
        mutableStateOf(controller.currentMediaItem)
    }

    var isPlaying by remember(controller) {
        mutableStateOf(controller.isPlaying)
    }

    var progress by remember(controller) {
        mutableLongStateOf(controller.currentPosition)
    }

    var duration by remember(controller) {
        mutableLongStateOf(
            controller.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        )
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                currentItem = mediaItem
                progress = 0L
                duration = controller.duration.takeIf {
                    it != C.TIME_UNSET
                } ?: 0L
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                currentItem = controller.currentMediaItem
            }

            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                isPlaying = isPlayingNow
            }

            override fun onTimelineChanged(
                timeline: androidx.media3.common.Timeline,
                reason: Int
            ) {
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
            progress = controller.currentPosition
            duration = controller.duration.takeIf {
                it != C.TIME_UNSET
            } ?: 0L

            delay(500)
        }
    }

    val artworkUri = currentItem?.mediaMetadata?.artworkUri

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

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    suspend fun scanAndSave() {
        withContext(Dispatchers.IO) {
            val scannedSongs = ScanMusic(context)
            val dao = database.songDao()

            scannedSongs.forEach { song ->
                dao.songInsert(song)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                scanAndSave()
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF08110F),
        bottomBar = {
            Column {
                if (currentItem != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF17251D))
                            .clickable {
                                onSongSelected()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (artwork != null) {
                                Image(
                                    bitmap = artwork!!.asImageBitmap(),
                                    contentDescription = "Album Artwork",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(
                                        id = dev.sonora.player.R.drawable.albumart_1
                                    ),
                                    contentDescription = "Album Artwork",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = currentItem?.mediaMetadata?.title?.toString()
                                        ?: "Unknown Title",
                                    color = Color(0xFFE8F0E9),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = currentItem?.mediaMetadata?.artist?.toString()
                                        ?: "Unknown Artist",
                                    color = Color(0xFFA5B5AA),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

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
                                    tint = Color(0xFFE8F0E9)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = {
                                if (duration > 0L) {
                                    (progress.toFloat() / duration.toFloat())
                                        .coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = Color(0xFFA6D98B),
                            trackColor = Color(0xFF34483C)
                        )
                    }
                }

                HorizontalDivider(
                    color = Color(0xFF34483C),
                    thickness = 0.5.dp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF17251D),
                                    Color(0xFF101B17),
                                    Color(0xFF08110F)
                                )
                            ),
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp
                            )
                        ),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryMusic,
                            contentDescription = "Library",
                            tint = Color(0xFFA6D98B),
                            modifier = Modifier.size(22.dp)
                        )

                        Text(
                            text = "Library",
                            color = Color(0xFFE8F0E9),
                            fontSize = 10.sp
                        )
                    }

                    Column(
                        modifier = Modifier.clickable {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                permission
                            ) == PackageManager.PERMISSION_GRANTED

                            if (granted) {
                                scope.launch {
                                    scanAndSave()
                                }
                            } else {
                                permissionLauncher.launch(permission)
                            }
                        },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Scan",
                            tint = Color(0xFFA5B5AA),
                            modifier = Modifier.size(22.dp)
                        )

                        Text(
                            text = "Scan",
                            color = Color(0xFFA5B5AA),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LibraryScreen(
                songs = songs,
                onSongClick = { index ->
                    val playlist = songs.map { song ->
                        val songArtworkUri = Uri.parse(
                            "content://media/external/audio/albumart/${song.albumId}"
                        )

                        MediaItem.Builder()
                            .setUri(song.uri)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(song.title)
                                    .setArtist(song.artist)
                                    .setArtworkUri(songArtworkUri)
                                    .build()
                            )
                            .build()
                    }

                    controller.setMediaItems(playlist, index, 0L)
                    controller.prepare()
                    controller.play()

                    onSongSelected()
                }
            )
        }
    }
}

@Composable
fun LibraryScreen(
    songs: List<SongEntity>,
    onSongClick: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(songs) { index, song ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSongClick(index)
                    },
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF17251D)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = song.title,
                            color = Color(0xFFE8F0E9),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = song.artist,
                            color = Color(0xFFA5B5AA),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = formatTime(song.duration),
                        color = Color(0xFFA5B5AA),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

fun ScanMusic(context: Context): List<SongEntity> {
    val songs = mutableListOf<SongEntity>()

    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION
    )

    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

    val cursor = context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        selection,
        null,
        "${MediaStore.Audio.Media.TITLE} ASC"
    )

    cursor?.use {
        val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

        while (it.moveToNext()) {
            val id = it.getLong(idColumn)
            val title = it.getString(titleColumn) ?: "Unknown Title"
            val artist = it.getString(artistColumn) ?: "Unknown Artist"
            val albumId = it.getLong(albumIdColumn)
            val duration = it.getLong(durationColumn)

            val uri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                id
            )

            songs.add(
                SongEntity(
                    id = id,
                    title = title,
                    artist = artist,
                    uri = uri.toString(),
                    albumId = albumId,
                    duration = duration
                )
            )
        }
    }

    return songs
}
