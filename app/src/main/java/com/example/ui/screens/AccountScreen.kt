package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.firebase.AccountPrefs
import com.example.firebase.AuthProviderOption
import com.example.firebase.NotificationChannelOption
import com.example.firebase.formatPlayDurationEs
import com.example.notifications.ReminderManager
import com.example.ui.components.ArcadeButton
import com.example.ui.components.ComicCard
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopMuted
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    isSignedIn: Boolean,
    authEmail: String,
    isAdmin: Boolean,
    isSyncing: Boolean,
    isAuthLoading: Boolean,
    currentLevel: Int,
    streakDays: Int,
    accountPrefs: AccountPrefs,
    onBack: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onSaveAccountPrefs: (AccountPrefs) -> Unit,
    onTestNotification: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onShowMessage: (String) -> Unit,
    isVip: Boolean = false,
    onOpenVip: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onDeleteCloudAccount: () -> Unit = {},
    onResetLocalProgress: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var nameInput by remember(accountPrefs.displayName) { mutableStateOf(accountPrefs.displayName) }
    var selectedProvider by remember(accountPrefs.authProvider) { mutableStateOf(accountPrefs.authProvider) }
    var contactInput by remember(accountPrefs.linkedContact) { mutableStateOf(accountPrefs.linkedContact) }
    var notifEnabled by remember(accountPrefs.notificationsEnabled) { mutableStateOf(accountPrefs.notificationsEnabled) }
    var selectedChannel by remember(accountPrefs.notificationChannel) { mutableStateOf(accountPrefs.notificationChannel) }
    var selectedFreq by remember(accountPrefs.reminderFrequencyHours) { mutableIntStateOf(accountPrefs.reminderFrequencyHours) }
    var showSetupGuide by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var showResetLocalConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notifEnabled = true
            val updated = accountPrefs.copy(
                displayName = nameInput.trim().take(60),
                authProvider = selectedProvider,
                linkedContact = contactInput.trim().take(120),
                notificationsEnabled = true,
                notificationChannel = selectedChannel,
                reminderFrequencyHours = selectedFreq
            )
            onSaveAccountPrefs(updated)
            ReminderManager.scheduleNextReminder(
                context = context,
                frequencyHours = selectedFreq,
                displayName = updated.displayName.ifBlank { "Jugador" },
                currentLevel = currentLevel,
                streakDays = streakDays
            )
            onShowMessage("¡Recordatorios activados! 🔔")
        } else {
            notifEnabled = false
            onShowMessage("Permiso de notificaciones denegado. Puedes activarlo en Ajustes.")
        }
    }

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
            // Header row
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
                        .testTag("account_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver al juego",
                        tint = ComicInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TU CUENTA Y AVISOS",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = ComicWhite
                    )
                    Text(
                        text = "Guarda tu progreso y elige tus recordatorios",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicWhite.copy(alpha = 0.92f)
                    )
                }
            }

            // 1. Account Status & Google Sign-In Card
            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (isSignedIn) PopLime else PopYellow)
                                .border(2.4.dp, ComicInk, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                                contentDescription = if (isSignedIn) "Cuenta vinculada" else "Cuenta local",
                                tint = ComicInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSignedIn) "Progreso respaldado en Firebase" else "Estás jugando como invitado",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ComicInk
                            )
                            Text(
                                text = if (isSignedIn) {
                                    authEmail.ifBlank { "Sesión vinculada con Google" }
                                } else {
                                    "Puedes jugar directo, pero si vinculas tu cuenta no pierdes tu nivel $currentLevel."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = PopMuted
                            )
                        }
                    }

                    Text(
                        text = "⏱ Tiempo jugado: ${formatPlayDurationEs(accountPrefs.totalPlaySeconds)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ComicInk
                    )

                    if (!isSignedIn) {
                        ArcadeButton(
                            text = if (isAuthLoading) "CONECTANDO…" else "VINCULAR CON GOOGLE",
                            leadingEmoji = "🔵",
                            onClick = onSignInWithGoogle,
                            enabled = !isAuthLoading,
                            containerColor = PopYellow,
                            contentColor = ComicInk,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "google_sign_in_button"
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArcadeButton(
                                text = if (isSyncing) "SUBIENDO…" else "SINCRONIZAR",
                                leadingEmoji = "☁️",
                                onClick = onSyncNow,
                                enabled = !isSyncing,
                                containerColor = PopLime,
                                contentColor = ComicInk,
                                modifier = Modifier.weight(1f),
                                tag = "sync_now_button"
                            )
                            ArcadeButton(
                                text = "SALIR",
                                onClick = onSignOut,
                                containerColor = ComicWhite,
                                contentColor = ComicInk,
                                modifier = Modifier.weight(0.8f),
                                tag = "sign_out_button"
                            )
                        }
                    }
                }
            }

            // 2. Profile & Registration Method Details
            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Datos de registro",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ComicInk
                        )
                        IconButton(
                            onClick = { showSetupGuide = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("setup_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HelpOutline,
                                contentDescription = "Cómo activar correo, celular y Facebook",
                                tint = ComicInk
                            )
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 60) nameInput = it },
                        label = { Text("Tu nombre (para saludarte)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicInk,
                            unfocusedBorderColor = PopMuted,
                            focusedTextColor = ComicInk,
                            unfocusedTextColor = ComicInk
                        )
                    )

                    Text(
                        text = "¿Con qué medio te registras o quieres vincularte?",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ComicInk
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthProviderOption.entries.forEach { option ->
                            val selected = selectedProvider == option.key
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) PopYellow else ComicWhite)
                                    .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                                    .clickable { selectedProvider = option.key }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("provider_${option.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${option.emoji} ${option.labelEs}",
                                    color = ComicInk,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    val contactLabel = when (selectedProvider) {
                        AuthProviderOption.CORREO.key -> "Tu correo electrónico"
                        AuthProviderOption.CELULAR.key -> "Tu número de celular (+país)"
                        AuthProviderOption.FACEBOOK.key -> "Tu usuario o correo de Facebook"
                        else -> "Contacto adicional opcional (correo/celular)"
                    }
                    OutlinedTextField(
                        value = contactInput,
                        onValueChange = { if (it.length <= 120) contactInput = it },
                        label = { Text(contactLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_contact_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ComicInk,
                            unfocusedBorderColor = PopMuted,
                            focusedTextColor = ComicInk,
                            unfocusedTextColor = ComicInk
                        )
                    )

                    Text(
                        text = "Hoy el inicio de sesión activo es con Google. Si eliges correo, celular o Facebook, tu dato se guarda en Firebase y puedes tocar el ícono \"?\" para ver cómo habilitarlos en la consola de Firebase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PopMuted
                    )
                }
            }

            // 3. Notifications Card
            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Recordatorios",
                                tint = ComicInk
                            )
                            Column {
                                Text(
                                    text = "Recordatorios para seguir",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ComicInk
                                )
                                Text(
                                    text = "Mensajes distintos y sin molestar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PopMuted
                                )
                            }
                        }
                        Switch(
                            checked = notifEnabled,
                            onCheckedChange = { wantOn ->
                                if (wantOn) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderManager.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notifEnabled = true
                                    }
                                } else {
                                    notifEnabled = false
                                    ReminderManager.cancelReminders(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ComicInk,
                                checkedTrackColor = PopLime
                            ),
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }

                    Text(
                        text = "¿Dónde prefieres recibir los avisos?",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ComicInk
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotificationChannelOption.entries.forEach { option ->
                            val selected = selectedChannel == option.key
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) PopOrange else ComicWhite)
                                    .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                                    .clickable { selectedChannel = option.key }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("channel_${option.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${option.emoji} ${option.labelEs}",
                                    color = ComicInk,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "Frecuencia (poca para no cansar):",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ComicInk
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(24 to "1 vez/día", 48 to "Cada 2 días", 72 to "Cada 3 días").forEach { (hours, label) ->
                            val selected = selectedFreq == hours
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) PopYellow else ComicWhite)
                                    .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                                    .clickable { selectedFreq = hours }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                                    .testTag("freq_${hours}h"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = ComicInk,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeButton(
                            text = "GUARDAR",
                            leadingEmoji = "💾",
                            onClick = {
                                val updated = accountPrefs.copy(
                                    displayName = nameInput.trim().take(60),
                                    authProvider = selectedProvider,
                                    linkedContact = contactInput.trim().take(120),
                                    notificationsEnabled = notifEnabled,
                                    notificationChannel = selectedChannel,
                                    reminderFrequencyHours = selectedFreq
                                )
                                onSaveAccountPrefs(updated)
                                if (notifEnabled && ReminderManager.hasNotificationPermission(context)) {
                                    ReminderManager.scheduleNextReminder(
                                        context = context,
                                        frequencyHours = selectedFreq,
                                        displayName = updated.displayName.ifBlank { "Jugador" },
                                        currentLevel = currentLevel,
                                        streakDays = streakDays
                                    )
                                } else if (!notifEnabled) {
                                    ReminderManager.cancelReminders(context)
                                }
                            },
                            containerColor = PopLime,
                            contentColor = ComicInk,
                            modifier = Modifier.weight(1f),
                            tag = "save_account_prefs_button"
                        )

                        ArcadeButton(
                            text = "PROBAR",
                            leadingEmoji = "🔔",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderManager.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onTestNotification()
                                }
                            },
                            containerColor = PopYellow,
                            contentColor = ComicInk,
                            modifier = Modifier.weight(1f),
                            tag = "test_notification_button"
                        )
                    }

                    Text(
                        text = "Las notificaciones en el teléfono funcionan ahora con mensajes variados y tu nombre real. Los envíos por correo o SMS requieren conectar un servidor (Cloud Functions / Resend) a tu proyecto de Firebase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PopMuted
                    )
                }
            }

            // 4. VIP Subscription Shortcut
            ArcadeButton(
                text = if (isVip) "GESTIONAR TU PLAN VIP" else "PLAN VIP — $4.20 USD/MES",
                leadingEmoji = "👑",
                onClick = onOpenVip,
                containerColor = PopYellow,
                contentColor = ComicInk,
                modifier = Modifier.fillMaxWidth(),
                tag = "open_vip_from_account_button"
            )

            // 5. Admin Panel Entry (ONLY visible to verified admin!)
            if (isAdmin) {
                ArcadeButton(
                    text = "PANEL DE ADMINISTRADOR",
                    leadingEmoji = "🛡️",
                    onClick = onOpenAdminPanel,
                    containerColor = PopPink,
                    contentColor = ComicWhite,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "open_admin_panel_button"
                )
            }

            // 6. Privacy Policy & Account Deletion (Mandatory Google Play Compliance)
            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Privacidad y control de tus datos",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = ComicInk
                    )
                    ArcadeButton(
                        text = "POLÍTICA DE PRIVACIDAD Y TÉRMINOS",
                        leadingEmoji = "📄",
                        onClick = onOpenPrivacy,
                        containerColor = ComicWhite,
                        contentColor = ComicInk,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                        tag = "open_privacy_policy_button"
                    )
                    if (isSignedIn) {
                        ArcadeButton(
                            text = "ELIMINAR CUENTA Y DATOS",
                            leadingEmoji = "🗑️",
                            onClick = { showDeleteAccountConfirm = true },
                            containerColor = PopPink,
                            contentColor = ComicWhite,
                            height = 48.dp,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "delete_account_button"
                        )
                    } else {
                        ArcadeButton(
                            text = "REINICIAR AVANCE LOCAL",
                            leadingEmoji = "🧹",
                            onClick = { showResetLocalConfirm = true },
                            containerColor = PopOrange,
                            contentColor = ComicInk,
                            height = 48.dp,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "reset_local_progress_button"
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            containerColor = ComicWhite,
            title = {
                Text(
                    text = "¿Eliminar tu cuenta para siempre?",
                    fontWeight = FontWeight.Black,
                    color = ComicInk
                )
            },
            text = {
                Text(
                    text = "Se borrará permanentemente tu cuenta vinculada, tu progreso en Firebase, tus puntos y tus recordatorios. Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ComicInk
                )
            },
            confirmButton = {
                ArcadeButton(
                    text = "SÍ, ELIMINAR",
                    onClick = {
                        showDeleteAccountConfirm = false
                        onDeleteCloudAccount()
                    },
                    containerColor = PopPink,
                    contentColor = ComicWhite,
                    tag = "confirm_delete_account_button"
                )
            },
            dismissButton = {
                ArcadeButton(
                    text = "CANCELAR",
                    onClick = { showDeleteAccountConfirm = false },
                    containerColor = ComicWhite,
                    contentColor = ComicInk,
                    tag = "cancel_delete_account_button"
                )
            }
        )
    }

    if (showResetLocalConfirm) {
        AlertDialog(
            onDismissRequest = { showResetLocalConfirm = false },
            containerColor = ComicWhite,
            title = {
                Text(
                    text = "¿Reiniciar tu avance local?",
                    fontWeight = FontWeight.Black,
                    color = ComicInk
                )
            },
            text = {
                Text(
                    text = "Volverás al nivel 1 y se borrarán tus datos guardados en este dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ComicInk
                )
            },
            confirmButton = {
                ArcadeButton(
                    text = "SÍ, REINICIAR",
                    onClick = {
                        showResetLocalConfirm = false
                        onResetLocalProgress()
                    },
                    containerColor = PopOrange,
                    contentColor = ComicInk,
                    tag = "confirm_reset_local_button"
                )
            },
            dismissButton = {
                ArcadeButton(
                    text = "CANCELAR",
                    onClick = { showResetLocalConfirm = false },
                    containerColor = ComicWhite,
                    contentColor = ComicInk,
                    tag = "cancel_reset_local_button"
                )
            }
        )
    }

    if (showSetupGuide) {
        AlertDialog(
            onDismissRequest = { showSetupGuide = false },
            containerColor = ComicWhite,
            title = {
                Text(
                    text = "Cómo activar otros inicios de sesión",
                    fontWeight = FontWeight.Black,
                    color = ComicInk
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. Correo / Contraseña y Celular (SMS): en Firebase Console → Authentication → Sign-in method, habilita \"Correo electrónico/Contraseña\" o \"Teléfono\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicInk
                    )
                    Text(
                        text = "2. Facebook: crea una app en Meta for Developers, copia su App ID y App Secret, y pégalos en Firebase Console → Authentication → Facebook.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicInk
                    )
                    Text(
                        text = "3. Correos o WhatsApp automáticos: los avisos locales del teléfono ya funcionan. Para mandar correos/mensajes fuera de la app cuando el jugador lleve días sin entrar, conecta Firebase Cloud Functions con un servicio de envío (como Resend o FCM).",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicInk
                    )
                }
            },
            confirmButton = {
                ArcadeButton(
                    text = "ENTENDIDO",
                    onClick = { showSetupGuide = false },
                    containerColor = PopYellow,
                    contentColor = ComicInk,
                    tag = "close_setup_guide_button"
                )
            }
        )
    }
}
