package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface as AndroidSurface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.LevelDef
import com.example.data.SensorPuzzleKind
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopYellow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Physical crafting board: drag two compatible objects together to merge them into the solution tool!
 * Dropping mismatched pairs resets positions and triggers wrong-answer feedback.
 */
@Composable
fun CombineItemsBoard(
    level: LevelDef,
    onSolved: () -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val itemBounds = remember(level.number) { mutableStateMapOf<String, Rect>() }
    var merged by remember(level.number) { mutableStateOf(false) }
    val pair = level.combinePairIds

    val mergeScale by animateFloatAsState(
        targetValue = if (merged) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f),
        label = "combine_merge_scale"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (merged) {
            Box(
                modifier = Modifier
                    .scale(mergeScale)
                    .size(136.dp)
                    .clip(CircleShape)
                    .background(PopLime)
                    .border(3.dp, ComicInk, CircleShape)
                    .testTag("combined_result_badge"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(level.combinedResultEmoji, fontSize = 48.sp)
                    if (level.combinedResultLabel.isNotBlank()) {
                        Text(
                            level.combinedResultLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = ComicInk,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFF6F7FB))
                    .border(2.4.dp, ComicInk, RoundedCornerShape(18.dp))
                    .padding(horizontal = 10.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    level.items.forEach { item ->
                        var dx by remember(level.number, item.id) { mutableFloatStateOf(0f) }
                        var dy by remember(level.number, item.id) { mutableFloatStateOf(0f) }
                        var dragging by remember(level.number, item.id) { mutableStateOf(false) }

                        val shape = RoundedCornerShape(16.dp)
                        Box(
                            modifier = Modifier
                                .zIndex(if (dragging) 25f else 1f)
                                .onGloballyPositioned {
                                    if (!dragging && dx == 0f && dy == 0f) {
                                        itemBounds[item.id] = it.boundsInRoot()
                                    }
                                }
                                .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
                                .scale(if (dragging) 1.12f else 1f)
                                .pointerInput(level.number, item.id, pair) {
                                    detectDragGestures(
                                        onDragStart = { dragging = true },
                                        onDragCancel = {
                                            dragging = false
                                            dx = 0f
                                            dy = 0f
                                        },
                                        onDragEnd = {
                                            dragging = false
                                            val myHome = itemBounds[item.id]
                                            if (myHome != null) {
                                                val dropCenter = Offset(myHome.center.x + dx, myHome.center.y + dy)
                                                val targetId = itemBounds.entries
                                                    .firstOrNull { (otherId, rect) ->
                                                        otherId != item.id && rect.inflate(24f).contains(dropCenter)
                                                    }?.key
                                                if (targetId != null && pair != null) {
                                                    val matches = (item.id == pair.first && targetId == pair.second) ||
                                                        (item.id == pair.second && targetId == pair.first)
                                                    if (matches) {
                                                        merged = true
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onSolved()
                                                        return@detectDragGestures
                                                    } else {
                                                        onWrong()
                                                    }
                                                }
                                            }
                                            dx = 0f
                                            dy = 0f
                                        },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            dx += drag.x
                                            dy += drag.y
                                        }
                                    )
                                }
                                .clip(shape)
                                .background(ComicWhite)
                                .border(2.4.dp, ComicInk, shape)
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("combine_item_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(item.emoji, fontSize = 32.sp)
                                if (item.label.isNotBlank()) {
                                    Text(
                                        item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ComicInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real Android SensorManager puzzle board (shake, flip upside down, or tilt sideways).
 * Uses DisplayManager rotation remapping cleanly and includes decoy tap traps so players
 * must physically use their phone instead of tapping.
 */
@Composable
fun DeviceSensorBoard(
    level: LevelDef,
    onSolved: () -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val accelerometer = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    var solved by remember(level.number) { mutableStateOf(false) }
    var shakeCount by remember(level.number) { mutableIntStateOf(0) }
    var liveTiltAngle by remember(level.number) { mutableFloatStateOf(0f) }
    var ballNormalizedX by remember(level.number) { mutableFloatStateOf(-0.75f) }
    var lastShakeMs by remember(level.number) { mutableStateOf(0L) }
    var upsideDownTicks by remember(level.number) { mutableIntStateOf(0) }

    DisposableEffect(level.number, accelerometer) {
        if (sensorManager == null || accelerometer == null) {
            onDispose { }
        } else {
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (solved) return
                    val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                        ?: AndroidSurface.ROTATION_0
                    val rawX = event.values[0]
                    val rawY = event.values[1]
                    val rawZ = event.values[2]

                    val (ax, ay) = when (rotation) {
                        AndroidSurface.ROTATION_90 -> -rawY to rawX
                        AndroidSurface.ROTATION_180 -> -rawX to -rawY
                        AndroidSurface.ROTATION_270 -> rawY to -rawX
                        else -> rawX to rawY
                    }

                    when (level.sensorKind) {
                        SensorPuzzleKind.SHAKE_TREE_APPLES,
                        SensorPuzzleKind.SHAKE_PIGGY_COIN,
                        SensorPuzzleKind.SHAKE_WAKE_BEAR,
                        SensorPuzzleKind.SHAKE_MIX_POTION -> {
                            val totalMag = sqrt(ax * ax + ay * ay + rawZ * rawZ)
                            val netDelta = abs(totalMag - SensorManager.GRAVITY_EARTH)
                            val now = System.currentTimeMillis()
                            if (netDelta > 4.2f && now - lastShakeMs > 220L) {
                                lastShakeMs = now
                                shakeCount++
                                liveTiltAngle = if (shakeCount % 2 == 0) 9f else -9f
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (shakeCount >= 3) {
                                    solved = true
                                    liveTiltAngle = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSolved()
                                }
                            }
                        }

                        SensorPuzzleKind.FLIP_BOTTLE_KEY,
                        SensorPuzzleKind.FLIP_SIX_TO_NINE -> {
                            // Angle relative to upright gravity (+Y)
                            val deg = Math.toDegrees(atan2(-ax.toDouble(), ay.toDouble())).toFloat()
                            liveTiltAngle = deg
                            if (ay < -5.8f) {
                                upsideDownTicks++
                                if (upsideDownTicks >= 4) {
                                    solved = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSolved()
                                }
                            } else {
                                upsideDownTicks = 0
                            }
                        }

                        SensorPuzzleKind.TILT_MARBLE_GOAL -> {
                            // Negative ax tilts right
                            liveTiltAngle = (-ax * 4f).coerceIn(-25f, 25f)
                            val nextX = (ballNormalizedX + (-ax * 0.025f)).coerceIn(-0.85f, 0.85f)
                            ballNormalizedX = nextX
                            if (nextX >= 0.70f) {
                                solved = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSolved()
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val shape = RoundedCornerShape(20.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(shape)
            .background(if (solved) PopLime.copy(alpha = 0.35f) else Color(0xFFFFF8EC))
            .border(2.8.dp, ComicInk, shape)
            .padding(14.dp)
            .testTag("device_sensor_board")
    ) {
        if (accelerometer == null) {
            Text(
                text = "Este dispositivo no cuenta con acelerómetro físico.",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = ComicInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
            return@BoxWithConstraints
        }

        when (level.sensorKind) {
            SensorPuzzleKind.SHAKE_TREE_APPLES -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (solved) "🍎🍎🍎" else "🌳",
                        fontSize = 72.sp,
                        modifier = Modifier.graphicsLayer { rotationZ = liveTiltAngle }
                    )
                    Surface(
                        onClick = { if (!solved) onWrong() },
                        shape = RoundedCornerShape(12.dp),
                        color = ComicWhite,
                        modifier = Modifier
                            .size(width = 120.dp, height = 48.dp)
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (solved) "¡Cayeron!" else "🪜 Tocar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ComicInk
                            )
                        }
                    }
                }
            }
            SensorPuzzleKind.SHAKE_PIGGY_COIN -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (solved) "🐷 🪙" else "🐷",
                        fontSize = 72.sp,
                        modifier = Modifier.graphicsLayer { rotationZ = liveTiltAngle }
                    )
                    Surface(
                        onClick = { if (!solved) onWrong() },
                        shape = RoundedCornerShape(12.dp),
                        color = ComicWhite,
                        modifier = Modifier
                            .size(width = 120.dp, height = 48.dp)
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("🔨 Romper", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ComicInk)
                        }
                    }
                }
            }
            SensorPuzzleKind.SHAKE_WAKE_BEAR -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (solved) "🐻 ¡Despertó!" else "🐻 Zzz…",
                        fontSize = if (solved) 38.sp else 54.sp,
                        fontWeight = FontWeight.Black,
                        color = ComicInk,
                        modifier = Modifier.graphicsLayer { rotationZ = liveTiltAngle }
                    )
                    Surface(
                        onClick = { if (!solved) onWrong() },
                        shape = RoundedCornerShape(12.dp),
                        color = ComicWhite,
                        modifier = Modifier
                            .size(width = 160.dp, height = 48.dp)
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("🔔 Tocar campana", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ComicInk)
                        }
                    }
                }
            }
            SensorPuzzleKind.SHAKE_MIX_POTION -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (solved) "🧪✨" else "🧪",
                        fontSize = 84.sp,
                        modifier = Modifier.graphicsLayer { rotationZ = liveTiltAngle }
                    )
                }
            }
            SensorPuzzleKind.FLIP_BOTTLE_KEY -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .graphicsLayer { rotationZ = liveTiltAngle },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (solved) "🔑✨" else "🍾🔑", fontSize = 54.sp)
                    }
                    Surface(
                        onClick = { if (!solved) onWrong() },
                        shape = RoundedCornerShape(12.dp),
                        color = ComicWhite,
                        modifier = Modifier
                            .size(width = 152.dp, height = 48.dp)
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("🪨 Romper vidrio", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ComicInk)
                        }
                    }
                }
            }
            SensorPuzzleKind.FLIP_SIX_TO_NINE -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .graphicsLayer { rotationZ = liveTiltAngle }
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (solved) PopLime else PopYellow)
                            .border(3.dp, ComicInk, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("6", fontSize = 64.sp, fontWeight = FontWeight.Black, color = ComicInk)
                    }
                }
            }
            SensorPuzzleKind.TILT_MARBLE_GOAL -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .graphicsLayer { rotationZ = liveTiltAngle * 0.4f }
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFD6A873))
                            .border(2.4.dp, ComicInk, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🚧", fontSize = 24.sp)
                            Text(if (solved) "🏆" else "🕳️", fontSize = 26.sp)
                        }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((ballNormalizedX * 190f).roundToInt(), 0) }
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(PopPink)
                                .border(2.2.dp, ComicInk, CircleShape)
                        )
                    }
                }
            }
        }
    }
}
