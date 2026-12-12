package com.example.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.AiDifficulty
import com.example.engine.GameMode
import com.example.engine.MatchConfig
import com.example.engine.MatchOpponent
import com.example.engine.Player
import com.example.ui.GameViewModel
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.MahoganyContainer
import com.example.ui.theme.ObsidianWalnut

@Composable
fun HomeMenuScreen(
    viewModel: GameViewModel,
    onStartGame: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()

    var showMatchSetupDialog by remember { mutableStateOf<MatchOpponent?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        customization.environment.topColor,
                        ObsidianWalnut
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand & Profile Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ROYAL TABLETOP",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold
                        )
                        Text(
                            text = "Backgammon",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        onClick = {
                            viewModel.playClickSound()
                            onOpenStats()
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = MahoganyContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("profile_chip_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_crest_emblem),
                                contentDescription = "Player Crest",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${profile.wins}W • ${profile.losses}L",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold
                                )
                            }
                        }
                    }
                }
            }

            // Hero Tabletop Showcase Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(190.dp)) {
                        Image(
                            painter = painterResource(R.drawable.img_hero_tabletop),
                            contentDescription = "Luxury Backgammon Tabletop",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xDD110E0C)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Short & Long Nərd",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Board: ${customization.boardSkin.displayName} • Dice: ${customization.diceSkin.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.playClickSound()
                                        showMatchSetupDialog = MatchOpponent.AI
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BurnishedGold,
                                        contentColor = ObsidianWalnut
                                    ),
                                    modifier = Modifier.testTag("quick_play_ai_button")
                                ) {
                                    Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play vs AI", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.playClickSound()
                                        showMatchSetupDialog = MatchOpponent.LOCAL_PASS_AND_PLAY
                                    },
                                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.testTag("quick_play_local_button")
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pass & Play", color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                    }
                }
            }

            // Music Persistent Mini-Bar if track exists
            if (musicState.currentTrack != null) {
                item {
                    Surface(
                        onClick = onOpenMusic,
                        shape = RoundedCornerShape(16.dp),
                        color = MahoganyContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = BurnishedGold)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = musicState.currentTrack?.title ?: "",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = musicState.currentTrack?.artist ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = viewModel::toggleMusicPlayPause) {
                                Icon(
                                    if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play or Pause",
                                    tint = BurnishedGold
                                )
                            }
                            IconButton(onClick = viewModel::nextTrack) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next Track")
                            }
                        }
                    }
                }
            }

            // Primary Menu Grid Cards
            item {
                Text(
                    text = "GAME MODES & LOUNGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTileCard(
                        title = "Bluetooth Match",
                        subtitle = "Peer-to-peer nearby table",
                        icon = Icons.Default.Bluetooth,
                        accent = Color(0xFF4B9BFF),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_bluetooth_card"),
                        onClick = {
                            viewModel.playMenuTransitionSound()
                            onOpenBluetooth()
                        }
                    )
                    MenuTileCard(
                        title = "Atelier & Skins",
                        subtitle = "11 boards, 9 dice & checkers",
                        icon = Icons.Default.Palette,
                        accent = BurnishedGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_customization_card"),
                        onClick = {
                            viewModel.playMenuTransitionSound()
                            onOpenCustomization()
                        }
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTileCard(
                        title = "Music Lounge",
                        subtitle = "Import MP3, WAV, FLAC",
                        icon = Icons.Default.MusicNote,
                        accent = EmeraldBaize,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_music_card"),
                        onClick = {
                            viewModel.playMenuTransitionSound()
                            onOpenMusic()
                        }
                    )
                    MenuTileCard(
                        title = "Stats & Profile",
                        subtitle = "Win rate, streaks & history",
                        icon = Icons.Default.BarChart,
                        accent = Color(0xFFE69F38),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_stats_card"),
                        onClick = {
                            viewModel.playMenuTransitionSound()
                            onOpenStats()
                        }
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuTileCard(
                        title = "Table Settings",
                        subtitle = "Audio, perspective, rules & accessibility",
                        icon = Icons.Default.Settings,
                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_settings_card"),
                        onClick = {
                            viewModel.playMenuTransitionSound()
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    }

    // Match Setup Dialog (Mode, Difficulty, Match Target, Doubling Cube, Crawford Rule, Player Names)
    showMatchSetupDialog?.let { opponentType ->
        MatchSetupDialog(
            opponent = opponentType,
            defaultP1Name = profile.name,
            onDismiss = { showMatchSetupDialog = null },
            onConfirm = { config ->
                showMatchSetupDialog = null
                viewModel.startNewMatch(config)
                onStartGame()
            }
        )
    }
}

@Composable
private fun MenuTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MahoganyContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MatchSetupDialog(
    opponent: MatchOpponent,
    defaultP1Name: String,
    onDismiss: () -> Unit,
    onConfirm: (MatchConfig) -> Unit
) {
    var selectedMode by remember { mutableStateOf(GameMode.SHORT_BACKGAMMON) }
    var selectedDifficulty by remember { mutableStateOf(AiDifficulty.NORMAL) }
    var targetPoints by remember { mutableIntStateOf(5) }
    var useDoublingCube by remember { mutableStateOf(true) }
    var useCrawfordRule by remember { mutableStateOf(true) }
    var p1Name by remember { mutableStateOf(defaultP1Name) }
    var p2Name by remember {
        mutableStateOf(
            if (opponent == MatchOpponent.AI) "Grandmaster AI" else "Challenger"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (opponent == MatchOpponent.AI) "New Match vs AI" else "Local Pass & Play",
                style = MaterialTheme.typography.headlineLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Game Variant", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(if (mode == GameMode.SHORT_BACKGAMMON) "Short" else "Long (Nərd)") },
                            modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = if (selectedMode == GameMode.SHORT_BACKGAMMON) {
                        "Standard international rules with hitting, bar entry, and doubling cube."
                    } else {
                        "Traditional Nərd: counter-clockwise movement, 1 checker from head (2 on 6-6/4-4/3-3 opening), no hitting."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (opponent == MatchOpponent.AI) {
                    Text("AI Strength", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AiDifficulty.entries) { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff,
                                onClick = { selectedDifficulty = diff },
                                label = { Text(diff.displayName) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = p1Name,
                        onValueChange = { p1Name = it },
                        label = { Text("Player 1 (Light)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = p2Name,
                        onValueChange = { p2Name = it },
                        label = { Text("Player 2 (Dark)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Match Target Points", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 5, 7, 11).forEach { pts ->
                        FilterChip(
                            selected = targetPoints == pts,
                            onClick = { targetPoints = pts },
                            label = { Text("$pts") }
                        )
                    }
                }

                if (selectedMode == GameMode.SHORT_BACKGAMMON) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Doubling Cube", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = useDoublingCube, onCheckedChange = { useDoublingCube = it })
                    }
                    if (useDoublingCube && targetPoints > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Crawford Rule", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = useCrawfordRule, onCheckedChange = { useCrawfordRule = it })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        MatchConfig(
                            mode = selectedMode,
                            opponent = opponent,
                            aiDifficulty = selectedDifficulty,
                            targetPoints = targetPoints,
                            useDoublingCube = useDoublingCube && selectedMode == GameMode.SHORT_BACKGAMMON,
                            useCrawfordRule = useCrawfordRule,
                            player1Name = p1Name.ifBlank { "Player 1" },
                            player2Name = if (opponent == MatchOpponent.AI) "AI (${selectedDifficulty.displayName})" else p2Name.ifBlank { "Player 2" },
                            localPlayerColor = Player.WHITE
                        )
                    )
                },
                modifier = Modifier.testTag("start_match_confirm_button")
            ) {
                Text("Deal & Begin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
