package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.BoardPerspective
import com.example.data.QualityLevel
import com.example.ui.GameViewModel
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.MahoganyContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Accessibility", style = MaterialTheme.typography.headlineLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard("Audio Mixing") {
                    VolumeSetting("Music Volume", settings.musicVolume, settings.musicEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(musicEnabled = v) } },
                        onChange = { v -> viewModel.updateSettings { it.copy(musicVolume = v) } }
                    )
                    VolumeSetting("Dice Sounds", settings.diceVolume, settings.diceAudioEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(diceAudioEnabled = v) } },
                        onChange = { v -> viewModel.updateSettings { it.copy(diceVolume = v) } }
                    )
                    VolumeSetting("Game Sound Effects", settings.sfxVolume, settings.sfxEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(sfxEnabled = v) } },
                        onChange = { v -> viewModel.updateSettings { it.copy(sfxVolume = v) } }
                    )
                    VolumeSetting("Ambient Room Audio", settings.ambientVolume, settings.ambientEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(ambientEnabled = v) } },
                        onChange = { v -> viewModel.updateSettings { it.copy(ambientVolume = v) } }
                    )
                }
            }

            item {
                SectionCard("Gameplay & Controls") {
                    ToggleSetting("Manual Dice Flick & Throw", settings.manualDiceThrow) { v ->
                        viewModel.updateSettings { it.copy(manualDiceThrow = v) }
                    }
                    ToggleSetting("Legal Move Highlighting", settings.legalMoveHighlights) { v ->
                        viewModel.updateSettings { it.copy(legalMoveHighlights = v) }
                    }
                    ToggleSetting("Haptic Feedback", settings.hapticFeedback) { v ->
                        viewModel.updateSettings { it.copy(hapticFeedback = v) }
                    }
                    ToggleSetting("Confirm Before Restarting", settings.confirmRestart) { v ->
                        viewModel.updateSettings { it.copy(confirmRestart = v) }
                    }
                    ToggleSetting("Left-Handed Board Layout", settings.leftHandedMode) { v ->
                        viewModel.updateSettings { it.copy(leftHandedMode = v) }
                    }
                }
            }

            item {
                SectionCard("Visuals & Performance") {
                    Text("Board Perspective", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoardPerspective.entries.forEach { p ->
                            FilterChip(
                                selected = settings.boardPerspective == p,
                                onClick = { viewModel.updateSettings { it.copy(boardPerspective = p) } },
                                label = { Text(p.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Animation Quality", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QualityLevel.entries.forEach { q ->
                            FilterChip(
                                selected = settings.animationQuality == q,
                                onClick = { viewModel.updateSettings { it.copy(animationQuality = q) } },
                                label = { Text(q.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Graphics Quality", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QualityLevel.entries.forEach { q ->
                            FilterChip(
                                selected = settings.graphicsQuality == q,
                                onClick = { viewModel.updateSettings { it.copy(graphicsQuality = q) } },
                                label = { Text(q.label) }
                            )
                        }
                    }

                    ToggleSetting("Battery-Saving Mode", settings.batterySavingMode) { v ->
                        viewModel.updateSettings { it.copy(batterySavingMode = v) }
                    }
                }
            }

            item {
                SectionCard("Language") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { viewModel.updateSettings { it.copy(language = lang) } },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = BurnishedGold)
            content()
        }
    }
}

@Composable
private fun ToggleSetting(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun VolumeSetting(
    label: String,
    value: Float,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        Slider(value = value, onValueChange = onChange, enabled = enabled)
    }
}
