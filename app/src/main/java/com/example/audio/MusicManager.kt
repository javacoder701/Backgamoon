package com.example.audio

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.GameRepository
import com.example.data.MusicTrackEntity
import com.example.data.RepeatMode
import com.example.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class MusicPlayerState(
    val activePlaylistId: Long = 1L,
    val currentTrack: MusicTrackEntity? = null,
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 0.7f,
    val musicEnabled: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val errorMessage: String? = null
)

class MusicManager(
    private val context: Context,
    private val repository: GameRepository,
    private val settingsStore: SettingsStore
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var currentTracks: List<MusicTrackEntity> = emptyList()
    private val artworkCache = mutableMapOf<String, Bitmap?>()

    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    fun updateQueue(tracks: List<MusicTrackEntity>, lastTrackUri: String) {
        currentTracks = tracks
        if (_state.value.currentTrack == null && tracks.isNotEmpty()) {
            val restored = tracks.find { it.uriString == lastTrackUri } ?: tracks.first()
            _state.update {
                it.copy(
                    currentTrack = restored,
                    durationMs = restored.durationMs,
                    albumArt = artworkCache[restored.uriString]
                )
            }
            scope.launch(Dispatchers.IO) {
                val art = loadAlbumArt(restored.uriString)
                withContext(Dispatchers.Main) {
                    if (_state.value.currentTrack?.uriString == restored.uriString) {
                        _state.update { it.copy(albumArt = art) }
                    }
                }
            }
        }
    }

    fun applyAudioConfig(volume: Float, enabled: Boolean, shuffle: Boolean, repeat: RepeatMode, playlistId: Long) {
        val effectiveVol = if (enabled) volume.coerceIn(0f, 1f) else 0f
        try {
            mediaPlayer?.setVolume(effectiveVol, effectiveVol)
        } catch (_: Throwable) {}
        _state.update {
            it.copy(
                volume = volume,
                musicEnabled = enabled,
                shuffleEnabled = shuffle,
                repeatMode = repeat,
                activePlaylistId = playlistId
            )
        }
    }

    suspend fun importAudioUris(uris: List<Uri>, playlistId: Long): Int = withContext(Dispatchers.IO) {
        var added = 0
        for (uri in uris) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Temporary permission still works for active session
            }
            val meta = extractMetadata(uri)
            val entity = MusicTrackEntity(
                playlistId = playlistId,
                uriString = uri.toString(),
                title = meta.title,
                artist = meta.artist,
                durationMs = meta.durationMs
            )
            repository.addTrack(entity)
            added++
        }
        added
    }

    fun playTrack(track: MusicTrackEntity) {
        scope.launch {
            startTrackInternal(track)
            settingsStore.updateSettings {
                it.copy(lastTrackUri = track.uriString, lastPlaylistId = track.playlistId)
            }
        }
    }

    private suspend fun startTrackInternal(track: MusicTrackEntity) {
        releasePlayerOnly()
        val uri = Uri.parse(track.uriString)
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
        }
        val prepared = withContext(Dispatchers.IO) {
            runCatching {
                player.setDataSource(appContext, uri)
                player.prepare()
                true
            }.getOrElse {
                runCatching { player.release() }
                false
            }
        }
        if (!prepared) {
            _state.update {
                it.copy(
                    currentTrack = track,
                    isPlaying = false,
                    errorMessage = "Unable to decode audio track (${track.title})"
                )
            }
            return
        }

        val effectiveVol = if (_state.value.musicEnabled) _state.value.volume else 0f
        player.setVolume(effectiveVol, effectiveVol)
        player.setOnCompletionListener {
            onTrackCompleted()
        }
        player.start()
        mediaPlayer = player

        val art = withContext(Dispatchers.IO) { loadAlbumArt(track.uriString) }
        _state.update {
            it.copy(
                currentTrack = track,
                albumArt = art,
                isPlaying = true,
                positionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(track.durationMs),
                errorMessage = null
            )
        }
        MusicPlaybackService.startOrUpdate(appContext, track.title, track.artist)
        startProgressLoop()
    }

    fun togglePlayPause() {
        val player = mediaPlayer
        val track = _state.value.currentTrack
        if (player == null) {
            val target = track ?: currentTracks.firstOrNull() ?: return
            playTrack(target)
            return
        }
        if (player.isPlaying) {
            player.pause()
            _state.update { it.copy(isPlaying = false) }
            MusicPlaybackService.stop(appContext)
            progressJob?.cancel()
        } else {
            player.start()
            _state.update { it.copy(isPlaying = true) }
            track?.let { MusicPlaybackService.startOrUpdate(appContext, it.title, it.artist) }
            startProgressLoop()
        }
    }

    fun nextTrack() {
        if (currentTracks.isEmpty()) return
        val curIdx = currentTracks.indexOfFirst { it.id == _state.value.currentTrack?.id }
        val next = if (_state.value.shuffleEnabled && currentTracks.size > 1) {
            val pool = currentTracks.filterIndexed { idx, _ -> idx != curIdx }
            pool[Random.nextInt(pool.size)]
        } else {
            val nextIdx = if (curIdx < 0) 0 else (curIdx + 1) % currentTracks.size
            currentTracks[nextIdx]
        }
        playTrack(next)
    }

    fun previousTrack() {
        if (currentTracks.isEmpty()) return
        val pos = _state.value.positionMs
        if (pos > 3500L && mediaPlayer != null) {
            seekTo(0L)
            return
        }
        val curIdx = currentTracks.indexOfFirst { it.id == _state.value.currentTrack?.id }
        val prevIdx = if (curIdx <= 0) currentTracks.lastIndex else curIdx - 1
        playTrack(currentTracks[prevIdx])
    }

    fun seekTo(ms: Long) {
        val player = mediaPlayer ?: return
        val clamped = ms.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching {
            player.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    private fun onTrackCompleted() {
        val repeat = _state.value.repeatMode
        val cur = _state.value.currentTrack
        when {
            repeat == RepeatMode.ONE && cur != null -> playTrack(cur)
            _state.value.shuffleEnabled && currentTracks.isNotEmpty() -> nextTrack()
            else -> {
                val curIdx = currentTracks.indexOfFirst { it.id == cur?.id }
                if (curIdx in 0 until currentTracks.lastIndex) {
                    playTrack(currentTracks[curIdx + 1])
                } else if (repeat == RepeatMode.ALL && currentTracks.isNotEmpty()) {
                    playTrack(currentTracks.first())
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                    MusicPlaybackService.stop(appContext)
                }
            }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = mp.currentPosition.toLong(),
                            durationMs = mp.duration.toLong().coerceAtLeast(1L)
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private data class TrackMeta(val title: String, val artist: String, val durationMs: Long)

    private fun extractMetadata(uri: Uri): TrackMeta {
        val retriever = MediaMetadataRetriever()
        var title: String? = null
        var artist: String? = null
        var duration = 0L
        try {
            retriever.setDataSource(appContext, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val artBytes = retriever.embeddedPicture
            if (artBytes != null) {
                artworkCache[uri.toString()] = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { retriever.release() }
        }

        val fallbackName = queryDisplayName(uri)
            ?.substringBeforeLast('.')
            ?: "Imported Track"

        return TrackMeta(
            title = title?.takeIf { it.isNotBlank() } ?: fallbackName,
            artist = artist?.takeIf { it.isNotBlank() } ?: "Local Library",
            durationMs = duration
        )
    }

    private fun loadAlbumArt(uriString: String): Bitmap? {
        if (artworkCache.containsKey(uriString)) return artworkCache[uriString]
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, Uri.parse(uriString))
            val bytes = retriever.embeddedPicture
            val bmp = if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
            artworkCache[uriString] = bmp
            bmp
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun releasePlayerOnly() {
        progressJob?.cancel()
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {}
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {}
        mediaPlayer = null
    }

    fun release() {
        releasePlayerOnly()
        MusicPlaybackService.stop(appContext)
    }
}
