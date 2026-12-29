package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.CountryCurrency
import com.example.data.CurrencyCatalog
import com.example.data.GameEconomy
import com.example.ui.components.ArcadeButton
import com.example.ui.components.ComicCard
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopMuted
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopViolet
import com.example.ui.theme.PopYellow
import java.util.Locale

private data class VipPerk(val emoji: String, val title: String, val detail: String)

private val vipPerks = listOf(
    VipPerk("🚫", "Adiós anuncios automáticos", "Sin avisos cada 15 niveles para jugar de corrido."),
    VipPerk("💡", "Pistas y saltos más baratos", "Pista a 6 focos (antes 10) y Saltar a 15 (antes 25)."),
    VipPerk("🎁", "Regalos y premios x2", "Racha diaria, cofres cada 25 niveles y premios por lote al doble."),
    VipPerk("🎬", "Videos voluntarios x2", "Si decides ver un video, ganas +50 focos en vez de +25."),
    VipPerk("📋", "Más misiones diarias", "6 misiones cada día con recompensas duplicadas (hasta 130 pts/día)."),
    VipPerk("✨", "Diseño VIP animado", "Marco dorado en movimiento y corona brillante en tus niveles.")
)

@Composable
fun VipSubscriptionScreen(
    isVip: Boolean,
    savedCountryCode: String,
    localizedPlayPrice: String? = null,
    billingNote: String = "",
    onSelectCountry: (String) -> Unit,
    onToggleVipPreview: (Boolean) -> Unit,
    onSubscribeWithPlay: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val selectedCurrency: CountryCurrency = remember(savedCountryCode) {
        if (savedCountryCode.isNotBlank()) CurrencyCatalog.byCountryCode(savedCountryCode)
        else CurrencyCatalog.detectDefault()
    }
    var showCountryPicker by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "vip_shimmer")
    val crownTilt by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "crown_tilt"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ComicWhite)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(12.dp))
                        .testTag("vip_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = ComicInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UNO MÁS VIP",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = ComicWhite
                    )
                    Text(
                        text = "Más retos, más premios y sin interrupciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicWhite.copy(alpha = 0.92f)
                    )
                }
            }

            // Animated Gold/Violet Hero Price Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = glowPulse; scaleY = glowPulse }
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFD60A), Color(0xFFFF7A00), PopPink, PopViolet)
                        )
                    )
                    .border(3.2.dp, ComicInk, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .graphicsLayer { rotationZ = crownTilt }
                            .clip(CircleShape)
                            .background(PopYellow)
                            .border(2.8.dp, ComicInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Corona VIP",
                            tint = ComicInk,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = if (isVip) "¡TU PLAN VIP ESTÁ ACTIVO!" else "DESBLOQUEA TODO EL PODER",
                        color = ComicWhite,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )

                    // Converted local price pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(ComicWhite)
                            .border(2.6.dp, ComicInk, RoundedCornerShape(16.dp))
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = localizedPlayPrice?.let { "$it / mes" }
                                    ?: "${selectedCurrency.formatLocalPrice(GameEconomy.VIP_MONTHLY_USD)} / mes",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = ComicInk
                            )
                            Text(
                                text = if (localizedPlayPrice != null) {
                                    "Precio oficial de Google Play Store"
                                } else {
                                    "${selectedCurrency.flagEmoji} ${selectedCurrency.countryName} · Ref. $${String.format(Locale.US, "%.2f", GameEconomy.VIP_MONTHLY_USD)} USD"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PopMuted
                            )
                        }
                    }

                    // Country selector chip
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ComicWhite.copy(alpha = 0.94f))
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                            .clickable { showCountryPicker = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("vip_country_selector"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "Cambiar país y moneda",
                            tint = ComicInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Cambiar país / moneda (${selectedCurrency.currencyCode})",
                            color = ComicInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Benefits list
            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Todos tus beneficios VIP:",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = ComicInk
                    )
                    vipPerks.forEach { perk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(PopYellow.copy(alpha = 0.16f))
                                .border(1.6.dp, ComicInk.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = perk.emoji, fontSize = 22.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = perk.title,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = ComicInk
                                )
                                Text(
                                    text = perk.detail,
                                    fontSize = 11.sp,
                                    color = PopMuted
                                )
                            }
                        }
                    }
                }
            }

            // Real Google Play Billing CTA
            ArcadeButton(
                text = localizedPlayPrice?.let { "SUSCRIBIRME ($it/mes)" }
                    ?: "SUSCRIBIRME CON GOOGLE PLAY",
                leadingEmoji = "💳",
                onClick = onSubscribeWithPlay,
                containerColor = PopYellow,
                contentColor = ComicInk,
                modifier = Modifier.fillMaxWidth(),
                tag = "vip_play_subscribe_button"
            )

            // Preview demo toggle (kept active for testing outside Play Store)
            ArcadeButton(
                text = if (isVip) "DESACTIVAR PRUEBA VIP" else "PROBAR VIP GRATIS (DEMO)",
                leadingEmoji = if (isVip) "✓" else "👑",
                onClick = { onToggleVipPreview(!isVip) },
                containerColor = if (isVip) ComicWhite else PopLime,
                contentColor = ComicInk,
                modifier = Modifier.fillMaxWidth(),
                tag = "vip_toggle_button"
            )

            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = billingNote.ifBlank {
                            "Modo prueba activo: puedes probar todos los beneficios VIP gratis. El cobro mensual real (${selectedCurrency.formatLocalPrice()}, ref. $4.20 USD) se activa al publicar en Google Play Store."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PopMuted,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Ver política de privacidad y términos",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = PopViolet,
                        modifier = Modifier
                            .clickable { onOpenPrivacy() }
                            .padding(vertical = 6.dp, horizontal = 10.dp)
                            .testTag("vip_open_privacy_link")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }

    if (showCountryPicker) {
        AlertDialog(
            onDismissRequest = { showCountryPicker = false },
            containerColor = ComicWhite,
            title = {
                Text(
                    text = "Elige tu país / moneda",
                    fontWeight = FontWeight.Black,
                    color = ComicInk
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(CurrencyCatalog.supported, key = { it.countryCode }) { item ->
                        val active = item.countryCode == selectedCurrency.countryCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) PopYellow else PopOrange.copy(alpha = 0.08f))
                                .border(1.8.dp, ComicInk, RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectCountry(item.countryCode)
                                    showCountryPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.flagEmoji} ${item.countryName}",
                                fontWeight = FontWeight.Bold,
                                color = ComicInk,
                                fontSize = 13.sp
                            )
                            Text(
                                text = item.formatLocalPrice(GameEconomy.VIP_MONTHLY_USD),
                                fontWeight = FontWeight.Black,
                                color = ComicInk,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                ArcadeButton(
                    text = "CERRAR",
                    onClick = { showCountryPicker = false },
                    containerColor = PopYellow,
                    contentColor = ComicInk,
                    tag = "close_country_picker_button"
                )
            }
        )
    }
}
