package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.ishtahsoft.groovelab.dance.Pose
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val TORSO = 0.6f
private const val UPPER_ARM = 0.3f
private const val FOREARM = 0.28f
private const val THIGH = 0.42f
private const val SHIN = 0.42f
private const val HEAD_R = 0.13f

private fun dir(deg: Float): Offset {
    val r = deg * PI.toFloat() / 180f
    return Offset(sin(r), cos(r))
}

/** Draws the cartoon dancer for a [pose]. Body sizes are in units of the canvas height. */
@Composable
fun StickDancer(
    pose: Pose,
    modifier: Modifier = Modifier,
    body: Color = Color(0xFF4DD0E1),
    accent: Color = Color(com.ishtahsoft.groovelab.data.Coach.persona.outfit),
    skin: Color = Color(0xFFFFD54F),
    showFloor: Boolean = true,
) {
    Canvas(modifier) { drawDancer(pose, body, accent, skin, showFloor) }
}

fun DrawScope.drawDancer(pose: Pose, body: Color, accent: Color, skin: Color, showFloor: Boolean) {
    val unit = size.height / 2.35f
    val floorY = size.height * 0.94f
    val cx = size.width / 2f

    // Joint positions relative to the hip centre, y pointing down.
    val t = pose.torso * PI.toFloat() / 180f
    val up = Offset(sin(t), -cos(t))
    val side = Offset(cos(t), sin(t))
    val neck = up * TORSO
    val shL = neck - side * 0.17f
    val shR = neck + side * 0.17f
    val headC = neck + dir(180f - pose.torso - pose.head) * (HEAD_R + 0.05f)
    val elL = shL + dir(pose.lUp) * UPPER_ARM
    val elR = shR + dir(pose.rUp) * UPPER_ARM
    val haL = elL + dir(pose.lFo) * FOREARM
    val haR = elR + dir(pose.rFo) * FOREARM
    val hipL = Offset(-0.09f, 0f)
    val hipR = Offset(0.09f, 0f)
    val knL = hipL + dir(pose.lTh) * THIGH
    val knR = hipR + dir(pose.rTh) * THIGH
    val ftL = knL + dir(pose.lSh) * SHIN
    val ftR = knR + dir(pose.rSh) * SHIN

    // Keep the lowest foot on the floor, then lift for jumps.
    val lowest = max(ftL.y, ftR.y)
    val hipY = floorY - (lowest + pose.air) * unit
    val hipX = cx + pose.x * unit
    val spin = cos(2 * PI.toFloat() * pose.turn)
    val facingFront = spin >= 0f
    val sx = if (abs(spin) < 0.15f) 0.15f * (if (spin < 0) -1 else 1) else spin

    fun w(p: Offset) = Offset(hipX + p.x * unit * sx, hipY + p.y * unit)

    if (showFloor) {
        val shadowW = unit * (0.55f + pose.air * -1.2f).coerceAtLeast(0.25f)
        drawOval(
            Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(hipX - shadowW / 2, floorY - unit * 0.04f),
            size = Size(shadowW, unit * 0.08f),
        )
    }

    val limb = unit * 0.085f
    fun bone(a: Offset, b: Offset, c: Color, width: Float = limb) =
        drawLine(c, w(a), w(b), strokeWidth = width, cap = StrokeCap.Round)

    // Legs, then torso, then arms on top.
    val legColor = body.copy(alpha = 0.95f)
    bone(hipL, knL, legColor); bone(knL, ftL, legColor)
    bone(hipR, knR, legColor); bone(knR, ftR, legColor)
    // Shoes
    drawCircle(accent, limb * 0.75f, w(ftL))
    drawCircle(accent, limb * 0.75f, w(ftR))

    // Torso as a thick rounded shirt
    drawLine(
        Brush.verticalGradient(listOf(accent, body), startY = w(neck).y, endY = w(Offset.Zero).y),
        w(Offset.Zero), w(neck), strokeWidth = unit * 0.2f, cap = StrokeCap.Round,
    )

    bone(shL, elL, body); bone(elL, haL, body)
    bone(shR, elR, body); bone(elR, haR, body)
    drawCircle(skin, limb * 0.7f, w(haL))
    drawCircle(skin, limb * 0.7f, w(haR))

    // Head with a face when facing the front.
    val hc = w(headC)
    val hr = HEAD_R * unit
    drawCircle(skin, hr, hc)
    // Cap
    drawArc(
        accent, startAngle = 180f, sweepAngle = 180f, useCenter = true,
        topLeft = Offset(hc.x - hr, hc.y - hr), size = Size(hr * 2, hr * 2),
    )
    if (facingFront) {
        val eye = hr * 0.14f
        val ex = hr * 0.38f * sx
        drawCircle(Color(0xFF2B1B4A), eye, Offset(hc.x - ex, hc.y + hr * 0.15f))
        drawCircle(Color(0xFF2B1B4A), eye, Offset(hc.x + ex, hc.y + hr * 0.15f))
        drawArc(
            Color(0xFF2B1B4A), startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(hc.x - hr * 0.4f * abs(sx), hc.y + hr * 0.15f),
            size = Size(hr * 0.8f * abs(sx), hr * 0.5f),
            style = Stroke(width = hr * 0.12f, cap = StrokeCap.Round),
        )
    }
}
