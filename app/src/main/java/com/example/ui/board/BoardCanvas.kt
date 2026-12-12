package com.example.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.customization.CheckerSkin
import com.example.customization.CustomizationConfig
import com.example.data.BoardPerspective
import com.example.dice.DieBodyState
import com.example.dice.drawDie3D
import com.example.engine.BAR_POINT
import com.example.engine.BoardState
import com.example.engine.GameMode
import com.example.engine.OFF_POINT
import com.example.engine.Player
import com.example.engine.TurnPhase
import com.example.ui.AnimatingChecker
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs
import kotlin.math.min

/**
 * Maps canonical point indices 0..23 to visual column (0..11) and row (top = true, bottom = false).
 * Top row left->right: 12..17 (left quadrant), 18..23 (right quadrant)
 * Bottom row left->right: 11..6 (left quadrant), 5..0 (right quadrant)
 */
private fun pointGridPos(pointIndex: Int, leftHanded: Boolean): Triple<Int, Boolean, Boolean> {
    val isTop = pointIndex >= 12
    val rawCol = if (isTop) pointIndex - 12 else 11 - pointIndex
    val col = if (leftHanded) 11 - rawCol else rawCol
    val isRightHalf = col >= 6
    return Triple(col, isTop, isRightHalf)
}

private data class BoardGeometry(
    val width: Float,
    val height: Float,
    val framePad: Float,
    val trayWidth: Float,
    val barWidth: Float,
    val playLeft: Float,
    val playRight: Float,
    val playTop: Float,
    val playBottom: Float,
    val barCenterX: Float,
    val pointWidth: Float,
    val pointHeight: Float,
    val checkerRadius: Float,
    val leftHanded: Boolean
) {
    fun pointCenterX(pointIndex: Int): Float {
        val (col, _, _) = pointGridPos(pointIndex, leftHanded)
        val halfOffset = if (col >= 6) barWidth else 0f
        return playLeft + col * pointWidth + halfOffset + pointWidth * 0.5f
    }

    fun pointBaseY(isTop: Boolean): Float = if (isTop) playTop else playBottom

    fun checkerCenter(pointIndex: Int, stackIndex: Int, totalInStack: Int): Offset {
        if (pointIndex == BAR_POINT) {
            return Offset(barCenterX, (playTop + playBottom) * 0.5f)
        }
        if (pointIndex == OFF_POINT) {
            val trayX = if (leftHanded) framePad + trayWidth * 0.5f else width - framePad - trayWidth * 0.5f
            return Offset(trayX, (playTop + playBottom) * 0.5f)
        }
        val (_, isTop, _) = pointGridPos(pointIndex, leftHanded)
        val cx = pointCenterX(pointIndex)
        val maxVisible = 5
        val clampedIdx = stackIndex.coerceAtMost(maxVisible - 1)
        val spacing = if (totalInStack > maxVisible) {
            (pointHeight - checkerRadius * 2.1f) / (maxVisible - 1).coerceAtLeast(1)
        } else {
            checkerRadius * 1.92f
        }.coerceAtMost(checkerRadius * 1.96f)
        val y = if (isTop) {
            playTop + checkerRadius + 4f + clampedIdx * spacing
        } else {
            playBottom - checkerRadius - 4f - clampedIdx * spacing
        }
        return Offset(cx, y)
    }

    fun barCheckerCenter(player: Player, stackIndex: Int): Offset {
        val midY = (playTop + playBottom) * 0.5f
        val offset = (stackIndex.coerceAtMost(3) + 1) * checkerRadius * 1.55f
        val y = if (player == Player.WHITE) midY + offset else midY - offset
        return Offset(barCenterX, y)
    }

    fun hitTestPoint(tap: Offset): Int? {
        // Check bear-off tray
        val trayLeft = if (leftHanded) framePad else width - framePad - trayWidth
        val trayRight = trayLeft + trayWidth
        if (tap.x in trayLeft..trayRight && tap.y in playTop..playBottom) {
            return OFF_POINT
        }
        // Check central bar
        val barLeft = barCenterX - barWidth * 0.65f
        val barRight = barCenterX + barWidth * 0.65f
        if (tap.x in barLeft..barRight && tap.y in playTop..playBottom) {
            return BAR_POINT
        }
        // Check points 0..23
        if (tap.y < playTop - 8f || tap.y > playBottom + 8f) return null
        val isTopHalf = tap.y < (playTop + playBottom) * 0.5f
        for (col in 0..11) {
            val halfOffset = if (col >= 6) barWidth else 0f
            val x0 = playLeft + col * pointWidth + halfOffset
            if (tap.x in x0..(x0 + pointWidth)) {
                val rawCol = if (leftHanded) 11 - col else col
                return if (isTopHalf) 12 + rawCol else 11 - rawCol
            }
        }
        return null
    }
}

private fun computeGeometry(width: Float, height: Float, leftHanded: Boolean): BoardGeometry {
    val framePad = min(width, height) * 0.036f
    val trayWidth = width * 0.068f
    val barWidth = width * 0.056f
    val innerWidth = (width - framePad * 2 - trayWidth - barWidth).coerceAtLeast(100f)
    val pointWidth = innerWidth / 12f
    val playLeft = if (leftHanded) framePad + trayWidth else framePad
    val playRight = playLeft + innerWidth + barWidth
    val playTop = framePad + 16f
    val playBottom = height - framePad - 16f
    val playHeight = (playBottom - playTop).coerceAtLeast(100f)
    val pointHeight = playHeight * 0.43f
    val checkerRadius = min(pointWidth * 0.44f, pointHeight * 0.102f)
    val barCenterX = playLeft + pointWidth * 6f + barWidth * 0.5f

    return BoardGeometry(
        width = width,
        height = height,
        framePad = framePad,
        trayWidth = trayWidth,
        barWidth = barWidth,
        playLeft = playLeft,
        playRight = playRight,
        playTop = playTop,
        playBottom = playBottom,
        barCenterX = barCenterX,
        pointWidth = pointWidth,
        pointHeight = pointHeight,
        checkerRadius = checkerRadius,
        leftHanded = leftHanded
    )
}

@Composable
fun BackgammonBoardCanvas(
    board: BoardState,
    customization: CustomizationConfig,
    perspective: BoardPerspective,
    leftHanded: Boolean,
    showLegalHighlights: Boolean,
    selectedPoint: Int?,
    legalSources: Set<Int>,
    legalDestinations: Set<Int>,
    diceBodies: List<DieBodyState>,
    isRollingDice: Boolean,
    isHoldingDice: Boolean,
    throwVector: Offset,
    animatingCheckers: List<AnimatingChecker>,
    manualDiceEnabled: Boolean,
    canRollNow: Boolean,
    onPointTapped: (Int) -> Unit,
    onDiceHoldStart: () -> Unit,
    onDiceDrag: (normX: Float, normY: Float, vx: Float, vy: Float) -> Unit,
    onDiceRelease: (vx: Float, vy: Float, normX: Float, normY: Float) -> Unit,
    onDiceTapRoll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(Size(1f, 1f)) }
    var lastDragPos by remember { mutableStateOf(Offset.Zero) }
    var accumVelocity by remember { mutableStateOf(Offset.Zero) }

    val tiltModifier = if (perspective == BoardPerspective.TILTED_3D) {
        Modifier.graphicsLayer {
            rotationX = 7.5f
            cameraDistance = 18f * density
        }
    } else Modifier

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(tiltModifier)
            .testTag("backgammon_board_canvas")
            .pointerInput(board, selectedPoint, legalSources, legalDestinations, canRollNow, manualDiceEnabled) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val geom = computeGeometry(w, h, leftHanded)

                    // Check if user tapped near dice when ready to roll
                    if (canRollNow && !isRollingDice) {
                        val hitDie = diceBodies.any { die ->
                            val dx = die.x * w - offset.x
                            val dy = die.y * h - offset.y
                            dx * dx + dy * dy <= (geom.checkerRadius * 2.5f).let { it * it }
                        }
                        if (hitDie) {
                            onDiceTapRoll()
                            return@detectTapGestures
                        }
                    }

                    val pt = geom.hitTestPoint(offset)
                    if (pt != null) {
                        onPointTapped(pt)
                    }
                }
            }
            .pointerInput(canRollNow, manualDiceEnabled, isRollingDice) {
                if (!canRollNow || !manualDiceEnabled || isRollingDice) return@pointerInput
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val nearDice = diceBodies.any { die ->
                            val dx = die.x * w - startOffset.x
                            val dy = die.y * h - startOffset.y
                            dx * dx + dy * dy <= (w * 0.14f) * (w * 0.14f)
                        }
                        if (nearDice) {
                            lastDragPos = startOffset
                            accumVelocity = Offset.Zero
                            onDiceHoldStart()
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        lastDragPos = change.position
                        val vx = (dragAmount.x / w) * 18f
                        val vy = (dragAmount.y / h) * 18f
                        accumVelocity = Offset(
                            x = accumVelocity.x * 0.55f + vx * 0.45f,
                            y = accumVelocity.y * 0.55f + vy * 0.45f
                        )
                        onDiceDrag(
                            (change.position.x / w).coerceIn(0.1f, 0.9f),
                            (change.position.y / h).coerceIn(0.15f, 0.85f),
                            accumVelocity.x,
                            accumVelocity.y
                        )
                    },
                    onDragEnd = {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        onDiceRelease(
                            accumVelocity.x,
                            accumVelocity.y,
                            (lastDragPos.x / w).coerceIn(0.15f, 0.85f),
                            (lastDragPos.y / h).coerceIn(0.2f, 0.8f)
                        )
                    },
                    onDragCancel = {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        onDiceRelease(0f, 0f, (lastDragPos.x / w).coerceIn(0.15f, 0.85f), (lastDragPos.y / h).coerceIn(0.2f, 0.8f))
                    }
                )
            }
    ) {
        canvasSize = size
        val geom = computeGeometry(size.width, size.height, leftHanded)
        val boardSkin = customization.boardSkin
        val frameOuter = customization.effectiveFrameColor()
        val surfaceCol = customization.effectiveSurfaceColor()
        val ptLight = customization.effectivePointLight()
        val ptDark = customization.effectivePointDark()
        val lighting = customization.lighting

        // 1. Outer Tabletop Shadow & Beveled Frame
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(4f, 8f),
            size = Size(size.width - 8f, size.height - 6f),
            cornerRadius = CornerRadius(24f, 24f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(frameOuter, boardSkin.frameInner, frameOuter)
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(22f, 22f)
        )
        // Metallic inlaid trim around frame
        drawRoundRect(
            color = boardSkin.frameTrim.copy(alpha = 0.65f),
            topLeft = Offset(geom.framePad * 0.45f, geom.framePad * 0.45f),
            size = Size(size.width - geom.framePad * 0.9f, size.height - geom.framePad * 0.9f),
            cornerRadius = CornerRadius(16f, 16f),
            style = Stroke(width = 2.2f)
        )

        // 2. Left & Right Playing Surfaces
        val leftHalfWidth = geom.pointWidth * 6f
        val rightHalfX = geom.playLeft + leftHalfWidth + geom.barWidth
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(surfaceCol, boardSkin.surfaceSecondary)),
            topLeft = Offset(geom.playLeft, geom.playTop),
            size = Size(leftHalfWidth, geom.playBottom - geom.playTop),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(surfaceCol, boardSkin.surfaceSecondary)),
            topLeft = Offset(rightHalfX, geom.playTop),
            size = Size(leftHalfWidth, geom.playBottom - geom.playTop),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // 3. Central Bar & Brass Hinges
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(frameOuter, boardSkin.barColor, frameOuter)
            ),
            topLeft = Offset(geom.playLeft + leftHalfWidth, geom.playTop - 4f),
            size = Size(geom.barWidth, geom.playBottom - geom.playTop + 8f)
        )
        // Brass hinges
        val hingeH = 26f
        val hingeW = geom.barWidth * 0.42f
        for (hy in listOf(geom.playTop + 26f, geom.playBottom - 26f - hingeH)) {
            drawRoundRect(
                color = boardSkin.frameTrim,
                topLeft = Offset(geom.barCenterX - hingeW * 0.5f, hy),
                size = Size(hingeW, hingeH),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // 4. Bear-off Tray
        val trayX = if (leftHanded) geom.framePad else size.width - geom.framePad - geom.trayWidth
        drawRoundRect(
            color = boardSkin.frameInner.copy(alpha = 0.85f),
            topLeft = Offset(trayX + 4f, geom.playTop),
            size = Size(geom.trayWidth - 8f, geom.playBottom - geom.playTop),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawBearOffStacks(geom, board, customization, OFF_POINT in legalDestinations && showLegalHighlights)

        // 5. 24 Points (Triangles) + Legal Highlights + Point Numbers
        for (pt in 0..23) {
            drawBoardPoint(
                geom = geom,
                pointIndex = pt,
                isLight = pt % 2 == 0,
                pointColor = if (pt % 2 == 0) ptLight else ptDark,
                borderColor = boardSkin.pointBorder,
                labelColor = boardSkin.labelColor,
                isSelected = selectedPoint == pt,
                isLegalSource = showLegalHighlights && selectedPoint == null && pt in legalSources,
                isLegalDestination = showLegalHighlights && pt in legalDestinations,
                textMeasurer = textMeasurer
            )
        }

        // 6. Checkers on Points (skipping any currently in-flight source or destination smoothly if needed)
        val hiddenOnSource = animatingCheckers.groupingBy { it.fromPoint }.eachCount()
        val hiddenOnDest = animatingCheckers.filter { !it.isHitFlight }.groupingBy { it.toPoint }.eachCount()

        for (pt in 0..23) {
            val rawVal = board.points[pt]
            if (rawVal == 0) continue
            val owner = if (rawVal > 0) Player.WHITE else Player.BLACK
            val total = abs(rawVal)
            val skipTail = hiddenOnDest[pt] ?: 0
            val visibleCount = (total - skipTail).coerceAtLeast(0)
            for (idx in 0 until visibleCount) {
                val center = geom.checkerCenter(pt, idx, total)
                val isTopOfStack = idx == visibleCount - 1
                val highlightRing = isTopOfStack && (
                    selectedPoint == pt ||
                        (showLegalHighlights && selectedPoint == null && pt in legalSources)
                    )
                drawChecker(
                    center = center,
                    radius = geom.checkerRadius,
                    player = owner,
                    customization = customization,
                    isSelected = selectedPoint == pt && isTopOfStack,
                    hasActionGlow = highlightRing,
                    stackBadgeCount = if (idx == 4 && total > 5) total else null,
                    textMeasurer = textMeasurer
                )
            }
        }

        // 7. Checkers on Central Bar
        for (i in 0 until board.whiteBar) {
            val center = geom.barCheckerCenter(Player.WHITE, i)
            drawChecker(
                center = center,
                radius = geom.checkerRadius * 0.92f,
                player = Player.WHITE,
                customization = customization,
                isSelected = selectedPoint == BAR_POINT && board.currentTurn == Player.WHITE && i == board.whiteBar - 1,
                hasActionGlow = showLegalHighlights && BAR_POINT in legalSources && board.currentTurn == Player.WHITE,
                stackBadgeCount = null,
                textMeasurer = textMeasurer
            )
        }
        for (i in 0 until board.blackBar) {
            val center = geom.barCheckerCenter(Player.BLACK, i)
            drawChecker(
                center = center,
                radius = geom.checkerRadius * 0.92f,
                player = Player.BLACK,
                customization = customization,
                isSelected = selectedPoint == BAR_POINT && board.currentTurn == Player.BLACK && i == board.blackBar - 1,
                hasActionGlow = showLegalHighlights && BAR_POINT in legalSources && board.currentTurn == Player.BLACK,
                stackBadgeCount = null,
                textMeasurer = textMeasurer
            )
        }

        // 8. In-flight Animated Checkers
        for (anim in animatingCheckers) {
            val fromOff = when (anim.fromPoint) {
                BAR_POINT -> geom.barCheckerCenter(anim.player, 0)
                else -> geom.checkerCenter(anim.fromPoint, 0, 1)
            }
            val toOff = when (anim.toPoint) {
                BAR_POINT -> geom.barCheckerCenter(anim.player, 0)
                OFF_POINT -> geom.checkerCenter(OFF_POINT, 0, 1)
                else -> geom.checkerCenter(anim.toPoint, board.countOnPoint(anim.toPoint, anim.player) - 1, 1)
            }
            val cur = Offset(
                x = fromOff.x + (toOff.x - fromOff.x) * anim.progress,
                y = fromOff.y + (toOff.y - fromOff.y) * anim.progress - kotlin.math.sin(anim.progress * Math.PI).toFloat() * 34f
            )
            drawChecker(
                center = cur,
                radius = geom.checkerRadius * (1f + 0.14f * kotlin.math.sin(anim.progress * Math.PI).toFloat()),
                player = anim.player,
                customization = customization,
                isSelected = false,
                hasActionGlow = false,
                stackBadgeCount = null,
                textMeasurer = textMeasurer
            )
        }

        // 9. Throw Aim Trajectory Indicator when holding dice
        if (isHoldingDice && diceBodies.isNotEmpty()) {
            val anchor = Offset(
                x = diceBodies.map { it.x }.average().toFloat() * size.width,
                y = diceBodies.map { it.y }.average().toFloat() * size.height
            )
            val aimEnd = anchor + Offset(throwVector.x * 55f, throwVector.y * 55f)
            drawLine(
                color = Color(0xFFFFD56B).copy(alpha = 0.72f),
                start = anchor,
                end = aimEnd,
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        // 10. 3D Dice
        if (board.turnPhase != TurnPhase.GAME_OVER) {
            val halfDiePx = geom.checkerRadius * 0.92f * customization.diceSizeScale
            val customDiceCol = customization.customDiceArgb?.let { Color(it) }
            val showDice = isRollingDice || isHoldingDice || board.dice.isNotEmpty() || canRollNow
            if (showDice) {
                val remainingPool = board.remainingDice.toMutableList()
                diceBodies.forEach { die ->
                    val isUsed = !isRollingDice && !isHoldingDice && board.dice.isNotEmpty() && !remainingPool.remove(die.value)
                    drawDie3D(
                        die = die,
                        center = Offset(die.x * size.width, die.y * size.height),
                        halfSizePx = halfDiePx,
                        skin = customization.diceSkin,
                        customBodyColor = customDiceCol,
                        isUsedDimmed = isUsed
                    )
                }
            }
        }

        // 11. Dynamic Gallery / Candlelight Radial Overlay
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    lighting.tint.copy(alpha = lighting.glowAlpha),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.18f)
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.width * 0.72f
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(22f, 22f)
        )
    }
}

private fun DrawScope.drawBoardPoint(
    geom: BoardGeometry,
    pointIndex: Int,
    isLight: Boolean,
    pointColor: Color,
    borderColor: Color,
    labelColor: Color,
    isSelected: Boolean,
    isLegalSource: Boolean,
    isLegalDestination: Boolean,
    textMeasurer: TextMeasurer
) {
    val (col, isTop, _) = pointGridPos(pointIndex, geom.leftHanded)
    val halfOffset = if (col >= 6) geom.barWidth else 0f
    val xLeft = geom.playLeft + col * geom.pointWidth + halfOffset + 2f
    val xRight = xLeft + geom.pointWidth - 4f
    val xMid = (xLeft + xRight) * 0.5f
    val baseY = geom.pointBaseY(isTop)
    val tipY = if (isTop) baseY + geom.pointHeight else baseY - geom.pointHeight

    val path = Path().apply {
        moveTo(xLeft, baseY)
        lineTo(xRight, baseY)
        lineTo(xMid, tipY)
        close()
    }

    drawPath(
        brush = Brush.verticalGradient(
            colors = if (isTop) listOf(pointColor, pointColor.copy(alpha = 0.85f))
            else listOf(pointColor.copy(alpha = 0.85f), pointColor)
        ),
        path = path
    )
    drawPath(path = path, color = borderColor, style = Stroke(width = 1.2f))

    if (isSelected) {
        drawPath(
            path = path,
            color = Color(0xFFFFD56B).copy(alpha = 0.32f)
        )
    } else if (isLegalDestination) {
        val targetY = if (isTop) tipY + 12f else tipY - 12f
        drawCircle(
            color = Color(0xFF39D98A).copy(alpha = 0.88f),
            radius = geom.checkerRadius * 0.42f,
            center = Offset(xMid, targetY)
        )
        drawCircle(
            color = Color(0xFF39D98A).copy(alpha = 0.30f),
            radius = geom.checkerRadius * 0.78f,
            center = Offset(xMid, targetY)
        )
    } else if (isLegalSource) {
        val indicatorY = if (isTop) baseY + 5f else baseY - 5f
        drawCircle(
            color = Color(0xFFEBD07A).copy(alpha = 0.72f),
            radius = 4f,
            center = Offset(xMid, indicatorY)
        )
    }

    // Point number on outer frame
    val labelY = if (isTop) geom.playTop - 15f else geom.playBottom + 2f
    val measured = textMeasurer.measure(
        text = "${pointIndex + 1}",
        style = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor.copy(alpha = 0.75f)
        )
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(xMid - measured.size.width * 0.5f, labelY)
    )
}

private fun DrawScope.drawChecker(
    center: Offset,
    radius: Float,
    player: Player,
    customization: CustomizationConfig,
    isSelected: Boolean,
    hasActionGlow: Boolean,
    stackBadgeCount: Int?,
    textMeasurer: TextMeasurer
) {
    val skin = customization.checkerSkin
    val base = if (player == Player.WHITE) customization.effectiveP1Color() else customization.effectiveP2Color()
    val highlight = if (player == Player.WHITE) skin.p1Highlight else skin.p2Highlight
    val rim = if (player == Player.WHITE) skin.p1Rim else skin.p2Rim
    val bodyAlpha = if (skin.isTranslucent) 0.82f else 1f

    // Selection or action aura
    if (isSelected) {
        drawCircle(
            color = Color(0xFFFFD56B).copy(alpha = 0.50f),
            radius = radius * 1.24f,
            center = center
        )
    } else if (hasActionGlow) {
        drawCircle(
            color = Color(0xFFD4AF37).copy(alpha = 0.35f),
            radius = radius * 1.15f,
            center = center,
            style = Stroke(width = 2.5f)
        )
    }

    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.45f),
        radius = radius * 1.03f,
        center = center + Offset(2.5f, 3.5f)
    )

    // Outer thickness rim
    drawCircle(
        color = rim.copy(alpha = bodyAlpha),
        radius = radius,
        center = center
    )

    // Main carved face with lighting gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight.copy(alpha = bodyAlpha), base.copy(alpha = bodyAlpha), rim.copy(alpha = bodyAlpha)),
            center = center - Offset(radius * 0.25f, radius * 0.28f),
            radius = radius * 1.15f
        ),
        radius = radius * 0.90f,
        center = center
    )

    // Turned concentric inner grooves (authentic backgammon checker dish)
    drawCircle(
        color = rim.copy(alpha = 0.55f),
        radius = radius * 0.66f,
        center = center,
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(1f))
    )
    drawCircle(
        color = highlight.copy(alpha = 0.35f),
        radius = radius * 0.38f,
        center = center,
        style = Stroke(width = (radius * 0.06f).coerceAtLeast(0.9f))
    )

    if (stackBadgeCount != null) {
        drawCircle(
            color = Color(0xDD14110F),
            radius = radius * 0.56f,
            center = center
        )
        val txt = textMeasurer.measure(
            text = "$stackBadgeCount",
            style = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF4EDE2)
            )
        )
        drawText(
            textLayoutResult = txt,
            topLeft = Offset(center.x - txt.size.width * 0.5f, center.y - txt.size.height * 0.5f)
        )
    }
}

private fun DrawScope.drawBearOffStacks(
    geom: BoardGeometry,
    board: BoardState,
    customization: CustomizationConfig,
    highlightBearOff: Boolean
) {
    val trayX = if (geom.leftHanded) geom.framePad + 6f else geom.width - geom.framePad - geom.trayWidth + 6f
    val trayW = geom.trayWidth - 12f
    val halfH = (geom.playBottom - geom.playTop) * 0.45f

    if (highlightBearOff) {
        drawRoundRect(
            color = Color(0xFF39D98A).copy(alpha = 0.28f),
            topLeft = Offset(trayX, geom.playTop),
            size = Size(trayW, geom.playBottom - geom.playTop),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFF39D98A),
            topLeft = Offset(trayX, geom.playTop),
            size = Size(trayW, geom.playBottom - geom.playTop),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2.5f)
        )
    }

    val p1Col = customization.effectiveP1Color()
    val p2Col = customization.effectiveP2Color()
    val sliceH = (halfH / 16f).coerceIn(4f, 10f)

    // Black (top tray for Long/Short) & White (bottom tray)
    for (i in 0 until board.blackOff) {
        val y = geom.playTop + 8f + i * (sliceH + 1.5f)
        drawRoundRect(
            color = p2Col,
            topLeft = Offset(trayX + 4f, y),
            size = Size(trayW - 8f, sliceH),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
    for (i in 0 until board.whiteOff) {
        val y = geom.playBottom - 8f - sliceH - i * (sliceH + 1.5f)
        drawRoundRect(
            color = p1Col,
            topLeft = Offset(trayX + 4f, y),
            size = Size(trayW - 8f, sliceH),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}
