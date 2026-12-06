package com.ropeflow.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ropeflow.app.model.JumpMove
import com.ropeflow.app.model.MoveType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun KineticVectorStage(
    move: JumpMove,
    accentColor: Color,
    bpm: Int,
    isPaused: Boolean,
    isRestPreview: Boolean,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(bpm, isPaused, isRestPreview) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L && !isPaused) {
                    val dt = min(0.05f, (frameNanos - lastNanos) / 1_000_000_000f)
                    val speedScale = if (isRestPreview) 0.8f else 1.0f
                    phase += dt * (bpm / 60f) * speedScale
                }
                lastNanos = frameNanos
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val floorY = h - 32.dp.toPx()
        val unit = h / 250f // scale cleanly across densities

        val beatIdx = floor(phase).toInt()
        val t = phase - beatIdx
        val jumpCurve = sin(t * PI).toFloat()
        val even = beatIdx % 2 == 0

        var hop = 18f * jumpCurve * unit
        var swayX = 0f
        var liftBack = hop
        var liftFront = hop
        var kneeBack = 0f
        var kneeFront = 0f
        var cross = 0f
        var sideDir = 0f

        when (move.type) {
            MoveType.BOXER_STEP -> {
                hop = 11f * jumpCurve * unit
                swayX = (if (even) -1f else 1f) * 7f * unit * sin(t * PI).toFloat()
                liftBack = if (even) hop * 0.4f else hop + 11f * jumpCurve * unit
                liftFront = if (even) hop + 11f * jumpCurve * unit else hop * 0.4f
            }
            MoveType.HIGH_KNEES -> {
                hop = 16f * jumpCurve * unit
                if (even) {
                    kneeFront = jumpCurve
                    liftFront = hop + 34f * kneeFront * unit
                    liftBack = hop
                } else {
                    kneeBack = jumpCurve
                    liftBack = hop + 34f * kneeBack * unit
                    liftFront = hop
                }
            }
            MoveType.CRISS_CROSS -> {
                hop = 20f * jumpCurve * unit
                liftBack = hop
                liftFront = hop
                cross = if (even) max(0f, 1f - t * 2.5f) else min(1f, t * 2.5f)
            }
            MoveType.SIDE_SWING -> {
                hop = 8f * jumpCurve * unit
                sideDir = if (even) 1f else -1f
                swayX = sideDir * 6f * unit * sin(t * PI).toFloat()
                liftBack = hop
                liftFront = hop
            }
            MoveType.DOUBLE_UNDER -> {
                hop = 34f * jumpCurve.pow(0.85f) * unit
                liftBack = hop + 6f * jumpCurve * unit
                liftFront = hop + 6f * jumpCurve * unit
            }
            MoveType.BASIC_BOUNCE -> Unit
        }

        val ropeAngle = (t * move.ropeMultiplier * 2f * PI.toFloat()) - (PI.toFloat() / 2f)
        val ropeInFront = cos(ropeAngle) >= 0f

        // Beat-synced floor pulse ring
        val beatFlash = max(0f, 1f - t * 3.2f)
        val pulseRadiusX = (46f + (1f - beatFlash) * 20f) * unit
        val pulseRadiusY = 6.5f * unit
        drawOval(
            color = accentColor.copy(alpha = beatFlash * 0.42f),
            topLeft = Offset(cx + swayX - pulseRadiusX, floorY + 2f * unit - pulseRadiusY),
            size = Size(pulseRadiusX * 2f, pulseRadiusY * 2f),
            style = Stroke(width = 1.6f * unit)
        )

        // Ground shadow
        val shadowScale = max(0.45f, 1f - (hop / (65f * unit)))
        val shRX = 32f * shadowScale * unit
        val shRY = 4.5f * shadowScale * unit
        drawOval(
            color = accentColor.copy(alpha = 0.14f * shadowScale),
            topLeft = Offset(cx + swayX - shRX, floorY + 2f * unit - shRY),
            size = Size(shRX * 2f, shRY * 2f)
        )

        // 3/4 Perspective Silhouette Keypoints
        val hipX = cx + swayX
        val hipY = floorY - 64f * unit - hop
        val shX = hipX + 3f * unit
        val shY = hipY - 42f * unit
        val headX = shX + 2f * unit
        val headY = shY - 17f * unit

        val bFootX = hipX - 11f * unit
        val bFootY = floorY - liftBack
        val bKneeX = bFootX + (5f + kneeBack * 13f) * unit
        val bKneeY = (hipY + bFootY) / 2f - kneeBack * 18f * unit

        val fFootX = hipX + 10f * unit
        val fFootY = floorY - liftFront
        val fKneeX = fFootX + (6f + kneeFront * 13f) * unit
        val fKneeY = (hipY + fFootY) / 2f - kneeFront * 18f * unit

        val wf = sin(ropeAngle) * 4.5f * unit
        val wFwd = cos(ropeAngle) * 3f * unit
        val hBX: Float
        val hBY: Float
        val hFX: Float
        val hFY: Float

        if (sideDir != 0f) {
            val tx = hipX + sideDir * 24f * unit
            hBX = tx - 3f * unit + wFwd
            hFX = tx + 3f * unit + wFwd
            hBY = hipY + 3f * unit + wf
            hFY = hipY + 7f * unit + wf
        } else {
            val bOpen = hipX - 31f * unit
            val fOpen = hipX + 33f * unit
            hBX = bOpen + (hipX + 19f * unit - bOpen) * cross + wFwd
            hFX = fOpen + (hipX - 17f * unit - fOpen) * cross - wFwd
            hBY = hipY + 1f * unit + wf
            hFY = hipY + 3f * unit + wf
        }

        if (!ropeInFront) {
            drawKineticRope(
                Offset(hBX, hBY), Offset(hFX, hFY),
                ropeAngle, hipX, floorY, unit,
                move.ropeMultiplier == 2, sideDir, accentColor
            )
        }

        val figureWhite = Color(0xFFFAFAFA)

        // Back arm & back leg (dimmed for 3/4 depth)
        drawLimb(
            Offset(shX - 10f * unit, shY + 3f * unit),
            Offset(shX - (20f - cross * 11f) * unit, hipY - 6f * unit),
            Offset(hBX, hBY),
            4.5f * unit,
            figureWhite.copy(alpha = 0.34f)
        )
        drawLimb(
            Offset(hipX - 4f * unit, hipY),
            Offset(bKneeX, bKneeY),
            Offset(bFootX, bFootY),
            5.5f * unit,
            figureWhite.copy(alpha = 0.34f)
        )

        // Torso
        drawLine(
            color = figureWhite,
            start = Offset(hipX, hipY),
            end = Offset(shX, shY),
            strokeWidth = 14f * unit,
            cap = StrokeCap.Round
        )

        // Head
        drawCircle(
            color = figureWhite,
            radius = 10.5f * unit,
            center = Offset(headX, headY)
        )

        // Front leg & front arm
        drawLimb(
            Offset(hipX + 5f * unit, hipY),
            Offset(fKneeX, fKneeY),
            Offset(fFootX, fFootY),
            5.8f * unit,
            figureWhite.copy(alpha = 0.96f)
        )
        drawLimb(
            Offset(shX + 10f * unit, shY + 3f * unit),
            Offset(shX + (18f - cross * 11f) * unit, hipY - 5f * unit),
            Offset(hFX, hFY),
            4.8f * unit,
            figureWhite.copy(alpha = 0.96f)
        )

        // Rope handles
        drawCircle(color = accentColor, radius = 3.2f * unit, center = Offset(hBX, hBY))
        drawCircle(color = accentColor, radius = 3.5f * unit, center = Offset(hFX, hFY))

        if (ropeInFront) {
            drawKineticRope(
                Offset(hBX, hBY), Offset(hFX, hFY),
                ropeAngle, hipX, floorY, unit,
                move.ropeMultiplier == 2, sideDir, accentColor
            )
        }
    }
}

private fun DrawScope.drawLimb(
    p1: Offset,
    p2: Offset,
    p3: Offset,
    strokeWidth: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawKineticRope(
    h1: Offset,
    h2: Offset,
    angle: Float,
    cx: Float,
    floorY: Float,
    unit: Float,
    isDouble: Boolean,
    sideDir: Float,
    color: Color
) {
    fun drawPass(offset: Float, alpha: Float, width: Float) {
        val a = angle + offset
        val s = sin(a)
        val c = cos(a)
        val path = Path()

        if (sideDir != 0f) {
            val sx = cx + sideDir * 44f * unit
            val lx = sx + sideDir * (26f + c * 14f) * unit
            val ly = (floorY - 62f * unit) + s * 62f * unit
            path.moveTo(h1.x, h1.y)
            path.cubicTo(lx, ly - 22f * unit, lx, ly + 22f * unit, h2.x, h2.y)
        } else {
            val topY = floorY - 182f * unit
            val botY = floorY + 6f * unit
            val midY = (topY + botY) / 2f
            val apexY = midY + s * ((botY - topY) / 2f)
            val spread = (24f + abs(c) * 16f) * unit
            path.moveTo(h1.x, h1.y)
            path.cubicTo(
                h1.x - spread, apexY + s * 14f * unit,
                h2.x + spread, apexY + s * 14f * unit,
                h2.x, h2.y
            )
        }

        drawPath(
            path = path,
            color = color.copy(alpha = alpha),
            style = Stroke(width = width * unit, cap = StrokeCap.Round)
        )
    }

    drawPass(-0.34f, 0.14f, 2.0f)
    drawPass(-0.17f, 0.30f, 2.4f)
    if (isDouble) drawPass(-0.08f, 0.50f, 2.6f)
    // Soft outer glow pass + crisp core pass
    val coreAlpha = if (cos(angle) >= 0f) 1f else 0.42f
    drawPass(0f, coreAlpha * 0.28f, 7.5f)
    drawPass(0f, coreAlpha, 3.2f)
}
