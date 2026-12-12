package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.customization.CustomizationConfig
import com.example.data.AppSettings
import com.example.data.CustomizationPresetEntity
import com.example.data.MatchRecordEntity
import com.example.data.MusicTrackEntity
import com.example.data.PlayerProfileEntity
import com.example.data.PlaylistEntity
import com.example.data.QualityLevel
import com.example.data.RepeatMode
import com.example.dice.DicePhysics
import com.example.dice.DieBodyState
import com.example.engine.AiDifficulty
import com.example.engine.BAR_POINT
import com.example.engine.BackgammonAi
import com.example.engine.BackgammonRules
import com.example.engine.BoardState
import com.example.engine.GameMode
import com.example.engine.MatchConfig
import com.example.engine.MatchOpponent
import com.example.engine.MoveStep
import com.example.engine.OFF_POINT
import com.example.engine.Player
import com.example.engine.TurnPhase
import com.example.engine.WinType
import com.example.multiplayer.BluetoothUiState
import com.example.multiplayer.BtGameMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class AnimatingChecker(
    val id: Long,
    val player: Player,
    val fromPoint: Int,
    val toPoint: Int,
    val progress: Float = 0f,
    val isHitFlight: Boolean = false
)

data class GameUiState(
    val board: BoardState = BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON),
    val config: MatchConfig = MatchConfig(),
    val selectedPoint: Int? = null,
    val legalSources: Set<Int> = emptySet(),
    val legalDestinations: Set<Int> = emptySet(),
    val diceBodies: List<DieBodyState> = DicePhysics.createRestingPair(6, 5),
    val isRollingDice: Boolean = false,
    val isHoldingDice: Boolean = false,
    val throwVector: Offset = Offset.Zero,
    val animatingCheckers: List<AnimatingChecker> = emptyList(),
    val isAiThinking: Boolean = false,
    val bannerMessage: String? = null,
    val showMoveHistorySheet: Boolean = false,
    val matchStartTimeMs: Long = System.currentTimeMillis(),
    val statsRecordedForCurrentGame: Boolean = false,
    val openingRollValues: Pair<Int, Int>? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class GameViewModel(private val container: AppContainer) : ViewModel() {

    private val _gameState = MutableStateFlow(GameUiState())
    val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

    private val _hapticTrigger = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val hapticTrigger = _hapticTrigger.asSharedFlow()

    val settings: StateFlow<AppSettings> = container.settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val customization: StateFlow<CustomizationConfig> = container.settingsStore.customizationFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CustomizationConfig())

    val profile: StateFlow<PlayerProfileEntity> = container.repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val recentMatches: StateFlow<List<MatchRecordEntity>> = container.repository.recentMatchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = container.repository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presets: StateFlow<List<CustomizationPresetEntity>> = container.repository.presetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlaylistTracks: StateFlow<List<MusicTrackEntity>> = settings
        .flatMapLatest { s -> container.repository.tracksForPlaylistFlow(s.lastPlaylistId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val musicState = container.musicManager.state
    val bluetoothState: StateFlow<BluetoothUiState> = container.bluetoothManager.uiState

    private var diceAnimJob: Job? = null
    private var aiJob: Job? = null
    private var animCounter = 0L

    init {
        viewModelScope.launch {
            settings.collect { s ->
                container.soundEngine.diceEnabled = s.diceAudioEnabled
                container.soundEngine.sfxEnabled = s.sfxEnabled
                container.soundEngine.ambientEnabled = s.ambientEnabled
                container.soundEngine.diceVolume = s.diceVolume
                container.soundEngine.sfxVolume = s.sfxVolume
                container.soundEngine.ambientVolume = s.ambientVolume
                if (s.ambientEnabled && s.ambientVolume > 0.01f) {
                    container.soundEngine.startAmbientIfEnabled()
                } else {
                    container.soundEngine.stopAmbient()
                }
                container.musicManager.applyAudioConfig(
                    volume = s.musicVolume,
                    enabled = s.musicEnabled,
                    shuffle = s.shuffleEnabled,
                    repeat = s.repeatMode,
                    playlistId = s.lastPlaylistId
                )
            }
        }

        viewModelScope.launch {
            combine(activePlaylistTracks, settings) { tracks, s -> tracks to s.lastTrackUri }
                .collect { (tracks, lastUri) ->
                    container.musicManager.updateQueue(tracks, lastUri)
                }
        }

        viewModelScope.launch {
            container.bluetoothManager.incomingMessages.collect { msg ->
                handleIncomingBluetoothMessage(msg)
            }
        }
    }

    // --- Match Lifecycle ---

    fun startNewMatch(config: MatchConfig) {
        diceAnimJob?.cancel()
        aiJob?.cancel()
        val effectiveName1 = if (config.player1Name == "Player 1") {
            profile.value.name.ifBlank { "Player 1" }
        } else config.player1Name
        val normalizedConfig = config.copy(player1Name = effectiveName1)

        val initialBoard = BackgammonRules.createInitialBoard(
            mode = normalizedConfig.mode,
            targetPoints = normalizedConfig.targetPoints,
            useDoublingCube = normalizedConfig.useDoublingCube,
            useCrawfordRule = normalizedConfig.useCrawfordRule
        )

        _gameState.value = GameUiState(
            board = initialBoard,
            config = normalizedConfig,
            diceBodies = DicePhysics.createRestingPair(6, 5),
            matchStartTimeMs = System.currentTimeMillis(),
            bannerMessage = if (initialBoard.crawfordActive) "Crawford Game: Doubling Cube Disabled" else null
        )

        if (normalizedConfig.opponent == MatchOpponent.BLUETOOTH && normalizedConfig.localPlayerColor == Player.WHITE) {
            container.bluetoothManager.sendMessage(
                BtGameMessage.MatchHello(
                    hostName = normalizedConfig.player1Name,
                    mode = normalizedConfig.mode,
                    targetPoints = normalizedConfig.targetPoints,
                    useDoublingCube = normalizedConfig.useDoublingCube,
                    useCrawfordRule = normalizedConfig.useCrawfordRule
                )
            )
        }
    }

    fun startNextGameInMatch() {
        val cur = _gameState.value
        val nextBoard = BackgammonRules.createInitialBoard(
            mode = cur.config.mode,
            targetPoints = cur.config.targetPoints,
            useDoublingCube = cur.config.useDoublingCube,
            useCrawfordRule = cur.config.useCrawfordRule,
            whiteScore = cur.board.whiteScore,
            blackScore = cur.board.blackScore,
            crawfordUsed = cur.board.crawfordUsed
        )
        _gameState.update {
            it.copy(
                board = nextBoard,
                selectedPoint = null,
                legalSources = emptySet(),
                legalDestinations = emptySet(),
                diceBodies = DicePhysics.createRestingPair(6, 5),
                statsRecordedForCurrentGame = false,
                bannerMessage = if (nextBoard.crawfordActive) "Crawford Game: Doubling Disabled" else null
            )
        }
    }

    fun rematch() {
        val cfg = _gameState.value.config
        startNewMatch(cfg)
        if (cfg.opponent == MatchOpponent.BLUETOOTH) {
            container.bluetoothManager.sendMessage(BtGameMessage.RematchRequest)
        }
    }

    // --- Manual & Automatic Dice Throwing ---

    fun isLocalPlayersTurn(): Boolean {
        val st = _gameState.value
        val board = st.board
        if (board.turnPhase == TurnPhase.GAME_OVER) return false
        return when (st.config.opponent) {
            MatchOpponent.LOCAL_PASS_AND_PLAY -> true
            MatchOpponent.AI -> {
                if (board.turnPhase == TurnPhase.WAITING_FOR_OPENING_ROLL) true
                else if (board.turnPhase == TurnPhase.DOUBLING_OFFERED) board.doubleOfferedBy != st.config.localPlayerColor
                else board.currentTurn == st.config.localPlayerColor
            }
            MatchOpponent.BLUETOOTH -> {
                if (board.turnPhase == TurnPhase.WAITING_FOR_OPENING_ROLL) st.config.localPlayerColor == Player.WHITE
                else if (board.turnPhase == TurnPhase.DOUBLING_OFFERED) board.doubleOfferedBy != st.config.localPlayerColor
                else board.currentTurn == st.config.localPlayerColor
            }
        }
    }

    fun onDiceHoldStart() {
        val st = _gameState.value
        if (!isLocalPlayersTurn() || st.isRollingDice) return
        if (st.board.turnPhase != TurnPhase.WAITING_FOR_ROLL && st.board.turnPhase != TurnPhase.WAITING_FOR_OPENING_ROLL) return
        _gameState.update { state ->
            state.copy(
                isHoldingDice = true,
                diceBodies = state.diceBodies.map { it.copy(isHeld = true, zHeight = 0.22f) }
            )
        }
        emitHaptic(1)
    }

    fun onDiceDrag(dragNormalizedX: Float, dragNormalizedY: Float, vx: Float, vy: Float) {
        if (!_gameState.value.isHoldingDice) return
        val cx = dragNormalizedX.coerceIn(0.15f, 0.90f)
        val cy = dragNormalizedY.coerceIn(0.22f, 0.78f)
        _gameState.update { state ->
            state.copy(
                throwVector = Offset(vx, vy),
                diceBodies = state.diceBodies.mapIndexed { idx, die ->
                    val dx = if (idx == 0) -0.045f else 0.045f
                    die.copy(
                        x = (cx + dx).coerceIn(0.12f, 0.92f),
                        y = cy,
                        zHeight = 0.25f,
                        rotX = die.rotX + vx * 0.03f,
                        rotY = die.rotY + vy * 0.03f,
                        isHeld = true
                    )
                }
            )
        }
    }

    fun onDiceReleaseAndThrow(vx: Float, vy: Float, startX: Float, startY: Float) {
        if (!_gameState.value.isHoldingDice) return
        _gameState.update { it.copy(isHoldingDice = false, throwVector = Offset.Zero) }
        val speedSq = vx * vx + vy * vy
        val useVx = if (speedSq < 0.04f) -0.95f else vx.coerceIn(-2.2f, 2.2f)
        val useVy = if (speedSq < 0.04f) 0.18f else vy.coerceIn(-2.2f, 2.2f)
        triggerRoll(useVx, useVy, startX, startY)
    }

    fun rollDiceButton() {
        if (!isLocalPlayersTurn() || _gameState.value.isRollingDice) return
        val phase = _gameState.value.board.turnPhase
        if (phase != TurnPhase.WAITING_FOR_ROLL && phase != TurnPhase.WAITING_FOR_OPENING_ROLL) return
        val dir = if (_gameState.value.board.currentTurn == Player.WHITE) -1.05f else 1.05f
        val startX = if (_gameState.value.board.currentTurn == Player.WHITE) 0.84f else 0.18f
        triggerRoll(dir, (Random.nextFloat() - 0.5f) * 0.5f, startX, 0.50f)
    }

    private fun triggerRoll(throwVx: Float, throwVy: Float, startX: Float, startY: Float) {
        val st = _gameState.value
        val phase = st.board.turnPhase
        if (phase == TurnPhase.WAITING_FOR_OPENING_ROLL) {
            var d1 = BackgammonRules.rollSingleDie()
            var d2 = BackgammonRules.rollSingleDie()
            while (d1 == d2) {
                d1 = BackgammonRules.rollSingleDie()
                d2 = BackgammonRules.rollSingleDie()
            }
            if (st.config.opponent == MatchOpponent.BLUETOOTH) {
                container.bluetoothManager.sendMessage(BtGameMessage.OpeningRoll(d1, d2))
            }
            animateDiceAndApply(d1, d2, isOpening = true, throwVx = throwVx, throwVy = throwVy, startX = startX, startY = startY)
        } else if (phase == TurnPhase.WAITING_FOR_ROLL) {
            val (d1, d2) = BackgammonRules.rollPair()
            if (st.config.opponent == MatchOpponent.BLUETOOTH) {
                container.bluetoothManager.sendMessage(BtGameMessage.DiceRolled(d1, d2))
            }
            animateDiceAndApply(d1, d2, isOpening = false, throwVx = throwVx, throwVy = throwVy, startX = startX, startY = startY)
        }
    }

    private fun animateDiceAndApply(
        d1: Int,
        d2: Int,
        isOpening: Boolean,
        throwVx: Float,
        throwVy: Float,
        startX: Float,
        startY: Float
    ) {
        diceAnimJob?.cancel()
        val material = customization.value.diceSkin.material
        val s = settings.value
        val fastMode = s.batterySavingMode || s.animationQuality == QualityLevel.LOW
        val totalMs = if (fastMode) 420L else 1050L

        container.soundEngine.playDiceRoll(material)
        emitHaptic(1)

        val initialBodies = DicePhysics.launchRoll(d1, d2, startX, startY, throwVx, throwVy)
        _gameState.update {
            it.copy(
                isRollingDice = true,
                diceBodies = initialBodies,
                bannerMessage = null,
                openingRollValues = if (isOpening) d1 to d2 else null
            )
        }

        diceAnimJob = viewModelScope.launch {
            val frameMs = if (s.batterySavingMode) 32L else 16L
            var elapsed = 0L
            var lastBounceSoundMs = 0L

            while (elapsed < totalMs) {
                delay(frameMs)
                elapsed += frameMs
                val ratio = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                val step = DicePhysics.stepSimulation(
                    bodies = _gameState.value.diceBodies,
                    dt = frameMs / 1000f,
                    elapsedRatio = ratio,
                    minX = 0.14f,
                    maxX = 0.86f,
                    minY = 0.26f,
                    maxY = 0.74f
                )
                if ((step.bounceIntensity > 0.18f || step.wallHitIntensity > 0.25f) && elapsed - lastBounceSoundMs > 95L) {
                    container.soundEngine.playDiceBounce(material, maxOf(step.bounceIntensity, step.wallHitIntensity))
                    lastBounceSoundMs = elapsed
                }
                _gameState.update { it.copy(diceBodies = step.bodies) }
            }

            container.soundEngine.playDiceLanding(material)
            emitHaptic(2)

            val updatedBoard = if (isOpening) {
                BackgammonRules.applyOpeningRoll(_gameState.value.board, d1, d2)
            } else {
                BackgammonRules.applyDiceRoll(_gameState.value.board, d1, d2)
            }

            val sources = BackgammonRules.getLegalMoveSources(updatedBoard)
            val banner = if (isOpening) {
                val starterName = if (updatedBoard.currentTurn == Player.WHITE) _gameState.value.config.player1Name else _gameState.value.config.player2Name
                "$starterName wins opening roll ($d1 vs $d2)"
            } else if (updatedBoard.turnPhase == TurnPhase.TURN_COMPLETE) {
                "No legal moves available"
            } else null

            _gameState.update {
                it.copy(
                    board = updatedBoard,
                    isRollingDice = false,
                    selectedPoint = null,
                    legalSources = sources,
                    legalDestinations = emptySet(),
                    bannerMessage = banner
                )
            }

            if (updatedBoard.turnPhase == TurnPhase.TURN_COMPLETE) {
                delay(950L)
                completeTurnInternal(sendBt = _gameState.value.config.opponent == MatchOpponent.BLUETOOTH && isLocalPlayersTurn())
            } else {
                maybeTriggerAiTurn()
            }
        }
    }

    // --- Checker Selection & Movement ---

    fun onPointTapped(pointIndex: Int) {
        val st = _gameState.value
        if (!isLocalPlayersTurn() || st.isRollingDice || st.isAiThinking) return
        if (st.board.turnPhase != TurnPhase.MOVING) return

        val sel = st.selectedPoint
        if (sel == null) {
            if (pointIndex in st.legalSources) {
                selectSource(pointIndex)
            }
            return
        }

        if (pointIndex == sel) {
            _gameState.update { it.copy(selectedPoint = null, legalDestinations = emptySet()) }
            return
        }

        val matchingSteps = BackgammonRules.getLegalMovesFrom(st.board, sel).filter { it.to == pointIndex }
        if (matchingSteps.isNotEmpty()) {
            val chosen = matchingSteps.minBy { it.dieUsed }
            executeStep(chosen, sendBt = st.config.opponent == MatchOpponent.BLUETOOTH)
        } else if (pointIndex in st.legalSources) {
            selectSource(pointIndex)
        } else {
            _gameState.update { it.copy(selectedPoint = null, legalDestinations = emptySet()) }
        }
    }

    fun onBearOffTapped() {
        onPointTapped(OFF_POINT)
    }

    private fun selectSource(pointIndex: Int) {
        val board = _gameState.value.board
        val dests = BackgammonRules.getLegalMovesFrom(board, pointIndex).map { it.to }.toSet()
        container.soundEngine.playCheckerSelect()
        emitHaptic(1)
        _gameState.update {
            it.copy(selectedPoint = pointIndex, legalDestinations = dests)
        }
    }

    private fun executeStep(step: MoveStep, sendBt: Boolean) {
        val prevBoard = _gameState.value.board
        val nextBoard = BackgammonRules.applyMove(prevBoard, step)
        if (nextBoard === prevBoard) return

        if (sendBt) {
            container.bluetoothManager.sendMessage(BtGameMessage.MoveApplied(step))
        }

        when {
            step.isHit -> {
                container.soundEngine.playCheckerHit()
                emitHaptic(3)
            }
            step.to == OFF_POINT -> {
                container.soundEngine.playBearOff()
                emitHaptic(2)
            }
            else -> {
                container.soundEngine.playCheckerPlace()
                emitHaptic(1)
            }
        }

        val s = settings.value
        val animDuration = when {
            s.batterySavingMode || s.animationQuality == QualityLevel.LOW -> 0L
            s.animationQuality == QualityLevel.MEDIUM -> 140L
            else -> 220L
        }

        if (animDuration > 0L) {
            val id = ++animCounter
            val hitId = if (step.isHit) ++animCounter else -1L
            val initialAnims = buildList {
                add(AnimatingChecker(id, step.player, step.from, step.to, 0f, false))
                if (step.isHit) {
                    add(AnimatingChecker(hitId, step.player.opponent(), step.to, BAR_POINT, 0f, true))
                }
            }
            _gameState.update { it.copy(animatingCheckers = it.animatingCheckers + initialAnims) }
            viewModelScope.launch {
                val frame = 16L
                var elapsed = 0L
                while (elapsed < animDuration) {
                    delay(frame)
                    elapsed += frame
                    val p = (elapsed.toFloat() / animDuration.toFloat()).coerceIn(0f, 1f)
                    val eased = 1f - (1f - p) * (1f - p) * (1f - p)
                    _gameState.update { state ->
                        state.copy(
                            animatingCheckers = state.animatingCheckers.map { a ->
                                if (a.id == id || a.id == hitId) a.copy(progress = eased) else a
                            }
                        )
                    }
                }
                _gameState.update { state ->
                    state.copy(animatingCheckers = state.animatingCheckers.filterNot { it.id == id || it.id == hitId })
                }
            }
        }

        val sources = BackgammonRules.getLegalMoveSources(nextBoard)
        _gameState.update {
            it.copy(
                board = nextBoard,
                selectedPoint = null,
                legalSources = sources,
                legalDestinations = emptySet(),
                bannerMessage = null
            )
        }

        if (nextBoard.turnPhase == TurnPhase.GAME_OVER) {
            onGameOver(nextBoard)
        } else if (nextBoard.turnPhase == TurnPhase.TURN_COMPLETE) {
            // In Bluetooth mode, auto-end turn cleanly since undo isn't permitted over P2P
            if (_gameState.value.config.opponent == MatchOpponent.BLUETOOTH) {
                viewModelScope.launch {
                    delay(350L)
                    completeTurnInternal(sendBt = isLocalPlayersTurn())
                }
            }
        }
    }

    fun undoMove() {
        val st = _gameState.value
        if (st.config.opponent == MatchOpponent.BLUETOOTH) return
        if (!isLocalPlayersTurn() || st.isAiThinking) return
        val prev = BackgammonRules.undoLastMove(st.board)
        if (prev !== st.board) {
            container.soundEngine.playButtonClick()
            _gameState.update {
                it.copy(
                    board = prev,
                    selectedPoint = null,
                    legalSources = BackgammonRules.getLegalMoveSources(prev),
                    legalDestinations = emptySet()
                )
            }
        }
    }

    fun confirmEndTurn() {
        val st = _gameState.value
        if (!isLocalPlayersTurn()) return
        if (st.board.turnPhase != TurnPhase.TURN_COMPLETE) return
        container.soundEngine.playButtonClick()
        completeTurnInternal(sendBt = st.config.opponent == MatchOpponent.BLUETOOTH)
    }

    private fun completeTurnInternal(sendBt: Boolean) {
        val cur = _gameState.value.board
        if (cur.turnPhase == TurnPhase.GAME_OVER) return
        val next = BackgammonRules.endTurn(cur)
        if (sendBt) {
            container.bluetoothManager.sendMessage(BtGameMessage.EndTurn)
        }
        _gameState.update {
            it.copy(
                board = next,
                selectedPoint = null,
                legalSources = emptySet(),
                legalDestinations = emptySet(),
                bannerMessage = null
            )
        }
        maybeTriggerAiTurn()
    }

    // --- Doubling Cube ---

    fun offerDouble() {
        val st = _gameState.value
        if (!isLocalPlayersTurn()) return
        val next = BackgammonRules.offerDouble(st.board, st.board.currentTurn)
        if (next === st.board) return
        container.soundEngine.playButtonClick()
        _gameState.update { it.copy(board = next) }
        if (st.config.opponent == MatchOpponent.BLUETOOTH) {
            container.bluetoothManager.sendMessage(BtGameMessage.DoubleOffer)
        } else if (st.config.opponent == MatchOpponent.AI) {
            viewModelScope.launch {
                delay(700L)
                val accept = BackgammonAi.shouldAcceptDouble(
                    next,
                    st.config.localPlayerColor.opponent(),
                    st.config.aiDifficulty
                )
                respondToDouble(accept, fromRemote = true)
            }
        }
    }

    fun respondToDouble(accept: Boolean, fromRemote: Boolean = false) {
        val st = _gameState.value
        if (st.board.turnPhase != TurnPhase.DOUBLING_OFFERED) return
        container.soundEngine.playButtonClick()
        val next = BackgammonRules.respondToDouble(st.board, accept)
        if (!fromRemote && st.config.opponent == MatchOpponent.BLUETOOTH) {
            container.bluetoothManager.sendMessage(BtGameMessage.DoubleResponse(accept))
        }
        _gameState.update {
            it.copy(
                board = next,
                bannerMessage = if (accept) "Doubling Cube accepted (${next.cubeValue}x)" else "Double declined"
            )
        }
        if (next.turnPhase == TurnPhase.GAME_OVER) {
            onGameOver(next)
        } else {
            maybeTriggerAiTurn()
        }
    }

    // --- AI Execution ---

    private fun maybeTriggerAiTurn() {
        val st = _gameState.value
        if (st.config.opponent != MatchOpponent.AI) return
        val aiPlayer = st.config.localPlayerColor.opponent()
        if (st.board.currentTurn != aiPlayer) return
        if (st.board.turnPhase == TurnPhase.GAME_OVER || st.board.turnPhase == TurnPhase.DOUBLING_OFFERED) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _gameState.update { it.copy(isAiThinking = true) }
            delay(520L)

            val curBoard = _gameState.value.board
            if (curBoard.turnPhase == TurnPhase.WAITING_FOR_ROLL) {
                if (BackgammonAi.shouldOfferDouble(curBoard, aiPlayer, st.config.aiDifficulty)) {
                    val offered = BackgammonRules.offerDouble(curBoard, aiPlayer)
                    _gameState.update { it.copy(board = offered, isAiThinking = false) }
                    return@launch
                }
                val (d1, d2) = BackgammonRules.rollPair()
                val startX = if (aiPlayer == Player.WHITE) 0.84f else 0.18f
                val vx = if (aiPlayer == Player.WHITE) -1.0f else 1.0f
                _gameState.update { it.copy(isAiThinking = false) }
                animateDiceAndApply(d1, d2, isOpening = false, throwVx = vx, throwVy = 0.12f, startX = startX, startY = 0.50f)
                return@launch
            }

            if (curBoard.turnPhase == TurnPhase.MOVING) {
                val chosenSeq = withContext(Dispatchers.Default) {
                    BackgammonAi.chooseMoveSequence(curBoard, st.config.aiDifficulty)
                }
                for (step in chosenSeq) {
                    delay(420L)
                    executeStep(step, sendBt = false)
                    if (_gameState.value.board.turnPhase == TurnPhase.GAME_OVER) {
                        _gameState.update { it.copy(isAiThinking = false) }
                        return@launch
                    }
                }
                delay(320L)
                _gameState.update { it.copy(isAiThinking = false) }
                completeTurnInternal(sendBt = false)
            } else {
                _gameState.update { it.copy(isAiThinking = false) }
            }
        }
    }

    // --- Bluetooth Sync Handler ---

    private fun handleIncomingBluetoothMessage(msg: BtGameMessage) {
        when (msg) {
            is BtGameMessage.MatchHello -> {
                val cfg = MatchConfig(
                    mode = msg.mode,
                    opponent = MatchOpponent.BLUETOOTH,
                    targetPoints = msg.targetPoints,
                    useDoublingCube = msg.useDoublingCube,
                    useCrawfordRule = msg.useCrawfordRule,
                    player1Name = msg.hostName,
                    player2Name = profile.value.name,
                    localPlayerColor = Player.BLACK
                )
                val board = BackgammonRules.createInitialBoard(
                    mode = cfg.mode,
                    targetPoints = cfg.targetPoints,
                    useDoublingCube = cfg.useDoublingCube,
                    useCrawfordRule = cfg.useCrawfordRule
                )
                _gameState.value = GameUiState(
                    board = board,
                    config = cfg,
                    diceBodies = DicePhysics.createRestingPair(6, 5),
                    bannerMessage = "Match synced with ${msg.hostName}"
                )
            }
            is BtGameMessage.OpeningRoll -> {
                animateDiceAndApply(msg.whiteDie, msg.blackDie, isOpening = true, throwVx = 0.9f, throwVy = 0.15f, startX = 0.2f, startY = 0.5f)
            }
            is BtGameMessage.DiceRolled -> {
                animateDiceAndApply(msg.die1, msg.die2, isOpening = false, throwVx = 0.9f, throwVy = 0.15f, startX = 0.2f, startY = 0.5f)
            }
            is BtGameMessage.MoveApplied -> {
                executeStep(msg.step, sendBt = false)
            }
            BtGameMessage.UndoRequested -> undoMove()
            BtGameMessage.EndTurn -> completeTurnInternal(sendBt = false)
            BtGameMessage.DoubleOffer -> {
                val b = _gameState.value.board
                _gameState.update {
                    it.copy(board = BackgammonRules.offerDouble(b, b.currentTurn))
                }
            }
            is BtGameMessage.DoubleResponse -> respondToDouble(msg.accepted, fromRemote = true)
            BtGameMessage.RematchRequest -> {
                val cfg = _gameState.value.config
                startNewMatch(cfg)
            }
            is BtGameMessage.FullStateSync -> {
                val restored = container.bluetoothManager.deserializeBoardState(msg.stateJson, _gameState.value.board)
                if (restored != null) {
                    _gameState.update {
                        it.copy(
                            board = restored,
                            legalSources = BackgammonRules.getLegalMoveSources(restored),
                            bannerMessage = "Match state synchronized"
                        )
                    }
                }
            }
        }
    }

    fun sendBluetoothFullSync() {
        val json = container.bluetoothManager.serializeBoardState(_gameState.value.board)
        container.bluetoothManager.sendMessage(BtGameMessage.FullStateSync(json))
    }

    // --- Game Completion & Stats ---

    private fun onGameOver(board: BoardState) {
        val st = _gameState.value
        val localPlayer = st.config.localPlayerColor
        val localWon = board.winner == localPlayer

        if (localWon) container.soundEngine.playVictory() else container.soundEngine.playDefeat()
        emitHaptic(3)

        if (!st.statsRecordedForCurrentGame) {
            _gameState.update { it.copy(statsRecordedForCurrentGame = true) }
            val durationSec = ((System.currentTimeMillis() - st.matchStartTimeMs) / 1000L).coerceAtLeast(1L)
            val oppLabel = when (st.config.opponent) {
                MatchOpponent.AI -> "AI (${st.config.aiDifficulty.displayName})"
                MatchOpponent.LOCAL_PASS_AND_PLAY -> st.config.player2Name
                MatchOpponent.BLUETOOTH -> st.config.player2Name
            }
            val cust = customization.value
            viewModelScope.launch {
                container.repository.recordMatchResult(
                    mode = st.config.mode,
                    opponentLabel = oppLabel,
                    playerScore = board.scoreOf(localPlayer),
                    opponentScore = board.scoreOf(localPlayer.opponent()),
                    won = localWon,
                    winType = board.winType ?: WinType.SINGLE,
                    checkersBorneOff = board.offCount(localPlayer),
                    durationSec = durationSec,
                    boardSkinId = cust.boardSkinId,
                    diceSkinId = cust.diceSkinId
                )
            }
        }
    }

    fun toggleMoveHistorySheet(show: Boolean) {
        _gameState.update { it.copy(showMoveHistorySheet = show) }
    }

    // --- Settings, Profile, Customization, Music Delegates ---

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsStore.updateSettings(transform) }
    }

    fun saveCustomization(config: CustomizationConfig) {
        viewModelScope.launch { container.settingsStore.saveCustomization(config) }
    }

    fun saveCustomizationPreset(name: String, config: CustomizationConfig) {
        viewModelScope.launch { container.repository.saveCustomizationPreset(name, config) }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { container.repository.deletePreset(id) }
    }

    fun updateProfile(name: String, avatarId: Int) {
        viewModelScope.launch { container.repository.updateProfileIdentity(name, avatarId) }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val id = container.repository.createPlaylist(name)
            container.settingsStore.updateSettings { it.copy(lastPlaylistId = id) }
        }
    }

    fun selectPlaylist(id: Long) {
        viewModelScope.launch {
            container.settingsStore.updateSettings { it.copy(lastPlaylistId = id) }
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            container.repository.deletePlaylist(id)
        }
    }

    fun importMusicUris(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            container.musicManager.importAudioUris(uris, settings.value.lastPlaylistId)
        }
    }

    fun removeTrack(id: Long) {
        viewModelScope.launch { container.repository.removeTrack(id) }
    }

    fun playTrack(track: MusicTrackEntity) = container.musicManager.playTrack(track)
    fun toggleMusicPlayPause() = container.musicManager.togglePlayPause()
    fun nextTrack() = container.musicManager.nextTrack()
    fun previousTrack() = container.musicManager.previousTrack()
    fun seekMusic(ms: Long) = container.musicManager.seekTo(ms)

    fun toggleShuffle() {
        updateSettings { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        val next = when (settings.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        updateSettings { it.copy(repeatMode = next) }
    }

    fun playClickSound() {
        container.soundEngine.playButtonClick()
    }

    fun playMenuTransitionSound() {
        container.soundEngine.playMenuTransition()
    }

    private fun emitHaptic(level: Int) {
        if (settings.value.hapticFeedback) {
            _hapticTrigger.tryEmit(level)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(container) as T
        }
    }
}
