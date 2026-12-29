package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopMuted
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import kotlinx.coroutines.delay

/** Offered automatically every 15 solved levels for non-VIP players. */
@Composable
fun MilestoneAdOfferDialog(
    levelNumber: Int,
    rewardPoints: Int,
    onWatchVideo: () -> Unit,
    onOpenVip: () -> Unit,
    onSkipOffer: () -> Unit
) {
    Dialog(onDismissRequest = onSkipOffer) {
        ComicCard(
            fillColor = ComicWhite,
            shadowOffset = 6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("milestone_ad_offer_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(PopViolet)
                        .border(2.8.dp, ComicInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = "Video con recompensa",
                        tint = ComicWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PopYellow)
                        .border(2.2.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "¡META NIVEL $levelNumber!",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = ComicInk
                    )
                }

                Text(
                    text = "Mira un video completo para ganar +$rewardPoints focos/puntos y seguir avanzando.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = ComicInk,
                    textAlign = TextAlign.Center
                )

                ArcadeButton(
                    text = "VER VIDEO (+$rewardPoints)",
                    leadingEmoji = "🎬",
                    onClick = onWatchVideo,
                    containerColor = PopLime,
                    contentColor = ComicInk,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "milestone_watch_video_button"
                )

                ArcadeButton(
                    text = "QUITAR ANUNCIOS (VIP)",
                    leadingEmoji = "👑",
                    onClick = onOpenVip,
                    containerColor = PopYellow,
                    contentColor = ComicInk,
                    height = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "milestone_open_vip_button"
                )

                TextButton(
                    onClick = onSkipOffer,
                    modifier = Modifier.testTag("milestone_skip_ad_button")
                ) {
                    Text(
                        text = "Continuar sin recompensa",
                        color = PopMuted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

/**
 * Validated rewarded video ad modal.
 * Counts only active foreground seconds; closing early grants ZERO reward.
 * Ready to swap in Google AdMob RewardedAd SDK once an Ad Unit ID is configured.
 */
@Composable
fun RewardedVideoPlayerDialog(
    rewardPoints: Int,
    durationSeconds: Int = 15,
    onCompletedClaim: () -> Unit,
    onCancelledEarly: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val completed = elapsedSec >= durationSeconds
    val remaining = (durationSeconds - elapsedSec).coerceAtLeast(0)
    val progress = (elapsedSec.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isForeground = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isForeground
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isForeground, completed) {
        while (isForeground && !completed) {
            delay(1000L)
            elapsedSec += 1
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ad_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    val adSlides = listOf(
        "🧠 Entrena tu mente cada día",
        "👑 Con VIP juegas sin anuncios",
        "💡 Tus focos nunca caducan",
        "🎁 Regalos dobles y más misiones"
    )
    val activeSlide = adSlides[(elapsedSec / 4) % adSlides.size]

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        ComicCard(
            fillColor = ComicWhite,
            shadowOffset = 6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rewarded_video_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (completed) PopLime else PopPink)
                            .border(1.8.dp, ComicInk, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (completed) "VALIDADO ✓" else "ANUNCIO · ${remaining}s",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = if (completed) ComicInk else ComicWhite
                        )
                    }
                    IconButton(
                        onClick = {
                            if (completed) onCompletedClaim() else onCancelledEarly()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_video_ad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (completed) "Reclamar y cerrar" else "Cerrar sin recompensa",
                            tint = ComicInk
                        )
                    }
                }

                // Animated video frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF6A11CB),
                                    Color(0xFF2575FC),
                                    PopPink
                                )
                            )
                        )
                        .border(2.6.dp, ComicInk, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                                .clip(CircleShape)
                                .background(if (completed) PopLime else PopYellow)
                                .border(2.6.dp, ComicInk, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ComicInk,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = if (completed) "¡Video completado!" else activeSlide,
                            color = ComicWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Vista previa de anuncio (conecta tu ID de AdMob para anuncios reales)",
                            color = ComicWhite.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.5.dp, ComicInk, RoundedCornerShape(6.dp)),
                    color = if (completed) PopLime else PopOrange,
                    trackColor = Color(0xFFECEFF1)
                )

                Text(
                    text = if (completed) {
                        "¡Listo! Ya puedes canjear tus +$rewardPoints focos."
                    } else if (!isForeground) {
                        "Pausado: vuelve a la app para terminar de ver el video."
                    } else {
                        "Mira el video hasta el final (${remaining}s) para validar tus +$rewardPoints focos."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = ComicInk,
                    textAlign = TextAlign.Center
                )

                ArcadeButton(
                    text = if (completed) "¡RECLAMAR +$rewardPoints FOCOS!" else "ESPERA ${remaining}s…",
                    leadingEmoji = if (completed) "💡" else "⏳",
                    onClick = onCompletedClaim,
                    enabled = completed,
                    containerColor = PopLime,
                    contentColor = ComicInk,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "claim_video_reward_button"
                )
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
