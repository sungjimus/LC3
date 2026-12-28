package dev.sonora.player.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao{

    @Insert (onConflict= OnConflictStrategy.REPLACE)
    suspend fun songInsert(songs: SongEntity)

    @Query ("SELECT * FROM Songs")
    fun retrieve(): Flow<List<SongEntity>>
}