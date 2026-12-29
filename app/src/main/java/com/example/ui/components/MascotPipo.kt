package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.MascotMood
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import kotlinx.coroutines.delay

@Composable
fun MascotBar(
    mood: MascotMood,
    message: String,
    isBoss: Boolean,
    modifier: Modifier = Modifier
) {
    val bubbleBg = when {
        mood == MascotMood.HAPPY -> PopLime
        mood == MascotMood.TEASE -> PopOrange
        mood == MascotMood.THINKING -> PopYellow
        isBoss || mood == MascotMood.BOSS -> PopViolet
        else -> ComicWhite
    }
    val textColor = if (isBoss || mood == MascotMood.BOSS) ComicWhite else ComicInk
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MascotPipo(
            mood = mood,
            showCrown = isBoss || mood == MascotMood.BOSS,
            size = 46.dp
        )
        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.5.dp, y = 2.5.dp)
                    .clip(bubbleShape)
                    .background(ComicInk)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bubbleShape)
                    .background(bubbleBg)
                    .border(2.4.dp, ComicInk, bubbleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AnimatedContent(
                    targetState = message,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
                    label = "mascot_speech"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = textColor
                    )
                }
            }
        }
    }
}

/** Retro-comic thick-ink mascot Pipo with shades on Boss levels! */
@Composable
fun MascotPipo(
    mood: MascotMood,
    showCrown: Boolean = false,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pipo_anim")
    val bounce by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (mood == MascotMood.HAPPY || mood == MascotMood.CHEST) -9f else -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (mood == MascotMood.HAPPY) 300 else 780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )
    val tilt by infinite.animateFloat(
        initialValue = if (mood == MascotMood.TEASE) -8f else -3f,
        targetValue = if (mood == MascotMood.TEASE) 8f else 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (mood == MascotMood.TEASE) 190 else 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2600L)
            blinking = true
            delay(130L)
            blinking = false
        }
    }

    val bodyColor = when (mood) {
        MascotMood.HAPPY, MascotMood.CHEST -> PopLime
        MascotMood.TEASE -> PopPink
        MascotMood.BOSS -> PopViolet
        MascotMood.THINKING -> PopYellow
        else -> PopYellow
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Mascota Pipo" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h * 0.56f + bounce * (h / 80f)

        // Offset comic shadow behind body
        drawOval(
            color = ComicInk.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.22f, h * 0.87f),
            size = Size(w * 0.56f, h * 0.09f)
        )

        rotate(degrees = tilt, pivot = Offset(cx, cy)) {
            // Chunky comic hands
            val armY = if (mood == MascotMood.HAPPY || mood == MascotMood.CHEST) -h * 0.14f else h * 0.04f
            for (dir in listOf(-1f, 1f)) {
                val ax = cx + dir * w * 0.35f
                drawCircle(PopPink, radius = w * 0.11f, center = Offset(ax, cy + armY))
                drawCircle(ComicInk, radius = w * 0.11f, center = Offset(ax, cy + armY), style = Stroke(w * 0.045f))
            }

            // Body
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(cx - w * 0.32f, cy - h * 0.29f),
                size = Size(w * 0.64f, h * 0.59f),
                cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
            )
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(cx - w * 0.32f, cy - h * 0.29f),
                size = Size(w * 0.64f, h * 0.59f),
                cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
                style = Stroke(width = w * 0.055f)
            )

            // Crown for boss OR comic lightning tuft
            if (showCrown) {
                val crown = Path().apply {
                    moveTo(cx - w * 0.22f, cy - h * 0.27f)
                    lineTo(cx - w * 0.24f, cy - h * 0.45f)
                    lineTo(cx - w * 0.09f, cy - h * 0.35f)
                    lineTo(cx, cy - h * 0.49f)
                    lineTo(cx + w * 0.09f, cy - h * 0.35f)
                    lineTo(cx + w * 0.24f, cy - h * 0.45f)
                    lineTo(cx + w * 0.22f, cy - h * 0.27f)
                    close()
                }
                drawPath(crown, PopYellow)
                drawPath(crown, ComicInk, style = Stroke(w * 0.04f))
            } else {
                drawLine(
                    ComicInk,
                    start = Offset(cx, cy - h * 0.29f),
                    end = Offset(cx, cy - h * 0.40f),
                    strokeWidth = w * 0.05f,
                    cap = StrokeCap.Round
                )
                drawCircle(PopPink, radius = w * 0.08f, center = Offset(cx, cy - h * 0.42f))
                drawCircle(ComicInk, radius = w * 0.08f, center = Offset(cx, cy - h * 0.42f), style = Stroke(w * 0.036f))
            }

            // Eyes / Boss sunglasses
            val eyeY = cy - h * 0.04f
            val exOff = w * 0.13f
            when {
                showCrown -> {
                    // Cool black comic sunglasses on Boss levels
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(cx - w * 0.25f, eyeY - h * 0.07f),
                        size = Size(w * 0.21f, h * 0.14f),
                        cornerRadius = CornerRadius(w * 0.04f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(cx + w * 0.04f, eyeY - h * 0.07f),
                        size = Size(w * 0.21f, h * 0.14f),
                        cornerRadius = CornerRadius(w * 0.04f)
                    )
                    drawLine(ComicInk, Offset(cx - w * 0.05f, eyeY - h * 0.02f), Offset(cx + w * 0.05f, eyeY - h * 0.02f), w * 0.045f)
                    drawLine(ComicWhite.copy(alpha = 0.7f), Offset(cx - w * 0.19f, eyeY - h * 0.03f), Offset(cx - w * 0.12f, eyeY + h * 0.03f), w * 0.025f)
                    drawLine(ComicWhite.copy(alpha = 0.7f), Offset(cx + w * 0.10f, eyeY - h * 0.03f), Offset(cx + w * 0.17f, eyeY + h * 0.03f), w * 0.025f)
                }
                mood == MascotMood.HAPPY || mood == MascotMood.CHEST -> {
                    for (dir in listOf(-1f, 1f)) {
                        val arc = Path().apply {
                            moveTo(cx + dir * exOff - w * 0.075f, eyeY + h * 0.03f)
                            quadraticTo(cx + dir * exOff, eyeY - h * 0.10f, cx + dir * exOff + w * 0.075f, eyeY + h * 0.03f)
                        }
                        drawPath(arc, ComicInk, style = Stroke(w * 0.055f, cap = StrokeCap.Round))
                    }
                }
                blinking -> {
                    for (dir in listOf(-1f, 1f)) {
                        drawLine(ComicInk, Offset(cx + dir * exOff - w * 0.07f, eyeY), Offset(cx + dir * exOff + w * 0.07f, eyeY), w * 0.05f, cap = StrokeCap.Round)
                    }
                }
                else -> {
                    val shiftY = if (mood == MascotMood.THINKING) -h * 0.028f else 0f
                    for (dir in listOf(-1f, 1f)) {
                        val ex = cx + dir * exOff
                        drawCircle(ComicWhite, radius = w * 0.095f, center = Offset(ex, eyeY))
                        drawCircle(ComicInk, radius = w * 0.095f, center = Offset(ex, eyeY), style = Stroke(w * 0.03f))
                        drawCircle(ComicInk, radius = w * 0.05f, center = Offset(ex, eyeY + shiftY))
                        drawCircle(ComicWhite, radius = w * 0.02f, center = Offset(ex - w * 0.015f, eyeY + shiftY - h * 0.02f))
                    }
                }
            }

            // Cheeky comic mouth
            val my = cy + h * 0.13f
            val mouth = Path().apply {
                when (mood) {
                    MascotMood.HAPPY, MascotMood.CHEST -> {
                        moveTo(cx - w * 0.13f, my - h * 0.02f)
                        quadraticTo(cx, my + h * 0.14f, cx + w * 0.13f, my - h * 0.02f)
                        close()
                    }
                    MascotMood.TEASE -> {
                        moveTo(cx - w * 0.10f, my + h * 0.02f)
                        quadraticTo(cx + w * 0.02f, my + h * 0.06f, cx + w * 0.11f, my - h * 0.04f)
                    }
                    MascotMood.THINKING -> {
                        moveTo(cx - w * 0.07f, my + h * 0.01f)
                        lineTo(cx + w * 0.07f, my + h * 0.01f)
                    }
                    else -> {
                        moveTo(cx - w * 0.11f, my - h * 0.01f)
                        quadraticTo(cx, my + h * 0.10f, cx + w * 0.11f, my - h * 0.01f)
                    }
                }
            }
            if (mood == MascotMood.HAPPY || mood == MascotMood.CHEST) {
                drawPath(mouth, ComicInk)
            } else {
                drawPath(mouth, ComicInk, style = Stroke(w * 0.05f, cap = StrokeCap.Round))
            }
        }
    }
}
