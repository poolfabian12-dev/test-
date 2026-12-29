package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.ArcadeSkyStripe
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.NightArcadeStripe
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Hard-edged Neo-Comic sticker card with solid black offset shadow (NO blurry AI drop shadow). */
@Composable
fun ComicCard(
    modifier: Modifier = Modifier,
    fillColor: Color = MaterialTheme.colorScheme.surface,
    shadowOffset: Dp = 5.dp,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 3.dp,
    rotationDeg: Float = 0f,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier.graphicsLayer { rotationZ = rotationDeg }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(ComicInk)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fillColor)
                .border(borderWidth, ComicInk, shape)
        ) {
            content()
        }
    }
}

/** Chunky pressable comic sticker button with ink outline and crisp hard shadow. */
@Composable
fun ArcadeButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    bevelColor: Color = ComicInk,
    modifier: Modifier = Modifier,
    contentColor: Color = ComicInk,
    enabled: Boolean = true,
    leadingEmoji: String = "",
    height: Dp = 52.dp,
    tag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (pressed && enabled) 4.dp else 0.dp,
        animationSpec = tween(60),
        label = "comic_press"
    )
    val shape = RoundedCornerShape(16.dp)
    val bg = if (enabled) containerColor else Color(0xFFD5D2E0)

    Box(
        modifier = modifier
            .height(height + 5.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(x = 3.dp, y = 4.dp)
                .clip(shape)
                .background(ComicInk)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(x = shift * 0.7f, y = shift)
                .clip(shape)
                .background(bg)
                .border(2.8.dp, ComicInk, shape),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                if (leadingEmoji.isNotBlank()) {
                    Text(text = leadingEmoji, fontSize = 18.sp)
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

/** Bold comic sticker badge for HUD stats. */
@Composable
fun StatPill(
    emoji: String,
    value: String,
    containerColor: Color,
    contentColor: Color = ComicInk,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 2.5.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ComicInk)
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .border(2.2.dp, ComicInk, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = emoji, fontSize = 14.sp)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentColor
            )
        }
    }
}

/** Clean, simple, eye-catching diagonal stripe backdrop with zero visual clutter. */
@Composable
fun PolkaBackdrop(modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    val stripeColor = if (isDark) NightArcadeStripe else ArcadeSkyStripe

    Canvas(modifier = modifier.fillMaxSize()) {
        val stripeW = 56.dp.toPx()
        val gap = 112.dp.toPx()
        var x = -size.height
        while (x < size.width + size.height) {
            val path = Path().apply {
                moveTo(x, 0f)
                lineTo(x + stripeW, 0f)
                lineTo(x + stripeW - size.height * 0.55f, size.height)
                lineTo(x - size.height * 0.55f, size.height)
                close()
            }
            drawPath(path, color = stripeColor)
            x += gap
        }
    }
}

private data class ConfettiPiece(
    val xFrac: Float,
    val vx: Float,
    val speed: Float,
    val sizeDp: Float,
    val rotSpeed: Float,
    val color: Color,
    val isCircle: Boolean
)

/** Full-screen non-blocking comic confetti burst. */
@Composable
fun ConfettiBurst(
    burstKey: Int,
    modifier: Modifier = Modifier
) {
    if (burstKey <= 0) return
    val progress = remember(burstKey) { Animatable(0f) }
    val pieces = remember(burstKey) {
        val palette = listOf(PopYellow, PopPink, PopLime, PopViolet, PopOrange, ComicWhite)
        val rng = Random(burstKey * 997 + 13)
        List(64) {
            ConfettiPiece(
                xFrac = 0.08f + rng.nextFloat() * 0.84f,
                vx = (rng.nextFloat() - 0.5f) * 1.5f,
                speed = 0.7f + rng.nextFloat() * 0.9f,
                sizeDp = 8f + rng.nextFloat() * 8f,
                rotSpeed = (rng.nextFloat() - 0.5f) * 580f,
                color = palette[rng.nextInt(palette.size)],
                isCircle = rng.nextBoolean()
            )
        }
    }

    LaunchedEffect(burstKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1800, easing = LinearEasing))
    }

    val p = progress.value
    if (p >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val alpha = (1f - (p * p * p)).coerceIn(0f, 1f)
        pieces.forEach { piece ->
            val x = w * piece.xFrac + piece.vx * p * w * 0.35f + sin(p * 11f + piece.xFrac * 12f) * 16f
            val y = (-0.08f * h) + (p * piece.speed * h * 1.18f)
            val s = piece.sizeDp.dp.toPx()
            rotate(degrees = piece.rotSpeed * p, pivot = Offset(x, y)) {
                if (piece.isCircle) {
                    drawCircle(piece.color.copy(alpha = alpha), radius = s * 0.5f, center = Offset(x, y))
                    drawCircle(ComicInk.copy(alpha = alpha * 0.6f), radius = s * 0.5f, center = Offset(x, y), style = Stroke(1.5.dp.toPx()))
                } else {
                    drawRect(
                        color = piece.color.copy(alpha = alpha),
                        topLeft = Offset(x - s * 0.5f, y - s * 0.3f),
                        size = Size(s, s * 0.6f)
                    )
                    drawRect(
                        color = ComicInk.copy(alpha = alpha * 0.6f),
                        topLeft = Offset(x - s * 0.5f, y - s * 0.3f),
                        size = Size(s, s * 0.6f),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

/** Interactive animated comic treasure chest awarded every 25 levels. */
@Composable
fun ChestRewardDialog(
    levelNumber: Int,
    rewardPoints: Int,
    onClaim: () -> Unit
) {
    var opened by remember { mutableStateOf(false) }
    val lidAngle by animateFloatAsState(
        targetValue = if (opened) -38f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 220f),
        label = "lid_open"
    )
    val glowScale by animateFloatAsState(
        targetValue = if (opened) 1.25f else 0.7f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "glow_scale"
    )

    Dialog(onDismissRequest = {}) {
        ComicCard(
            fillColor = MaterialTheme.colorScheme.surface,
            shadowOffset = 6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -2f }
                        .clip(RoundedCornerShape(10.dp))
                        .background(PopYellow)
                        .border(2.5.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "¡COFRE NIVEL $levelNumber!",
                        style = MaterialTheme.typography.titleLarge,
                        color = ComicInk
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (opened) "¡+$rewardPoints puntos al bolsillo!" else "Toca el cofre para abrirlo",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .clip(CircleShape)
                        .clickable { if (!opened) opened = true }
                        .testTag("chest_tap_area"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        if (opened) {
                            for (i in 0 until 8) {
                                val angle = i * (Math.PI / 4.0)
                                val r = size.minDimension * 0.44f * glowScale
                                drawLine(
                                    color = PopYellow,
                                    start = Offset(cx, cy),
                                    end = Offset(
                                        cx + (cos(angle) * r).toFloat(),
                                        cy + (sin(angle) * r).toFloat()
                                    ),
                                    strokeWidth = 7.dp.toPx()
                                )
                            }
                        }
                        val bw = size.width * 0.64f
                        val bh = size.height * 0.36f
                        drawRoundRect(
                            color = PopOrange,
                            topLeft = Offset(cx - bw / 2f, cy),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        drawRoundRect(
                            color = PopYellow,
                            topLeft = Offset(cx - bw * 0.10f, cy),
                            size = Size(bw * 0.20f, bh)
                        )
                        drawRoundRect(
                            color = ComicInk,
                            topLeft = Offset(cx - bw / 2f, cy),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                        rotate(degrees = lidAngle, pivot = Offset(cx - bw / 2f, cy)) {
                            drawRoundRect(
                                color = Color(0xFFFF922B),
                                topLeft = Offset(cx - bw / 2f, cy - bh * 0.58f),
                                size = Size(bw, bh * 0.62f),
                                cornerRadius = CornerRadius(14.dp.toPx())
                            )
                            drawRoundRect(
                                color = ComicInk,
                                topLeft = Offset(cx - bw / 2f, cy - bh * 0.58f),
                                size = Size(bw, bh * 0.62f),
                                cornerRadius = CornerRadius(14.dp.toPx()),
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                        }
                        drawCircle(color = PopYellow, radius = 11.dp.toPx(), center = Offset(cx, cy + 4.dp.toPx()))
                        drawCircle(color = ComicInk, radius = 11.dp.toPx(), center = Offset(cx, cy + 4.dp.toPx()), style = Stroke(2.5.dp.toPx()))
                    }
                    if (opened) {
                        Text(
                            text = "+$rewardPoints",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PopViolet,
                            modifier = Modifier
                                .offset(y = (-44).dp)
                                .graphicsLayer { scaleX = glowScale; scaleY = glowScale }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                ArcadeButton(
                    text = if (opened) "¡RECOGER!" else "ABRIR COFRE",
                    leadingEmoji = if (opened) "🎉" else "🗝️",
                    onClick = { if (!opened) opened = true else onClaim() },
                    containerColor = if (opened) PopLime else PopYellow,
                    contentColor = ComicInk,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "chest_action_button"
                )
            }
        }
    }
}
