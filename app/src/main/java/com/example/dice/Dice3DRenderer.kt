package com.example.dice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.customization.DiceSkin
import kotlin.math.cos
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    fun rotate(rx: Float, ry: Float, rz: Float): Vec3 {
        // Rotate around X
        val cy = cos(rx)
        val sy = sin(rx)
        val y1 = y * cy - z * sy
        val z1 = y * sy + z * cy

        // Rotate around Y
        val cx = cos(ry)
        val sx = sin(ry)
        val x2 = x * cx + z1 * sx
        val z2 = -x * sx + z1 * cx

        // Rotate around Z
        val cz = cos(rz)
        val sz = sin(rz)
        val x3 = x2 * cz - y1 * sz
        val y3 = x2 * sz + y1 * cz
        return Vec3(x3, y3, z2)
    }
}

private data class FaceDef(
    val faceValue: Int,
    val normal: Vec3,
    val uAxis: Vec3,
    val vAxis: Vec3,
    val corners: List<Vec3>
)

private val CUBE_FACES = listOf(
    FaceDef(1, Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f),
        listOf(Vec3(-1f, -1f, 1f), Vec3(1f, -1f, 1f), Vec3(1f, 1f, 1f), Vec3(-1f, 1f, 1f))),
    FaceDef(6, Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f),
        listOf(Vec3(1f, -1f, -1f), Vec3(-1f, -1f, -1f), Vec3(-1f, 1f, -1f), Vec3(1f, 1f, -1f))),
    FaceDef(2, Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f),
        listOf(Vec3(-1f, 1f, 1f), Vec3(1f, 1f, 1f), Vec3(1f, 1f, -1f), Vec3(-1f, 1f, -1f))),
    FaceDef(5, Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f),
        listOf(Vec3(-1f, -1f, -1f), Vec3(1f, -1f, -1f), Vec3(1f, -1f, 1f), Vec3(-1f, -1f, 1f))),
    FaceDef(3, Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f),
        listOf(Vec3(1f, -1f, 1f), Vec3(1f, -1f, -1f), Vec3(1f, 1f, -1f), Vec3(1f, 1f, 1f))),
    FaceDef(4, Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f),
        listOf(Vec3(-1f, -1f, -1f), Vec3(-1f, -1f, 1f), Vec3(-1f, 1f, 1f), Vec3(-1f, 1f, -1f)))
)

private fun pipCoords(face: Int): List<Pair<Float, Float>> = when (face) {
    1 -> listOf(0f to 0f)
    2 -> listOf(-0.48f to -0.48f, 0.48f to 0.48f)
    3 -> listOf(-0.5f to -0.5f, 0f to 0f, 0.5f to 0.5f)
    4 -> listOf(-0.48f to -0.48f, 0.48f to -0.48f, -0.48f to 0.48f, 0.48f to 0.48f)
    5 -> listOf(-0.5f to -0.5f, 0.5f to -0.5f, 0f to 0f, -0.5f to 0.5f, 0.5f to 0.5f)
    6 -> listOf(-0.46f to -0.54f, 0.46f to -0.54f, -0.46f to 0f, 0.46f to 0f, -0.46f to 0.54f, 0.46f to 0.54f)
    else -> emptyList()
}

fun DrawScope.drawDie3D(
    die: DieBodyState,
    center: Offset,
    halfSizePx: Float,
    skin: DiceSkin,
    customBodyColor: Color? = null,
    isUsedDimmed: Boolean = false
) {
    val elevationScale = 1f + die.zHeight * 0.42f + (if (die.isHeld) 0.14f else 0f)
    val effectiveRadius = halfSizePx * elevationScale
    val shadowOffset = Offset(
        x = (6f + die.zHeight * 28f) * (halfSizePx / 24f),
        y = (8f + die.zHeight * 36f) * (halfSizePx / 24f)
    )
    val shadowAlpha = (0.45f - die.zHeight * 0.22f).coerceIn(0.14f, 0.50f) * (if (isUsedDimmed) 0.4f else 1f)

    // Soft cast shadow on felt
    drawCircle(
        color = Color.Black.copy(alpha = shadowAlpha),
        radius = effectiveRadius * (1.18f + die.zHeight * 0.25f),
        center = center + shadowOffset
    )

    val perspective = 4.5f
    fun project(v: Vec3): Offset {
        val factor = perspective / (perspective - v.z * 0.55f)
        return Offset(
            x = center.x + v.x * effectiveRadius * factor,
            y = center.y + v.y * effectiveRadius * factor
        )
    }

    val baseCol = customBodyColor ?: skin.bodyColor
    val dimAlpha = if (isUsedDimmed) 0.42f else skin.alpha

    // Light source from top-left-front
    val lx = -0.45f
    val ly = -0.55f
    val lz = 0.70f

    val transformedFaces = CUBE_FACES.mapNotNull { face ->
        val rn = face.normal.rotate(die.rotX, die.rotY, die.rotZ)
        if (rn.z <= 0.02f && skin.alpha >= 0.99f) {
            null
        } else {
            val rotatedCorners = face.corners.map { it.rotate(die.rotX, die.rotY, die.rotZ) }
            val avgZ = rotatedCorners.sumOf { it.z.toDouble() }.toFloat() / 4f
            Triple(face, rn, rotatedCorners) to avgZ
        }
    }.sortedBy { it.second }

    for ((triple, _) in transformedFaces) {
        val (face, rn, rotatedCorners) = triple
        val isFront = rn.z > 0.02f
        val dot = (rn.x * lx + rn.y * ly + rn.z * lz).coerceIn(-1f, 1f)
        val shade = (0.68f + 0.36f * dot).coerceIn(0.42f, 1.15f)

        val faceColor = if (isFront) {
            Color(
                red = (baseCol.red * shade).coerceIn(0f, 1f),
                green = (baseCol.green * shade).coerceIn(0f, 1f),
                blue = (baseCol.blue * shade).coerceIn(0f, 1f),
                alpha = dimAlpha
            )
        } else {
            // Back faces only drawn faintly for translucent crystal/casino dice
            baseCol.copy(alpha = dimAlpha * 0.28f)
        }

        val pts = rotatedCorners.map(::project)
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            lineTo(pts[1].x, pts[1].y)
            lineTo(pts[2].x, pts[2].y)
            lineTo(pts[3].x, pts[3].y)
            close()
        }

        drawPath(path = path, color = faceColor)
        drawPath(
            path = path,
            color = skin.borderColor.copy(alpha = if (isUsedDimmed) 0.35f else 0.75f),
            style = Stroke(width = (effectiveRadius * 0.08f).coerceAtLeast(1.2f))
        )

        if (isFront) {
            val ru = face.uAxis.rotate(die.rotX, die.rotY, die.rotZ)
            val rv = face.vAxis.rotate(die.rotX, die.rotY, die.rotZ)
            val pipCol = if (face.faceValue == 6 || face.faceValue == 1) {
                skin.pipSixAccent
            } else {
                skin.pipColor
            }
            val pipRadius = effectiveRadius * 0.165f * rn.z.coerceIn(0.45f, 1f)
            for ((u, v) in pipCoords(face.faceValue)) {
                val pipPos3d = Vec3(
                    x = face.normal.x * 1.01f,
                    y = face.normal.y * 1.01f,
                    z = face.normal.z * 1.01f
                ).let {
                    val base = it.rotate(die.rotX, die.rotY, die.rotZ)
                    Vec3(
                        base.x + ru.x * u + rv.x * v,
                        base.y + ru.y * u + rv.y * v,
                        base.z + ru.z * u + rv.z * v
                    )
                }
                val pScreen = project(pipPos3d)
                // Subtle pip recess highlight
                drawCircle(
                    color = pipCol.copy(alpha = if (isUsedDimmed) 0.45f else 0.96f),
                    radius = pipRadius.coerceAtLeast(1.5f),
                    center = pScreen
                )
            }
        }
    }
}
