package dev.sonora.player.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Songs")
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val uri: String,
    @ColumnInfo(defaultValue = "0") val albumId: Long = 0L,
    @ColumnInfo(defaultValue = "0") val duration: Long = 0L
)
