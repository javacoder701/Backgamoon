package com.example.engine

import kotlin.random.Random

object BackgammonRules {

    fun createInitialBoard(
        mode: GameMode,
        targetPoints: Int = 5,
        useDoublingCube: Boolean = true,
        useCrawfordRule: Boolean = true,
        whiteScore: Int = 0,
        blackScore: Int = 0,
        crawfordUsed: Boolean = false
    ): BoardState {
        val points = MutableList(24) { 0 }
        when (mode) {
            GameMode.SHORT_BACKGAMMON -> {
                // White moves 23 -> 0 (home 0..5)
                points[23] = 2
                points[12] = 5
                points[7] = 3
                points[5] = 5
                // Black moves 0 -> 23 (home 18..23)
                points[0] = -2
                points[11] = -5
                points[16] = -3
                points[18] = -5
            }
            GameMode.LONG_BACKGAMMON -> {
                // White starts all 15 on point 24 (index 23), moves 23 -> 0
                points[23] = 15
                // Black starts all 15 on point 12 (index 11), moves 11 -> 0 -> 23 -> 12
                points[11] = -15
            }
        }

        val isCrawford = useDoublingCube && useCrawfordRule && !crawfordUsed &&
            (whiteScore == targetPoints - 1 || blackScore == targetPoints - 1) &&
            targetPoints > 1

        return BoardState(
            points = points,
            mode = mode,
            currentTurn = Player.WHITE,
            turnPhase = TurnPhase.WAITING_FOR_OPENING_ROLL,
            cubeValue = 1,
            cubeOwner = null,
            crawfordActive = isCrawford,
            crawfordUsed = crawfordUsed || isCrawford,
            whiteScore = whiteScore,
            blackScore = blackScore,
            targetPoints = targetPoints,
            useDoublingCube = useDoublingCube,
            useCrawfordRule = useCrawfordRule
        )
    }

    fun rollSingleDie(random: Random = Random.Default): Int = random.nextInt(1, 7)

    fun rollPair(random: Random = Random.Default): Pair<Int, Int> =
        random.nextInt(1, 7) to random.nextInt(1, 7)

    fun expandDice(die1: Int, die2: Int): List<Int> =
        if (die1 == die2) listOf(die1, die1, die1, die1) else listOf(die1, die2)

    fun applyOpeningRoll(state: BoardState, whiteDie: Int, blackDie: Int): BoardState {
        require(whiteDie != blackDie) { "Opening roll ties must be re-rolled" }
        val starter = if (whiteDie > blackDie) Player.WHITE else Player.BLACK
        val dice = listOf(whiteDie, blackDie)
        val remaining = expandDice(whiteDie, blackDie)
        val nextState = state.copy(
            currentTurn = starter,
            turnPhase = TurnPhase.MOVING,
            dice = dice,
            remainingDice = remaining,
            headMovedThisTurn = 0,
            turnMoves = emptyList(),
            undoStack = emptyList()
        )
        return checkNoMovesTransition(nextState)
    }

    fun applyDiceRoll(state: BoardState, die1: Int, die2: Int): BoardState {
        val dice = listOf(die1, die2)
        val remaining = expandDice(die1, die2)
        val nextState = state.copy(
            turnPhase = TurnPhase.MOVING,
            dice = dice,
            remainingDice = remaining,
            headMovedThisTurn = 0,
            turnMoves = emptyList(),
            undoStack = emptyList()
        )
        return checkNoMovesTransition(nextState)
    }

    fun canOfferDouble(state: BoardState, player: Player): Boolean {
        if (!state.useDoublingCube) return false
        if (state.mode == GameMode.LONG_BACKGAMMON) return false // Traditional Nərd typically doesn't use cube unless Short, or keep Short-standard
        if (state.crawfordActive) return false
        if (state.turnPhase != TurnPhase.WAITING_FOR_ROLL) return false
        if (state.currentTurn != player) return false
        if (state.cubeValue >= 64) return false
        if (state.cubeOwner != null && state.cubeOwner != player) return false
        return true
    }

    fun offerDouble(state: BoardState, player: Player): BoardState {
        if (!canOfferDouble(state, player)) return state
        return state.copy(
            turnPhase = TurnPhase.DOUBLING_OFFERED,
            doubleOfferedBy = player
        )
    }

    fun respondToDouble(state: BoardState, accept: Boolean): BoardState {
        val offerer = state.doubleOfferedBy ?: return state
        if (state.turnPhase != TurnPhase.DOUBLING_OFFERED) return state
        return if (accept) {
            state.copy(
                cubeValue = (state.cubeValue * 2).coerceAtMost(64),
                cubeOwner = offerer.opponent(),
                doubleOfferedBy = null,
                turnPhase = TurnPhase.WAITING_FOR_ROLL
            )
        } else {
            val awarded = state.cubeValue
            val newWhite = if (offerer == Player.WHITE) state.whiteScore + awarded else state.whiteScore
            val newBlack = if (offerer == Player.BLACK) state.blackScore + awarded else state.blackScore
            val matchDone = newWhite >= state.targetPoints || newBlack >= state.targetPoints
            state.copy(
                doubleOfferedBy = null,
                turnPhase = TurnPhase.GAME_OVER,
                winner = offerer,
                winType = WinType.SINGLE,
                pointsAwarded = awarded,
                whiteScore = newWhite,
                blackScore = newBlack,
                isMatchComplete = matchDone
            )
        }
    }

    // --- Path & Coordinate Helpers ---

    fun headPoint(player: Player): Int = if (player == Player.WHITE) 23 else 11

    fun longPathPos(player: Player, pointIndex: Int): Int =
        if (player == Player.WHITE) {
            23 - pointIndex
        } else {
            if (pointIndex <= 11) 11 - pointIndex else 12 + (23 - pointIndex)
        }

    fun longPointAt(player: Player, pathPos: Int): Int =
        if (player == Player.WHITE) {
            23 - pathPos
        } else {
            if (pathPos <= 11) 11 - pathPos else 35 - pathPos
        }

    fun isHomePoint(mode: GameMode, player: Player, pointIndex: Int): Boolean =
        when (mode) {
            GameMode.SHORT_BACKGAMMON ->
                if (player == Player.WHITE) pointIndex in 0..5 else pointIndex in 18..23
            GameMode.LONG_BACKGAMMON ->
                if (player == Player.WHITE) pointIndex in 0..5 else pointIndex in 12..17
        }

    fun canBearOff(points: List<Int>, whiteBar: Int, blackBar: Int, mode: GameMode, player: Player): Boolean {
        val bar = if (player == Player.WHITE) whiteBar else blackBar
        if (bar > 0) return false
        for (i in 0..23) {
            val v = points[i]
            val owns = if (player == Player.WHITE) v > 0 else v < 0
            if (owns && !isHomePoint(mode, player, i)) return false
        }
        return true
    }

    private fun hasCheckerFurtherInHome(
        points: List<Int>,
        mode: GameMode,
        player: Player,
        fromPoint: Int
    ): Boolean {
        return when (mode) {
            GameMode.SHORT_BACKGAMMON -> {
                if (player == Player.WHITE) {
                    (fromPoint + 1..5).any { points[it] > 0 }
                } else {
                    (18 until fromPoint).any { points[it] < 0 }
                }
            }
            GameMode.LONG_BACKGAMMON -> {
                val fromPos = longPathPos(player, fromPoint)
                // Home is pathPos 18..23 (furthest from off is 18, closest to off is 23)
                for (pos in 18 until fromPos) {
                    val pt = longPointAt(player, pos)
                    val v = points[pt]
                    if ((player == Player.WHITE && v > 0) || (player == Player.BLACK && v < 0)) {
                        return true
                    }
                }
                false
            }
        }
    }

    private fun maxHeadMovesAllowed(state: BoardState, player: Player): Int {
        if (state.mode != GameMode.LONG_BACKGAMMON) return Int.MAX_VALUE
        val isFirstTurn = state.turnCountOf(player) == 0
        if (isFirstTurn && state.dice.size == 2 && state.dice[0] == state.dice[1]) {
            if (state.dice[0] in listOf(3, 4, 6)) return 2
        }
        return 1
    }

    private fun violatesSixPrimeRule(points: List<Int>, mover: Player): Boolean {
        val opp = mover.opponent()
        // Check circularly for 6 consecutive points owned by mover
        for (start in 0..23) {
            var run = 0
            for (offset in 0..5) {
                val idx = (start + offset) % 24
                val v = points[idx]
                val owns = if (mover == Player.WHITE) v > 0 else v < 0
                if (owns) run++ else break
            }
            if (run == 6) {
                // Check if opponent has ANY checker ahead of the prime in opponent's direction
                val primeEndPoint = (start + 5) % 24
                val primePathPositions = (0..5).map { longPathPos(opp, (start + it) % 24) }
                val minPrimeOppPos = primePathPositions.min()
                val maxPrimeOppPos = primePathPositions.max()

                var oppAhead = false
                var oppBehind = false
                for (i in 0..23) {
                    val v = points[i]
                    val oppOwns = if (opp == Player.WHITE) v > 0 else v < 0
                    if (oppOwns) {
                        val pos = longPathPos(opp, i)
                        if (pos > maxPrimeOppPos) {
                            oppAhead = true
                        } else if (pos < minPrimeOppPos) {
                            oppBehind = true
                        }
                    }
                }
                // If opponent has checkers behind the 6-prime and none ahead of it, prime is illegal
                if (oppBehind && !oppAhead) {
                    return true
                }
            }
        }
        return false
    }

    // --- Raw Candidate Step Generation (Before Max-Dice Filtering) ---

    private data class SimState(
        val points: IntArray,
        val whiteBar: Int,
        val blackBar: Int,
        val whiteOff: Int,
        val blackOff: Int,
        val headMoved: Int
    ) {
        fun bar(player: Player) = if (player == Player.WHITE) whiteBar else blackBar
        fun off(player: Player) = if (player == Player.WHITE) whiteOff else blackOff
    }

    private fun generateRawSteps(
        sim: SimState,
        mode: GameMode,
        player: Player,
        die: Int,
        maxHeadMoves: Int
    ): List<MoveStep> {
        val result = mutableListOf<MoveStep>()
        val mySign = if (player == Player.WHITE) 1 else -1

        if (mode == GameMode.SHORT_BACKGAMMON) {
            if (sim.bar(player) > 0) {
                val target = if (player == Player.WHITE) 24 - die else die - 1
                val tv = sim.points[target]
                val oppCount = if (player == Player.WHITE) -tv else tv
                if (oppCount <= 1) {
                    result.add(MoveStep(player, BAR_POINT, target, die, isHit = oppCount == 1))
                }
                return result
            }

            val bearable = canBearOff(sim.points.toList(), sim.whiteBar, sim.blackBar, mode, player)
            val fromOrder = if (player == Player.WHITE) (23 downTo 0) else (0..23)
            for (from in fromOrder) {
                val v = sim.points[from]
                if (v * mySign <= 0) continue

                val target = if (player == Player.WHITE) from - die else from + die
                if (target in 0..23) {
                    val tv = sim.points[target]
                    val oppCount = if (player == Player.WHITE) -tv else tv
                    if (oppCount <= 1) {
                        result.add(MoveStep(player, from, target, die, isHit = oppCount == 1))
                    }
                } else if (bearable && isHomePoint(mode, player, from)) {
                    val exactDist = if (player == Player.WHITE) from + 1 else 24 - from
                    if (die == exactDist || (die > exactDist && !hasCheckerFurtherInHome(sim.points.toList(), mode, player, from))) {
                        result.add(MoveStep(player, from, OFF_POINT, die, isHit = false))
                    }
                }
            }
        } else {
            // LONG BACKGAMMON
            val bearable = canBearOff(sim.points.toList(), sim.whiteBar, sim.blackBar, mode, player)
            val head = headPoint(player)
            for (pos in 0..23) {
                val from = longPointAt(player, pos)
                val v = sim.points[from]
                if (v * mySign <= 0) continue
                if (from == head && sim.headMoved >= maxHeadMoves) continue

                val nextPos = pos + die
                if (nextPos < 24) {
                    val target = longPointAt(player, nextPos)
                    val tv = sim.points[target]
                    val oppCount = if (player == Player.WHITE) -tv else tv
                    if (oppCount <= 0) {
                        // Test 6-prime rule on resulting board
                        val nextPts = sim.points.copyOf()
                        nextPts[from] -= mySign
                        nextPts[target] += mySign
                        if (!violatesSixPrimeRule(nextPts.toList(), player)) {
                            result.add(MoveStep(player, from, target, die, isHit = false))
                        }
                    }
                } else if (bearable && isHomePoint(mode, player, from)) {
                    val exactDist = 24 - pos
                    if (die == exactDist || (die > exactDist && !hasCheckerFurtherInHome(sim.points.toList(), mode, player, from))) {
                        result.add(MoveStep(player, from, OFF_POINT, die, isHit = false))
                    }
                }
            }
        }
        return result
    }

    private fun applyRawStep(sim: SimState, mode: GameMode, step: MoveStep): SimState {
        val pts = sim.points.copyOf()
        var wBar = sim.whiteBar
        var bBar = sim.blackBar
        var wOff = sim.whiteOff
        var bOff = sim.blackOff
        var headMoved = sim.headMoved
        val mySign = if (step.player == Player.WHITE) 1 else -1

        if (step.from == BAR_POINT) {
            if (step.player == Player.WHITE) wBar-- else bBar--
        } else {
            pts[step.from] -= mySign
            if (mode == GameMode.LONG_BACKGAMMON && step.from == headPoint(step.player)) {
                headMoved++
            }
        }

        if (step.to == OFF_POINT) {
            if (step.player == Player.WHITE) wOff++ else bOff++
        } else {
            if (step.isHit) {
                pts[step.to] = mySign
                if (step.player == Player.WHITE) bBar++ else wBar++
            } else {
                pts[step.to] += mySign
            }
        }

        return SimState(pts, wBar, bBar, wOff, bOff, headMoved)
    }

    /**
     * Computes all maximal legal move sequences from the current state, honoring:
     * 1. Using the maximum possible number of dice.
     * 2. If only 1 of 2 distinct dice can be used, using the larger die.
     */
    fun getLegalSequences(state: BoardState): List<List<MoveStep>> {
        if (state.turnPhase != TurnPhase.MOVING || state.remainingDice.isEmpty()) return emptyList()
        val initialSim = SimState(
            points = state.points.toIntArray(),
            whiteBar = state.whiteBar,
            blackBar = state.blackBar,
            whiteOff = state.whiteOff,
            blackOff = state.blackOff,
            headMoved = state.headMovedThisTurn
        )
        val maxHead = maxHeadMovesAllowed(state, state.currentTurn)
        val allSequences = mutableListOf<List<MoveStep>>()

        fun dfs(sim: SimState, remDice: List<Int>, currentSeq: List<MoveStep>) {
            if (remDice.isEmpty() || sim.off(state.currentTurn) == 15) {
                if (currentSeq.isNotEmpty()) allSequences.add(currentSeq)
                return
            }
            var foundAny = false
            val triedDice = mutableSetOf<Int>()
            for (i in remDice.indices) {
                val die = remDice[i]
                if (!triedDice.add(die)) continue
                val steps = generateRawSteps(sim, state.mode, state.currentTurn, die, maxHead)
                if (steps.isNotEmpty()) {
                    foundAny = true
                    val nextRem = remDice.toMutableList().apply { removeAt(i) }
                    for (step in steps) {
                        val nextSim = applyRawStep(sim, state.mode, step)
                        dfs(nextSim, nextRem, currentSeq + step)
                    }
                }
            }
            if (!foundAny && currentSeq.isNotEmpty()) {
                allSequences.add(currentSeq)
            }
        }

        dfs(initialSim, state.remainingDice, emptyList())
        if (allSequences.isEmpty()) return emptyList()

        val maxLen = allSequences.maxOf { it.size }
        var filtered = allSequences.filter { it.size == maxLen }

        // If only 1 die can be played from 2 distinct remaining dice, must play the larger die
        if (maxLen == 1 && state.remainingDice.distinct().size > 1) {
            val maxDiePlayed = filtered.maxOf { it[0].dieUsed }
            filtered = filtered.filter { it[0].dieUsed == maxDiePlayed }
        }
        return filtered
    }

    fun getLegalFirstMoves(state: BoardState): List<MoveStep> {
        return getLegalSequences(state)
            .map { it.first() }
            .distinctBy { Triple(it.from, it.to, it.dieUsed) }
    }

    fun getLegalMovesFrom(state: BoardState, fromPoint: Int): List<MoveStep> {
        return getLegalFirstMoves(state).filter { it.from == fromPoint }
    }

    fun getLegalMoveSources(state: BoardState): Set<Int> {
        return getLegalFirstMoves(state).map { it.from }.toSet()
    }

    fun applyMove(state: BoardState, step: MoveStep): BoardState {
        val legal = getLegalFirstMoves(state)
        if (legal.none { it.from == step.from && it.to == step.to && it.dieUsed == step.dieUsed }) {
            return state // Never allow illegal moves
        }

        val snapshot = BoardSnapshot(
            points = state.points,
            whiteBar = state.whiteBar,
            blackBar = state.blackBar,
            whiteOff = state.whiteOff,
            blackOff = state.blackOff,
            remainingDice = state.remainingDice,
            headMovedThisTurn = state.headMovedThisTurn,
            turnMoves = state.turnMoves
        )

        val sim = applyRawStep(
            SimState(
                points = state.points.toIntArray(),
                whiteBar = state.whiteBar,
                blackBar = state.blackBar,
                whiteOff = state.whiteOff,
                blackOff = state.blackOff,
                headMoved = state.headMovedThisTurn
            ),
            state.mode,
            step
        )

        val nextRem = state.remainingDice.toMutableList().apply {
            val idx = indexOf(step.dieUsed)
            if (idx >= 0) removeAt(idx)
        }
        val nextMoves = state.turnMoves + step

        // Check win condition immediately
        if (sim.off(step.player) == 15) {
            val winType = computeWinType(sim, state.mode, step.player)
            val awarded = winType.multiplier * state.cubeValue
            val newWhite = if (step.player == Player.WHITE) state.whiteScore + awarded else state.whiteScore
            val newBlack = if (step.player == Player.BLACK) state.blackScore + awarded else state.blackScore
            val matchDone = newWhite >= state.targetPoints || newBlack >= state.targetPoints
            val turnNum = state.moveHistory.size + 1
            return state.copy(
                points = sim.points.toList(),
                whiteBar = sim.whiteBar,
                blackBar = sim.blackBar,
                whiteOff = sim.whiteOff,
                blackOff = sim.blackOff,
                remainingDice = emptyList(),
                headMovedThisTurn = sim.headMoved,
                turnMoves = nextMoves,
                moveHistory = state.moveHistory + TurnRecord(turnNum, state.currentTurn, state.dice, nextMoves),
                undoStack = emptyList(),
                turnPhase = TurnPhase.GAME_OVER,
                winner = step.player,
                winType = winType,
                pointsAwarded = awarded,
                whiteScore = newWhite,
                blackScore = newBlack,
                isMatchComplete = matchDone
            )
        }

        val updated = state.copy(
            points = sim.points.toList(),
            whiteBar = sim.whiteBar,
            blackBar = sim.blackBar,
            whiteOff = sim.whiteOff,
            blackOff = sim.blackOff,
            remainingDice = nextRem,
            headMovedThisTurn = sim.headMoved,
            turnMoves = nextMoves,
            undoStack = state.undoStack + snapshot
        )

        return checkNoMovesTransition(updated)
    }

    private fun checkNoMovesTransition(state: BoardState): BoardState {
        if (state.turnPhase != TurnPhase.MOVING) return state
        if (state.remainingDice.isEmpty() || getLegalFirstMoves(state).isEmpty()) {
            return state.copy(turnPhase = TurnPhase.TURN_COMPLETE)
        }
        return state
    }

    fun undoLastMove(state: BoardState): BoardState {
        if (state.turnPhase != TurnPhase.MOVING && state.turnPhase != TurnPhase.TURN_COMPLETE) return state
        val last = state.undoStack.lastOrNull() ?: return state
        return state.copy(
            points = last.points,
            whiteBar = last.whiteBar,
            blackBar = last.blackBar,
            whiteOff = last.whiteOff,
            blackOff = last.blackOff,
            remainingDice = last.remainingDice,
            headMovedThisTurn = last.headMovedThisTurn,
            turnMoves = last.turnMoves,
            undoStack = state.undoStack.dropLast(1),
            turnPhase = TurnPhase.MOVING
        )
    }

    fun endTurn(state: BoardState): BoardState {
        if (state.turnPhase == TurnPhase.GAME_OVER) return state
        // Can only end turn when no remaining moves or turnPhase == TURN_COMPLETE
        if (state.turnPhase == TurnPhase.MOVING && getLegalFirstMoves(state).isNotEmpty()) {
            return state
        }
        val turnNum = state.moveHistory.size + 1
        val record = TurnRecord(
            turnNumber = turnNum,
            player = state.currentTurn,
            dice = state.dice,
            moves = state.turnMoves
        )
        val nextWhiteTurns = if (state.currentTurn == Player.WHITE) state.whiteTurnCount + 1 else state.whiteTurnCount
        val nextBlackTurns = if (state.currentTurn == Player.BLACK) state.blackTurnCount + 1 else state.blackTurnCount

        return state.copy(
            currentTurn = state.currentTurn.opponent(),
            turnPhase = TurnPhase.WAITING_FOR_ROLL,
            dice = emptyList(),
            remainingDice = emptyList(),
            headMovedThisTurn = 0,
            turnMoves = emptyList(),
            moveHistory = state.moveHistory + record,
            undoStack = emptyList(),
            whiteTurnCount = nextWhiteTurns,
            blackTurnCount = nextBlackTurns
        )
    }

    private fun computeWinType(sim: SimState, mode: GameMode, winner: Player): WinType {
        val loser = winner.opponent()
        val loserOff = sim.off(loser)
        if (loserOff > 0) return WinType.SINGLE

        // Loser bore off 0 checkers -> at least Gammon; check Backgammon
        if (sim.bar(loser) > 0) return WinType.BACKGAMMON
        val loserSign = if (loser == Player.WHITE) 1 else -1
        for (pt in 0..23) {
            if (sim.points[pt] * loserSign > 0 && isHomePoint(mode, winner, pt)) {
                return WinType.BACKGAMMON
            }
        }
        return WinType.GAMMON
    }

    fun computeWinType(state: BoardState, winner: Player): WinType {
        return computeWinType(
            SimState(
                points = state.points.toIntArray(),
                whiteBar = state.whiteBar,
                blackBar = state.blackBar,
                whiteOff = state.whiteOff,
                blackOff = state.blackOff,
                headMoved = state.headMovedThisTurn
            ),
            state.mode,
            winner
        )
    }
}
