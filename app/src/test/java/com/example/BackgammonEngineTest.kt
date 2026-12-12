package com.example

import com.example.dice.DicePhysics
import com.example.engine.AiDifficulty
import com.example.engine.BAR_POINT
import com.example.engine.BackgammonAi
import com.example.engine.BackgammonRules
import com.example.engine.GameMode
import com.example.engine.MoveStep
import com.example.engine.OFF_POINT
import com.example.engine.Player
import com.example.engine.TurnPhase
import com.example.engine.WinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgammonEngineTest {

    @Test
    fun `short backgammon initial checker count is 15 per player`() {
        val board = BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON)
        assertEquals(15, (0..23).sumOf { board.countOnPoint(it, Player.WHITE) })
        assertEquals(15, (0..23).sumOf { board.countOnPoint(it, Player.BLACK) })
        assertEquals(167, board.pipCount(Player.WHITE))
        assertEquals(167, board.pipCount(Player.BLACK))
    }

    @Test
    fun `long backgammon initial checker count and heads are accurate`() {
        val board = BackgammonRules.createInitialBoard(GameMode.LONG_BACKGAMMON)
        assertEquals(15, board.countOnPoint(23, Player.WHITE))
        assertEquals(15, board.countOnPoint(11, Player.BLACK))
        assertEquals(360, board.pipCount(Player.WHITE))
        assertEquals(360, board.pipCount(Player.BLACK))
    }

    @Test
    fun `short backgammon forces bar entry before any board move`() {
        val pts = MutableList(24) { 0 }.apply {
            this[10] = 5
            this[18] = -2 // blocked for white entering with die 6 (24-6 = 18)
        }
        val state = BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON).copy(
            points = pts,
            whiteBar = 1,
            currentTurn = Player.WHITE,
            turnPhase = TurnPhase.MOVING,
            dice = listOf(5, 6),
            remainingDice = listOf(5, 6)
        )
        val sources = BackgammonRules.getLegalMoveSources(state)
        assertEquals(setOf(BAR_POINT), sources)

        val legalMoves = BackgammonRules.getLegalFirstMoves(state)
        assertEquals(1, legalMoves.size)
        assertEquals(19, legalMoves.first().to) // 24 - 5 = 19
    }

    @Test
    fun `short backgammon hitting sends opponent blot to bar`() {
        val pts = MutableList(24) { 0 }.apply {
            this[10] = 2
            this[7] = -1 // black blot
        }
        val state = BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON).copy(
            points = pts,
            currentTurn = Player.WHITE,
            turnPhase = TurnPhase.MOVING,
            dice = listOf(3, 1),
            remainingDice = listOf(3, 1)
        )
        val hitStep = BackgammonRules.getLegalMovesFrom(state, 10).first { it.to == 7 }
        assertTrue(hitStep.isHit)
        val next = BackgammonRules.applyMove(state, hitStep)
        assertEquals(1, next.blackBar)
        assertEquals(1, next.countOnPoint(7, Player.WHITE))
    }

    @Test
    fun `short backgammon bearing off exact and overshoot works`() {
        val pts = MutableList(24) { 0 }.apply {
            this[3] = 2 // point 4
            this[1] = 1 // point 2
        }
        val state = BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON).copy(
            points = pts,
            whiteOff = 12,
            currentTurn = Player.WHITE,
            turnPhase = TurnPhase.MOVING,
            dice = listOf(6, 2),
            remainingDice = listOf(6, 2)
        )
        // Die 6 must bear off from point index 3 (furthest checker) since no checker on 5 or 4
        val moves = BackgammonRules.getLegalFirstMoves(state)
        assertTrue(moves.any { it.from == 3 && it.to == OFF_POINT && it.dieUsed == 6 })
        // Cannot overshoot from index 1 using 6 while index 3 is still occupied
        assertFalse(moves.any { it.from == 1 && it.to == OFF_POINT && it.dieUsed == 6 })
    }

    @Test
    fun `long backgammon enforces head rule of 1 normally and 2 on 6-6 opening`() {
        val board = BackgammonRules.createInitialBoard(GameMode.LONG_BACKGAMMON)
        // Normal roll 5-2 on turn 0 -> only 1 from head (23)
        val normalRoll = BackgammonRules.applyDiceRoll(board, 5, 2)
        val firstStep = BackgammonRules.getLegalMovesFrom(normalRoll, 23).first { it.dieUsed == 5 }
        val afterFirst = BackgammonRules.applyMove(normalRoll, firstStep)
        // Second move must NOT allow moving from head 23 again; must move the checker now on 18
        assertFalse(23 in BackgammonRules.getLegalMoveSources(afterFirst))
        assertTrue(18 in BackgammonRules.getLegalMoveSources(afterFirst))

        // First-turn 6-6 allows 2 checkers from head 23
        val sixSixRoll = BackgammonRules.applyDiceRoll(board, 6, 6)
        val headStep1 = BackgammonRules.getLegalMovesFrom(sixSixRoll, 23).first()
        val afterHead1 = BackgammonRules.applyMove(sixSixRoll, headStep1)
        assertTrue(23 in BackgammonRules.getLegalMoveSources(afterHead1))
    }

    @Test
    fun `long backgammon prevents landing on single opponent checker`() {
        val pts = MutableList(24) { 0 }.apply {
            this[23] = 14
            this[15] = 1
            this[12] = -1 // single black checker blocks point 12
            this[11] = -14
        }
        val state = BackgammonRules.createInitialBoard(GameMode.LONG_BACKGAMMON).copy(
            points = pts,
            currentTurn = Player.WHITE,
            turnPhase = TurnPhase.MOVING,
            dice = listOf(3, 1),
            remainingDice = listOf(3, 1)
        )
        val movesFrom15 = BackgammonRules.getLegalMovesFrom(state, 15)
        assertFalse(movesFrom15.any { it.to == 12 })
    }

    @Test
    fun `crawford rule disables doubling cube when leader reaches target minus one`() {
        val crawfordBoard = BackgammonRules.createInitialBoard(
            mode = GameMode.SHORT_BACKGAMMON,
            targetPoints = 5,
            useDoublingCube = true,
            useCrawfordRule = true,
            whiteScore = 4,
            blackScore = 2,
            crawfordUsed = false
        ).copy(turnPhase = TurnPhase.WAITING_FOR_ROLL)

        assertTrue(crawfordBoard.crawfordActive)
        assertFalse(BackgammonRules.canOfferDouble(crawfordBoard, Player.WHITE))
        assertFalse(BackgammonRules.canOfferDouble(crawfordBoard, Player.BLACK))

        // Post-Crawford game re-enables doubling
        val postCrawford = BackgammonRules.createInitialBoard(
            mode = GameMode.SHORT_BACKGAMMON,
            targetPoints = 5,
            useDoublingCube = true,
            useCrawfordRule = true,
            whiteScore = 4,
            blackScore = 3,
            crawfordUsed = crawfordBoard.crawfordUsed
        ).copy(turnPhase = TurnPhase.WAITING_FOR_ROLL)

        assertFalse(postCrawford.crawfordActive)
        assertTrue(BackgammonRules.canOfferDouble(postCrawford, Player.WHITE))
    }

    @Test
    fun `all AI difficulty levels select legal moves`() {
        val board = BackgammonRules.applyOpeningRoll(
            BackgammonRules.createInitialBoard(GameMode.SHORT_BACKGAMMON),
            whiteDie = 6,
            blackDie = 3
        )
        for (diff in AiDifficulty.entries) {
            val seq = BackgammonAi.chooseMoveSequence(board, diff)
            assertTrue(seq.isNotEmpty())
            var cur = board
            for (step in seq) {
                cur = BackgammonRules.applyMove(cur, step)
            }
            assertTrue(cur.remainingDice.isEmpty() || BackgammonRules.getLegalFirstMoves(cur).isEmpty())
        }
    }

    @Test
    fun `dice physics settles cleanly onto requested target faces`() {
        val launched = DicePhysics.launchRoll(4, 6, 0.8f, 0.5f, -1.1f, 0.2f)
        var cur = launched
        repeat(40) { i ->
            val ratio = (i + 1) / 40f
            cur = DicePhysics.stepSimulation(cur, 0.025f, ratio).bodies
        }
        assertTrue(cur.all { it.isSettled })
        assertEquals(DicePhysics.targetEulerForFace(4).first, cur[0].rotX, 0.01f)
        assertEquals(DicePhysics.targetEulerForFace(6).first, cur[1].rotX, 0.01f)
    }
}
