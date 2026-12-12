package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.example.customization.DiceMaterial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private var soundsReady = false

    // Dice material sound IDs
    private val bounceIds = mutableMapOf<DiceMaterial, Int>()
    private val landIds = mutableMapOf<DiceMaterial, Int>()
    private val rattleIds = mutableMapOf<DiceMaterial, Int>()

    // Gameplay & UI sound IDs
    private var checkerMoveId = 0
    private var checkerPlaceId = 0
    private var checkerHitId = 0
    private var bearOffId = 0
    private var buttonClickId = 0
    private var menuTransitionId = 0
    private var victoryId = 0
    private var defeatId = 0

    // Volume & category toggles
    @Volatile var diceEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var ambientEnabled: Boolean = true

    @Volatile var diceVolume: Float = 0.85f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var ambientVolume: Float = 0.35f
        set(value) {
            field = value.coerceIn(0f, 1f)
            updateAmbientGain()
        }

    private var ambientTrack: AudioTrack? = null
    private var ambientJob: Job? = null

    init {
        scope.launch {
            generateAndLoadSounds()
        }
    }

    private fun generateAndLoadSounds() {
        val dir = File(appContext.cacheDir, "synth_sfx").apply { mkdirs() }
        val sr = 22050

        for (mat in DiceMaterial.entries) {
            bounceIds[mat] = loadWav(dir, "dice_bounce_${mat.name.lowercase()}.wav", sr, synthDiceImpact(mat, sr, 0.09f, 1.0f))
            landIds[mat] = loadWav(dir, "dice_land_${mat.name.lowercase()}.wav", sr, synthDiceImpact(mat, sr, 0.13f, 0.78f))
            rattleIds[mat] = loadWav(dir, "dice_rattle_${mat.name.lowercase()}.wav", sr, synthDiceRattle(mat, sr))
        }

        checkerMoveId = loadWav(dir, "checker_move.wav", sr, synthWoodSlide(sr))
        checkerPlaceId = loadWav(dir, "checker_place.wav", sr, synthWoodPlace(sr))
        checkerHitId = loadWav(dir, "checker_hit.wav", sr, synthCheckerHit(sr))
        bearOffId = loadWav(dir, "bear_off.wav", sr, synthBearOff(sr))
        buttonClickId = loadWav(dir, "btn_click.wav", sr, synthUiClick(sr, 920f))
        menuTransitionId = loadWav(dir, "menu_trans.wav", sr, synthUiClick(sr, 520f))
        victoryId = loadWav(dir, "victory.wav", sr, synthFanfare(sr, true))
        defeatId = loadWav(dir, "defeat.wav", sr, synthFanfare(sr, false))

        soundsReady = true
    }

    private fun loadWav(dir: File, name: String, sampleRate: Int, samples: ShortArray): Int {
        val file = File(dir, name)
        writeWavFile(file, sampleRate, samples)
        return soundPool.load(file.absolutePath, 1)
    }

    fun playDiceRoll(material: DiceMaterial) {
        if (!soundsReady || !diceEnabled || diceVolume <= 0.01f) return
        val id = rattleIds[material] ?: return
        soundPool.play(id, diceVolume, diceVolume, 1, 0, 0.96f + Random.nextFloat() * 0.08f)
    }

    fun playDiceBounce(material: DiceMaterial, intensity: Float = 0.8f) {
        if (!soundsReady || !diceEnabled || diceVolume <= 0.01f) return
        val id = bounceIds[material] ?: return
        val vol = (diceVolume * intensity).coerceIn(0.05f, 1f)
        soundPool.play(id, vol, vol, 1, 0, 0.90f + Random.nextFloat() * 0.20f)
    }

    fun playDiceLanding(material: DiceMaterial) {
        if (!soundsReady || !diceEnabled || diceVolume <= 0.01f) return
        val id = landIds[material] ?: return
        soundPool.play(id, diceVolume * 0.85f, diceVolume * 0.85f, 1, 0, 0.97f + Random.nextFloat() * 0.06f)
    }

    fun playCheckerSelect() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(checkerMoveId, sfxVolume * 0.7f, sfxVolume * 0.7f, 1, 0, 1.05f)
    }

    fun playCheckerPlace() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(checkerPlaceId, sfxVolume, sfxVolume, 1, 0, 0.95f + Random.nextFloat() * 0.1f)
    }

    fun playCheckerHit() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(checkerHitId, sfxVolume, sfxVolume, 2, 0, 1.0f)
    }

    fun playBearOff() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(bearOffId, sfxVolume, sfxVolume, 1, 0, 1.0f)
    }

    fun playButtonClick() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(buttonClickId, sfxVolume * 0.55f, sfxVolume * 0.55f, 0, 0, 1.0f)
    }

    fun playMenuTransition() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(menuTransitionId, sfxVolume * 0.45f, sfxVolume * 0.45f, 0, 0, 1.0f)
    }

    fun playVictory() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(victoryId, sfxVolume, sfxVolume, 2, 0, 1.0f)
    }

    fun playDefeat() {
        if (!soundsReady || !sfxEnabled || sfxVolume <= 0.01f) return
        soundPool.play(defeatId, sfxVolume * 0.85f, sfxVolume * 0.85f, 2, 0, 1.0f)
    }

    fun startAmbientIfEnabled() {
        if (!ambientEnabled || ambientVolume <= 0.01f) {
            stopAmbient()
            return
        }
        if (ambientJob?.isActive == true) return
        ambientJob = scope.launch {
            val sr = 16000
            val bufSamples = sr * 2
            val pcm = ShortArray(bufSamples)
            var lp = 0.0
            val rnd = Random(42)
            for (i in 0 until bufSamples) {
                val t = i.toDouble() / sr
                val white = rnd.nextDouble(-1.0, 1.0)
                lp = lp * 0.965 + white * 0.035
                // Warm low lounge pad + gentle filtered room ambience
                val pad = 0.22 * sin(2.0 * PI * 110.0 * t) +
                    0.14 * sin(2.0 * PI * 164.81 * t) +
                    0.08 * sin(2.0 * PI * 220.0 * t)
                val envelope = 0.85 + 0.15 * sin(2.0 * PI * 0.5 * t)
                val sample = ((lp * 0.55 + pad * 0.14) * envelope).coerceIn(-1.0, 1.0)
                pcm[i] = (sample * 14000.0).toInt().toShort()
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sr,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufSamples * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sr)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            ambientTrack = track
            updateAmbientGain()
            try {
                track.play()
                while (isActive && ambientEnabled) {
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {}
                if (ambientTrack === track) ambientTrack = null
            }
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
        try {
            ambientTrack?.stop()
            ambientTrack?.release()
        } catch (_: Throwable) {}
        ambientTrack = null
    }

    private fun updateAmbientGain() {
        val g = if (ambientEnabled) (ambientVolume * 0.45f).coerceIn(0f, 1f) else 0f
        try {
            ambientTrack?.setVolume(g)
        } catch (_: Throwable) {}
    }

    fun release() {
        stopAmbient()
        soundPool.release()
    }

    // --- Procedural Acoustic Synthesis ---

    private fun synthDiceImpact(material: DiceMaterial, sr: Int, durationSec: Float, amp: Float): ShortArray {
        val len = (sr * durationSec).toInt()
        val out = ShortArray(len)
        val rnd = Random(material.ordinal * 31 + 7)
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val wave = when (material) {
                DiceMaterial.WOOD -> {
                    val env = exp(-t * 48.0)
                    val body = sin(2 * PI * 360.0 * t) * 0.65 + sin(2 * PI * 740.0 * t) * 0.35
                    val knock = (rnd.nextDouble(-1.0, 1.0) * exp(-t * 180.0)) * 0.45
                    (body * env + knock)
                }
                DiceMaterial.METAL -> {
                    val env = exp(-t * 24.0)
                    val ring = sin(2 * PI * 1480.0 * t) * 0.45 +
                        sin(2 * PI * 2410.0 * t) * 0.35 +
                        sin(2 * PI * 3890.0 * t) * 0.25
                    val click = rnd.nextDouble(-1.0, 1.0) * exp(-t * 240.0) * 0.4
                    (ring * env + click)
                }
                DiceMaterial.CRYSTAL -> {
                    val env = exp(-t * 30.0)
                    val bell = sin(2 * PI * 2850.0 * t) * 0.55 +
                        sin(2 * PI * 4720.0 * t) * 0.35
                    val sparkle = rnd.nextDouble(-1.0, 1.0) * exp(-t * 260.0) * 0.25
                    (bell * env + sparkle)
                }
                DiceMaterial.PLASTIC -> {
                    val env = exp(-t * 62.0)
                    val clack = sin(2 * PI * 1080.0 * t) * 0.5 + sin(2 * PI * 2120.0 * t) * 0.4
                    val snap = rnd.nextDouble(-1.0, 1.0) * exp(-t * 220.0) * 0.5
                    (clack * env + snap)
                }
            }
            out[i] = (wave * amp * 26000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthDiceRattle(material: DiceMaterial, sr: Int): ShortArray {
        val len = (sr * 0.42f).toInt()
        val out = DoubleArray(len)
        val tapTimes = listOf(0.0, 0.055, 0.12, 0.19, 0.27, 0.34)
        val single = synthDiceImpact(material, sr, 0.07f, 0.85f)
        for ((idx, sec) in tapTimes.withIndex()) {
            val offset = (sec * sr).toInt()
            val scale = 1.0 - idx * 0.1
            for (j in single.indices) {
                if (offset + j < len) {
                    out[offset + j] += single[j] * scale
                }
            }
        }
        return ShortArray(len) { i -> out[i].coerceIn(-32767.0, 32767.0).toInt().toShort() }
    }

    private fun synthWoodSlide(sr: Int): ShortArray {
        val len = (sr * 0.07f).toInt()
        val rnd = Random(11)
        var lp = 0.0
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr
            lp = lp * 0.82 + rnd.nextDouble(-1.0, 1.0) * 0.18
            val env = sin(PI * (i.toDouble() / len)) * exp(-t * 20.0)
            (lp * env * 22000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }

    private fun synthWoodPlace(sr: Int): ShortArray {
        val len = (sr * 0.10f).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 52.0)
            val thud = sin(2 * PI * 210.0 * t) * 0.7 + sin(2 * PI * 430.0 * t) * 0.3
            (thud * env * 26000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }

    private fun synthCheckerHit(sr: Int): ShortArray {
        val len = (sr * 0.16f).toInt()
        val rnd = Random(99)
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr
            val hit1 = exp(-t * 55.0) * (sin(2 * PI * 540.0 * t) * 0.6 + rnd.nextDouble(-0.5, 0.5))
            val hit2 = if (t > 0.045) exp(-(t - 0.045) * 65.0) * sin(2 * PI * 760.0 * (t - 0.045)) * 0.8 else 0.0
            ((hit1 + hit2) * 24000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }

    private fun synthBearOff(sr: Int): ShortArray {
        val len = (sr * 0.22f).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr
            val n1 = exp(-t * 25.0) * sin(2 * PI * 659.25 * t)
            val n2 = if (t > 0.06) exp(-(t - 0.06) * 20.0) * sin(2 * PI * 987.77 * (t - 0.06)) else 0.0
            ((n1 * 0.55 + n2 * 0.65) * 20000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }

    private fun synthUiClick(sr: Int, freq: Float): ShortArray {
        val len = (sr * 0.045f).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 95.0)
            val s = sin(2 * PI * freq * t) * 0.7 + sin(2 * PI * freq * 1.5 * t) * 0.3
            (s * env * 18000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }

    private fun synthFanfare(sr: Int, victory: Boolean): ShortArray {
        val len = (sr * 0.75f).toInt()
        val notes = if (victory) listOf(523.25, 659.25, 783.99, 1046.50) else listOf(392.0, 349.23, 311.13, 261.63)
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr
            var sum = 0.0
            for ((idx, f) in notes.withIndex()) {
                val start = idx * 0.11
                if (t >= start) {
                    val lt = t - start
                    sum += exp(-lt * 4.5) * sin(2 * PI * f * lt) * 0.35
                }
            }
            (sum * 22000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }

    private fun writeWavFile(file: File, sampleRate: Int, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            for (s in samples) putShort(s)
        }.array()

        FileOutputStream(file).use {
            it.write(header)
            it.write(pcmBytes)
        }
    }
}
