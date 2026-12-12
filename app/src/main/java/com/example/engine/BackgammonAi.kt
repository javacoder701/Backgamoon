package com.example.engine

import kotlin.math.abs
import kotlin.random.Random

object BackgammonAi {

    private val allDiceRolls: List<Triple<Int, Int, Double>> = buildList {
        for (d1 in 1..6) {
            for (d2 in d1..6) {
                val prob = if (d1 == d2) 1.0 / 36.0 else 2.0 / 36.0
                add(Triple(d1, d2, prob))
            }
        }
    }

    private data class CandidateOutcome(
        val sequence: List<MoveStep>,
        val resultingState: BoardState,
        val immediateScore: Double
    )

    fun chooseMoveSequence(
        state: BoardState,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): List<MoveStep> {
        val sequences = BackgammonRules.getLegalSequences(state)
        if (sequences.isEmpty()) return emptyList()
        if (sequences.size == 1) return sequences.first()

        // Deduplicate sequences that lead to identical resulting board states
        val candidates = mutableListOf<CandidateOutcome>()
        val seenKeys = HashSet<String>()
        for (seq in sequences) {
            var cur = state
            for (step in seq) {
                cur = BackgammonRules.applyMove(cur, step)
            }
            val key = "${cur.points.joinToString(",")}|${cur.whiteBar}|${cur.blackBar}|${cur.whiteOff}|${cur.blackOff}"
            if (seenKeys.add(key)) {
                candidates.add(CandidateOutcome(seq, cur, evaluateBoard(cur, state.currentTurn)))
            }
        }

        return when (difficulty) {
            AiDifficulty.BEGINNER -> {
                // Mostly random with slight preference for hits/bearing off
                val weighted = candidates.sortedByDescending { c ->
                    val hits = c.sequence.count { it.isHit } * 2.0
                    val offs = c.sequence.count { it.to == OFF_POINT } * 3.0
                    hits + offs + random.nextDouble(0.0, 8.0)
                }
                weighted.first().sequence
            }
            AiDifficulty.EASY -> {
                val sorted = candidates.sortedByDescending { it.immediateScore + random.nextDouble(-6.0, 6.0) }
                sorted.first().sequence
            }
            AiDifficulty.NORMAL -> {
                candidates.maxBy { it.immediateScore }.sequence
            }
            AiDifficulty.HARD -> {
                // 2-ply expectimax over top 6 candidates using sampled dice outcomes
                val topCandidates = candidates.sortedByDescending { it.immediateScore }.take(6)
                chooseExpectimax(topCandidates, state.currentTurn, depthRolls = allDiceRolls.filterIndexed { idx, _ -> idx % 2 == 0 })
            }
            AiDifficulty.EXPERT -> {
                // Full 21-outcome 2-ply expectimax over top 10 candidates
                val topCandidates = candidates.sortedByDescending { it.immediateScore }.take(10)
                chooseExpectimax(topCandidates, state.currentTurn, depthRolls = allDiceRolls)
            }
        }
    }

    private fun chooseExpectimax(
        topCandidates: List<CandidateOutcome>,
        aiPlayer: Player,
        depthRolls: List<Triple<Int, Int, Double>>
    ): List<MoveStep> {
        var bestSeq = topCandidates.first().sequence
        var bestExpected = Double.NEGATIVE_INFINITY

        for (cand in topCandidates) {
            if (cand.resultingState.winner == aiPlayer) {
                return cand.sequence
            }
            val nextTurnBase = cand.resultingState.copy(
                currentTurn = aiPlayer.opponent(),
                turnPhase = TurnPhase.WAITING_FOR_ROLL,
                remainingDice = emptyList(),
                headMovedThisTurn = 0,
                turnMoves = emptyList(),
                undoStack = emptyList(),
                whiteTurnCount = if (aiPlayer == Player.WHITE) cand.resultingState.whiteTurnCount + 1 else cand.resultingState.whiteTurnCount,
                blackTurnCount = if (aiPlayer == Player.BLACK) cand.resultingState.blackTurnCount + 1 else cand.resultingState.blackTurnCount
            )

            var weightedSum = 0.0
            var totalProb = 0.0
            for ((d1, d2, prob) in depthRolls) {
                val rolled = BackgammonRules.applyDiceRoll(nextTurnBase, d1, d2)
                val oppSeqs = BackgammonRules.getLegalSequences(rolled)
                val oppBestScore = if (oppSeqs.isEmpty()) {
                    evaluateBoard(rolled, aiPlayer)
                } else {
                    // Opponent minimizes aiPlayer's score
                    var worstForAi = Double.POSITIVE_INFINITY
                    val limit = oppSeqs.take(12)
                    for (oSeq in limit) {
                        var oCur = rolled
                        for (s in oSeq) oCur = BackgammonRules.applyMove(oCur, s)
                        val sc = evaluateBoard(oCur, aiPlayer)
                        if (sc < worstForAi) worstForAi = sc
                    }
                    worstForAi
                }
                weightedSum += oppBestScore * prob
                totalProb += prob
            }
            val expected = if (totalProb > 0) weightedSum / totalProb else cand.immediateScore
            if (expected > bestExpected) {
                bestExpected = expected
                bestSeq = cand.sequence
            }
        }
        return bestSeq
    }

    fun shouldOfferDouble(state: BoardState, aiPlayer: Player, difficulty: AiDifficulty): Boolean {
        if (!BackgammonRules.canOfferDouble(state, aiPlayer)) return false
        if (difficulty == AiDifficulty.BEGINNER || difficulty == AiDifficulty.EASY) return false
        val myPip = state.pipCount(aiPlayer)
        val oppPip = state.pipCount(aiPlayer.opponent())
        val equity = evaluateBoard(state, aiPlayer)
        return (oppPip - myPip >= 18 && equity > 14.0) || equity > 24.0
    }

    fun shouldAcceptDouble(state: BoardState, aiPlayer: Player, difficulty: AiDifficulty): Boolean {
        if (difficulty == AiDifficulty.BEGINNER) return true
        val myPip = state.pipCount(aiPlayer)
        val oppPip = state.pipCount(aiPlayer.opponent())
        val equity = evaluateBoard(state, aiPlayer)
        return equity > -18.0 && (myPip - oppPip) < 28
    }

    /**
     * Evaluates board position from `perspective` player's point of view.
     */
    fun evaluateBoard(state: BoardState, perspective: Player): Double {
        if (state.winner == perspective) return 10000.0 + (state.winType?.multiplier ?: 1) * 500.0
        if (state.winner == perspective.opponent()) return -10000.0

        val opp = perspective.opponent()
        val myPip = state.pipCount(perspective).toDouble()
        val oppPip = state.pipCount(opp).toDouble()
        var score = (oppPip - myPip) * 0.65

        // Borne off bonus
        score += state.offCount(perspective) * 14.0
        score -= state.offCount(opp) * 14.0

        if (state.mode == GameMode.SHORT_BACKGAMMON) {
            // Bar penalties/bonuses
            score -= state.barCount(perspective) * 26.0
            score += state.barCount(opp) * 24.0

            var myPrimes = 0
            var myHomeMade = 0
            var myBlotsPenalty = 0.0
            var oppBlotsBonus = 0.0

            for (i in 0..23) {
                val myCount = state.countOnPoint(i, perspective)
                val oppCount = state.countOnPoint(i, opp)

                if (myCount >= 2) {
                    score += 3.2
                    if (BackgammonRules.isHomePoint(state.mode, perspective, i)) {
                        myHomeMade++
                        score += 2.5
                    }
                    // Prime bonus for consecutive made points
                    if (i > 0 && state.countOnPoint(i - 1, perspective) >= 2) {
                        myPrimes++
                        score += 2.8
                    }
                    // Penalize over-stacking beyond 3 checkers slightly
                    if (myCount > 4) score -= (myCount - 4) * 0.7
                } else if (myCount == 1) {
                    // Blot danger weighted by proximity to home and opponent checkers
                    val danger = estimateBlotDanger(state, i, perspective)
                    myBlotsPenalty += danger * 4.5
                }

                if (oppCount == 1) {
                    oppBlotsBonus += 2.2
                }
            }
            score -= myBlotsPenalty
            score += oppBlotsBonus
            score += myHomeMade * myHomeMade * 0.45
            score += myPrimes * 1.2
        } else {
            // LONG BACKGAMMON (Nərd)
            // Value spreading checkers into strong blocks & advancing back checkers cleanly
            var myBlocks = 0
            var consecutive = 0
            var myHomeCount = 0
            for (pos in 0..23) {
                val pt = BackgammonRules.longPointAt(perspective, pos)
                val myCount = state.countOnPoint(pt, perspective)
                if (myCount > 0) {
                    consecutive++
                    myBlocks++
                    score += 2.4 + pos * 0.18
                    if (pos >= 18) myHomeCount += myCount
                    if (consecutive in 2..5) score += 1.6
                    if (myCount > 4 && pos > 0) score -= (myCount - 4) * 0.6
                } else {
                    consecutive = 0
                }
            }
            // Slight penalty for leaving too many checkers trapped on the head
            val headLeft = state.countOnPoint(BackgammonRules.headPoint(perspective), perspective)
            score -= headLeft * 0.85
            score += myHomeCount * 1.1
        }

        return score
    }

    private fun estimateBlotDanger(state: BoardState, point: Int, owner: Player): Double {
        val opp = owner.opponent()
        var shooters = 0
        if (state.barCount(opp) > 0) {
            val enterDist = if (opp == Player.WHITE) 24 - point else point + 1
            if (enterDist in 1..6) shooters += 2
        }
        for (d in 1..6) {
            val from = if (owner == Player.WHITE) point - d else point + d
            if (from in 0..23 && state.countOnPoint(from, opp) > 0) {
                shooters++
            }
        }
        if (shooters == 0) return 0.2
        val homeFactor = if (BackgammonRules.isHomePoint(state.mode, owner, point)) 1.5 else 1.0
        return shooters * homeFactor
    }
}
