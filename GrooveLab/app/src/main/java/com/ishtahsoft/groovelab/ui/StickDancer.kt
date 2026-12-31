package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.ishtahsoft.groovelab.dance.Pose
import com.ishtahsoft.groovelab.data.Coach
import com.ishtahsoft.groovelab.data.Look
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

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

private fun Color.shade(f: Float) = Color(red * f, green * f, blue * f, alpha)

/**
 * The dance teacher character for a [pose]: a modestly dressed adult with a face, hair and an
 * outfit that matches the country's teacher (see [Look]). Sizes are in units of the canvas height.
 * (The name is kept from the first stick-figure version.)
 */
@Composable
fun StickDancer(
    pose: Pose,
    modifier: Modifier = Modifier,
    look: Look = Coach.persona.look,
    showFloor: Boolean = true,
) {
    Canvas(modifier) { drawTeacher(pose, look, showFloor) }
}

fun DrawScope.drawTeacher(pose: Pose, look: Look, showFloor: Boolean) {
    val unit = size.height / 2.45f
    val floorY = size.height * 0.95f
    val cx = size.width / 2f

    val skin = Color(look.skin)
    val skinDark = skin.shade(0.85f)
    val top = Color(look.top)
    val trim = Color(look.trim)
    val pants = Color(look.pants)
    val shoes = Color(look.shoes)
    val hair = Color(look.hair)
    val outline = Color(0x55000000)

    // Joints relative to the hip centre (y down), same skeleton as the poses.
    val t = pose.torso * PI.toFloat() / 180f
    val up = Offset(sin(t), -cos(t))
    val side = Offset(cos(t), sin(t))
    val neck = up * TORSO
    val shL = neck - side * 0.16f
    val shR = neck + side * 0.16f
    val headC = neck + dir(180f - pose.torso - pose.head) * (HEAD_R + 0.07f)
    val elL = shL + dir(pose.lUp) * UPPER_ARM
    val elR = shR + dir(pose.rUp) * UPPER_ARM
    val haL = elL + dir(pose.lFo) * FOREARM
    val haR = elR + dir(pose.rFo) * FOREARM
    val hipL = Offset(-0.08f, 0f)
    val hipR = Offset(0.08f, 0f)
    val knL = hipL + dir(pose.lTh) * THIGH
    val knR = hipR + dir(pose.rTh) * THIGH
    val ftL = knL + dir(pose.lSh) * SHIN
    val ftR = knR + dir(pose.rSh) * SHIN

    val lowest = max(ftL.y, ftR.y) + 0.04f
    val hipY = floorY - (lowest + pose.air) * unit
    val hipX = cx + pose.x * unit
    val spin = cos(2 * PI.toFloat() * pose.turn)
    val facingFront = spin >= 0f
    val sx = if (abs(spin) < 0.2f) 0.2f * (if (spin < 0) -1 else 1) else spin
    fun w(p: Offset) = Offset(hipX + p.x * unit * sx, hipY + p.y * unit)

    if (showFloor) {
        val sw = unit * (0.6f - pose.air).coerceAtLeast(0.3f)
        drawOval(Color.Black.copy(alpha = 0.22f), Offset(hipX - sw / 2, floorY - unit * 0.035f), Size(sw, unit * 0.07f))
    }

    /** A limb segment with rounded ends, wider at [a] than at [b]. */
    fun limb(a: Offset, b: Offset, wa: Float, wb: Float, c: Color, edge: Boolean = true) {
        val pa = w(a); val pb = w(b)
        val d = pb - pa
        val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(0.001f)
        val n = Offset(-d.y / len, d.x / len)
        val ha = wa * unit / 2; val hb = wb * unit / 2
        val path = Path().apply {
            moveTo(pa.x + n.x * ha, pa.y + n.y * ha)
            lineTo(pb.x + n.x * hb, pb.y + n.y * hb)
            lineTo(pb.x - n.x * hb, pb.y - n.y * hb)
            lineTo(pa.x - n.x * ha, pa.y - n.y * ha)
            close()
        }
        drawPath(path, c)
        drawCircle(c, ha, pa); drawCircle(c, hb, pb)
        if (edge) drawPath(path, outline, style = Stroke(width = unit * 0.006f))
    }

    fun poly(points: List<Offset>, brush: Brush) {
        val path = Path().apply {
            val f = w(points[0]); moveTo(f.x, f.y)
            points.drop(1).forEach { p -> val q = w(p); lineTo(q.x, q.y) }
            close()
        }
        drawPath(path, brush)
        drawPath(path, outline, style = Stroke(width = unit * 0.008f))
    }

    // ----- Legs (trousers), then shoes -----
    limb(hipL, knL, 0.15f, 0.11f, pants)
    limb(knL, ftL, 0.11f, 0.085f, pants)
    limb(hipR, knR, 0.15f, 0.11f, pants)
    limb(knR, ftR, 0.11f, 0.085f, pants)
    for ((knee, foot, outward) in listOf(Triple(knL, ftL, -1f), Triple(knR, ftR, 1f))) {
        val f = w(foot)
        val angle = atan2((foot - knee).x, (foot - knee).y)
        rotate(-angle * 57.3f * 0.3f, f) {
            drawOval(shoes, Offset(f.x - unit * (0.06f - outward * 0.02f * sx), f.y - unit * 0.03f), Size(unit * 0.12f, unit * 0.07f))
        }
    }

    // ----- Torso: top (kurta / tunic reaches the thighs) -----
    val waist = up * 0.24f
    val hem = if (look.longTop) up * -0.3f else up * -0.04f
    val flare = if (look.longTop) 0.2f else 0.15f
    val torsoPts = listOf(
        shL, shR,
        waist + side * 0.13f, side * 0.15f, hem + side * flare,
        hem - side * flare, side * -0.15f, waist - side * 0.13f,
    )
    poly(torsoPts, Brush.verticalGradient(listOf(top, top.shade(0.8f)), startY = w(neck).y, endY = w(hem).y))
    // Neckline and hem trim
    drawLine(trim, w(hem + side * flare), w(hem - side * flare), strokeWidth = unit * 0.03f, cap = StrokeCap.Round)
    if (look.longTop) {
        drawLine(trim, w(neck), w(neck + up * -0.22f), strokeWidth = unit * 0.02f, cap = StrokeCap.Round)
    }
    drawCircle(top, unit * 0.075f, w(shL)); drawCircle(top, unit * 0.075f, w(shR))

    // ----- Neck and head -----
    limb(neck, neck + up * 0.06f, 0.08f, 0.08f, skinDark, edge = false)
    val hc = w(headC)
    val hr = HEAD_R * unit
    val faceW = hr * 1.7f * abs(sx).coerceAtLeast(0.6f)
    val faceH = hr * 2.1f
    // Hair behind the head
    drawOval(hair, Offset(hc.x - faceW / 2 - hr * 0.08f, hc.y - faceH / 2 - hr * 0.12f), Size(faceW + hr * 0.16f, faceH * 0.9f))
    if (look.bun) drawCircle(hair, hr * 0.42f, Offset(hc.x, hc.y - faceH / 2 - hr * 0.2f))
    // Face / back of head
    if (facingFront) {
        drawOval(skin, Offset(hc.x - faceW / 2, hc.y - faceH / 2), Size(faceW, faceH))
        // Ears
        drawCircle(skinDark, hr * 0.18f, Offset(hc.x - faceW / 2, hc.y + hr * 0.05f))
        drawCircle(skinDark, hr * 0.18f, Offset(hc.x + faceW / 2, hc.y + hr * 0.05f))
        drawOval(skin, Offset(hc.x - faceW / 2, hc.y - faceH / 2), Size(faceW, faceH))
        // Fringe
        drawArc(hair, 180f, 180f, true, Offset(hc.x - faceW / 2, hc.y - faceH / 2), Size(faceW, faceH * 0.62f))
        val ex = faceW * 0.2f
        val ey = hc.y + hr * 0.08f
        val dark = Color(0xFF2B1B14)
        for (s in listOf(-1f, 1f)) {
            drawOval(Color.White, Offset(hc.x + s * ex - hr * 0.16f, ey - hr * 0.1f), Size(hr * 0.32f, hr * 0.22f))
            drawCircle(dark, hr * 0.085f, Offset(hc.x + s * ex, ey))
            drawCircle(Color.White, hr * 0.03f, Offset(hc.x + s * ex + hr * 0.03f, ey - hr * 0.03f))
            drawLine(hair, Offset(hc.x + s * ex - hr * 0.16f, ey - hr * 0.24f), Offset(hc.x + s * ex + hr * 0.14f, ey - hr * 0.28f),
                strokeWidth = hr * 0.07f, cap = StrokeCap.Round)
            drawCircle(Color(0x33FF5252), hr * 0.16f, Offset(hc.x + s * faceW * 0.3f, ey + hr * 0.35f))
        }
        if (look.bun) drawCircle(Color(0xFFD32F2F), hr * 0.05f, Offset(hc.x, ey - hr * 0.32f)) // bindi
        drawLine(skinDark.shade(0.85f), Offset(hc.x, ey + hr * 0.05f), Offset(hc.x - hr * 0.04f, ey + hr * 0.28f),
            strokeWidth = hr * 0.05f, cap = StrokeCap.Round)
        drawArc(Color(0xFFB23A48), 15f, 150f, false, Offset(hc.x - hr * 0.3f, ey + hr * 0.25f), Size(hr * 0.6f, hr * 0.38f),
            style = Stroke(width = hr * 0.09f, cap = StrokeCap.Round))
    } else {
        drawOval(hair, Offset(hc.x - faceW / 2, hc.y - faceH / 2), Size(faceW, faceH))
    }

    // ----- Arms: sleeves, forearms, hands (drawn over the body) -----
    for ((sh, el, ha) in listOf(Triple(shL, elL, haL), Triple(shR, elR, haR))) {
        if (look.fullSleeves) {
            limb(sh, el, 0.1f, 0.085f, top)
            limb(el, ha, 0.085f, 0.07f, top)
        } else {
            val mid = sh + (el - sh) * 0.55f
            limb(el, ha, 0.075f, 0.06f, skin)
            limb(mid, el, 0.08f, 0.075f, skin)
            limb(sh, mid, 0.105f, 0.095f, top)
        }
        // Hand
        drawCircle(skin, unit * 0.05f, w(ha))
        drawCircle(outline, unit * 0.05f, w(ha), style = Stroke(width = unit * 0.006f))
        if (look.longTop && !look.fullSleeves) drawCircle(trim, unit * 0.02f, w(ha + (el - ha) * 0.2f)) // bangle
    }
}
