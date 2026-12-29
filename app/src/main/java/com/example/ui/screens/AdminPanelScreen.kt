package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.firebase.AuthProviderOption
import com.example.firebase.NotificationChannelOption
import com.example.firebase.PlayerProfile
import com.example.firebase.formatPlayDurationEs
import com.example.firebase.formatRelativeTimeEs
import com.example.ui.components.ComicCard
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopMuted
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopYellow
import java.util.concurrent.TimeUnit

sealed interface AdminPlayersState {
    data object Loading : AdminPlayersState
    data class Success(val players: List<PlayerProfile>) : AdminPlayersState
    data class Error(val message: String) : AdminPlayersState
}

@Composable
fun AdminPanelScreen(
    adminState: AdminPlayersState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    usingTestAds: Boolean = true,
    billingProductLoaded: Boolean = false,
    vipProductId: String = "uno_mas_vip_monthly"
) {
    BackHandler { onBack() }

    var searchQuery by remember { mutableStateOf("") }
    var showChecklist by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ComicWhite)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(12.dp))
                        .testTag("admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver a cuenta",
                        tint = ComicInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PANEL ADMIN",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = ComicWhite
                    )
                    Text(
                        text = "Jugadores, acceso, nivel y última actividad",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicWhite.copy(alpha = 0.92f)
                    )
                }
                IconButton(
                    onClick = { showChecklist = !showChecklist },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (showChecklist) PopLime else ComicWhite)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(12.dp))
                        .testTag("admin_checklist_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = "Checklist antes de publicar",
                        tint = ComicInk
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PopYellow)
                        .border(2.4.dp, ComicInk, RoundedCornerShape(12.dp))
                        .testTag("admin_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Actualizar lista de jugadores",
                        tint = ComicInk
                    )
                }
            }

            if (showChecklist) {
                ComicCard(fillColor = ComicWhite) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "🚀 LISTA ANTES DE PUBLICAR",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = ComicInk
                        )
                        ChecklistRow(true, "Política de privacidad y términos dentro de la app")
                        ChecklistRow(true, "Eliminación de cuenta y datos en la app")
                        ChecklistRow(true, "Reglas de seguridad Firebase y ProGuard listas")
                        ChecklistRow(
                            !usingTestAds,
                            if (usingTestAds) "AdMob en modo prueba (pon tus IDs reales en Secrets)" else "AdMob con IDs de producción"
                        )
                        ChecklistRow(
                            billingProductLoaded,
                            if (billingProductLoaded) "Suscripción Play Billing activa ($vipProductId)" else "Crear '$vipProductId' en Play Console para cobros reales"
                        )
                        ChecklistRow(false, "Publicar URL de Política, ficha, Data Safety y probar 14 días")
                    }
                }
            }

            when (adminState) {
                AdminPlayersState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PopYellow)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Cargando jugadores desde Firebase…",
                                color = ComicWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                is AdminPlayersState.Error -> {
                    ComicCard(fillColor = ComicWhite) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No se pudo cargar el panel",
                                fontWeight = FontWeight.Black,
                                color = PopPink
                            )
                            Text(
                                text = adminState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ComicInk
                            )
                        }
                    }
                }

                is AdminPlayersState.Success -> {
                    val players = adminState.players
                    val nowMs = System.currentTimeMillis()
                    val activeLast24h = players.count { p ->
                        val t = p.lastActiveAt?.toDate()?.time ?: 0L
                        (nowMs - t) <= TimeUnit.HOURS.toMillis(24)
                    }
                    val optedIn = players.count { it.notificationsEnabled }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminKpiBox(
                            label = "Jugadores",
                            value = "${players.size}",
                            color = ComicWhite,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiBox(
                            label = "Activos 24h",
                            value = "$activeLast24h",
                            color = PopLime,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiBox(
                            label = "Con aviso",
                            value = "$optedIn",
                            color = PopYellow,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar por nombre, correo o nivel…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ComicInk) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ComicWhite)
                            .testTag("admin_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicInk,
                            unfocusedBorderColor = ComicInk,
                            focusedTextColor = ComicInk,
                            unfocusedTextColor = ComicInk
                        )
                    )

                    val filtered = remember(players, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) players
                        else players.filter { p ->
                            p.displayName.lowercase().contains(q) ||
                                p.authEmail.lowercase().contains(q) ||
                                p.linkedContact.lowercase().contains(q) ||
                                p.authProvider.lowercase().contains(q) ||
                                p.currentLevel.toString().contains(q)
                        }
                    }

                    if (filtered.isEmpty()) {
                        ComicCard(fillColor = ComicWhite) {
                            Text(
                                text = "Aún no hay jugadores registrados con ese filtro.",
                                color = PopMuted,
                                modifier = Modifier.padding(16.dp),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id.ifBlank { it.userId } }) { player ->
                                AdminPlayerCard(player = player)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .border(2.4.dp, ComicInk, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = ComicInk
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ComicInk
            )
        }
    }
}

@Composable
private fun AdminPlayerCard(player: PlayerProfile) {
    val provider = AuthProviderOption.fromKey(player.authProvider)
    val channel = NotificationChannelOption.fromKey(player.notificationChannel)
    val primaryLoginData = buildString {
        if (player.authEmail.isNotBlank()) append(player.authEmail)
        if (player.linkedContact.isNotBlank() && player.linkedContact != player.authEmail) {
            if (isNotEmpty()) append(" • ")
            append(player.linkedContact)
        }
        if (isEmpty()) append("Sin dato adicional")
    }

    ComicCard(fillColor = ComicWhite) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = player.displayName.ifBlank { "Jugador" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = ComicInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PopYellow)
                        .border(1.8.dp, ComicInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Nivel ${player.currentLevel}",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = ComicInk
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(PopLime.copy(alpha = 0.45f))
                        .border(1.4.dp, ComicInk, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${provider.emoji} ${provider.labelEs}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComicInk
                    )
                }
                Text(
                    text = primaryLoginData,
                    style = MaterialTheme.typography.bodySmall,
                    color = PopMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🕒 ${formatRelativeTimeEs(player.lastActiveAt)}  •  ⏳ ${formatPlayDurationEs(player.totalPlaySeconds)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ComicInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (player.notificationsEnabled) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        contentDescription = if (player.notificationsEnabled) "Recordatorios activos" else "Sin recordatorios",
                        tint = if (player.notificationsEnabled) ComicInk else PopMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    if (player.notificationsEnabled) {
                        Text(
                            text = channel.labelEs,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ComicInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(done: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (done) "✅" else "⏳",
            fontSize = 14.sp
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (done) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (done) ComicInk else PopMuted
        )
    }
}
