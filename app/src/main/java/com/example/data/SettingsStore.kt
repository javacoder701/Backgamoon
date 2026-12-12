package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.customization.BoardLighting
import com.example.customization.BoardSkin
import com.example.customization.CheckerSkin
import com.example.customization.CustomizationConfig
import com.example.customization.DiceSkin
import com.example.customization.TabletopEnvironment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "backgammon_settings")

enum class QualityLevel(val label: String) {
    LOW("Power Saver"),
    MEDIUM("Balanced"),
    HIGH("Ultra")
}

enum class BoardPerspective(val label: String) {
    FLAT_OVERHEAD("Overhead"),
    TILTED_3D("Angled 3D")
}

enum class RepeatMode(val label: String) {
    OFF("Repeat Off"),
    ONE("Repeat One"),
    ALL("Repeat Playlist")
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    AZERBAIJANI("az", "Azərbaycan"),
    TURKISH("tr", "Türkçe"),
    RUSSIAN("ru", "Русский")
}

data class AppSettings(
    val musicVolume: Float = 0.7f,
    val diceVolume: Float = 0.85f,
    val sfxVolume: Float = 0.85f,
    val ambientVolume: Float = 0.30f,
    val musicEnabled: Boolean = true,
    val diceAudioEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val ambientEnabled: Boolean = true,
    val animationQuality: QualityLevel = QualityLevel.HIGH,
    val graphicsQuality: QualityLevel = QualityLevel.HIGH,
    val boardPerspective: BoardPerspective = BoardPerspective.TILTED_3D,
    val leftHandedMode: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val hapticFeedback: Boolean = true,
    val manualDiceThrow: Boolean = true,
    val legalMoveHighlights: Boolean = true,
    val confirmRestart: Boolean = true,
    val batterySavingMode: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val lastPlaylistId: Long = 1L,
    val lastTrackUri: String = ""
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val DICE_VOL = floatPreferencesKey("dice_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val AMBIENT_VOL = floatPreferencesKey("ambient_vol")
        val MUSIC_EN = booleanPreferencesKey("music_en")
        val DICE_EN = booleanPreferencesKey("dice_en")
        val SFX_EN = booleanPreferencesKey("sfx_en")
        val AMBIENT_EN = booleanPreferencesKey("ambient_en")
        val ANIM_QUAL = stringPreferencesKey("anim_qual")
        val GFX_QUAL = stringPreferencesKey("gfx_qual")
        val PERSPECTIVE = stringPreferencesKey("perspective")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")
        val LANGUAGE = stringPreferencesKey("language")
        val HAPTIC = booleanPreferencesKey("haptic")
        val MANUAL_DICE = booleanPreferencesKey("manual_dice")
        val LEGAL_HIGHLIGHTS = booleanPreferencesKey("legal_highlights")
        val CONFIRM_RESTART = booleanPreferencesKey("confirm_restart")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val REPEAT = stringPreferencesKey("repeat_mode")
        val LAST_PLAYLIST = longPreferencesKey("last_playlist")
        val LAST_TRACK_URI = stringPreferencesKey("last_track_uri")

        // Customization
        val BOARD_SKIN = stringPreferencesKey("board_skin")
        val CHECKER_SKIN = stringPreferencesKey("checker_skin")
        val DICE_SKIN = stringPreferencesKey("dice_skin")
        val DICE_SCALE = floatPreferencesKey("dice_scale")
        val LIGHTING = stringPreferencesKey("lighting")
        val ENVIRONMENT = stringPreferencesKey("environment")
        val CUSTOM_SURFACE = stringPreferencesKey("custom_surface")
        val CUSTOM_FRAME = stringPreferencesKey("custom_frame")
        val CUSTOM_PT_LIGHT = stringPreferencesKey("custom_pt_light")
        val CUSTOM_PT_DARK = stringPreferencesKey("custom_pt_dark")
        val CUSTOM_P1 = stringPreferencesKey("custom_p1")
        val CUSTOM_P2 = stringPreferencesKey("custom_p2")
        val CUSTOM_DICE = stringPreferencesKey("custom_dice")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            musicVolume = p[Keys.MUSIC_VOL] ?: 0.7f,
            diceVolume = p[Keys.DICE_VOL] ?: 0.85f,
            sfxVolume = p[Keys.SFX_VOL] ?: 0.85f,
            ambientVolume = p[Keys.AMBIENT_VOL] ?: 0.30f,
            musicEnabled = p[Keys.MUSIC_EN] ?: true,
            diceAudioEnabled = p[Keys.DICE_EN] ?: true,
            sfxEnabled = p[Keys.SFX_EN] ?: true,
            ambientEnabled = p[Keys.AMBIENT_EN] ?: true,
            animationQuality = runCatching { QualityLevel.valueOf(p[Keys.ANIM_QUAL] ?: "") }.getOrDefault(QualityLevel.HIGH),
            graphicsQuality = runCatching { QualityLevel.valueOf(p[Keys.GFX_QUAL] ?: "") }.getOrDefault(QualityLevel.HIGH),
            boardPerspective = runCatching { BoardPerspective.valueOf(p[Keys.PERSPECTIVE] ?: "") }.getOrDefault(BoardPerspective.TILTED_3D),
            leftHandedMode = p[Keys.LEFT_HANDED] ?: false,
            language = AppLanguage.entries.find { it.code == p[Keys.LANGUAGE] } ?: AppLanguage.ENGLISH,
            hapticFeedback = p[Keys.HAPTIC] ?: true,
            manualDiceThrow = p[Keys.MANUAL_DICE] ?: true,
            legalMoveHighlights = p[Keys.LEGAL_HIGHLIGHTS] ?: true,
            confirmRestart = p[Keys.CONFIRM_RESTART] ?: true,
            batterySavingMode = p[Keys.BATTERY_SAVER] ?: false,
            shuffleEnabled = p[Keys.SHUFFLE] ?: false,
            repeatMode = runCatching { RepeatMode.valueOf(p[Keys.REPEAT] ?: "") }.getOrDefault(RepeatMode.ALL),
            lastPlaylistId = p[Keys.LAST_PLAYLIST] ?: 1L,
            lastTrackUri = p[Keys.LAST_TRACK_URI] ?: ""
        )
    }

    val customizationFlow: Flow<CustomizationConfig> = context.dataStore.data.map { p ->
        CustomizationConfig(
            boardSkinId = p[Keys.BOARD_SKIN] ?: BoardSkin.DARK_WALNUT.id,
            checkerSkinId = p[Keys.CHECKER_SKIN] ?: CheckerSkin.IVORY.id,
            diceSkinId = p[Keys.DICE_SKIN] ?: DiceSkin.CLASSIC_IVORY.id,
            diceSizeScale = p[Keys.DICE_SCALE] ?: 1.0f,
            lightingId = p[Keys.LIGHTING] ?: BoardLighting.WARM_GALLERY.id,
            environmentId = p[Keys.ENVIRONMENT] ?: TabletopEnvironment.DARK_OAK.id,
            customSurfaceArgb = p[Keys.CUSTOM_SURFACE]?.toLongOrNull(),
            customFrameArgb = p[Keys.CUSTOM_FRAME]?.toLongOrNull(),
            customPointLightArgb = p[Keys.CUSTOM_PT_LIGHT]?.toLongOrNull(),
            customPointDarkArgb = p[Keys.CUSTOM_PT_DARK]?.toLongOrNull(),
            customP1CheckerArgb = p[Keys.CUSTOM_P1]?.toLongOrNull(),
            customP2CheckerArgb = p[Keys.CUSTOM_P2]?.toLongOrNull(),
            customDiceArgb = p[Keys.CUSTOM_DICE]?.toLongOrNull()
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = AppSettings(
                musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.7f,
                diceVolume = prefs[Keys.DICE_VOL] ?: 0.85f,
                sfxVolume = prefs[Keys.SFX_VOL] ?: 0.85f,
                ambientVolume = prefs[Keys.AMBIENT_VOL] ?: 0.30f,
                musicEnabled = prefs[Keys.MUSIC_EN] ?: true,
                diceAudioEnabled = prefs[Keys.DICE_EN] ?: true,
                sfxEnabled = prefs[Keys.SFX_EN] ?: true,
                ambientEnabled = prefs[Keys.AMBIENT_EN] ?: true,
                animationQuality = runCatching { QualityLevel.valueOf(prefs[Keys.ANIM_QUAL] ?: "") }.getOrDefault(QualityLevel.HIGH),
                graphicsQuality = runCatching { QualityLevel.valueOf(prefs[Keys.GFX_QUAL] ?: "") }.getOrDefault(QualityLevel.HIGH),
                boardPerspective = runCatching { BoardPerspective.valueOf(prefs[Keys.PERSPECTIVE] ?: "") }.getOrDefault(BoardPerspective.TILTED_3D),
                leftHandedMode = prefs[Keys.LEFT_HANDED] ?: false,
                language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.ENGLISH,
                hapticFeedback = prefs[Keys.HAPTIC] ?: true,
                manualDiceThrow = prefs[Keys.MANUAL_DICE] ?: true,
                legalMoveHighlights = prefs[Keys.LEGAL_HIGHLIGHTS] ?: true,
                confirmRestart = prefs[Keys.CONFIRM_RESTART] ?: true,
                batterySavingMode = prefs[Keys.BATTERY_SAVER] ?: false,
                shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
                repeatMode = runCatching { RepeatMode.valueOf(prefs[Keys.REPEAT] ?: "") }.getOrDefault(RepeatMode.ALL),
                lastPlaylistId = prefs[Keys.LAST_PLAYLIST] ?: 1L,
                lastTrackUri = prefs[Keys.LAST_TRACK_URI] ?: ""
            )
            val next = transform(current)
            prefs[Keys.MUSIC_VOL] = next.musicVolume
            prefs[Keys.DICE_VOL] = next.diceVolume
            prefs[Keys.SFX_VOL] = next.sfxVolume
            prefs[Keys.AMBIENT_VOL] = next.ambientVolume
            prefs[Keys.MUSIC_EN] = next.musicEnabled
            prefs[Keys.DICE_EN] = next.diceAudioEnabled
            prefs[Keys.SFX_EN] = next.sfxEnabled
            prefs[Keys.AMBIENT_EN] = next.ambientEnabled
            prefs[Keys.ANIM_QUAL] = next.animationQuality.name
            prefs[Keys.GFX_QUAL] = next.graphicsQuality.name
            prefs[Keys.PERSPECTIVE] = next.boardPerspective.name
            prefs[Keys.LEFT_HANDED] = next.leftHandedMode
            prefs[Keys.LANGUAGE] = next.language.code
            prefs[Keys.HAPTIC] = next.hapticFeedback
            prefs[Keys.MANUAL_DICE] = next.manualDiceThrow
            prefs[Keys.LEGAL_HIGHLIGHTS] = next.legalMoveHighlights
            prefs[Keys.CONFIRM_RESTART] = next.confirmRestart
            prefs[Keys.BATTERY_SAVER] = next.batterySavingMode
            prefs[Keys.SHUFFLE] = next.shuffleEnabled
            prefs[Keys.REPEAT] = next.repeatMode.name
            prefs[Keys.LAST_PLAYLIST] = next.lastPlaylistId
            prefs[Keys.LAST_TRACK_URI] = next.lastTrackUri
        }
    }

    suspend fun saveCustomization(config: CustomizationConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BOARD_SKIN] = config.boardSkinId
            prefs[Keys.CHECKER_SKIN] = config.checkerSkinId
            prefs[Keys.DICE_SKIN] = config.diceSkinId
            prefs[Keys.DICE_SCALE] = config.diceSizeScale
            prefs[Keys.LIGHTING] = config.lightingId
            prefs[Keys.ENVIRONMENT] = config.environmentId
            if (config.customSurfaceArgb != null) prefs[Keys.CUSTOM_SURFACE] = config.customSurfaceArgb.toString() else prefs.remove(Keys.CUSTOM_SURFACE)
            if (config.customFrameArgb != null) prefs[Keys.CUSTOM_FRAME] = config.customFrameArgb.toString() else prefs.remove(Keys.CUSTOM_FRAME)
            if (config.customPointLightArgb != null) prefs[Keys.CUSTOM_PT_LIGHT] = config.customPointLightArgb.toString() else prefs.remove(Keys.CUSTOM_PT_LIGHT)
            if (config.customPointDarkArgb != null) prefs[Keys.CUSTOM_PT_DARK] = config.customPointDarkArgb.toString() else prefs.remove(Keys.CUSTOM_PT_DARK)
            if (config.customP1CheckerArgb != null) prefs[Keys.CUSTOM_P1] = config.customP1CheckerArgb.toString() else prefs.remove(Keys.CUSTOM_P1)
            if (config.customP2CheckerArgb != null) prefs[Keys.CUSTOM_P2] = config.customP2CheckerArgb.toString() else prefs.remove(Keys.CUSTOM_P2)
            if (config.customDiceArgb != null) prefs[Keys.CUSTOM_DICE] = config.customDiceArgb.toString() else prefs.remove(Keys.CUSTOM_DICE)
        }
    }
}
