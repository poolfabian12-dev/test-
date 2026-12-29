package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AchievementsCatalog
import com.example.data.DailyTask
import com.example.data.GameEconomy
import com.example.data.GameProgress
import com.example.data.MascotMood
import com.example.ui.components.ArcadeButton
import com.example.ui.components.ComicCard
import com.example.ui.components.MascotPipo
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import com.example.ui.theme.PopYellowLight
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun TasksScreen(
    progress: GameProgress,
    onClaimTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var countdown by remember { mutableStateOf(timeUntilMidnight()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            countdown = timeUntilMidnight()
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Streak comic banner
            ComicCard(
                fillColor = PopYellow,
                shadowOffset = 5.dp,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "🔥 RACHA: ${progress.streakDays} ${if (progress.streakDays == 1) "DÍA" else "DÍAS"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ComicInk
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (day in 1..7) {
                            val active = day <= ((progress.streakDays - 1) % 7 + 1)
                            val reward = GameEconomy.streakRewardFor(day, progress.isVip)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) PopLime else ComicWhite)
                                    .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text("D$day", style = MaterialTheme.typography.labelMedium, color = ComicInk)
                                Text("+$reward", style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = ComicInk)
                            }
                        }
                    }
                }
            }

            // Daily tasks header (4 standard, 6 for VIP)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -1.5f }
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (progress.isVip) PopViolet else PopPink)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (progress.isVip) {
                            "👑 ${progress.dailyTasks.size} TAREAS VIP x2"
                        } else {
                            "📋 ${progress.dailyTasks.size} TAREAS DE HOY"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = ComicWhite
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ComicWhite)
                        .border(2.2.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("⏳ $countdown", style = MaterialTheme.typography.labelMedium, color = ComicInk)
                }
            }

            progress.dailyTasks.forEachIndexed { idx, task ->
                val tierLabel = when (idx) {
                    0 -> "FÁCIL"
                    1, 2 -> "MEDIA"
                    3 -> "DIFÍCIL"
                    else -> "VIP x2"
                }
                val tierColor = when (idx) {
                    0 -> PopLime
                    1, 2 -> PopYellow
                    3 -> PopOrange
                    else -> PopViolet
                }
                DailyTaskCard(
                    task = task,
                    tierLabel = tierLabel,
                    tierColor = tierColor,
                    onClaim = { onClaimTask(task.id) }
                )
            }

            // Stats card
            ComicCard(
                fillColor = MaterialTheme.colorScheme.surface,
                shadowOffset = 4.dp,
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStat("🧩", progress.solvedLevels.size.toString(), "Resueltos")
                    MiniStat("🎯", progress.totalFirstTryWins.toString(), "1er tiro")
                    MiniStat("👑", progress.totalBossWins.toString(), "Jefes")
                    MiniStat("🎁", progress.claimedChests.size.toString(), "Cofres")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun DailyTaskCard(
    task: DailyTask,
    tierLabel: String,
    tierColor: Color,
    onClaim: () -> Unit
) {
    val rawRatio = (task.progress.toFloat() / task.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(targetValue = rawRatio, animationSpec = tween(420), label = "task_prog")

    ComicCard(
        fillColor = if (task.claimed) PopLime.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp,
        cornerRadius = 18.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tierColor)
                            .border(1.8.dp, ComicInk, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(tierLabel, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = ComicInk)
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PopYellow)
                        .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text("+${task.reward}", style = MaterialTheme.typography.labelLarge, color = ComicInk)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .border(2.dp, ComicInk, CircleShape)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedRatio },
                        color = if (task.isComplete) PopLime else PopPink,
                        trackColor = ComicWhite,
                        strokeCap = StrokeCap.Butt,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "${task.progress}/${task.target}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (task.isComplete && !task.claimed) {
                ArcadeButton(
                    text = "RECLAMAR +${task.reward} PTS",
                    leadingEmoji = "🎉",
                    onClick = onClaim,
                    containerColor = PopLime,
                    height = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "claim_task_${task.id}"
                )
            } else if (task.claimed) {
                Text("✓ COBRADA", style = MaterialTheme.typography.labelLarge, color = ComicInk)
            }
        }
    }
}

@Composable
private fun MiniStat(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 20.sp)
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun AchievementsScreen(
    progress: GameProgress,
    modifier: Modifier = Modifier
) {
    val unlockedCount = progress.unlockedAchievements.size
    val totalCount = AchievementsCatalog.all.size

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ComicCard(
                fillColor = PopViolet,
                shadowOffset = 5.dp,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("🏅 LOGROS", style = MaterialTheme.typography.headlineMedium, color = ComicWhite)
                    Text("$unlockedCount de $totalCount conseguidos", style = MaterialTheme.typography.titleMedium, color = PopYellow)
                }
            }

            AchievementsCatalog.all.forEach { ach ->
                val earned = ach.id in progress.unlockedAchievements
                ComicCard(
                    fillColor = if (earned) PopYellowLight else MaterialTheme.colorScheme.surface,
                    shadowOffset = 4.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (earned) PopYellow else Color(0xFFE2E8F0))
                                .border(2.4.dp, ComicInk, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (earned) ach.emoji else "🔒", fontSize = 24.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                ach.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ComicInk
                            )
                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (earned) PopLime else ComicWhite)
                                .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (earned) "✓" else "+${ach.reward}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ComicInk
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
fun StreakWelcomeDialog(
    streakDays: Int,
    rewardPoints: Int,
    onClaim: () -> Unit
) {
    Dialog(onDismissRequest = onClaim) {
        ComicCard(
            fillColor = MaterialTheme.colorScheme.surface,
            shadowOffset = 6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MascotPipo(mood = MascotMood.HAPPY, size = 80.dp)
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -2f }
                        .clip(RoundedCornerShape(10.dp))
                        .background(PopPink)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text("¡RACHA DIARIA!", style = MaterialTheme.typography.headlineMedium, color = ComicWhite)
                }
                Text(
                    text = "$streakDays ${if (streakDays == 1) "día seguido" else "días seguidos"} 🔥",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PopYellow)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(12.dp))
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text("+$rewardPoints PUNTOS", style = MaterialTheme.typography.titleLarge, color = ComicInk)
                }
                Spacer(Modifier.height(4.dp))
                ArcadeButton(
                    text = "¡RECLAMAR!",
                    leadingEmoji = "🎁",
                    onClick = onClaim,
                    containerColor = PopLime,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "claim_streak_button"
                )
            }
        }
    }
}

private fun timeUntilMidnight(): String {
    val now = Calendar.getInstance()
    val midnight = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }
    val diffMs = (midnight.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
    val hours = diffMs / (1000 * 60 * 60)
    val mins = (diffMs / (1000 * 60)) % 60
    return String.format(Locale.US, "%dh %02dm", hours, mins)
}
