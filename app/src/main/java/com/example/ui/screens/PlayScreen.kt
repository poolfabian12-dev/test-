package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.GameEconomy
import com.example.data.MascotMood
import com.example.data.RewardSummary
import com.example.ui.components.ArcadeButton
import com.example.ui.components.ComicCard
import com.example.ui.components.InteractivePromptText
import com.example.ui.components.MascotBar
import com.example.ui.components.MascotPipo
import com.example.ui.components.PlayActionStrip
import com.example.ui.components.PuzzleBoard
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import com.example.ui.theme.PopYellowLight
import com.example.viewmodel.UnoMasUiState
import kotlin.math.roundToInt

@Composable
fun PlayScreen(
    state: UnoMasUiState,
    onSubmitText: (String) -> Unit,
    onSelectChoice: (Int) -> Unit,
    onTapItem: (String) -> Unit,
    onLongPressComplete: () -> Unit,
    onOrderComplete: (List<String>) -> Unit,
    onMemoryNote: (Int) -> Unit,
    onWrongInteraction: () -> Unit,
    onBuyLupaHint: () -> Unit,
    onDismissHint: () -> Unit,
    onRequestSkip: () -> Unit,
    onContinueWin: () -> Unit,
    onOpenAccount: () -> Unit = {},
    onDismissLinkBanner: () -> Unit = {},
    claimableTasksCount: Int = 0,
    onOpenMissions: () -> Unit = {},
    onWatchVideo: () -> Unit = {},
    onOpenVip: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(state.shakeTrigger) {
        if (state.shakeTrigger > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-26f, 24f, -18f, 15f, -8f, 4f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(42))
            }
        }
    }

    val level = state.currentLevel
    val isVip = state.progress.isVip
    val lupaUnlocked = level.number in state.progress.softHintsUnlocked
    val hintCost = GameEconomy.hintCostFor(isVip)
    val skipCost = GameEconomy.skipCostFor(isVip)
    val videoReward = GameEconomy.videoRewardFor(isVip)
    val batchReward = GameEconomy.batchRewardFor(isVip)
    val batchTarget = GameEconomy.questionsPerRewardFor(level.number)
    val batchCount = state.progress.batchProgress.coerceIn(0, batchTarget - 1)

    val vipTransition = rememberInfiniteTransition(label = "vip_card_fx")
    val vipGlowAlpha by vipTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "vip_glow_alpha"
    )
    val vipCrownTilt by vipTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Reverse),
        label = "vip_crown_tilt"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
        ) {
            // Scrollable level region taking ALL remaining height above the pinned bottom bar
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val minCardContentHeight = (maxHeight - 192.dp).coerceAtLeast(210.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                // Progressive reward progress strip (5/7/9/10 = +5 pts, VIP x2!)
                BatchProgressBanner(
                    completedInBatch = batchCount,
                    target = batchTarget,
                    reward = batchReward,
                    isVip = isVip
                )

                // Subtle dismissible nudge to link account after playing a couple of levels
                if (state.signedInUid == null &&
                    state.progress.highestUnlockedLevel >= 3 &&
                    !state.accountPrefs.linkBannerDismissed
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PopYellowLight)
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                            .clickable { onOpenAccount() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("guest_link_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "☁️ Vincula tu cuenta para no perder tu nivel ${state.progress.currentLevel}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ComicInk,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "✕",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = ComicInk,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable { onDismissLinkBanner() }
                                .testTag("dismiss_link_banner")
                        )
                    }
                }

                // Mascot reaction bubble
                MascotBar(
                    mood = state.mascotMood,
                    message = state.mascotMessage,
                    isBoss = level.isBoss
                )

                // Animated main comic sticker level card
                AnimatedContent(
                    targetState = level,
                    transitionSpec = {
                        (slideInHorizontally(tween(240)) { it / 2 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(180)) { -it / 2 } + fadeOut(tween(130)))
                    },
                    label = "level_card_transition"
                ) { lv ->
                    var cardRootPos by remember(lv.number) { mutableStateOf(Offset.Zero) }
                    var sceneDropBounds by remember(lv.number) { mutableStateOf<Rect?>(null) }
                    var dragOriginBounds by remember(lv.number) { mutableStateOf<Rect?>(null) }
                    var dragWordText by remember(lv.number) { mutableStateOf("") }
                    var dragDelta by remember(lv.number) { mutableStateOf(Offset.Zero) }
                    var isDraggingPromptWord by remember(lv.number) { mutableStateOf(false) }
                    var promptWordDroppedCount by remember(lv.number) { mutableIntStateOf(0) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { cardRootPos = it.positionInRoot() }
                    ) {
                        ComicCard(
                            fillColor = if (isVip) Color(0xFFFFFDF4) else MaterialTheme.colorScheme.surface,
                            shadowOffset = 6.dp,
                            cornerRadius = 22.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                                .then(
                                    if (isVip) {
                                        Modifier.border(
                                            width = 3.5.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    PopYellow.copy(alpha = vipGlowAlpha),
                                                    PopOrange,
                                                    PopPink.copy(alpha = vipGlowAlpha),
                                                    PopViolet
                                                )
                                            ),
                                            shape = RoundedCornerShape(22.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Comic header ribbon with tilted category sticker (animated gradient for VIP)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            brush = when {
                                                isVip -> Brush.horizontalGradient(
                                                    listOf(
                                                        PopYellow.copy(alpha = vipGlowAlpha),
                                                        PopOrange,
                                                        PopPink
                                                    )
                                                )
                                                lv.isBoss -> Brush.horizontalGradient(listOf(PopViolet, PopViolet))
                                                else -> Brush.horizontalGradient(listOf(PopPink, PopPink))
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .graphicsLayer { rotationZ = -2f }
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(PopYellow)
                                                .border(2.2.dp, ComicInk, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (lv.isBoss) "👑 JEFE #${lv.number}" else "NIVEL ${lv.number}",
                                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                                                color = ComicInk
                                            )
                                        }
                                        if (isVip) {
                                            Box(
                                                modifier = Modifier
                                                    .graphicsLayer { rotationZ = vipCrownTilt }
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(ComicInk)
                                                    .clickable { onOpenVip() }
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    .testTag("vip_level_badge")
                                            ) {
                                                Text(
                                                    text = "👑 VIP",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = PopYellow
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .graphicsLayer { rotationZ = 2f }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ComicWhite)
                                            .border(2.2.dp, ComicInk, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "${lv.category.emoji} ${lv.category.labelEs}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ComicInk
                                        )
                                    }
                                }
                                // Crisp black ink divider line under header
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(ComicInk)
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = minCardContentHeight)
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
                                ) {
                                    if (lv.isChestMilestone) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(PopYellowLight)
                                                .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "🎁 ¡Cofre especial al superar!",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ComicInk
                                            )
                                        }
                                    }

                                    InteractivePromptText(
                                        level = lv,
                                        onSecretWordTap = { onTapItem("prompt_secret") },
                                        onPromptWordDragStart = { rect, text ->
                                            dragOriginBounds = rect
                                            dragWordText = text
                                            dragDelta = Offset.Zero
                                            isDraggingPromptWord = true
                                        },
                                        onPromptWordDrag = { delta ->
                                            dragDelta = delta
                                        },
                                        onPromptWordDragEnd = { finalDelta ->
                                            val origin = dragOriginBounds
                                            val drop = sceneDropBounds
                                            if (isDraggingPromptWord && origin != null && drop != null) {
                                                val droppedCenter = origin.center + finalDelta
                                                if (drop.inflate(44f).contains(droppedCenter)) {
                                                    promptWordDroppedCount++
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onTapItem(lv.targetId.ifBlank { "scene_solved" })
                                                }
                                            }
                                            isDraggingPromptWord = false
                                            dragDelta = Offset.Zero
                                        }
                                    )

                                    if (lv.subPrompt.isNotBlank()) {
                                        Text(
                                            text = lv.subPrompt,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    if (lv.visualBadge.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (lv.isBoss) PopViolet.copy(alpha = 0.14f) else PopYellowLight)
                                                .border(2.4.dp, ComicInk, RoundedCornerShape(14.dp))
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = lv.visualBadge,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontSize = 21.sp,
                                                    lineHeight = 30.sp
                                                ),
                                                color = ComicInk,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        PuzzleBoard(
                                            level = lv,
                                            onSubmitText = onSubmitText,
                                            onSelectChoice = onSelectChoice,
                                            onTapItem = onTapItem,
                                            onLongPressComplete = onLongPressComplete,
                                            onOrderComplete = onOrderComplete,
                                            onMemoryNote = onMemoryNote,
                                            onWrongInteraction = onWrongInteraction,
                                            onSceneDropBoundsChanged = { sceneDropBounds = it },
                                            promptWordDroppedCount = promptWordDroppedCount
                                        )
                                    }
                                }
                            }
                        }

                        // Floating draggable prompt word sticker hovering freely over the entire card
                        val origin = dragOriginBounds
                        if (isDraggingPromptWord && origin != null) {
                            val relX = (origin.left - cardRootPos.x + dragDelta.x).roundToInt()
                            val relY = (origin.top - cardRootPos.y + dragDelta.y).roundToInt()
                            Box(
                                modifier = Modifier
                                    .zIndex(50f)
                                    .offset { IntOffset(relX, relY) }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PopYellow)
                                    .border(2.4.dp, ComicInk, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = dragWordText,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = ComicInk
                                )
                            }
                        }
                    }
                }
            }
            }

            // ALWAYS pinned at the bottom: 4-button comic strip (Pista, Misiones, Video +25/+50, Pasar) + chest counter
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayActionStrip(
                    hintCost = hintCost,
                    hintUnlocked = lupaUnlocked,
                    skipCost = skipCost,
                    videoReward = videoReward,
                    claimableTasksCount = claimableTasksCount,
                    onHintClick = onBuyLupaHint,
                    onMissionsClick = onOpenMissions,
                    onWatchVideoClick = onWatchVideo,
                    onSkipClick = onRequestSkip
                )

                val nextChest = ((level.number - 1) / 25 + 1) * 25
                val left = (nextChest - level.number).coerceAtLeast(0)
                Text(
                    text = if (isVip) {
                        "🎁 Cofre x2 en nivel $nextChest (faltan $left) · 👑 VIP"
                    } else {
                        "🎁 Próximo cofre: nivel $nextChest (faltan $left)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (state.showHintDialog) {
        HintDialog(
            levelNumber = level.number,
            hintText = level.hint,
            onDismiss = onDismissHint
        )
    }

    state.rewardSummary?.let { summary ->
        LevelClearedDialog(
            summary = summary,
            batchReward = batchReward,
            onContinue = onContinueWin
        )
    }
}

@Composable
private fun HintDialog(
    levelNumber: Int,
    hintText: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ComicCard(
            fillColor = PopYellowLight,
            shadowOffset = 6.dp,
            cornerRadius = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hint_popup_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PopYellow)
                        .border(2.8.dp, ComicInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = "Pista",
                        tint = ComicInk,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -2f }
                        .clip(RoundedCornerShape(10.dp))
                        .background(PopYellow)
                        .border(2.2.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "PISTA · NIVEL $levelNumber",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ComicInk
                    )
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp
                    ),
                    color = ComicInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Ya está desbloqueada: puedes verla gratis las veces que quieras.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                ArcadeButton(
                    text = "ENTENDIDO",
                    leadingEmoji = "👍",
                    onClick = onDismiss,
                    containerColor = PopLime,
                    height = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "close_hint_dialog_button"
                )
            }
        }
    }
}

@Composable
private fun BatchProgressBanner(
    completedInBatch: Int,
    target: Int,
    reward: Int,
    isVip: Boolean = false
) {
    val dotSize = when {
        target >= 10 -> 14.dp
        target >= 9 -> 15.dp
        target >= 7 -> 17.dp
        else -> 20.dp
    }
    val dotGap = if (target >= 9) 3.dp else 5.dp
    ComicCard(
        fillColor = if (isVip) PopOrange else PopYellow,
        shadowOffset = 4.dp,
        cornerRadius = 16.dp,
        borderWidth = 2.6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(dotGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(target) { idx ->
                    val filled = idx < completedInBatch
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(if (filled) PopLime else ComicWhite)
                            .border(2.dp, ComicInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (filled) {
                            Text(
                                "✓",
                                fontSize = if (target >= 9) 8.sp else 10.sp,
                                color = ComicInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            Text(
                text = "$completedInBatch/$target → +$reward ${if (isVip) "👑" else "⭐"}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = ComicInk
            )
        }
    }
}

@Composable
private fun LevelClearedDialog(
    summary: RewardSummary,
    batchReward: Int = GameEconomy.BATCH_WIN_REWARD,
    onContinue: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        ComicCard(
            fillColor = MaterialTheme.colorScheme.surface,
            shadowOffset = 6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MascotPipo(
                    mood = MascotMood.HAPPY,
                    showCrown = summary.isBoss,
                    size = 76.dp
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -2f }
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (summary.isBoss) PopViolet else PopLime)
                        .border(2.5.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (summary.isBoss) "¡JEFE VENCIDO!" else "¡CORRECTO!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (summary.isBoss) ComicWhite else ComicInk
                    )
                }

                // Batch reward indicator
                if (summary.batchRewardEarned > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(PopYellow)
                            .border(2.5.dp, ComicInk, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🎉 ¡${summary.batchTarget}/${summary.batchTarget}! +${summary.batchRewardEarned} PUNTOS",
                            style = MaterialTheme.typography.titleLarge,
                            color = ComicInk
                        )
                    }
                } else if (!summary.alreadySolved) {
                    Text(
                        text = "Progreso de premio: ${summary.batchCurrent}/${summary.batchTarget} para +$batchReward ⭐",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Explanation box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PopYellowLight)
                        .border(2.2.dp, ComicInk, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text("EXPLICACIÓN:", style = MaterialTheme.typography.labelLarge, color = ComicInk)
                        Spacer(Modifier.height(3.dp))
                        Text(summary.explanation, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = ComicInk)
                    }
                }

                if (summary.newlyUnlockedAchievements.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PopPink.copy(alpha = 0.16f))
                            .border(2.dp, ComicInk, RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("🏅 ¡NUEVO LOGRO!", style = MaterialTheme.typography.labelLarge, color = ComicInk)
                        summary.newlyUnlockedAchievements.forEach { ach ->
                            Text(
                                "${ach.emoji} ${ach.title} (+${ach.reward} pts)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = ComicInk
                            )
                        }
                    }
                }

                ArcadeButton(
                    text = if (summary.triggersChestLevel != null) "¡ABRIR COFRE!" else "SIGUIENTE",
                    leadingEmoji = if (summary.triggersChestLevel != null) "🎁" else "⚡",
                    onClick = onContinue,
                    containerColor = if (summary.isBoss) PopViolet else PopLime,
                    contentColor = if (summary.isBoss) ComicWhite else ComicInk,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "next_level_button"
                )
            }
        }
    }
}

@Composable
fun SkipConfirmDialog(
    currentPoints: Int,
    skipCost: Int = GameEconomy.SKIP_COST,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Pasar este nivel?") },
        text = {
            Text(
                "Se descontarán $skipCost puntos (te quedarían ${currentPoints - skipCost}) y avanzarás al siguiente."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = PopPink, contentColor = ComicWhite),
                modifier = Modifier.testTag("confirm_skip_button")
            ) {
                Text("Sí, pagar $skipCost")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun NoPointsDialog(
    videoReward: Int = GameEconomy.VIDEO_AD_REWARD,
    isVip: Boolean = false,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Te faltan puntos 😅") },
        text = {
            Text(
                if (isVip) {
                    "¡Nunca quedas en negativo! Mira el botón de video morado para ganar +$videoReward focos, completa tus 6 misiones diarias x2 o sigue avanzando en el nivel."
                } else {
                    "¡Nunca quedas en negativo! Toca el ícono morado de video para ganar +$videoReward focos, abre la caja de misiones diarias o pásate a VIP para pistas y saltos más baratos."
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("¡Entendido!") }
        }
    )
}
