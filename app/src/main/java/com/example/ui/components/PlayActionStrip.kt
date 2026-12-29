package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopYellow

private val HintCircleCyan = Color(0xFFB8F2F7)
private val HintShadowCyan = Color(0xFF7ADBE5)
private val GiftOrange = Color(0xFFFFB35C)
private val GiftRibbon = Color(0xFF141414)
private val VideoPurple = Color(0xFFC98EF0)
private val VideoPurpleDark = Color(0xFF9F5FD1)
private val SkipCircleCoral = Color(0xFFFF9AA2)
private val SkipShadowCoral = Color(0xFFE56E78)

/**
 * 4-button comic action bar inspired by the user's sketch:
 * 1) Hint Magnifier circle with lightbulb cost badge
 * 2) Gift Box (Daily Missions / Tareas) with ready dot
 * 3) Tilted Purple Video Filmstrip (+25 / VIP +50 focos)
 * 4) Skip Fast-Forward circle with lightbulb cost badge
 */
@Composable
fun PlayActionStrip(
    hintCost: Int,
    hintUnlocked: Boolean,
    skipCost: Int,
    videoReward: Int,
    claimableTasksCount: Int,
    onHintClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onWatchVideoClick: () -> Unit,
    onSkipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Hint Magnifier Circle + Bulb Badge
        CircleStickerAction(
            circleColor = if (hintUnlocked) PopLime else HintCircleCyan,
            shadowColor = if (hintUnlocked) Color(0xFF5DC11E) else HintShadowCyan,
            badgeText = if (hintUnlocked) "✓" else "X$hintCost",
            showBulbBadge = true,
            onClick = onHintClick,
            testTag = "soft_hint_button"
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = if (hintUnlocked) "Ver pista desbloqueada" else "Pedir pista por $hintCost focos",
                tint = ComicInk,
                modifier = Modifier.size(30.dp)
            )
        }

        // 2. Gift Box (Missions / Tareas)
        GiftBoxAction(
            badgeCount = claimableTasksCount,
            onClick = onMissionsClick,
            modifier = Modifier.testTag("missions_gift_button")
        )

        // 3. Purple Tilted Video Filmstrip (+25 / +50 focos)
        VideoFilmstripAction(
            rewardPoints = videoReward,
            onClick = onWatchVideoClick,
            modifier = Modifier.testTag("watch_video_reward_button")
        )

        // 4. Skip Fast-Forward Circle + Bulb Badge
        CircleStickerAction(
            circleColor = SkipCircleCoral,
            shadowColor = SkipShadowCoral,
            badgeText = "X$skipCost",
            showBulbBadge = true,
            onClick = onSkipClick,
            testTag = "skip_level_button"
        ) {
            Icon(
                imageVector = Icons.Rounded.FastForward,
                contentDescription = "Saltar nivel por $skipCost focos",
                tint = ComicInk,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun CircleStickerAction(
    circleColor: Color,
    shadowColor: Color,
    badgeText: String,
    showBulbBadge: Boolean,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shift by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(60), label = "circle_press")

    Box(
        modifier = Modifier
            .size(width = 78.dp, height = 74.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Offset pastel shadow
        Box(
            modifier = Modifier
                .size(54.dp)
                .offset(x = (-3).dp, y = (-1).dp)
                .clip(CircleShape)
                .background(shadowColor)
        )
        // Main crisp circle
        Box(
            modifier = Modifier
                .size(54.dp)
                .offset(x = shift * 0.5f, y = (-4).dp + shift)
                .clip(CircleShape)
                .background(circleColor)
                .border(2.6.dp, ComicInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
        // Floating lightbulb + Xcost badge above
        if (showBulbBadge) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ComicWhite)
                    .border(1.8.dp, ComicInk, RoundedCornerShape(10.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = PopOrange,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = ComicInk
                )
            }
        }
    }
}

@Composable
private fun GiftBoxAction(
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shift by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(60), label = "gift_press")

    Box(
        modifier = modifier
            .size(width = 70.dp, height = 74.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .size(58.dp)
                .offset(y = (-3).dp + shift)
        ) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.6.dp.toPx())
            // Soft shadow
            drawRoundRect(
                color = Color(0xFFE08B32),
                topLeft = Offset(w * 0.12f, h * 0.42f),
                size = Size(w * 0.72f, h * 0.52f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            // Gift body
            drawRoundRect(
                color = GiftOrange,
                topLeft = Offset(w * 0.16f, h * 0.42f),
                size = Size(w * 0.70f, h * 0.50f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            // Gift lid
            drawRoundRect(
                color = GiftOrange,
                topLeft = Offset(w * 0.10f, h * 0.27f),
                size = Size(w * 0.82f, h * 0.18f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            // Vertical ribbon
            drawRect(
                color = GiftRibbon,
                topLeft = Offset(w * 0.45f, h * 0.27f),
                size = Size(w * 0.12f, h * 0.65f)
            )
            // Bow loops
            val bowLeft = Path().apply {
                moveTo(w * 0.50f, h * 0.27f)
                cubicTo(w * 0.24f, h * 0.04f, w * 0.16f, h * 0.28f, w * 0.48f, h * 0.28f)
            }
            val bowRight = Path().apply {
                moveTo(w * 0.52f, h * 0.27f)
                cubicTo(w * 0.76f, h * 0.04f, w * 0.84f, h * 0.28f, w * 0.54f, h * 0.28f)
            }
            drawPath(bowLeft, color = ComicInk, style = Stroke(width = 4.dp.toPx()))
            drawPath(bowRight, color = ComicInk, style = Stroke(width = 4.dp.toPx()))
            // Outlines
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(w * 0.16f, h * 0.42f),
                size = Size(w * 0.70f, h * 0.50f),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = stroke
            )
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(w * 0.10f, h * 0.27f),
                size = Size(w * 0.82f, h * 0.18f),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = stroke
            )
        }
        // Small label chip at top
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (badgeCount > 0) PopPink else ComicWhite)
                .border(1.8.dp, ComicInk, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = if (badgeCount > 0) "$badgeCount!" else "Misión",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = if (badgeCount > 0) ComicWhite else ComicInk
            )
        }
    }
}

@Composable
private fun VideoFilmstripAction(
    rewardPoints: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shift by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(60), label = "video_press")

    Box(
        modifier = modifier
            .size(width = 74.dp, height = 74.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .size(58.dp)
                .offset(y = (-4).dp + shift)
                .graphicsLayer { rotationZ = -10f }
        ) {
            val w = size.width
            val h = size.height
            val corner = CornerRadius(8.dp.toPx())
            // Solid shadow
            drawRoundRect(
                color = VideoPurpleDark,
                topLeft = Offset(w * 0.04f, h * 0.19f),
                size = Size(w * 0.88f, h * 0.68f),
                cornerRadius = corner
            )
            // Main filmstrip body
            drawRoundRect(
                color = VideoPurple,
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = Size(w * 0.86f, h * 0.68f),
                cornerRadius = corner
            )
            // Side sprocket dark rails
            drawRect(
                color = ComicInk,
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = Size(w * 0.18f, h * 0.68f)
            )
            drawRect(
                color = ComicInk,
                topLeft = Offset(w * 0.76f, h * 0.14f),
                size = Size(w * 0.18f, h * 0.68f)
            )
            // Sprocket holes
            for (i in 0..3) {
                val hy = h * (0.20f + i * 0.15f)
                drawRect(ComicWhite, Offset(w * 0.12f, hy), Size(w * 0.09f, h * 0.09f))
                drawRect(ComicWhite, Offset(w * 0.80f, hy), Size(w * 0.09f, h * 0.09f))
            }
            // Play triangle in center
            val playPath = Path().apply {
                moveTo(w * 0.42f, h * 0.34f)
                lineTo(w * 0.42f, h * 0.62f)
                lineTo(w * 0.65f, h * 0.48f)
                close()
            }
            drawPath(playPath, color = ComicInk)
            // Outer ink border
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = Size(w * 0.86f, h * 0.68f),
                cornerRadius = corner,
                style = Stroke(width = 2.6.dp.toPx())
            )
        }
        // +25 / +50 reward badge at top
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PopYellow)
                .border(1.8.dp, ComicInk, RoundedCornerShape(10.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "+$rewardPoints",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = ComicInk
            )
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = PopOrange,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
