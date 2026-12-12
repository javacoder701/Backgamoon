package com.example.ui.board

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.BackgammonRules
import com.example.engine.MatchOpponent
import com.example.engine.Player
import com.example.engine.TurnPhase
import com.example.multiplayer.BtConnectionStatus
import com.example.ui.GameViewModel
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onBackToMenu: () -> Unit,
    onOpenMusicLounge: () -> Unit
) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val btState by viewModel.bluetoothState.collectAsStateWithLifecycle()

    var showPauseDialog by remember { mutableStateOf(false) }
    var showConfirmRestart by remember { mutableStateOf(false) }
    var showSoundMixer by remember { mutableStateOf(false) }

    val board = gameState.board
    val env = customization.environment
    val canRoll = viewModel.isLocalPlayersTurn() &&
        !gameState.isRollingDice &&
        (board.turnPhase == TurnPhase.WAITING_FOR_ROLL || board.turnPhase == TurnPhase.WAITING_FOR_OPENING_ROLL)

    val canDouble = viewModel.isLocalPlayersTurn() &&
        BackgammonRules.canOfferDouble(board, board.currentTurn)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(env.topColor, env.bottomColor)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top HUD Bar: Players, Match Score, Pip Counts, Doubling Cube, Music Mini-Control, Sound & Pause
            TopMatchHud(
                p1Name = gameState.config.player1Name,
                p2Name = gameState.config.player2Name,
                p1Score = board.whiteScore,
                p2Score = board.blackScore,
                targetPoints = board.targetPoints,
                p1Pips = board.pipCount(Player.WHITE),
                p2Pips = board.pipCount(Player.BLACK),
                p1Off = board.whiteOff,
                p2Off = board.blackOff,
                currentTurn = board.currentTurn,
                turnPhase = board.turnPhase,
                modeLabel = board.mode.displayName,
                cubeValue = board.cubeValue,
                cubeOwner = board.cubeOwner,
                crawfordActive = board.crawfordActive,
                isAiThinking = gameState.isAiThinking,
                btStatus = if (gameState.config.opponent == MatchOpponent.BLUETOOTH) btState.status else null,
                onBackClick = { showPauseDialog = true },
                onHistoryClick = { viewModel.toggleMoveHistorySheet(true) },
                onAudioClick = { showSoundMixer = true }
            )

            // Compact In-Game Music Strip
            CompactMusicStrip(
                trackTitle = musicState.currentTrack?.title,
                isPlaying = musicState.isPlaying,
                onTogglePlay = viewModel::toggleMusicPlayPause,
                onNext = viewModel::nextTrack,
                onOpenLounge = onOpenMusicLounge
            )

            // Main Backgammon Board Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                BackgammonBoardCanvas(
                    board = board,
                    customization = customization,
                    perspective = settings.boardPerspective,
                    leftHanded = settings.leftHandedMode,
                    showLegalHighlights = settings.legalMoveHighlights,
                    selectedPoint = gameState.selectedPoint,
                    legalSources = gameState.legalSources,
                    legalDestinations = gameState.legalDestinations,
                    diceBodies = gameState.diceBodies,
                    isRollingDice = gameState.isRollingDice,
                    isHoldingDice = gameState.isHoldingDice,
                    throwVector = gameState.throwVector,
                    animatingCheckers = gameState.animatingCheckers,
                    manualDiceEnabled = settings.manualDiceThrow,
                    canRollNow = canRoll,
                    onPointTapped = viewModel::onPointTapped,
                    onDiceHoldStart = viewModel::onDiceHoldStart,
                    onDiceDrag = viewModel::onDiceDrag,
                    onDiceRelease = viewModel::onDiceReleaseAndThrow,
                    onDiceTapRoll = viewModel::rollDiceButton
                )

                // Contextual Floating Banner (Crawford, Opening Roll Winner, No Legal Moves)
                androidx.compose.animation.AnimatedVisibility(
                    visible = gameState.bannerMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Surface(
                        color = Color(0xE61B1512),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = gameState.bannerMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom Action Bar: Roll / Flick Hint, Undo, End Turn, Double
            BottomActionControls(
                boardPhase = board.turnPhase,
                canRoll = canRoll,
                canDouble = canDouble,
                canUndo = board.undoStack.isNotEmpty() && gameState.config.opponent != MatchOpponent.BLUETOOTH && viewModel.isLocalPlayersTurn(),
                canEndTurn = board.turnPhase == TurnPhase.TURN_COMPLETE && viewModel.isLocalPlayersTurn(),
                manualDiceEnabled = settings.manualDiceThrow,
                cubeValue = board.cubeValue,
                isRolling = gameState.isRollingDice,
                isAiThinking = gameState.isAiThinking,
                remainingDice = board.remainingDice,
                onRoll = viewModel::rollDiceButton,
                onUndo = viewModel::undoMove,
                onEndTurn = viewModel::confirmEndTurn,
                onDouble = viewModel::offerDouble
            )
        }

        // Doubling Cube Offer Dialog
        if (board.turnPhase == TurnPhase.DOUBLING_OFFERED && viewModel.isLocalPlayersTurn()) {
            val offerer = board.doubleOfferedBy
            val offererName = if (offerer == Player.WHITE) gameState.config.player1Name else gameState.config.player2Name
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Doubling Cube Offered") },
                text = {
                    Text("$offererName proposes raising the stakes from ${board.cubeValue}× to ${board.cubeValue * 2}×. Accept or forfeit ${board.cubeValue} point(s)?")
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.respondToDouble(true) },
                        modifier = Modifier.testTag("accept_double_button")
                    ) {
                        Text("Take (${board.cubeValue * 2}×)")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { viewModel.respondToDouble(false) },
                        modifier = Modifier.testTag("decline_double_button")
                    ) {
                        Text("Drop")
                    }
                }
            )
        }

        // Game / Match Over Dialog
        if (board.turnPhase == TurnPhase.GAME_OVER && board.winner != null) {
            val winnerName = if (board.winner == Player.WHITE) gameState.config.player1Name else gameState.config.player2Name
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = if (board.isMatchComplete) "Match Victory!" else "Game Complete",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BurnishedGold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "$winnerName wins (${board.winType?.label}) for +${board.pointsAwarded} pt(s)!",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Match Score: ${gameState.config.player1Name} ${board.whiteScore} — ${board.blackScore} ${gameState.config.player2Name} (Target ${board.targetPoints})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (board.isMatchComplete) viewModel.rematch() else viewModel.startNextGameInMatch()
                        },
                        modifier = Modifier.testTag("next_game_or_rematch_button")
                    ) {
                        Text(if (board.isMatchComplete) "Rematch" else "Next Game")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onBackToMenu) {
                        Text("Main Menu")
                    }
                }
            )
        }

        // Pause Menu Dialog
        if (showPauseDialog) {
            AlertDialog(
                onDismissRequest = { showPauseDialog = false },
                title = { Text("Table Paused") },
                text = { Text("${board.mode.displayName} • ${gameState.config.player1Name} vs ${gameState.config.player2Name}") },
                confirmButton = {
                    Button(onClick = { showPauseDialog = false }) {
                        Text("Resume")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            showPauseDialog = false
                            if (settings.confirmRestart) {
                                showConfirmRestart = true
                            } else {
                                viewModel.rematch()
                            }
                        }) {
                            Text("Restart")
                        }
                        TextButton(onClick = {
                            showPauseDialog = false
                            onBackToMenu()
                        }) {
                            Text("Exit Table")
                        }
                    }
                }
            )
        }

        if (showConfirmRestart) {
            AlertDialog(
                onDismissRequest = { showConfirmRestart = false },
                title = { Text("Restart Match?") },
                text = { Text("Current board progress and match score will be reset.") },
                confirmButton = {
                    Button(onClick = {
                        showConfirmRestart = false
                        viewModel.rematch()
                    }) { Text("Restart") }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmRestart = false }) { Text("Cancel") }
                }
            )
        }

        // Move History Sheet
        if (gameState.showMoveHistorySheet) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.toggleMoveHistorySheet(false) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text("Move History", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(10.dp))
                    if (board.moveHistory.isEmpty()) {
                        Text(
                            "No turns completed yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(board.moveHistory.reversed()) { rec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "#${rec.turnNumber} ${if (rec.player == Player.WHITE) "P1" else "P2"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BurnishedGold
                                    )
                                    Text(
                                        text = rec.summary(),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        // In-Game Sound & Audio Mixer Sheet
        if (showSoundMixer) {
            ModalBottomSheet(onDismissRequest = { showSoundMixer = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Tabletop Audio Mixer", style = MaterialTheme.typography.headlineLarge)
                    AudioMixerRow("Music", settings.musicVolume, settings.musicEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(musicEnabled = v) } },
                        onVolume = { v -> viewModel.updateSettings { it.copy(musicVolume = v) } }
                    )
                    AudioMixerRow("Dice Acoustics", settings.diceVolume, settings.diceAudioEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(diceAudioEnabled = v) } },
                        onVolume = { v -> viewModel.updateSettings { it.copy(diceVolume = v) } }
                    )
                    AudioMixerRow("Game Effects", settings.sfxVolume, settings.sfxEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(sfxEnabled = v) } },
                        onVolume = { v -> viewModel.updateSettings { it.copy(sfxVolume = v) } }
                    )
                    AudioMixerRow("Room Ambience", settings.ambientVolume, settings.ambientEnabled,
                        onToggle = { v -> viewModel.updateSettings { it.copy(ambientEnabled = v) } },
                        onVolume = { v -> viewModel.updateSettings { it.copy(ambientVolume = v) } }
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TopMatchHud(
    p1Name: String,
    p2Name: String,
    p1Score: Int,
    p2Score: Int,
    targetPoints: Int,
    p1Pips: Int,
    p2Pips: Int,
    p1Off: Int,
    p2Off: Int,
    currentTurn: Player,
    turnPhase: TurnPhase,
    modeLabel: String,
    cubeValue: Int,
    cubeOwner: Player?,
    crawfordActive: Boolean,
    isAiThinking: Boolean,
    btStatus: BtConnectionStatus?,
    onBackClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onAudioClick: () -> Unit
) {
    Surface(
        color = Color(0xBB16110E),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("pause_game_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Pause or Exit")
            }

            // Player 1 Badge
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (currentTurn == Player.WHITE) BurnishedGold else Color.Gray.copy(alpha = 0.4f))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = p1Name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (currentTurn == Player.WHITE) BurnishedGold else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Score $p1Score/$targetPoints • Pips $p1Pips • Off $p1Off",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Center Mode & Cube Chip
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 6.dp)) {
                Text(
                    text = modeLabel.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGold
                )
                Surface(
                    color = if (crawfordActive) RubyCrimson.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (crawfordActive) "CRAWFORD" else "CUBE ${cubeValue}×",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                if (btStatus != null) {
                    Text(
                        text = btStatus.name.lowercase().replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (btStatus == BtConnectionStatus.CONNECTED) EmeraldBaize else Color(0xFFE69F38)
                    )
                } else if (isAiThinking) {
                    Text("AI thinking...", style = MaterialTheme.typography.labelSmall, color = BurnishedGold)
                }
            }

            // Player 2 Badge
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = p2Name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (currentTurn == Player.BLACK) BurnishedGold else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (currentTurn == Player.BLACK) BurnishedGold else Color.Gray.copy(alpha = 0.4f))
                    )
                }
                Text(
                    text = "Score $p2Score/$targetPoints • Pips $p2Pips • Off $p2Off",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onHistoryClick, modifier = Modifier.testTag("history_button")) {
                Icon(Icons.Default.History, contentDescription = "Move History")
            }
            IconButton(onClick = onAudioClick, modifier = Modifier.testTag("audio_mixer_button")) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Audio Mixer")
            }
        }
    }
}

@Composable
private fun CompactMusicStrip(
    trackTitle: String?,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenLounge: () -> Unit
) {
    Surface(
        color = Color(0x881A1410),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clickable { onOpenLounge() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.MusicNote,
                contentDescription = "Music Lounge",
                tint = BurnishedGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = trackTitle ?: "Tap to import your tabletop music",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause Music" else "Play Music",
                    tint = BurnishedGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next Track",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomActionControls(
    boardPhase: TurnPhase,
    canRoll: Boolean,
    canDouble: Boolean,
    canUndo: Boolean,
    canEndTurn: Boolean,
    manualDiceEnabled: Boolean,
    cubeValue: Int,
    isRolling: Boolean,
    isAiThinking: Boolean,
    remainingDice: List<Int>,
    onRoll: () -> Unit,
    onUndo: () -> Unit,
    onEndTurn: () -> Unit,
    onDouble: () -> Unit
) {
    Surface(
        color = Color(0xCC16110E),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left status / remaining pips
            Column(modifier = Modifier.weight(1f)) {
                val statusText = when {
                    isRolling -> "Rolling dice..."
                    isAiThinking -> "Opponent evaluating..."
                    canRoll && manualDiceEnabled -> "Hold & flick dice or tap Roll"
                    canRoll -> "Tap Roll Dice"
                    boardPhase == TurnPhase.MOVING -> "Remaining: ${remainingDice.joinToString(" • ")}"
                    boardPhase == TurnPhase.TURN_COMPLETE -> "Turn complete — confirm or undo"
                    else -> "Table ready"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (canDouble) {
                    OutlinedButton(
                        onClick = onDouble,
                        modifier = Modifier.testTag("double_button")
                    ) {
                        Text("Double ${cubeValue * 2}×")
                    }
                }
                if (canUndo) {
                    OutlinedButton(
                        onClick = onUndo,
                        modifier = Modifier.testTag("undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Undo")
                    }
                }
                if (canEndTurn) {
                    Button(
                        onClick = onEndTurn,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBaize),
                        modifier = Modifier.testTag("end_turn_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("End Turn")
                    }
                } else if (canRoll) {
                    Button(
                        onClick = onRoll,
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = Color(0xFF140E0A)),
                        modifier = Modifier.testTag("roll_dice_button")
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Roll Dice", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioMixerRow(
    label: String,
    volume: Float,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onVolume: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        Slider(
            value = volume,
            onValueChange = onVolume,
            enabled = enabled
        )
    }
}
