package com.example.engine

enum class Player {
    WHITE,
    BLACK;

    fun opponent(): Player = if (this == WHITE) BLACK else WHITE
}

enum class GameMode(val displayName: String) {
    SHORT_BACKGAMMON("Short Backgammon"),
    LONG_BACKGAMMON("Long Backgammon (Nərd)")
}

enum class MatchOpponent {
    AI,
    LOCAL_PASS_AND_PLAY,
    BLUETOOTH
}

enum class AiDifficulty(val displayName: String, val ratingLabel: String) {
    BEGINNER("Beginner", "800 ELO"),
    EASY("Easy", "1100 ELO"),
    NORMAL("Normal", "1450 ELO"),
    HARD("Hard", "1750 ELO"),
    EXPERT("Expert", "2050 ELO")
}

enum class TurnPhase {
    WAITING_FOR_OPENING_ROLL,
    WAITING_FOR_ROLL,
    DOUBLING_OFFERED,
    MOVING,
    TURN_COMPLETE,
    GAME_OVER
}

enum class WinType(val multiplier: Int, val label: String) {
    SINGLE(1, "Standard Win"),
    GAMMON(2, "Gammon"),
    BACKGAMMON(3, "Backgammon")
}

const val BAR_POINT = -1
const val OFF_POINT = 24

data class MoveStep(
    val player: Player,
    val from: Int,
    val to: Int,
    val dieUsed: Int,
    val isHit: Boolean = false
) {
    fun formatPoint(pt: Int): String = when (pt) {
        BAR_POINT -> "Bar"
        OFF_POINT -> "Off"
        else -> (pt + 1).toString()
    }

    fun notation(): String = "${formatPoint(from)}/${formatPoint(to)}${if (isHit) "*" else ""}"
}

data class TurnRecord(
    val turnNumber: Int,
    val player: Player,
    val dice: List<Int>,
    val moves: List<MoveStep>
) {
    fun summary(): String {
        val diceText = dice.joinToString("-")
        val movesText = if (moves.isEmpty()) "No move" else moves.joinToString(" ") { it.notation() }
        return "$diceText: $movesText"
    }
}

data class MatchConfig(
    val mode: GameMode = GameMode.SHORT_BACKGAMMON,
    val opponent: MatchOpponent = MatchOpponent.AI,
    val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL,
    val targetPoints: Int = 5,
    val useDoublingCube: Boolean = true,
    val useCrawfordRule: Boolean = true,
    val player1Name: String = "Player 1",
    val player2Name: String = "Grandmaster AI",
    val localPlayerColor: Player = Player.WHITE
)

data class BoardState(
    val points: List<Int>, // size 24; >0 = WHITE checkers, <0 = BLACK checkers
    val whiteBar: Int = 0,
    val blackBar: Int = 0,
    val whiteOff: Int = 0,
    val blackOff: Int = 0,
    val mode: GameMode = GameMode.SHORT_BACKGAMMON,
    val currentTurn: Player = Player.WHITE,
    val turnPhase: TurnPhase = TurnPhase.WAITING_FOR_OPENING_ROLL,
    val dice: List<Int> = emptyList(),
    val remainingDice: List<Int> = emptyList(),
    val cubeValue: Int = 1,
    val cubeOwner: Player? = null,
    val doubleOfferedBy: Player? = null,
    val crawfordActive: Boolean = false,
    val crawfordUsed: Boolean = false,
    val whiteScore: Int = 0,
    val blackScore: Int = 0,
    val targetPoints: Int = 5,
    val useDoublingCube: Boolean = true,
    val useCrawfordRule: Boolean = true,
    val whiteTurnCount: Int = 0,
    val blackTurnCount: Int = 0,
    val headMovedThisTurn: Int = 0,
    val turnMoves: List<MoveStep> = emptyList(),
    val moveHistory: List<TurnRecord> = emptyList(),
    val undoStack: List<BoardSnapshot> = emptyList(),
    val winner: Player? = null,
    val winType: WinType? = null,
    val pointsAwarded: Int = 0,
    val isMatchComplete: Boolean = false
) {
    fun barCount(player: Player): Int = if (player == Player.WHITE) whiteBar else blackBar
    fun offCount(player: Player): Int = if (player == Player.WHITE) whiteOff else blackOff
    fun scoreOf(player: Player): Int = if (player == Player.WHITE) whiteScore else blackScore
    fun turnCountOf(player: Player): Int = if (player == Player.WHITE) whiteTurnCount else blackTurnCount

    fun countOnPoint(pointIndex: Int, player: Player): Int {
        if (pointIndex !in 0..23) return 0
        val v = points[pointIndex]
        return when (player) {
            Player.WHITE -> if (v > 0) v else 0
            Player.BLACK -> if (v < 0) -v else 0
        }
    }

    fun ownerOf(pointIndex: Int): Player? {
        if (pointIndex !in 0..23) return null
        val v = points[pointIndex]
        return when {
            v > 0 -> Player.WHITE
            v < 0 -> Player.BLACK
            else -> null
        }
    }

    fun pipCount(player: Player): Int {
        var pips = 0
        when (mode) {
            GameMode.SHORT_BACKGAMMON -> {
                for (i in 0..23) {
                    val count = countOnPoint(i, player)
                    if (count > 0) {
                        val dist = if (player == Player.WHITE) i + 1 else 24 - i
                        pips += count * dist
                    }
                }
                pips += barCount(player) * 25
            }
            GameMode.LONG_BACKGAMMON -> {
                for (i in 0..23) {
                    val count = countOnPoint(i, player)
                    if (count > 0) {
                        val pathPos = if (player == Player.WHITE) 23 - i else {
                            if (i <= 11) 11 - i else 12 + (23 - i)
                        }
                        pips += count * (24 - pathPos)
                    }
                }
            }
        }
        return pips
    }
}

data class BoardSnapshot(
    val points: List<Int>,
    val whiteBar: Int,
    val blackBar: Int,
    val whiteOff: Int,
    val blackOff: Int,
    val remainingDice: List<Int>,
    val headMovedThisTurn: Int,
    val turnMoves: List<MoveStep>
)
