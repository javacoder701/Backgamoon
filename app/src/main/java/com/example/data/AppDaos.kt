package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM match_records ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentMatches(): Flow<List<MatchRecordEntity>>

    @Insert
    suspend fun insertMatch(record: MatchRecordEntity)

    @Query("DELETE FROM match_records")
    suspend fun clearMatches()
}

@Dao
interface MusicDao {
    @Query("SELECT * FROM music_playlists ORDER BY createdAt ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM music_playlists ORDER BY createdAt ASC")
    suspend fun getPlaylistsOnce(): List<PlaylistEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM music_playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT * FROM music_tracks WHERE playlistId = :playlistId ORDER BY sortOrder ASC, id ASC")
    fun observeTracksForPlaylist(playlistId: Long): Flow<List<MusicTrackEntity>>

    @Query("SELECT * FROM music_tracks ORDER BY sortOrder ASC, id ASC")
    fun observeAllTracks(): Flow<List<MusicTrackEntity>>

    @Insert
    suspend fun insertTrack(track: MusicTrackEntity): Long

    @Query("DELETE FROM music_tracks WHERE id = :id")
    suspend fun deleteTrack(id: Long)

    @Query("DELETE FROM music_tracks WHERE playlistId = :playlistId")
    suspend fun deleteTracksByPlaylist(playlistId: Long)
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM saved_presets ORDER BY createdAt DESC")
    fun observePresets(): Flow<List<CustomizationPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CustomizationPresetEntity): Long

    @Query("DELETE FROM saved_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)
}
