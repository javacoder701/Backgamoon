package com.example.data

import com.example.customization.CustomizationConfig
import com.example.engine.GameMode
import com.example.engine.WinType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

class GameRepository(
    private val profileDao: ProfileDao,
    private val musicDao: MusicDao,
    private val presetDao: PresetDao
) {
    val profileFlow: Flow<PlayerProfileEntity> = profileDao.observeProfile().map {
        it ?: PlayerProfileEntity()
    }

    val recentMatchesFlow: Flow<List<MatchRecordEntity>> = profileDao.observeRecentMatches()
    val playlistsFlow: Flow<List<PlaylistEntity>> = musicDao.observePlaylists()
    val allTracksFlow: Flow<List<MusicTrackEntity>> = musicDao.observeAllTracks()
    val presetsFlow: Flow<List<CustomizationPresetEntity>> = presetDao.observePresets()

    fun tracksForPlaylistFlow(playlistId: Long): Flow<List<MusicTrackEntity>> =
        musicDao.observeTracksForPlaylist(playlistId)

    suspend fun ensureDefaultsInitialized() {
        if (profileDao.getProfileOnce() == null) {
            profileDao.upsertProfile(PlayerProfileEntity())
        }
        if (musicDao.getPlaylistsOnce().isEmpty()) {
            musicDao.insertPlaylist(PlaylistEntity(name = "Tabletop Classics"))
        }
    }

    suspend fun updateProfileIdentity(name: String, avatarId: Int) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                name = name.trim().ifEmpty { "Sovereign Player" },
                avatarId = avatarId
            )
        )
    }

    suspend fun recordMatchResult(
        mode: GameMode,
        opponentLabel: String,
        playerScore: Int,
        opponentScore: Int,
        won: Boolean,
        winType: WinType,
        checkersBorneOff: Int,
        durationSec: Long,
        boardSkinId: String,
        diceSkinId: String
    ) {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        val newWinStreak = if (won) current.currentWinStreak + 1 else 0
        val newLoseStreak = if (!won) current.currentLoseStreak + 1 else 0

        val boardUsage = incrementJsonCount(current.boardSkinUsageJson, boardSkinId)
        val diceUsage = incrementJsonCount(current.diceSkinUsageJson, diceSkinId)

        profileDao.upsertProfile(
            current.copy(
                totalGames = current.totalGames + 1,
                wins = current.wins + if (won) 1 else 0,
                losses = current.losses + if (!won) 1 else 0,
                currentWinStreak = newWinStreak,
                currentLoseStreak = newLoseStreak,
                longestWinStreak = maxOf(current.longestWinStreak, newWinStreak),
                longestLoseStreak = maxOf(current.longestLoseStreak, newLoseStreak),
                totalCheckersBorneOff = current.totalCheckersBorneOff + checkersBorneOff,
                totalTimePlayedSec = current.totalTimePlayedSec + durationSec,
                shortGames = current.shortGames + if (mode == GameMode.SHORT_BACKGAMMON) 1 else 0,
                shortWins = current.shortWins + if (mode == GameMode.SHORT_BACKGAMMON && won) 1 else 0,
                longGames = current.longGames + if (mode == GameMode.LONG_BACKGAMMON) 1 else 0,
                longWins = current.longWins + if (mode == GameMode.LONG_BACKGAMMON && won) 1 else 0,
                gammonsWon = current.gammonsWon + if (won && winType == WinType.GAMMON) 1 else 0,
                backgammonsWon = current.backgammonsWon + if (won && winType == WinType.BACKGAMMON) 1 else 0,
                boardSkinUsageJson = boardUsage,
                diceSkinUsageJson = diceUsage
            )
        )

        profileDao.insertMatch(
            MatchRecordEntity(
                modeName = mode.displayName,
                opponentLabel = opponentLabel,
                playerScore = playerScore,
                opponentScore = opponentScore,
                won = won,
                winType = winType.label,
                durationSec = durationSec
            )
        )
    }

    suspend fun createPlaylist(name: String): Long =
        musicDao.insertPlaylist(PlaylistEntity(name = name.trim().ifEmpty { "Custom Mix" }))

    suspend fun deletePlaylist(id: Long) {
        musicDao.deleteTracksByPlaylist(id)
        musicDao.deletePlaylist(id)
    }

    suspend fun addTrack(track: MusicTrackEntity): Long = musicDao.insertTrack(track)

    suspend fun removeTrack(id: Long) = musicDao.deleteTrack(id)

    suspend fun saveCustomizationPreset(name: String, config: CustomizationConfig) {
        presetDao.insertPreset(
            CustomizationPresetEntity(
                name = name.trim().ifEmpty { "Custom Table" },
                boardSkinId = config.boardSkinId,
                checkerSkinId = config.checkerSkinId,
                diceSkinId = config.diceSkinId,
                diceSizeScale = config.diceSizeScale,
                lightingId = config.lightingId,
                environmentId = config.environmentId,
                customSurfaceArgb = config.customSurfaceArgb,
                customFrameArgb = config.customFrameArgb,
                customPointLightArgb = config.customPointLightArgb,
                customPointDarkArgb = config.customPointDarkArgb,
                customP1CheckerArgb = config.customP1CheckerArgb,
                customP2CheckerArgb = config.customP2CheckerArgb,
                customDiceArgb = config.customDiceArgb
            )
        )
    }

    suspend fun deletePreset(id: Long) = presetDao.deletePreset(id)

    private fun incrementJsonCount(raw: String, key: String): String {
        val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
        val prev = json.optInt(key, 0)
        json.put(key, prev + 1)
        return json.toString()
    }
}
