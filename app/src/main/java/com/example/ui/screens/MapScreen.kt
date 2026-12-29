package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameEconomy
import com.example.data.GameProgress
import com.example.ui.components.ComicCard
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow

@Composable
fun MapScreen(
    progress: GameProgress,
    onSelectLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val blockSize = 50
    val defaultBlock = ((progress.highestUnlockedLevel - 1) / blockSize).coerceAtLeast(0)
    var selectedBlock by remember(defaultBlock) { mutableIntStateOf(defaultBlock) }
    val blockStart = selectedBlock * blockSize + 1
    val blockEnd = (blockStart + blockSize - 1).coerceAtMost(GameEconomy.TOTAL_DISPLAY_LEVELS)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_banner)
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ComicCard(
                shadowOffset = 5.dp,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.2f)
                ) {
                    AsyncImage(
                        model = R.drawable.img_home_banner,
                        contentDescription = "Mapa de Uno Más",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ComicInk.copy(alpha = 0.80f), ComicInk.copy(alpha = 0.12f))
                                )
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .graphicsLayer { rotationZ = -2f }
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PopYellow)
                                    .border(2.dp, ComicInk, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("MAPA +2000 NIVELES", style = MaterialTheme.typography.titleLarge, color = ComicInk)
                            }
                            Text(
                                text = "Nivel máximo: ${progress.highestUnlockedLevel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ComicWhite
                            )
                            Text(
                                text = "👑 Jefe c/10  ·  🎁 Cofre c/25",
                                style = MaterialTheme.typography.labelMedium,
                                color = PopYellow
                            )
                        }
                    }
                }
            }

            val maxBlockShown = ((progress.highestUnlockedLevel - 1) / blockSize + 3)
                .coerceAtLeast(5)
                .coerceAtMost(GameEconomy.TOTAL_DISPLAY_LEVELS / blockSize - 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (b in 0..maxBlockShown) {
                    val s = b * blockSize + 1
                    val e = (s + blockSize - 1).coerceAtMost(GameEconomy.TOTAL_DISPLAY_LEVELS)
                    val active = b == selectedBlock
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) PopYellow else ComicWhite)
                            .border(2.4.dp, ComicInk, RoundedCornerShape(12.dp))
                            .clickable { selectedBlock = b }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("map_block_$b")
                    ) {
                        Text("$s–$e", style = MaterialTheme.typography.labelLarge, color = ComicInk)
                    }
                }
            }

            val levels = (blockStart..blockEnd).toList()
            levels.chunked(5).forEachIndexed { rowIdx, rowLevels ->
                val displayRow = if (rowIdx % 2 == 1) rowLevels.reversed() else rowLevels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    displayRow.forEach { num ->
                        LevelNode(
                            number = num,
                            isSolved = num in progress.solvedLevels,
                            isSkipped = num in progress.skippedLevels,
                            isUnlocked = num <= progress.highestUnlockedLevel,
                            isCurrent = num == progress.currentLevel,
                            isBoss = num % 10 == 0,
                            isChest = num % 25 == 0,
                            chestClaimed = num in progress.claimedChests,
                            onClick = { onSelectLevel(num) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun LevelNode(
    number: Int,
    isSolved: Boolean,
    isSkipped: Boolean,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    isBoss: Boolean,
    isChest: Boolean,
    chestClaimed: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        isCurrent -> PopPink
        isBoss && isUnlocked -> PopViolet
        isChest && isUnlocked && !chestClaimed -> PopYellow
        isSolved -> PopLime
        isSkipped -> Color(0xFFCBB2FE)
        isUnlocked -> ComicWhite
        else -> Color(0xFFD6E4F0)
    }
    val ink = when {
        isCurrent || (isBoss && isUnlocked) -> ComicWhite
        !isUnlocked -> Color(0xFF475569)
        else -> ComicInk
    }

    Box(modifier = Modifier.size(58.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.5.dp, y = 3.dp)
                .clip(CircleShape)
                .background(ComicInk)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bg)
                .border(width = if (isCurrent) 3.2.dp else 2.5.dp, color = ComicInk, shape = CircleShape)
                .clickable(onClick = onClick)
                .testTag("map_level_$number"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    !isUnlocked -> Text("🔒", fontSize = 13.sp)
                    isChest && !chestClaimed -> Text("🎁", fontSize = 12.sp)
                    isBoss -> Text("👑", fontSize = 11.sp)
                    isSolved -> Text("✓", fontSize = 11.sp, color = ComicInk, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = if (number >= 1000) 10.sp else 13.sp),
                    color = ink
                )
            }
        }
    }
}
