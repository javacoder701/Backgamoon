package com.example

import android.content.Context
import com.example.audio.MusicManager
import com.example.audio.SoundEngine
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.data.SettingsStore
import com.example.multiplayer.BluetoothMultiplayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase = AppDatabase.getInstance(appContext)
    val settingsStore: SettingsStore = SettingsStore(appContext)
    val repository: GameRepository = GameRepository(
        profileDao = database.profileDao(),
        musicDao = database.musicDao(),
        presetDao = database.presetDao()
    )
    val soundEngine: SoundEngine = SoundEngine(appContext)
    val musicManager: MusicManager = MusicManager(appContext, repository, settingsStore)
    val bluetoothManager: BluetoothMultiplayerManager = BluetoothMultiplayerManager(appContext)

    init {
        CoroutineScope(Dispatchers.IO).launch {
            repository.ensureDefaultsInitialized()
        }
    }

    fun release() {
        soundEngine.release()
        musicManager.release()
        bluetoothManager.release()
    }
}
