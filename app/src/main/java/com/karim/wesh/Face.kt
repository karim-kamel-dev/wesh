package com.karim.wesh

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.min

data class FaceParams(
    val faceTop: Color,
    val faceBottom: Color,
    val glow: Color,
    val eyeOpen: Float,
    val browAngle: Float,
    val browLift: Float,
    val mouthCurve: Float,
    val mouthWidth: Float,
    val blush: Float,
    val happyEyes: Boolean,
    val sweat: Boolean
)

fun paramsFor(expression: Expression): FaceParams = when (expression) {
    Expression.HAPPY -> FaceParams(
        Color(0xFFFFF2CE), Color(0xFFFFD166), Color(0xFFFFB020),
        eyeOpen = 0.9f, browAngle = -6f, browLift = 8f,
        mouthCurve = 0.95f, mouthWidth = 0.78f, blush = 0.9f,
        happyEyes = true, sweat = false
    )
    Expression.ANGRY -> FaceParams(
        Color(0xFFFFD2C6), Color(0xFFFF9B84), Color(0xFFFF4D3D),
        eyeOpen = 0.55f, browAngle = 26f, browLift = -6f,
        mouthCurve = -0.9f, mouthWidth = 0.62f, blush = 0.2f,
        happyEyes = false, sweat = false
    )
    Expression.WORRIED -> FaceParams(
        Color(0xFFE4DBFF), Color(0xFFB3A0EE), Color(0xFF7C5CFF),
        eyeOpen = 1.05f, browAngle = -20f, browLift = 12f,
        mouthCurve = -0.4f, mouthWidth = 0.42f, blush = 0.1f,
        happyEyes = false, sweat = false
    )
    Expression.NERVOUS -> FaceParams(
        Color(0xFFD6F8EA), Color(0xFF8FDCC0), Color(0xFF00C08B),
        eyeOpen = 0.72f, browAngle = -10f, browLift = 9f,
        mouthCurve = 0.05f, mouthWidth = 0.3f, blush = 0.35f,
        happyEyes = false, sweat = true
    )
    Expression.SPEAKING, Expression.NEUTRAL -> FaceParams(
        Color(0xFFE9F0FF), Color(0xFFBFCBE6), Color(0xFF5B7CFF),
        eyeOpen = 0.95f, browAngle = -2f, browLift = 2f,
        mouthCurve = 0.2f, mouthWidth = 0.5f, blush = 0f,
        happyEyes = false, sweat = false
    )
}

private val EyeInk = Color(0xFF232A3D)
private val MouthInk = Color(0xFF232A3D)

@Composable
fun Face(expression: Expression, talking: Boolean, modifier: Modifier = Modifier) {
    val target = paramsFor(expression)

    val eyeOpen by animateFloatAsState(target.eyeOpen, tween(350), label = "eyeOpen")
    val browAngle by animateFloatAsState(target.browAngle, tween(350), label = "browAngle")
    val browLift by animateFloatAsState(target.browLift, tween(350), label = "browLift")
    val mouthCurve by animateFloatAsState(target.mouthCurve, tween(350), label = "mouthCurve")
    val mouthWidth by animateFloatAsState(target.mouthWidth, tween(350), label = "mouthWidth")
    val blush by animateFloatAsState(target.blush, tween(350), label = "blush")
    val happyEyes by animateFloatAsState(if (target.happyEyes) 1f else 0f, tween(250), label = "happyEyes")
    val faceTop by androidx.compose.animation.animateColorAsState(target.faceTop, tween(400), label = "faceTop")
    val faceBottom by androidx.compose.animation.animateColorAsState(target.faceBottom, tween(400), label = "faceBottom")

    val blink = rememberInfiniteTransition(label = "blink").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 5200
                1f at 0
                1f at 4650
                0.06f at 4720
                0.06f at 4830
                1f at 4900
            }
        ),
        label = "blinkValue"
    )

    val talkPhase = rememberInfiniteTransition(label = "talk").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(150, easing = LinearEasing), RepeatMode.Reverse),
        label = "talkPhase"
    )

    val breath = rememberInfiniteTransition(label = "breath").animateFloat(
        initialValue = 0.995f,
        targetValue = 1.012f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathValue"
    )

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w * 0.44f, h * 0.34f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    target.glow.copy(alpha = 0.34f),
                    target.glow.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 2.2f
            ),
            radius = r * 2.2f,
            center = Offset(cx, cy)
        )

        scale(breath.value, breath.value, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(faceTop, faceBottom),
                    startY = cy - r,
                    endY = cy + r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.022f)
            )

            if (blush > 0.02f) {
                val blushColor = Color(0xFFFF7A9A).copy(alpha = 0.32f * blush)
                drawCircle(blushColor, r * 0.17f, Offset(cx - r * 0.56f, cy + r * 0.24f))
                drawCircle(blushColor, r * 0.17f, Offset(cx + r * 0.56f, cy + r * 0.24f))
            }

            val eyeDx = r * 0.33f
            val eyeY = cy - r * 0.16f
            val eyeW = r * 0.26f
            val eyeH = (r * 0.30f * eyeOpen * blink.value).coerceAtLeast(r * 0.02f)
            val leftEye = Offset(cx - eyeDx, eyeY)
            val rightEye = Offset(cx + eyeDx, eyeY)

            if (happyEyes > 0.5f) {
                drawHappyEye(leftEye, eyeW, EyeInk)
                drawHappyEye(rightEye, eyeW, EyeInk)
            } else {
                drawOval(EyeInk, Offset(leftEye.x - eyeW / 2f, eyeY - eyeH / 2f), Size(eyeW, eyeH))
                drawOval(EyeInk, Offset(rightEye.x - eyeW / 2f, eyeY - eyeH / 2f), Size(eyeW, eyeH))
            }

            val browY = eyeY - r * 0.30f - browLift * r * 0.008f
            val browHalf = eyeW * 0.68f
            val browStroke = r * 0.055f
            rotate(browAngle, pivot = Offset(leftEye.x, browY)) {
                drawLine(
                    color = EyeInk,
                    start = Offset(leftEye.x - browHalf, browY),
                    end = Offset(leftEye.x + browHalf, browY),
                    strokeWidth = browStroke,
                    cap = StrokeCap.Round
                )
            }
            rotate(-browAngle, pivot = Offset(rightEye.x, browY)) {
                drawLine(
                    color = EyeInk,
                    start = Offset(rightEye.x - browHalf, browY),
                    end = Offset(rightEye.x + browHalf, browY),
                    strokeWidth = browStroke,
                    cap = StrokeCap.Round
                )
            }

            val mouthY = cy + r * 0.40f
            val mouthW = r * 0.66f * mouthWidth
            val open = if (talking) talkPhase.value else 0f

            if (talking && open > 0.05f) {
                val openH = r * 0.30f * open
                val lips = Path().apply {
                    moveTo(cx - mouthW / 2f, mouthY)
                    quadraticBezierTo(cx, mouthY + mouthCurve * r * 0.34f, cx + mouthW / 2f, mouthY)
                    quadraticBezierTo(cx, mouthY + mouthCurve * r * 0.34f + openH, cx - mouthW / 2f, mouthY)
                    close()
                }
                drawPath(lips, Color(0xFF3A2233))
                drawOval(
                    color = Color(0xFFE2647A).copy(alpha = 0.7f),
                    topLeft = Offset(cx - mouthW * 0.24f, mouthY + mouthCurve * r * 0.2f + openH * 0.42f),
                    size = Size(mouthW * 0.48f, openH * 0.36f)
                )
            } else {
                val path = Path().apply {
                    moveTo(cx - mouthW / 2f, mouthY)
                    quadraticBezierTo(cx, mouthY + mouthCurve * r * 0.34f, cx + mouthW / 2f, mouthY)
                }
                drawPath(path, MouthInk, style = Stroke(width = r * 0.075f, cap = StrokeCap.Round))
            }

            if (target.sweat) {
                val dx = cx + r * 0.80f
                val dy = cy - r * 0.44f
                val drop = Path().apply {
                    moveTo(dx, dy - r * 0.10f)
                    quadraticBezierTo(dx + r * 0.09f, dy + r * 0.02f, dx, dy + r * 0.09f)
                    quadraticBezierTo(dx - r * 0.09f, dy + r * 0.02f, dx, dy - r * 0.10f)
                    close()
                }
                drawPath(drop, Color(0xFF7FD3FF).copy(alpha = 0.9f))
            }
        }
    }
}

private fun DrawScope.drawHappyEye(center: Offset, width: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x - width / 2f, center.y + width * 0.12f)
        quadraticBezierTo(center.x, center.y - width * 0.42f, center.x + width / 2f, center.y + width * 0.12f)
    }
    drawPath(path, color, style = Stroke(width = width * 0.26f, cap = StrokeCap.Round))
}
