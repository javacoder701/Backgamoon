package com.example.dice

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class DieBodyState(
    val id: Int,
    val value: Int,
    val x: Float,          // Normalized board X [0..1]
    val y: Float,          // Normalized board Y [0..1]
    val zHeight: Float,    // Elevation above board [0..1]
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val rotX: Float,       // Radians
    val rotY: Float,
    val rotZ: Float,
    val vRotX: Float,
    val vRotY: Float,
    val vRotZ: Float,
    val targetRotX: Float,
    val targetRotY: Float,
    val targetRotZ: Float,
    val isHeld: Boolean = false,
    val isSettled: Boolean = true,
    val settleProgress: Float = 1f
)

object DicePhysics {

    /**
     * Exact Euler rotations (Rx * Ry) that orient face `value` toward +Z (camera).
     */
    fun targetEulerForFace(value: Int): Pair<Float, Float> {
        val halfPi = (PI / 2.0).toFloat()
        val pi = PI.toFloat()
        return when (value) {
            1 -> 0f to 0f          // +Z
            6 -> pi to 0f          // -Z
            2 -> -halfPi to 0f     // +Y rotated to +Z
            5 -> halfPi to 0f      // -Y rotated to +Z
            3 -> 0f to -halfPi     // +X rotated to +Z
            4 -> 0f to halfPi      // -X rotated to +Z
            else -> 0f to 0f
        }
    }

    fun createRestingPair(
        v1: Int,
        v2: Int,
        x1: Float = 0.72f,
        y1: Float = 0.50f,
        x2: Float = 0.83f,
        y2: Float = 0.51f
    ): List<DieBodyState> {
        val (tx1, ty1) = targetEulerForFace(v1)
        val (tx2, ty2) = targetEulerForFace(v2)
        return listOf(
            DieBodyState(
                id = 0, value = v1, x = x1, y = y1, zHeight = 0f,
                vx = 0f, vy = 0f, vz = 0f,
                rotX = tx1, rotY = ty1, rotZ = -0.14f,
                vRotX = 0f, vRotY = 0f, vRotZ = 0f,
                targetRotX = tx1, targetRotY = ty1, targetRotZ = -0.14f,
                isSettled = true, settleProgress = 1f
            ),
            DieBodyState(
                id = 1, value = v2, x = x2, y = y2, zHeight = 0f,
                vx = 0f, vy = 0f, vz = 0f,
                rotX = tx2, rotY = ty2, rotZ = 0.18f,
                vRotX = 0f, vRotY = 0f, vRotZ = 0f,
                targetRotX = tx2, targetRotY = ty2, targetRotZ = 0.18f,
                isSettled = true, settleProgress = 1f
            )
        )
    }

    /**
     * Launches dice with physical velocity from either a manual flick vector or automatic throw.
     * Results `v1`, `v2` come strictly from the fair game engine—never from the gesture!
     */
    fun launchRoll(
        v1: Int,
        v2: Int,
        startX: Float,
        startY: Float,
        throwVx: Float,
        throwVy: Float,
        random: Random = Random.Default
    ): List<DieBodyState> {
        val speed = sqrt(throwVx * throwVx + throwVy * throwVy).coerceIn(0.45f, 2.2f)
        val dirX = if (speed > 0.05f) throwVx / speed else -0.8f
        val dirY = if (speed > 0.05f) throwVy / speed else 0.15f

        val (tx1, ty1) = targetEulerForFace(v1)
        val (tx2, ty2) = targetEulerForFace(v2)

        val twoPi = (2.0 * PI).toFloat()
        val spin1 = (2 + random.nextInt(2)) * twoPi
        val spin2 = (2 + random.nextInt(2)) * twoPi

        val restZ1 = (random.nextFloat() - 0.5f) * 0.55f
        val restZ2 = (random.nextFloat() - 0.5f) * 0.55f

        return listOf(
            DieBodyState(
                id = 0,
                value = v1,
                x = (startX - 0.03f).coerceIn(0.14f, 0.88f),
                y = (startY - 0.03f).coerceIn(0.22f, 0.78f),
                zHeight = 0.28f,
                vx = dirX * speed * 0.92f + (random.nextFloat() - 0.5f) * 0.25f,
                vy = dirY * speed * 0.88f + (random.nextFloat() - 0.5f) * 0.25f,
                vz = 0.95f + speed * 0.35f,
                rotX = tx1 - spin1,
                rotY = ty1 - spin1 * 0.75f,
                rotZ = restZ1 - twoPi,
                vRotX = 14f + speed * 5f,
                vRotY = 11f + speed * 4f,
                vRotZ = 7f,
                targetRotX = tx1,
                targetRotY = ty1,
                targetRotZ = restZ1,
                isHeld = false,
                isSettled = false,
                settleProgress = 0f
            ),
            DieBodyState(
                id = 1,
                value = v2,
                x = (startX + 0.04f).coerceIn(0.14f, 0.88f),
                y = (startY + 0.03f).coerceIn(0.22f, 0.78f),
                zHeight = 0.34f,
                vx = dirX * speed * 1.05f + (random.nextFloat() - 0.5f) * 0.28f,
                vy = dirY * speed * 0.95f + (random.nextFloat() - 0.5f) * 0.28f,
                vz = 1.15f + speed * 0.40f,
                rotX = tx2 - spin2 * 1.1f,
                rotY = ty2 - spin2,
                rotZ = restZ2 + twoPi,
                vRotX = 16f + speed * 5.5f,
                vRotY = 13f + speed * 4.2f,
                vRotZ = -8f,
                targetRotX = tx2,
                targetRotY = ty2,
                targetRotZ = restZ2,
                isHeld = false,
                isSettled = false,
                settleProgress = 0f
            )
        )
    }

    data class StepResult(
        val bodies: List<DieBodyState>,
        val bounceIntensity: Float,
        val wallHitIntensity: Float,
        val justSettled: Boolean
    )

    fun stepSimulation(
        bodies: List<DieBodyState>,
        dt: Float,
        elapsedRatio: Float, // 0..1 over total roll duration
        minX: Float = 0.54f,
        maxX: Float = 0.92f,
        minY: Float = 0.24f,
        maxY: Float = 0.76f
    ): StepResult {
        var maxBounce = 0f
        var maxWall = 0f
        val gravity = 4.6f
        val damping = 0.94f

        val updated = bodies.map { d ->
            if (d.isSettled) return@map d

            var nx = d.x + d.vx * dt
            var ny = d.y + d.vy * dt
            var nvx = d.vx * damping
            var nvy = d.vy * damping

            // Board boundary collisions
            if (nx < minX) {
                nx = minX
                maxWall = maxOf(maxWall, abs(nvx).coerceIn(0.2f, 1f))
                nvx = abs(nvx) * 0.68f
            } else if (nx > maxX) {
                nx = maxX
                maxWall = maxOf(maxWall, abs(nvx).coerceIn(0.2f, 1f))
                nvx = -abs(nvx) * 0.68f
            }
            if (ny < minY) {
                ny = minY
                maxWall = maxOf(maxWall, abs(nvy).coerceIn(0.2f, 1f))
                nvy = abs(nvy) * 0.68f
            } else if (ny > maxY) {
                ny = maxY
                maxWall = maxOf(maxWall, abs(nvy).coerceIn(0.2f, 1f))
                nvy = -abs(nvy) * 0.68f
            }

            // Vertical bounce physics
            var nvz = d.vz - gravity * dt
            var nz = d.zHeight + nvz * dt
            if (nz <= 0f) {
                nz = 0f
                if (abs(nvz) > 0.22f) {
                    maxBounce = maxOf(maxBounce, (abs(nvz) / 1.4f).coerceIn(0.15f, 1f))
                    nvz = abs(nvz) * 0.52f
                    nvx *= 0.86f
                    nvy *= 0.86f
                } else {
                    nvz = 0f
                }
            }

            // Smooth 3D rotation converging strictly onto target face at elapsedRatio >= 0.72
            val nRotX: Float
            val nRotY: Float
            val nRotZ: Float
            if (elapsedRatio < 0.72f) {
                val spinDecay = 1f - elapsedRatio * 0.45f
                nRotX = d.rotX + d.vRotX * spinDecay * dt
                nRotY = d.rotY + d.vRotY * spinDecay * dt
                nRotZ = d.rotZ + d.vRotZ * spinDecay * dt
            } else {
                val t = ((elapsedRatio - 0.72f) / 0.28f).coerceIn(0f, 1f)
                val ease = 1f - (1f - t) * (1f - t) * (1f - t)
                nRotX = lerpAngle(d.rotX, d.targetRotX, ease)
                nRotY = lerpAngle(d.rotY, d.targetRotY, ease)
                nRotZ = lerpAngle(d.rotZ, d.targetRotZ, ease)
            }

            val settled = elapsedRatio >= 1f
            d.copy(
                x = nx,
                y = ny,
                zHeight = if (settled) 0f else nz,
                vx = if (settled) 0f else nvx,
                vy = if (settled) 0f else nvy,
                vz = if (settled) 0f else nvz,
                rotX = if (settled) d.targetRotX else nRotX,
                rotY = if (settled) d.targetRotY else nRotY,
                rotZ = if (settled) d.targetRotZ else nRotZ,
                isSettled = settled,
                settleProgress = elapsedRatio.coerceIn(0f, 1f)
            )
        }.toMutableList()

        // Pairwise collision between the two dice
        if (updated.size == 2 && !updated[0].isSettled && !updated[1].isSettled) {
            val a = updated[0]
            val b = updated[1]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val dist = sqrt(dx * dx + dy * dy)
            val minSep = 0.085f
            if (dist < minSep && dist > 0.0001f) {
                val nx = dx / dist
                val ny = dy / dist
                val overlap = (minSep - dist) * 0.5f
                updated[0] = a.copy(
                    x = a.x - nx * overlap,
                    y = a.y - ny * overlap,
                    vx = a.vx - nx * 0.25f,
                    vy = a.vy - ny * 0.25f
                )
                updated[1] = b.copy(
                    x = b.x + nx * overlap,
                    y = b.y + ny * overlap,
                    vx = b.vx + nx * 0.25f,
                    vy = b.vy + ny * 0.25f
                )
                maxBounce = maxOf(maxBounce, 0.35f)
            }
        }

        val justSettled = updated.all { it.isSettled } && bodies.any { !it.isSettled }
        return StepResult(updated, maxBounce, maxWall, justSettled)
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        var diff = (to - from) % twoPi
        if (diff > PI) diff -= twoPi
        if (diff < -PI) diff += twoPi
        return from + diff * t
    }
}
