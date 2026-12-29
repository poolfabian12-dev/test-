package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.LevelDef
import com.example.data.PuzzleMechanic
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Renders prompt text where:
 * - secretPromptWord (if present) is covertly tappable with NO visual giveaway.
 * - draggablePromptWord (if present) is covertly draggable out of the question text into the scene!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractivePromptText(
    level: LevelDef,
    onSecretWordTap: () -> Unit,
    onPromptWordDragStart: (Rect, String) -> Unit = { _, _ -> },
    onPromptWordDrag: (Offset) -> Unit = {},
    onPromptWordDragEnd: (Offset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hasSecretTap = level.secretPromptWord.isNotBlank()
    val hasDragWord = level.draggablePromptWord.isNotBlank()
    if (!hasSecretTap && !hasDragWord) {
        Text(
            text = level.prompt,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth()
        )
    } else {
        val secretNorm = level.secretPromptWord.lowercase()
        val dragNorm = level.draggablePromptWord.lowercase()
        val words = level.prompt.split(" ")
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            words.forEach { rawWord ->
                val clean = rawWord.lowercase().trim('¡', '!', '¿', '?', '.', ',', ':', ';', '«', '»')
                val isSecret = hasSecretTap && clean == secretNorm
                val isDragWord = hasDragWord && clean == dragNorm
                var wordBounds by remember(level.number, rawWord) { mutableStateOf<Rect?>(null) }
                var totalDrag by remember(level.number, rawWord) { mutableStateOf(Offset.Zero) }

                Text(
                    text = "$rawWord ",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = when {
                        isSecret -> Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onSecretWordTap
                            )
                            .testTag("secret_prompt_word")
                        isDragWord -> Modifier
                            .onGloballyPositioned { wordBounds = it.boundsInRoot() }
                            .pointerInput(level.number, rawWord) {
                                detectDragGestures(
                                    onDragStart = {
                                        totalDrag = Offset.Zero
                                        wordBounds?.let { onPromptWordDragStart(it, rawWord.trim('¡', '!', '¿', '?', '.', ',', ':', ';', '«', '»')) }
                                    },
                                    onDragCancel = {
                                        totalDrag = Offset.Zero
                                        onPromptWordDragEnd(Offset.Zero)
                                    },
                                    onDragEnd = {
                                        val finalOffset = totalDrag
                                        totalDrag = Offset.Zero
                                        onPromptWordDragEnd(finalOffset)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        totalDrag += dragAmount
                                        onPromptWordDrag(totalDrag)
                                    }
                                )
                            }
                            .testTag("draggable_prompt_word")
                        else -> Modifier
                    }
                )
            }
        }
    }
}

@Composable
fun PuzzleBoard(
    level: LevelDef,
    onSubmitText: (String) -> Unit,
    onSelectChoice: (Int) -> Unit,
    onTapItem: (String) -> Unit,
    onLongPressComplete: () -> Unit,
    onOrderComplete: (List<String>) -> Unit,
    onMemoryNote: (Int) -> Unit,
    onWrongInteraction: () -> Unit,
    onSceneDropBoundsChanged: (Rect?) -> Unit = {},
    promptWordDroppedCount: Int = 0,
    modifier: Modifier = Modifier
) {
    when (level.mechanic) {
        PuzzleMechanic.TEXT_INPUT -> TextInputBoard(level, onSubmitText, modifier)
        PuzzleMechanic.MULTIPLE_CHOICE -> MultipleChoiceBoard(level, onSelectChoice, modifier)
        PuzzleMechanic.TAP_TARGET -> TapTargetBoard(level, onTapItem, modifier)
        PuzzleMechanic.MULTI_FIND -> MultiFindBoard(level, onOrderComplete, onWrongInteraction, modifier)
        PuzzleMechanic.DRAG_REVEAL -> DragRevealBoard(level, onTapItem, onWrongInteraction, modifier)
        PuzzleMechanic.DRAG_TO_TARGET -> DragToTargetBoard(level, onTapItem, onWrongInteraction, modifier)
        PuzzleMechanic.TAP_COUNT -> TapCountBoard(level, onLongPressComplete, onWrongInteraction, modifier)
        PuzzleMechanic.LONG_PRESS -> LongPressBoard(level, onLongPressComplete, onWrongInteraction, modifier)
        PuzzleMechanic.MEMORY_FLASH -> MemoryFlashBoard(level, onOrderComplete, onWrongInteraction, onMemoryNote, modifier)
        PuzzleMechanic.SORT_TAP -> SortTapBoard(level, onOrderComplete, modifier)
        PuzzleMechanic.CIPHER_CODE -> CipherCodeBoard(level, onSubmitText, modifier)
        PuzzleMechanic.SCALE_SUM -> ScaleSumBoard(level, onSubmitText, onWrongInteraction, modifier)
        PuzzleMechanic.LIGHTS_MATRIX -> LightsMatrixBoard(level, onLongPressComplete, onWrongInteraction, modifier)
        PuzzleMechanic.LATERAL_SCENE -> LateralSceneBoard(
            level = level,
            onSolved = onTapItem,
            onWrong = onWrongInteraction,
            onDropTargetBoundsChanged = onSceneDropBoundsChanged,
            promptWordDroppedCount = promptWordDroppedCount,
            modifier = modifier
        )
        PuzzleMechanic.COMBINE_ITEMS -> CombineItemsBoard(
            level = level,
            onSolved = onLongPressComplete,
            onWrong = onWrongInteraction,
            modifier = modifier
        )
        PuzzleMechanic.DEVICE_SENSOR -> DeviceSensorBoard(
            level = level,
            onSolved = onLongPressComplete,
            onWrong = onWrongInteraction,
            modifier = modifier
        )
    }
}

@Composable
private fun TextInputBoard(
    level: LevelDef,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var answer by remember(level.number) { mutableStateOf("") }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it },
            placeholder = { Text("Escribe tu respuesta…") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (answer.isNotBlank()) onSubmit(answer) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ComicWhite,
                unfocusedContainerColor = ComicWhite,
                focusedBorderColor = ComicInk,
                unfocusedBorderColor = ComicInk
            ),
            modifier = Modifier.fillMaxWidth().testTag("answer_input")
        )
        ArcadeButton(
            text = "COMPROBAR",
            leadingEmoji = "✅",
            onClick = { onSubmit(answer) },
            enabled = answer.isNotBlank(),
            containerColor = PopLime,
            modifier = Modifier.fillMaxWidth(),
            tag = "submit_answer_button"
        )
    }
}

@Composable
private fun MultipleChoiceBoard(
    level: LevelDef,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val letters = listOf("A", "B", "C", "D")
    val badgeColors = listOf(PopPink, PopYellow, PopLime, PopViolet)
    val badgeTextColors = listOf(ComicWhite, ComicInk, ComicInk, ComicWhite)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        level.options.forEachIndexed { idx, optionText ->
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val shift by animateDpAsState(if (pressed) 3.dp else 0.dp, tween(60), label = "opt_press")
            val shape = RoundedCornerShape(14.dp)
            val badgeBg = badgeColors[idx % badgeColors.size]
            val badgeInk = badgeTextColors[idx % badgeTextColors.size]

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(interactionSource = interaction, indication = null, onClick = { onSelect(idx) })
                    .testTag("choice_button_$idx")
            ) {
                Box(modifier = Modifier.matchParentSize().offset(x = 2.5.dp, y = 3.dp).clip(shape).background(ComicInk))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .offset(x = shift * 0.6f, y = shift)
                        .clip(shape)
                        .background(if (pressed) PopYellow.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface)
                        .border(2.4.dp, ComicInk, shape)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(badgeBg)
                            .border(2.2.dp, ComicInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letters.getOrElse(idx) { "${idx + 1}" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = badgeInk
                        )
                    }
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * DRAG_TO_TARGET without spoilers:
 * - Target zone matches light & dark theme cleanly.
 * - Sneaky draggable word/letter token looks like plain unobtrusive text (no loud purple box!).
 */
@Composable
private fun DragToTargetBoard(
    level: LevelDef,
    onDropSuccess: (String) -> Unit,
    onDropWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var targetBounds by remember(level.number) { mutableStateOf<Rect?>(null) }
    var solvedVisual by remember(level.number) { mutableStateOf(false) }
    var hovering by remember(level.number) { mutableStateOf(false) }

    val targetScale by animateFloatAsState(
        targetValue = when {
            solvedVisual -> 1.24f
            hovering -> 1.10f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.45f),
        label = "drop_target_scale"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .scale(targetScale)
                .onGloballyPositioned { targetBounds = it.boundsInRoot() }
                .clip(RoundedCornerShape(26.dp))
                .background(
                    when {
                        solvedVisual -> PopLime
                        hovering -> PopYellow
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                )
                .border(3.2.dp, ComicInk, RoundedCornerShape(26.dp))
                .testTag("drop_target_zone"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (solvedVisual) level.solvedEffectEmoji else level.dropTargetEmoji,
                fontSize = 58.sp
            )
        }

        // Multiple subtle draggable word/letter tokens (real + decoys shuffled!)
        if (level.draggableWordToken.isNotBlank()) {
            val allTokens = remember(level.number) {
                val list = mutableListOf(Triple("word_token", level.draggableWordToken, true))
                level.extraWordTokens.forEachIndexed { idx, txt ->
                    list.add(Triple("word_decoy_$idx", txt, false))
                }
                list.shuffled(Random(level.number * 409 + 19))
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allTokens.forEach { (tokId, tokLabel, isReal) ->
                    DraggableTokenChip(
                        levelKey = level.number,
                        tokenId = tokId,
                        emoji = "",
                        label = tokLabel,
                        isWordStyle = true,
                        targetBounds = targetBounds,
                        onHoverChange = { hovering = it },
                        onDropped = {
                            if (isReal && level.targetId == "word_token") {
                                solvedVisual = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDropSuccess("word_token")
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDropWrong()
                            }
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            level.items.forEach { item ->
                DraggableTokenChip(
                    levelKey = level.number,
                    tokenId = item.id,
                    emoji = item.emoji,
                    label = item.label,
                    isWordStyle = false,
                    targetBounds = targetBounds,
                    onHoverChange = { hovering = it },
                    onDropped = {
                        if (item.id == level.targetId) {
                            solvedVisual = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDropSuccess(item.id)
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDropWrong()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DraggableTokenChip(
    levelKey: Int,
    tokenId: String,
    emoji: String,
    label: String,
    isWordStyle: Boolean,
    targetBounds: Rect?,
    onHoverChange: (Boolean) -> Unit,
    onDropped: () -> Unit
) {
    var dragX by remember(levelKey, tokenId) { mutableFloatStateOf(0f) }
    var dragY by remember(levelKey, tokenId) { mutableFloatStateOf(0f) }
    var isDragging by remember(levelKey, tokenId) { mutableStateOf(false) }
    var homeBounds by remember(levelKey, tokenId) { mutableStateOf<Rect?>(null) }

    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .zIndex(if (isDragging) 20f else 1f)
            .onGloballyPositioned {
                if (!isDragging && dragX == 0f && dragY == 0f) {
                    homeBounds = it.boundsInRoot()
                }
            }
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .scale(if (isDragging) 1.12f else 1f)
            .pointerInput(levelKey, tokenId, targetBounds) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragCancel = {
                        isDragging = false
                        onHoverChange(false)
                        dragX = 0f
                        dragY = 0f
                    },
                    onDragEnd = {
                        isDragging = false
                        onHoverChange(false)
                        val hb = homeBounds
                        val tb = targetBounds
                        val hit = if (hb != null && tb != null) {
                            val currentCenter = Offset(hb.center.x + dragX, hb.center.y + dragY)
                            tb.inflate(40f).contains(currentCenter)
                        } else false
                        if (hit) onDropped()
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                        val hb = homeBounds
                        val tb = targetBounds
                        if (hb != null && tb != null) {
                            val currentCenter = Offset(hb.center.x + dragX, hb.center.y + dragY)
                            onHoverChange(tb.inflate(40f).contains(currentCenter))
                        }
                    }
                )
            }
            .testTag("drag_token_$tokenId")
    ) {
        if (isWordStyle) {
            // Subtle plain text appearance — player has to notice & try dragging it!
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .background(if (isDragging) PopYellow else Color.Transparent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        } else {
            Box(modifier = Modifier.matchParentSize().offset(x = 2.5.dp, y = 3.dp).clip(shape).background(ComicInk))
            Column(
                modifier = Modifier
                    .clip(shape)
                    .background(ComicWhite)
                    .border(2.5.dp, ComicInk, shape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (emoji.isNotBlank()) Text(emoji, fontSize = 32.sp)
                if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.labelMedium, color = ComicInk)
            }
        }
    }
}

/**
 * Hard DRAG_REVEAL:
 * - 6 (3x2) or 9 (3x3) UNIFORM neutral covers (no rainbow clues, no text labels!).
 * - Decoy covers can hide FAKE treasures that trigger wrong-answer shake when tapped!
 */
@Composable
private fun DragRevealBoard(
    level: LevelDef,
    onRevealTap: (String) -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(density) { 46.dp.toPx() }

    val total = if (level.coverGridCount >= 9) 9 else 6
    val cols = 3
    val rows = total / cols
    val decoyPool = listOf("☁️", "🪨", "🌳", "📦", "🧺", "🎩", "🪴", "🪵", "🧱", "🧊", "🪣", "🧳")
    val defaultFakeTreasures = listOf("🪙", "🪨", "🕷️", "🦴", "🧻", "🎈")

    val coverSet = remember(level.number) {
        val rng = Random(level.number * 313 + 7)
        val decoys = decoyPool.filter { it != level.coverEmoji }.shuffled(rng)
        val secretSlot = rng.nextInt(total)
        val fakes = if (level.decoyTreasures.isNotEmpty()) level.decoyTreasures else defaultFakeTreasures
        val fakeSlots = (0 until total).filter { it != secretSlot }.shuffled(rng).take(minOf(fakes.size, if (total >= 9) 4 else 2))
        val fakeMap = fakeSlots.mapIndexed { i, slot -> slot to fakes[i % fakes.size] }.toMap()
        List(total) { i ->
            val cover = if (i == secretSlot) level.coverEmoji else decoys[i % decoys.size]
            val fakeEmoji = fakeMap[i]
            Triple(cover, i == secretSlot, fakeEmoji)
        }
    }

    val treasure = level.items.firstOrNull()
    val tileSize = if (cols == 3 && rows == 3) 68.dp else 76.dp
    val innerSize = if (cols == 3 && rows == 3) 56.dp else 62.dp
    val stageHeight = if (rows == 3) 264.dp else 210.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(2.8.dp, ComicInk, RoundedCornerShape(20.dp))
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0 until cols) {
                        val idx = row * cols + col
                        val (emoji, isSecretSlot, fakeTreasureEmoji) = coverSet[idx]
                        var ox by remember(level.number, idx) { mutableFloatStateOf(0f) }
                        var oy by remember(level.number, idx) { mutableFloatStateOf(0f) }
                        var dragging by remember(level.number, idx) { mutableStateOf(false) }
                        var uncovered by remember(level.number, idx) { mutableStateOf(false) }

                        val pulse by animateFloatAsState(
                            targetValue = if (uncovered) 1.05f else 0.88f,
                            animationSpec = spring(dampingRatio = 0.5f),
                            label = "rev_pulse_$idx"
                        )

                        Box(
                            modifier = Modifier.size(tileSize + 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSecretSlot && treasure != null) {
                                Surface(
                                    onClick = { if (uncovered) onRevealTap(treasure.id) },
                                    shape = CircleShape,
                                    color = ComicWhite,
                                    modifier = Modifier
                                        .size(innerSize)
                                        .scale(pulse)
                                        .border(2.5.dp, ComicInk, CircleShape)
                                        .testTag("hidden_treasure_target")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(treasure.emoji, fontSize = if (rows == 3) 26.sp else 30.sp)
                                    }
                                }
                            } else if (fakeTreasureEmoji != null) {
                                Surface(
                                    onClick = { if (uncovered) onWrong() },
                                    shape = CircleShape,
                                    color = ComicWhite,
                                    modifier = Modifier
                                        .size(innerSize)
                                        .scale(pulse)
                                        .border(2.2.dp, ComicInk, CircleShape)
                                        .testTag("decoy_treasure_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(fakeTreasureEmoji, fontSize = if (rows == 3) 24.sp else 28.sp)
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .zIndex(if (dragging) 20f else 2f)
                                    .offset { IntOffset(ox.roundToInt(), oy.roundToInt()) }
                                    .size(tileSize)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(2.5.dp, ComicInk, RoundedCornerShape(16.dp))
                                    .pointerInput(level.number, idx) {
                                        detectDragGestures(
                                            onDragStart = { dragging = true },
                                            onDragEnd = { dragging = false },
                                            onDragCancel = { dragging = false },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                ox = (ox + dragAmount.x).coerceIn(-280f, 280f)
                                                oy = (oy + dragAmount.y).coerceIn(-240f, 240f)
                                                if (!uncovered && hypot(ox, oy) >= thresholdPx) {
                                                    uncovered = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        )
                                    }
                                    .testTag(if (isSecretSlot) "draggable_cover" else "decoy_cover_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = if (rows == 3) 32.sp else 36.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-tap board:
 * - When exactTapCount = true, players MUST tap the exact riddle-derived count and confirm with ✓!
 * - Wrong count shakes and resets to 0. Zero spoilers!
 */
@Composable
private fun TapCountBoard(
    level: LevelDef,
    onComplete: () -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var taps by remember(level.number) { mutableIntStateOf(0) }
    var solved by remember(level.number) { mutableStateOf(false) }
    val bounceScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    val subtleFeedback = when {
        level.exactTapCount -> if (taps == 0) "" else "$taps"
        taps == 0 -> ""
        taps < level.requiredTapCount -> listOf("…", "*toc*", "¡clac!", "…")[(taps - 1) % 4]
        else -> ""
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(bounceScale.value)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (solved) return@clickable
                    taps++
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        bounceScale.snapTo(0.84f)
                        bounceScale.animateTo(1.09f, spring(dampingRatio = 0.4f))
                        bounceScale.animateTo(1f, spring())
                    }
                    if (!level.exactTapCount && taps >= level.requiredTapCount) {
                        solved = true
                        onComplete()
                    }
                }
                .testTag("tap_count_target"),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(152.dp).offset(x = 4.dp, y = 5.dp).clip(CircleShape).background(ComicInk))
            Column(
                modifier = Modifier
                    .size(152.dp)
                    .clip(CircleShape)
                    .background(if (solved) PopLime else PopYellow)
                    .border(3.5.dp, ComicInk, CircleShape),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (solved) level.solvedEffectEmoji else level.tapObjectEmoji,
                    fontSize = 54.sp
                )
                if (subtleFeedback.isNotBlank()) {
                    Text(
                        subtleFeedback,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ComicInk
                    )
                }
            }
        }

        if (level.exactTapCount) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { taps = 0 },
                    enabled = taps > 0,
                    modifier = Modifier.testTag("tap_count_reset")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar conteo", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("0")
                }
                ArcadeButton(
                    text = "LISTO",
                    leadingEmoji = "✓",
                    onClick = {
                        if (taps == level.requiredTapCount) {
                            solved = true
                            onComplete()
                        } else {
                            taps = 0
                            onWrong()
                        }
                    },
                    enabled = taps > 0,
                    containerColor = PopLime,
                    height = 48.dp,
                    modifier = Modifier.width(148.dp),
                    tag = "tap_count_confirm"
                )
            }
        }
    }
}

@Composable
private fun TapTargetBoard(
    level: LevelDef,
    onTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cols = level.gridColumns.coerceIn(2, 5)
    val gap = if (cols >= 5) 3.dp else 6.dp
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        level.items.chunked(cols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
            ) {
                rowItems.forEach { item ->
                    val isEmojiOnly = item.label.isBlank()
                    val isCompactGrid = cols >= 5
                    val shape = RoundedCornerShape(if (isCompactGrid) 9.dp else 14.dp)
                    Box(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 1.dp, y = 1.5.dp)
                                .clip(shape)
                                .background(ComicInk)
                        )
                        Surface(
                            onClick = { onTap(item.id) },
                            shape = shape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompactGrid) 48.dp else if (isEmojiOnly) 52.dp else 62.dp)
                                .border(if (isCompactGrid) 1.8.dp else 2.dp, ComicInk, shape)
                                .testTag("tap_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isCompactGrid) 1.dp else 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val transformMod = Modifier.graphicsLayer {
                                    rotationZ = item.rotationDeg
                                    scaleX = if (item.isMirrored) -1f else 1f
                                }
                                if (item.emoji.isNotBlank()) {
                                    Text(
                                        text = item.emoji,
                                        fontSize = if (isCompactGrid) 21.sp else 26.sp,
                                        lineHeight = if (isCompactGrid) 22.sp else 28.sp,
                                        modifier = transformMod
                                    )
                                }
                                if (item.label.isNotBlank()) {
                                    Text(
                                        text = item.label,
                                        style = if (isCompactGrid || item.emoji.isBlank()) {
                                            MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = if (isCompactGrid) 20.sp else 22.sp,
                                                lineHeight = if (isCompactGrid) 21.sp else 24.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            MaterialTheme.typography.labelLarge
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = transformMod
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
 * Long-press board:
 * - Zero text spoilers.
 * - When decoyHoldEmojis is provided, renders a 2x2 grid of 4 hold targets (1 real + 3 decoys)!
 */
@Composable
private fun LongPressBoard(
    level: LevelDef,
    onComplete: () -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (level.decoyHoldEmojis.isEmpty()) {
        SingleHoldButton(
            levelKey = level.number,
            emoji = level.holdTargetEmoji,
            holdDurationMs = level.holdDurationMs,
            sizeDp = 164,
            tag = "long_press_target",
            onHoldFinished = onComplete,
            modifier = modifier
        )
    } else {
        val options = remember(level.number) {
            buildList {
                add(level.holdTargetEmoji to true)
                level.decoyHoldEmojis.take(3).forEach { add(it to false) }
            }.shuffled(Random(level.number * 271 + 11))
        }
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            options.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pair.forEachIndexed { colIdx, (emoji, isReal) ->
                        val idx = rowIdx * 2 + colIdx
                        SingleHoldButton(
                            levelKey = level.number * 10 + idx,
                            emoji = emoji,
                            holdDurationMs = level.holdDurationMs,
                            sizeDp = 118,
                            tag = if (isReal) "long_press_target" else "long_press_decoy_$idx",
                            onHoldFinished = {
                                if (isReal) onComplete() else onWrong()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleHoldButton(
    levelKey: Int,
    emoji: String,
    holdDurationMs: Long,
    sizeDp: Int,
    tag: String,
    onHoldFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val progress = remember(levelKey) { Animatable(0f) }
    var holding by remember(levelKey) { mutableStateOf(false) }

    val scale by animateFloatAsState(if (holding) 0.92f else 1f, spring(), label = "hold_scale_$levelKey")
    val ringColor by animateColorAsState(
        targetValue = if (holding) PopYellow else PopPink,
        label = "ring_color_$levelKey"
    )

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .scale(scale)
            .pointerInput(levelKey) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        val job = scope.launch {
                            val remainingMs = ((1f - progress.value) * holdDurationMs).toLong().coerceAtLeast(100L)
                            progress.animateTo(1f, tween(remainingMs.toInt(), easing = LinearEasing))
                            if (progress.value >= 0.99f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onHoldFinished()
                                progress.snapTo(0f)
                            }
                        }
                        tryAwaitRelease()
                        holding = false
                        job.cancel()
                        scope.launch { progress.animateTo(0f, tween(200)) }
                    }
                )
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            drawCircle(color = ComicInk.copy(alpha = 0.14f), radius = (size.minDimension - stroke) / 2f, style = Stroke(stroke))
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.value,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        val inner = (sizeDp - 30).dp
        Box(
            modifier = Modifier
                .size(inner)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(3.dp, ComicInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = (sizeDp / 3).sp)
        }
    }
}

@Composable
private fun MemoryFlashBoard(
    level: LevelDef,
    onComplete: (List<String>) -> Unit,
    onWrong: () -> Unit,
    onNote: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var replayTrigger by remember(level.number) { mutableIntStateOf(0) }
    var replaysUsed by remember(level.number) { mutableIntStateOf(0) }
    var isPlaying by remember(level.number) { mutableStateOf(true) }
    var activeId by remember(level.number) { mutableStateOf<String?>(null) }
    val userInput = remember(level.number) { mutableStateListOf<String>() }

    val flashSequence = remember(level.number) {
        if (level.reverseMemory) level.expectedOrderIds.reversed() else level.expectedOrderIds
    }
    val replaysLeft = (level.maxMemoryReplays - replaysUsed).coerceAtLeast(0)
    val cols = if (level.items.size > 4) 3 else 2

    LaunchedEffect(level.number, replayTrigger) {
        isPlaying = true
        userInput.clear()
        activeId = null
        delay(320L)
        flashSequence.forEachIndexed { idx, id ->
            activeId = id
            val itemIdx = level.items.indexOfFirst { it.id == id }.coerceAtLeast(0)
            onNote(itemIdx)
            delay(level.memoryFlashMs)
            activeId = null
            if (idx < flashSequence.lastIndex) delay(160L)
        }
        isPlaying = false
    }

    val tileColors = listOf(PopPink, PopYellow, PopLime, PopViolet)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = when {
                    isPlaying -> "¡OBSERVA!"
                    level.reverseMemory -> "AL REVÉS · ${userInput.size}/${level.expectedOrderIds.size}"
                    else -> "${userInput.size}/${level.expectedOrderIds.size}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlaying) PopViolet else MaterialTheme.colorScheme.onSurface
            )
            TextButton(
                onClick = {
                    if (!isPlaying && replaysLeft > 0) {
                        replaysUsed++
                        replayTrigger++
                    }
                },
                enabled = !isPlaying && replaysLeft > 0,
                modifier = Modifier.testTag("replay_memory_button")
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = "Ver de nuevo", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (replaysLeft > 0) "Repetir ($replaysLeft)" else "0")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(level.expectedOrderIds.size) { i ->
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (i < userInput.size) PopLime else ComicWhite)
                        .border(2.dp, ComicInk, CircleShape)
                )
            }
        }

        level.items.chunked(cols).forEachIndexed { rIdx, rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEachIndexed { cIdx, item ->
                    val idx = rIdx * cols + cIdx
                    val baseColor = tileColors[idx % tileColors.size]
                    val lit = activeId == item.id
                    val bg by animateColorAsState(if (lit) baseColor else ComicWhite, tween(90), label = "mem_lit")
                    val shape = RoundedCornerShape(15.dp)

                    Box(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = 2.5.dp, y = 2.5.dp).clip(shape).background(ComicInk))
                        Surface(
                            onClick = {
                                if (isPlaying) return@Surface
                                onNote(idx)
                                val expectedNext = level.expectedOrderIds.getOrNull(userInput.size)
                                if (item.id == expectedNext) {
                                    userInput.add(item.id)
                                    if (userInput.size == level.expectedOrderIds.size) onComplete(userInput.toList())
                                } else {
                                    userInput.clear()
                                    onWrong()
                                }
                            },
                            shape = shape,
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (level.items.size >= 9) 56.dp else if (cols == 3) 68.dp else 78.dp)
                                .border(2.6.dp, ComicInk, shape)
                                .scale(if (lit) 1.04f else 1f)
                                .testTag("memory_tile_${item.id}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(item.emoji, fontSize = if (level.items.size >= 9) 22.sp else if (cols == 3) 26.sp else 30.sp)
                                if (item.label.isNotBlank()) {
                                    Text(
                                        item.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = if (level.items.size >= 9) 10.sp else 12.sp
                                        ),
                                        color = if (lit && (baseColor == PopPink || baseColor == PopViolet)) ComicWhite else ComicInk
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

@Composable
private fun SortTapBoard(
    level: LevelDef,
    onComplete: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = remember(level.number) { mutableStateListOf<String>() }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${selected.size}/${level.items.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            if (selected.isNotEmpty()) {
                TextButton(onClick = { selected.clear() }, modifier = Modifier.testTag("reset_sort_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar orden", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reiniciar")
                }
            }
        }

        level.items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { item ->
                    val orderPos = selected.indexOf(item.id)
                    val picked = orderPos >= 0
                    val shape = RoundedCornerShape(14.dp)
                    Box(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = 2.5.dp, y = 2.5.dp).clip(shape).background(ComicInk))
                        Surface(
                            onClick = {
                                if (!picked) {
                                    selected.add(item.id)
                                    if (selected.size == level.items.size) {
                                        val attempt = selected.toList()
                                        if (attempt != level.expectedOrderIds) selected.clear()
                                        onComplete(attempt)
                                    }
                                } else if (orderPos == selected.lastIndex) {
                                    selected.removeAt(orderPos)
                                }
                            },
                            shape = shape,
                            color = if (picked) PopLime else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (level.items.size > 4) 58.dp else 70.dp)
                                .border(2.4.dp, ComicInk, shape)
                                .testTag("sort_item_${item.id}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                if (item.emoji.isNotBlank()) Text(item.emoji, fontSize = 26.sp)
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (picked) ComicInk else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        if (picked) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-5).dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PopYellow)
                                    .border(2.4.dp, ComicInk, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${orderPos + 1}", style = MaterialTheme.typography.labelLarge, color = ComicInk)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-find grid: tap ALL K matching targets without a single mistake!
 * Any wrong tap clears progress and triggers shake.
 */
@Composable
private fun MultiFindBoard(
    level: LevelDef,
    onComplete: (List<String>) -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val found = remember(level.number) { mutableStateListOf<String>() }
    val cols = level.gridColumns.coerceIn(3, 5)
    val gap = if (cols >= 5) 3.dp else 6.dp
    val totalTargets = level.multiFindTargetIds.size.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(PopYellow)
                .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = "Encontrados: ${found.size} / $totalTargets",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = ComicInk
            )
        }

        level.items.chunked(cols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
            ) {
                rowItems.forEach { item ->
                    val isFound = item.id in found
                    val shape = RoundedCornerShape(if (cols >= 5) 9.dp else 13.dp)
                    Box(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 1.dp, y = 1.5.dp)
                                .clip(shape)
                                .background(ComicInk)
                        )
                        Surface(
                            onClick = {
                                if (isFound) return@Surface
                                if (item.id in level.multiFindTargetIds) {
                                    found.add(item.id)
                                    if (found.size >= totalTargets) {
                                        onComplete(level.expectedOrderIds)
                                    }
                                } else {
                                    found.clear()
                                    onWrong()
                                }
                            },
                            shape = shape,
                            color = if (isFound) PopLime else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .border(1.8.dp, ComicInk, shape)
                                .testTag("multi_find_${item.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.graphicsLayer {
                                    rotationZ = item.rotationDeg
                                    scaleX = if (item.isMirrored) -1f else 1f
                                }
                            ) {
                                if (item.emoji.isNotBlank()) {
                                    Text(item.emoji, fontSize = 21.sp)
                                } else {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black,
                                            fontSize = if (item.label.length >= 3) 14.sp else 18.sp
                                        ),
                                        color = ComicInk,
                                        textAlign = TextAlign.Center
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
 * Deductive Mastermind / Pin-cracking padlock board.
 */
@Composable
private fun CipherCodeBoard(
    level: LevelDef,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val len = level.cipherLength.coerceIn(3, 5)
    var code by remember(level.number) { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Deductive clues box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF6F8FA))
                .border(2.2.dp, ComicInk, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            level.cipherClues.forEach { (digits, ruleText) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(PopYellow)
                            .border(1.6.dp, ComicInk, RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = digits,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = ComicInk
                        )
                    }
                    Text(
                        text = ruleText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = ComicInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Code display slots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(len) { idx ->
                val ch = code.getOrNull(idx)?.toString() ?: "•"
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (idx < code.length) PopLime else ComicWhite)
                        .border(2.5.dp, ComicInk, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ch,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = ComicInk
                    )
                }
            }
        }

        // Compact 2-row comic numeric keypad (digits 1..5 / 6..0) + Backspace & Open
        listOf(listOf("1", "2", "3", "4", "5"), listOf("6", "7", "8", "9", "0")).forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowDigits.forEach { d ->
                    Surface(
                        onClick = { if (code.length < len) code += d },
                        shape = RoundedCornerShape(11.dp),
                        color = ComicWhite,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(2.dp, ComicInk, RoundedCornerShape(11.dp))
                            .testTag("cipher_key_$d")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = d,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = ComicInk
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArcadeButton(
                text = "BORRAR",
                leadingEmoji = "⌫",
                onClick = { if (code.isNotEmpty()) code = code.dropLast(1) },
                enabled = code.isNotEmpty(),
                containerColor = ComicWhite,
                contentColor = ComicInk,
                height = 48.dp,
                modifier = Modifier.weight(0.9f),
                tag = "cipher_clear_button"
            )
            ArcadeButton(
                text = "ABRIR CLAVE",
                leadingEmoji = "🔓",
                onClick = {
                    val attempt = code
                    code = ""
                    onSubmit(attempt)
                },
                enabled = code.length == len,
                containerColor = PopLime,
                contentColor = ComicInk,
                height = 48.dp,
                modifier = Modifier.weight(1.3f),
                tag = "cipher_submit_button"
            )
        }
    }
}

/**
 * Exact subset sum balance board: select cards whose hidden/calculated values equal targetSumValue!
 */
@Composable
private fun ScaleSumBoard(
    level: LevelDef,
    onSubmit: (String) -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIds = remember(level.number) { mutableStateListOf<String>() }
    val currentSum = selectedIds.sumOf { level.scaleValues[it] ?: 0 }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PopYellow)
                .border(2.4.dp, ComicInk, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⚖️ Meta exacta: ${level.targetSumValue}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = ComicInk
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (currentSum == level.targetSumValue && selectedIds.isNotEmpty()) PopLime else ComicWhite)
                    .border(1.8.dp, ComicInk, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${selectedIds.size} selec.",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = ComicInk
                )
            }
        }

        level.items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { item ->
                    val picked = item.id in selectedIds
                    val shape = RoundedCornerShape(13.dp)
                    Surface(
                        onClick = {
                            if (picked) selectedIds.remove(item.id) else selectedIds.add(item.id)
                        },
                        shape = shape,
                        color = if (picked) PopLime else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .border(2.2.dp, ComicInk, shape)
                            .testTag("scale_item_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = ComicInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        ArcadeButton(
            text = "COMPROBAR BALANZA",
            leadingEmoji = "⚖️",
            onClick = {
                if (selectedIds.isNotEmpty() && currentSum == level.targetSumValue) {
                    onSubmit("BALANZA_OK")
                } else {
                    selectedIds.clear()
                    onWrong()
                }
            },
            enabled = selectedIds.isNotEmpty(),
            containerColor = PopLime,
            contentColor = ComicInk,
            height = 48.dp,
            modifier = Modifier.fillMaxWidth(),
            tag = "scale_submit_button"
        )
    }
}

/**
 * Coupled 3x3 Lights Out switch grid: tapping a tile toggles it + orthogonal neighbors.
 * Exceeding lightsMaxMoves shakes & resets to prevent brute-force tapping.
 */
@Composable
private fun LightsMatrixBoard(
    level: LevelDef,
    onSolved: () -> Unit,
    onWrong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridSize = level.lightsGridSize.coerceIn(3, 4)
    val totalCells = gridSize * gridSize
    val allLitMask = (1 shl totalCells) - 1
    var mask by remember(level.number) { mutableIntStateOf(level.lightsInitialMask and allLitMask) }
    var moves by remember(level.number) { mutableIntStateOf(0) }
    var solved by remember(level.number) { mutableStateOf(false) }

    fun toggleMask(current: Int, r: Int, c: Int): Int {
        var next = current
        val coords = listOf(r to c, r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
        for ((nr, nc) in coords) {
            if (nr in 0 until gridSize && nc in 0 until gridSize) {
                next = next xor (1 shl (nr * gridSize + nc))
            }
        }
        return next
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PopYellow)
                    .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Movimientos: $moves / ${level.lightsMaxMoves}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = ComicInk
                )
            }
            TextButton(
                onClick = {
                    mask = level.lightsInitialMask and allLitMask
                    moves = 0
                },
                enabled = moves > 0 && !solved,
                modifier = Modifier.testTag("lights_reset_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar luces", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reiniciar")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until gridSize) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until gridSize) {
                        val idx = r * gridSize + c
                        val isLit = (mask and (1 shl idx)) != 0
                        val shape = RoundedCornerShape(14.dp)
                        Surface(
                            onClick = {
                                if (solved) return@Surface
                                val nextMask = toggleMask(mask, r, c)
                                val nextMoves = moves + 1
                                if (nextMask == allLitMask) {
                                    mask = nextMask
                                    moves = nextMoves
                                    solved = true
                                    onSolved()
                                } else if (nextMoves >= level.lightsMaxMoves) {
                                    mask = level.lightsInitialMask and allLitMask
                                    moves = 0
                                    onWrong()
                                } else {
                                    mask = nextMask
                                    moves = nextMoves
                                }
                            },
                            shape = shape,
                            color = if (isLit) PopYellow else Color(0xFF283148),
                            modifier = Modifier
                                .size(62.dp)
                                .border(2.6.dp, ComicInk, shape)
                                .testTag("light_cell_${r}_$c")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isLit) "💡" else "•",
                                    fontSize = if (isLit) 26.sp else 22.sp,
                                    color = if (isLit) ComicInk else ComicWhite.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
