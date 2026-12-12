package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Sovereign Player",
    val avatarId: Int = 0,
    val totalGames: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val currentWinStreak: Int = 0,
    val currentLoseStreak: Int = 0,
    val longestWinStreak: Int = 0,
    val longestLoseStreak: Int = 0,
    val totalCheckersBorneOff: Int = 0,
    val totalTimePlayedSec: Long = 0L,
    val shortGames: Int = 0,
    val shortWins: Int = 0,
    val longGames: Int = 0,
    val longWins: Int = 0,
    val gammonsWon: Int = 0,
    val backgammonsWon: Int = 0,
    val boardSkinUsageJson: String = "{}",
    val diceSkinUsageJson: String = "{}"
)

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val modeName: String,
    val opponentLabel: String,
    val playerScore: Int,
    val opponentScore: Int,
    val won: Boolean,
    val winType: String,
    val durationSec: Long
)

@Entity(tableName = "music_playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "music_tracks")
data class MusicTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val uriString: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val sortOrder: Int = 0
)

@Entity(tableName = "saved_presets")
data class CustomizationPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val boardSkinId: String,
    val checkerSkinId: String,
    val diceSkinId: String,
    val diceSizeScale: Float,
    val lightingId: String,
    val environmentId: String,
    val customSurfaceArgb: Long? = null,
    val customFrameArgb: Long? = null,
    val customPointLightArgb: Long? = null,
    val customPointDarkArgb: Long? = null,
    val customP1CheckerArgb: Long? = null,
    val customP2CheckerArgb: Long? = null,
    val customDiceArgb: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
