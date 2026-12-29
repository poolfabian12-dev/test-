package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.LateralSceneKind
import com.example.data.LevelDef
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopYellow
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Illustrated Brain Test-style interactive stage.
 * Supports dragging scene props, pushing obstacles off-screen, revealing hidden objects,
 * multi-step item combinations inside the scene, and receiving a word dragged from the prompt.
 */
@Composable
fun LateralSceneBoard(
    level: LevelDef,
    onSolved: (String) -> Unit,
    onWrong: () -> Unit,
    onDropTargetBoundsChanged: (Rect?) -> Unit,
    promptWordDroppedCount: Int,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(252.dp)
            .clip(shape)
            .background(Color(0xFFFFFCF3))
            .border(2.8.dp, ComicInk, shape)
            .onGloballyPositioned { bounds ->
                onDropTargetBoundsChanged(bounds.boundsInRoot())
            }
            .testTag("lateral_scene_board")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val solvedId = level.targetId.ifBlank { "scene_solved" }

        when (level.lateralSceneKind) {
            LateralSceneKind.EXAM_SWAP -> ExamSwapScene(
                levelKey = level.number,
                widthPx = widthPx,
                heightPx = heightPx,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.CLOUD_SUNFLOWER -> CloudSunflowerScene(
                levelKey = level.number,
                widthPx = widthPx,
                heightPx = heightPx,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.NIGHT_OWL -> NightOwlScene(
                levelKey = level.number,
                widthPx = widthPx,
                heightPx = heightPx,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.STEAK_GUARD_DOG -> SteakGuardDogScene(
                levelKey = level.number,
                widthPx = widthPx,
                heightPx = heightPx,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.CAVE_LIGHT -> CaveLightScene(
                levelKey = level.number,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.CAMPFIRE_SPARK -> CampfireSparkScene(
                levelKey = level.number,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.RIVER_PROMPT_BRIDGE -> RiverPromptBridgeScene(
                levelKey = level.number,
                promptWordDroppedCount = promptWordDroppedCount,
                onBridgeZoneBounds = onDropTargetBoundsChanged,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.HIDDEN_RED_CAR -> HiddenRedCarScene(
                levelKey = level.number,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.FRIDGE_FEED_CAT -> FridgeFeedCatScene(
                levelKey = level.number,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.MAGNET_CRACK_KEY -> MagnetCrackKeyScene(
                levelKey = level.number,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.SHADE_ICE_CREAM -> ShadeIceCreamScene(
                levelKey = level.number,
                widthPx = widthPx,
                heightPx = heightPx,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
            LateralSceneKind.EXTRA_APPLES_HIDE -> ExtraApplesHideScene(
                levelKey = level.number,
                widthPx = widthPx,
                heightPx = heightPx,
                onSolved = { onSolved(solvedId) }
            )
            LateralSceneKind.PROMPT_WORD_SCENE -> PromptWordTargetScene(
                level = level,
                promptWordDroppedCount = promptWordDroppedCount,
                onDropZoneBounds = onDropTargetBoundsChanged,
                onSolved = { onSolved(solvedId) },
                onWrong = onWrong
            )
        }
    }
}

@Composable
private fun DraggableSceneProp(
    key: Any,
    emoji: String,
    label: String = "",
    modifier: Modifier = Modifier,
    sizeDp: Int = 56,
    bgColor: Color? = null,
    onDroppedAtCenter: ((Offset) -> Boolean)? = null,
    onDraggedOutOfBounds: Boolean = false,
    stageWidthPx: Float = 0f,
    stageHeightPx: Float = 0f,
    onEscapedStage: (() -> Unit)? = null,
    onTap: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var dx by remember(key) { mutableFloatStateOf(0f) }
    var dy by remember(key) { mutableFloatStateOf(0f) }
    var dragging by remember(key) { mutableStateOf(false) }
    var hiddenOut by remember(key) { mutableStateOf(false) }
    var homeBounds by remember(key) { mutableStateOf<Rect?>(null) }

    if (hiddenOut) return

    Box(
        modifier = modifier
            .zIndex(if (dragging) 30f else 4f)
            .onGloballyPositioned {
                if (!dragging && dx == 0f && dy == 0f) {
                    homeBounds = it.boundsInRoot()
                }
            }
            .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
            .scale(if (dragging) 1.12f else 1f)
            .then(
                if (onTap != null) Modifier.clickable { onTap() } else Modifier
            )
            .pointerInput(key, stageWidthPx, stageHeightPx) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDragCancel = {
                        dragging = false
                        dx = 0f
                        dy = 0f
                    },
                    onDragEnd = {
                        dragging = false
                        val hb = homeBounds
                        if (onDraggedOutOfBounds && stageWidthPx > 0f) {
                            val dist = hypot(dx, dy)
                            if (dist > stageWidthPx * 0.36f || kotlin.math.abs(dy) > stageHeightPx * 0.38f) {
                                hiddenOut = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEscapedStage?.invoke()
                                return@detectDragGestures
                            }
                        }
                        if (hb != null && onDroppedAtCenter != null) {
                            val currentCenter = Offset(hb.center.x + dx, hb.center.y + dy)
                            val accepted = onDroppedAtCenter(currentCenter)
                            if (accepted) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                return@detectDragGestures
                            }
                        }
                        dx = 0f
                        dy = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dx += dragAmount.x
                        dy += dragAmount.y
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = if (bgColor != null) {
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(2.2.dp, ComicInk, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            } else {
                Modifier.size(sizeDp.dp)
            }
        ) {
            Text(emoji, fontSize = (sizeDp * 0.62f).sp)
            if (label.isNotBlank()) {
                Text(
                    label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ComicInk,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Classroom exam scene inspired directly by user's reference screenshot:
 * Juan (left desk, blank paper) & Sofía (right desk, filled A+ exam).
 * Drag Sofía's filled exam onto Juan's desk to pass!
 */
@Composable
private fun ExamSwapScene(
    levelKey: Int,
    widthPx: Float,
    heightPx: Float,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var juanPaperBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var solved by remember(levelKey) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Notebook paper lines + cartoon students & two wooden desks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Ruled notebook lines
            var y = 26.dp.toPx()
            while (y < h) {
                drawLine(Color(0xFFE7ECF4), Offset(0f, y), Offset(w, y), strokeWidth = 1.4f)
                y += 22.dp.toPx()
            }

            // Left student (Juan with cap)
            val jx = w * 0.26f
            val jy = h * 0.36f
            drawCircle(Color(0xFFFFD8B5), radius = 21.dp.toPx(), center = Offset(jx, jy))
            drawCircle(ComicInk, radius = 21.dp.toPx(), center = Offset(jx, jy), style = Stroke(2.2.dp.toPx()))
            // Cap
            drawArc(
                color = Color(0xFF2FA8CC),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(jx - 22.dp.toPx(), jy - 25.dp.toPx()),
                size = Size(44.dp.toPx(), 26.dp.toPx())
            )
            // Body shirt (red)
            drawRoundRect(
                color = PopPink,
                topLeft = Offset(jx - 18.dp.toPx(), jy + 20.dp.toPx()),
                size = Size(36.dp.toPx(), 34.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx())
            )

            // Right student (Sofía with pigtails & glasses)
            val sx = w * 0.74f
            val sy = h * 0.36f
            drawCircle(Color(0xFF262A36), radius = 10.dp.toPx(), center = Offset(sx - 24.dp.toPx(), sy - 6.dp.toPx()))
            drawCircle(Color(0xFF262A36), radius = 10.dp.toPx(), center = Offset(sx + 24.dp.toPx(), sy - 6.dp.toPx()))
            drawCircle(Color(0xFFFFD8B5), radius = 21.dp.toPx(), center = Offset(sx, sy))
            drawCircle(ComicInk, radius = 21.dp.toPx(), center = Offset(sx, sy), style = Stroke(2.2.dp.toPx()))
            // Glasses
            drawCircle(ComicInk, radius = 7.dp.toPx(), center = Offset(sx - 8.dp.toPx(), sy - 2.dp.toPx()), style = Stroke(2.dp.toPx()))
            drawCircle(ComicInk, radius = 7.dp.toPx(), center = Offset(sx + 8.dp.toPx(), sy - 2.dp.toPx()), style = Stroke(2.dp.toPx()))
            // Body shirt (green)
            drawRoundRect(
                color = PopLime,
                topLeft = Offset(sx - 18.dp.toPx(), sy + 20.dp.toPx()),
                size = Size(36.dp.toPx(), 34.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx())
            )

            // Left Wooden Desk
            drawRoundRect(
                color = Color(0xFFA66A3E),
                topLeft = Offset(w * 0.08f, h * 0.59f),
                size = Size(w * 0.36f, h * 0.28f),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(w * 0.08f, h * 0.59f),
                size = Size(w * 0.36f, h * 0.28f),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(2.6.dp.toPx())
            )

            // Right Wooden Desk
            drawRoundRect(
                color = Color(0xFFA66A3E),
                topLeft = Offset(w * 0.56f, h * 0.59f),
                size = Size(w * 0.36f, h * 0.28f),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(w * 0.56f, h * 0.59f),
                size = Size(w * 0.36f, h * 0.28f),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(2.6.dp.toPx())
            )
        }

        // Juan's mood bubble
        Text(
            text = if (solved) "😎 ¡10!" else "😰",
            fontSize = 20.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 16.dp)
        )

        // Juan's blank exam paper on left desk (Drop target)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 42.dp, bottom = 46.dp)
                .size(width = 64.dp, height = 46.dp)
                .onGloballyPositioned { juanPaperBounds = it.boundsInRoot() }
                .clip(RoundedCornerShape(8.dp))
                .background(if (solved) PopLime else ComicWhite)
                .border(2.dp, ComicInk, RoundedCornerShape(8.dp))
                .clickable { if (!solved) onWrong() }
                .testTag("juan_exam_paper"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (solved) "✓ 10/10" else "___",
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = ComicInk
            )
        }

        // Decoy eraser on Juan's desk
        DraggableSceneProp(
            key = levelKey to "eraser",
            emoji = "🧽",
            sizeDp = 48,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 112.dp, bottom = 42.dp)
                .testTag("exam_decoy_eraser"),
            onDroppedAtCenter = { center ->
                if (juanPaperBounds?.inflate(24f)?.contains(center) == true) {
                    onWrong()
                }
                false
            }
        )

        // Sofía's filled exam paper (Draggable right sheet!)
        if (!solved) {
            DraggableSceneProp(
                key = levelKey to "sofia_exam",
                emoji = "📝",
                label = "A+",
                bgColor = ComicWhite,
                sizeDp = 50,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 50.dp, bottom = 44.dp)
                    .testTag("sofia_filled_exam"),
                onDroppedAtCenter = { center ->
                    val hit = juanPaperBounds?.inflate(34f)?.contains(center) == true
                    if (hit) {
                        solved = true
                        onSolved()
                        true
                    } else false
                }
            )
        }
    }
}

/** Drag the dark storm cloud completely off-screen to reveal the hidden sun! */
@Composable
private fun CloudSunflowerScene(
    levelKey: Int,
    widthPx: Float,
    heightPx: Float,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var cloudCleared by remember(levelKey) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (cloudCleared) Color(0xFFD9F3FF) else Color(0xFF98A6B8))
    ) {
        // Grass floor
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(48.dp)
                .background(PopLime)
                .border(2.dp, ComicInk)
        )

        // Hidden sun behind cloud
        Text(
            text = "☀️",
            fontSize = 54.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 34.dp, top = 22.dp)
        )

        // Big storm cloud covering the sun — drag OUT of scene!
        if (!cloudCleared) {
            DraggableSceneProp(
                key = levelKey to "storm_cloud",
                emoji = "⛈️",
                sizeDp = 96,
                onDraggedOutOfBounds = true,
                stageWidthPx = widthPx,
                stageHeightPx = heightPx,
                onEscapedStage = {
                    cloudCleared = true
                    onSolved()
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 18.dp, top = 6.dp)
                    .testTag("draggable_storm_cloud")
            )
        }

        // Flower
        Text(
            text = if (cloudCleared) "🌻" else "🥀",
            fontSize = 62.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 34.dp)
        )

        // Decoy watering can
        Surface(
            onClick = onWrong,
            shape = RoundedCornerShape(12.dp),
            color = ComicWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 10.dp)
                .size(48.dp)
                .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                .testTag("cloud_decoy_can")
        ) {
            Box(contentAlignment = Alignment.Center) { Text("🚿", fontSize = 26.sp) }
        }
    }
}

/** Drag the bright sun off-screen so night falls and the owl wakes up! */
@Composable
private fun NightOwlScene(
    levelKey: Int,
    widthPx: Float,
    heightPx: Float,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var nightFallen by remember(levelKey) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightFallen) Color(0xFF1A2238) else Color(0xFFBFE9FF))
    ) {
        // Moon hidden behind sun or night stars
        if (nightFallen) {
            Text("🌙", fontSize = 48.sp, modifier = Modifier.align(Alignment.TopEnd).padding(22.dp))
        } else {
            DraggableSceneProp(
                key = levelKey to "day_sun",
                emoji = "☀️",
                sizeDp = 76,
                onDraggedOutOfBounds = true,
                stageWidthPx = widthPx,
                stageHeightPx = heightPx,
                onEscapedStage = {
                    nightFallen = true
                    onSolved()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 22.dp)
                    .testTag("draggable_sun_offscreen")
            )
        }

        // Branch & Owl
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp, top = 46.dp)
                .size(width = 180.dp, height = 16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF7B4F2C))
                .border(2.dp, ComicInk, RoundedCornerShape(8.dp))
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 46.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (nightFallen) "👀 ¡UUH!" else "Zzz… 😴",
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = if (nightFallen) PopYellow else ComicInk
            )
            Text(
                text = "🦉",
                fontSize = 62.sp,
                modifier = Modifier.clickable { if (!nightFallen) onWrong() }
            )
        }

        // Decoy alarm clock
        Surface(
            onClick = onWrong,
            shape = RoundedCornerShape(12.dp),
            color = ComicWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .size(48.dp)
                .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                .testTag("owl_decoy_alarm")
        ) {
            Box(contentAlignment = Alignment.Center) { Text("⏰", fontSize = 26.sp) }
        }
    }
}

/** Drag the steak far away / off-stage so the guard dog chases it out of the doorway! */
@Composable
private fun SteakGuardDogScene(
    levelKey: Int,
    widthPx: Float,
    heightPx: Float,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var cleared by remember(levelKey) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3EAD8))
    ) {
        // Doorway on left
        Text(
            text = "🚪",
            fontSize = 72.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 16.dp)
                .clickable { if (!cleared) onWrong() }
        )
        if (!cleared) {
            Text(
                text = "🐶",
                fontSize = 54.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 36.dp, bottom = 14.dp)
                    .clickable { onWrong() }
            )
        }

        // Shelf with Steak — drag steak away/off-screen!
        if (!cleared) {
            DraggableSceneProp(
                key = levelKey to "steak",
                emoji = "🥩",
                sizeDp = 58,
                onDraggedOutOfBounds = true,
                stageWidthPx = widthPx,
                stageHeightPx = heightPx,
                onEscapedStage = {
                    cleared = true
                    onSolved()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 26.dp)
                    .testTag("draggable_steak")
            )
        } else {
            Text(
                "🐶💨 🥩",
                fontSize = 34.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp)
            )
        }

        // Decoy trumpet
        Surface(
            onClick = onWrong,
            shape = RoundedCornerShape(12.dp),
            color = ComicWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .size(48.dp)
                .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
        ) {
            Box(contentAlignment = Alignment.Center) { Text("📣", fontSize = 26.sp) }
        }
    }
}

/** Combine battery onto unlit flashlight in a dark cave! */
@Composable
private fun CaveLightScene(
    levelKey: Int,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var torchBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var lit by remember(levelKey) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (lit) Color(0xFFFFF4C2) else Color(0xFF1F2230))
    ) {
        if (lit) {
            Text(
                "🚪 ¡SALIDA!",
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = ComicInk,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 34.dp)
                .size(74.dp)
                .onGloballyPositioned { torchBounds = it.boundsInRoot() }
                .clip(RoundedCornerShape(16.dp))
                .background(if (lit) PopYellow else Color(0xFF394058))
                .border(2.4.dp, if (lit) ComicInk else Color.White.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .clickable { if (!lit) onWrong() }
                .testTag("cave_torch_target"),
            contentAlignment = Alignment.Center
        ) {
            Text(if (lit) "💡" else "🔦", fontSize = 40.sp)
        }

        if (!lit) {
            DraggableSceneProp(
                key = levelKey to "battery",
                emoji = "🔋",
                bgColor = ComicWhite,
                sizeDp = 50,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 28.dp, bottom = 24.dp)
                    .testTag("cave_battery_item"),
                onDroppedAtCenter = { center ->
                    if (torchBounds?.inflate(34f)?.contains(center) == true) {
                        lit = true
                        onSolved()
                        true
                    } else false
                }
            )
            DraggableSceneProp(
                key = levelKey to "rock_decoy",
                emoji = "🪨",
                bgColor = ComicWhite,
                sizeDp = 48,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 36.dp, top = 26.dp),
                onDroppedAtCenter = { center ->
                    if (torchBounds?.inflate(24f)?.contains(center) == true) onWrong()
                    false
                }
            )
        }
    }
}

/** Drag magnifying glass onto dry logs to ignite a campfire! */
@Composable
private fun CampfireSparkScene(
    levelKey: Int,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var logsBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var burning by remember(levelKey) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (burning) Color(0xFFFFE5CC) else Color(0xFFDCEEFB))
    ) {
        Text(
            text = if (burning) "😊" else "🥶",
            fontSize = 54.sp,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 26.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .size(78.dp)
                .onGloballyPositioned { logsBounds = it.boundsInRoot() }
                .clip(CircleShape)
                .background(if (burning) PopOrange else ComicWhite)
                .border(2.4.dp, ComicInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(if (burning) "🔥" else "🪵", fontSize = 42.sp)
        }

        if (!burning) {
            DraggableSceneProp(
                key = levelKey to "lens",
                emoji = "🔍",
                bgColor = ComicWhite,
                sizeDp = 48,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 24.dp),
                onDroppedAtCenter = { center ->
                    if (logsBounds?.inflate(34f)?.contains(center) == true) {
                        burning = true
                        onSolved()
                        true
                    } else false
                }
            )
            DraggableSceneProp(
                key = levelKey to "ice_decoy",
                emoji = "🧊",
                bgColor = ComicWhite,
                sizeDp = 48,
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 24.dp, end = 24.dp),
                onDroppedAtCenter = { center ->
                    if (logsBounds?.inflate(24f)?.contains(center) == true) onWrong()
                    false
                }
            )
        }
    }
}

/** Cat + river gap + fish: drag the word "puente" directly from the question text across the river! */
@Composable
private fun RiverPromptBridgeScene(
    levelKey: Int,
    promptWordDroppedCount: Int,
    onBridgeZoneBounds: (Rect?) -> Unit,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    val bridged = promptWordDroppedCount > 0

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE0F7DA))) {
        // River gap in center
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = 96.dp, height = 190.dp)
                .onGloballyPositioned { onBridgeZoneBounds(it.boundsInRoot()) }
                .background(Color(0xFF47B5FF))
                .border(2.dp, ComicInk),
            contentAlignment = Alignment.Center
        ) {
            if (bridged) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(PopYellow)
                        .border(2.dp, ComicInk),
                    contentAlignment = Alignment.Center
                ) {
                    Text("PUENTE", fontWeight = FontWeight.Black, fontSize = 13.sp, color = ComicInk)
                }
            } else {
                Text("🌊", fontSize = 34.sp)
            }
        }

        Text("🐱", fontSize = 48.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp))
        Text("🐟", fontSize = 42.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp))

        // Decoys that cannot bridge the river
        DraggableSceneProp(
            key = levelKey to "balloon",
            emoji = "🎈",
            sizeDp = 48,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 10.dp),
            onTap = onWrong
        )
        DraggableSceneProp(
            key = levelKey to "sponge",
            emoji = "🧽",
            sizeDp = 48,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 10.dp),
            onTap = onWrong
        )
    }
}

/** Drag the bush aside to uncover the hidden red car behind it, then tap it! */
@Composable
private fun HiddenRedCarScene(
    levelKey: Int,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var bushDx by remember(levelKey) { mutableFloatStateOf(0f) }
    var bushDy by remember(levelKey) { mutableFloatStateOf(0f) }
    val uncovered = hypot(bushDx, bushDy) > 75f

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF5D657A))) {
        // Road stripes
        Row(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(5) {
                Box(Modifier.size(width = 32.dp, height = 8.dp).background(PopYellow))
            }
        }

        // Decoy cars
        Surface(
            onClick = onWrong,
            color = Color.Transparent,
            modifier = Modifier.align(Alignment.TopStart).padding(20.dp).size(52.dp)
        ) { Box(contentAlignment = Alignment.Center) { Text("🚙", fontSize = 42.sp) } }

        Surface(
            onClick = onWrong,
            color = Color.Transparent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).size(52.dp)
        ) { Box(contentAlignment = Alignment.Center) { Text("🚕", fontSize = 42.sp) } }

        // Hidden Red Car under bush at TopEnd
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp, end = 28.dp)
                .size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                onClick = { if (uncovered) onSolved() },
                color = ComicWhite,
                shape = CircleShape,
                modifier = Modifier
                    .size(56.dp)
                    .border(2.2.dp, ComicInk, CircleShape)
                    .testTag("hidden_red_car_target")
            ) {
                Box(contentAlignment = Alignment.Center) { Text("🚗", fontSize = 34.sp) }
            }

            // Movable bush hiding it
            Box(
                modifier = Modifier
                    .offset { IntOffset(bushDx.roundToInt(), bushDy.roundToInt()) }
                    .size(66.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PopLime)
                    .border(2.4.dp, ComicInk, RoundedCornerShape(16.dp))
                    .pointerInput(levelKey) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            bushDx += drag.x
                            bushDy += drag.y
                        }
                    }
                    .testTag("movable_bush_cover"),
                contentAlignment = Alignment.Center
            ) {
                Text("🌳", fontSize = 40.sp)
            }
        }
    }
}

/** Drag fridge door open to reveal fresh salmon, then drag salmon to the cat! */
@Composable
private fun FridgeFeedCatScene(
    levelKey: Int,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var catBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var doorDx by remember(levelKey) { mutableFloatStateOf(0f) }
    val doorOpen = kotlin.math.abs(doorDx) > 75f
    var fed by remember(levelKey) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFF7E8))) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
                .size(76.dp)
                .onGloballyPositioned { catBounds = it.boundsInRoot() }
                .clip(CircleShape)
                .background(if (fed) PopLime else ComicWhite)
                .border(2.4.dp, ComicInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(if (fed) "😻" else "😿", fontSize = 44.sp)
        }

        // Fake plastic bone decoy
        Surface(
            onClick = onWrong,
            shape = RoundedCornerShape(12.dp),
            color = ComicWhite,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(48.dp)
                .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
        ) {
            Box(contentAlignment = Alignment.Center) { Text("🦴", fontSize = 26.sp) }
        }

        // Fridge + hidden fish inside
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 26.dp)
                .size(width = 82.dp, height = 112.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFDCEEFB))
                    .border(2.4.dp, ComicInk, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!fed && doorOpen) {
                    DraggableSceneProp(
                        key = levelKey to "salmon",
                        emoji = "🐟",
                        sizeDp = 52,
                        onDroppedAtCenter = { center ->
                            if (catBounds?.inflate(34f)?.contains(center) == true) {
                                fed = true
                                onSolved()
                                true
                            } else false
                        }
                    )
                }
            }

            if (!doorOpen) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(doorDx.roundToInt(), 0) }
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ComicWhite)
                        .border(2.6.dp, ComicInk, RoundedCornerShape(14.dp))
                        .pointerInput(levelKey) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                doorDx += drag.x
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("🚪🧊", fontSize = 30.sp)
                }
            }
        }
    }
}

/** Combine magnet + string first, then drag combined magnetic line onto the deep key crack! */
@Composable
private fun MagnetCrackKeyScene(
    levelKey: Int,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var stringBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var crackBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var crafted by remember(levelKey) { mutableStateOf(false) }
    var solved by remember(levelKey) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFEDE2CE))) {
        // Deep crack with key at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(width = 96.dp, height = 66.dp)
                .onGloballyPositioned { crackBounds = it.boundsInRoot() }
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF222633))
                .border(2.4.dp, ComicInk, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(if (solved) "✨🔑" else "🕳️ 🔑", fontSize = 28.sp)
        }

        if (!crafted) {
            // String target
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 24.dp, start = 28.dp)
                    .size(58.dp)
                    .onGloballyPositioned { stringBounds = it.boundsInRoot() }
                    .clip(RoundedCornerShape(14.dp))
                    .background(ComicWhite)
                    .border(2.2.dp, ComicInk, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("🧵", fontSize = 32.sp)
            }

            // Draggable Magnet
            DraggableSceneProp(
                key = levelKey to "magnet",
                emoji = "🧲",
                bgColor = ComicWhite,
                sizeDp = 50,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 28.dp),
                onDroppedAtCenter = { center ->
                    when {
                        stringBounds?.inflate(34f)?.contains(center) == true -> {
                            crafted = true
                            true
                        }
                        crackBounds?.inflate(24f)?.contains(center) == true -> {
                            onWrong()
                            false
                        }
                        else -> false
                    }
                }
            )
        } else if (!solved) {
            DraggableSceneProp(
                key = levelKey to "crafted_magnet_line",
                emoji = "🧲🧵",
                label = "Imán largo",
                bgColor = PopYellow,
                sizeDp = 50,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp),
                onDroppedAtCenter = { center ->
                    if (crackBounds?.inflate(36f)?.contains(center) == true) {
                        solved = true
                        onSolved()
                        true
                    } else false
                }
            )
        }
    }
}

/** Drag umbrella over ice cream OR drag blazing sun off-screen! */
@Composable
private fun ShadeIceCreamScene(
    levelKey: Int,
    widthPx: Float,
    heightPx: Float,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    var coneShadeBounds by remember(levelKey) { mutableStateOf<Rect?>(null) }
    var solved by remember(levelKey) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0C7))) {
        if (!solved) {
            DraggableSceneProp(
                key = levelKey to "hot_sun",
                emoji = "☀️",
                sizeDp = 64,
                onDraggedOutOfBounds = true,
                stageWidthPx = widthPx,
                stageHeightPx = heightPx,
                onEscapedStage = {
                    solved = true
                    onSolved()
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 20.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .onGloballyPositioned { coneShadeBounds = it.boundsInRoot() },
                contentAlignment = Alignment.Center
            ) {
                if (solved) Text("☂️", fontSize = 48.sp)
            }
            Text(if (solved) "🍦 😋" else "🍦 💧", fontSize = 44.sp)
        }

        if (!solved) {
            DraggableSceneProp(
                key = levelKey to "umbrella",
                emoji = "☂️",
                bgColor = ComicWhite,
                sizeDp = 50,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 22.dp),
                onDroppedAtCenter = { center ->
                    if (coneShadeBounds?.inflate(34f)?.contains(center) == true) {
                        solved = true
                        onSolved()
                        true
                    } else false
                }
            )
            Surface(
                onClick = onWrong,
                shape = RoundedCornerShape(12.dp),
                color = ComicWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 22.dp)
                    .size(48.dp)
                    .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
            ) {
                Box(contentAlignment = Alignment.Center) { Text("🔥", fontSize = 26.sp) }
            }
        }
    }
}

/** Basket has 5 apples — drag any 2 apples OFF the scene/basket so 3 remain! */
@Composable
private fun ExtraApplesHideScene(
    levelKey: Int,
    widthPx: Float,
    heightPx: Float,
    onSolved: () -> Unit
) {
    val removed = remember(levelKey) { mutableStateListOf<Int>() }
    val remaining = 5 - removed.size

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFF6DC))) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PopYellow)
                .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = "En la cesta: $remaining manzanas",
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = ComicInk
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .size(width = 252.dp, height = 136.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFFC98A4B))
                .border(2.6.dp, ComicInk, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                (0 until 5).forEach { idx ->
                    if (idx !in removed) {
                        DraggableSceneProp(
                            key = levelKey to "apple_$idx",
                            emoji = "🍎",
                            sizeDp = 48,
                            onDraggedOutOfBounds = true,
                            stageWidthPx = widthPx,
                            stageHeightPx = heightPx,
                            onEscapedStage = {
                                if (idx !in removed) {
                                    removed.add(idx)
                                    if (5 - removed.size == 3) onSolved()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Generic scene synced with a word dragged directly from the prompt text! */
@Composable
private fun PromptWordTargetScene(
    level: LevelDef,
    promptWordDroppedCount: Int,
    onDropZoneBounds: (Rect?) -> Unit,
    onSolved: () -> Unit,
    onWrong: () -> Unit
) {
    val solved = promptWordDroppedCount > 0
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF0F4FF))) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(134.dp)
                .onGloballyPositioned { onDropZoneBounds(it.boundsInRoot()) }
                .clip(RoundedCornerShape(24.dp))
                .background(if (solved) PopLime else ComicWhite)
                .border(2.8.dp, ComicInk, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (solved) level.solvedEffectEmoji else level.sceneAccentEmoji,
                fontSize = 56.sp
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            level.items.take(3).forEach { decoy ->
                Surface(
                    onClick = onWrong,
                    shape = RoundedCornerShape(12.dp),
                    color = ComicWhite,
                    modifier = Modifier
                        .size(48.dp)
                        .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(decoy.emoji.ifBlank { decoy.label }, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}
