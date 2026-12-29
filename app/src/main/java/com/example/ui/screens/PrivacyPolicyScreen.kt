package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ArcadeButton
import com.example.ui.components.ComicCard
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopMuted
import com.example.ui.theme.PopYellow

private val privacySections = listOf(
    "1. Datos que recopilamos" to
        "Uno Más funciona como invitado sin pedir registro obligatorio. Si decides vincular tu cuenta con Google, guardamos tu nombre, correo electrónico de Google, identificador de usuario, progreso de niveles, puntos/focos, racha, logros, tiempo aproximado de juego y el medio opcional de contacto o preferencia de notificaciones que ingreses.",
    "2. Para qué usamos tus datos" to
        "Usamos estos datos únicamente para respaldar tu progreso en Firebase Cloud Firestore, restaurar tus niveles si cambias de celular, enviarte recordatorios opcionales del juego (si los activas) y permitir al administrador revisar el estado general de cuentas registradas.",
    "3. Publicidad (Google AdMob)" to
        "La versión gratuita muestra anuncios en video recompensados gestionados por Google AdMob. AdMob puede utilizar el identificador de publicidad del dispositivo (AD_ID) para mostrar y validar anuncios. Si cuentas con la suscripción VIP activa, se desactivan los anuncios automáticos.",
    "4. Suscripciones (Google Play Billing)" to
        "Las suscripciones VIP ($4.20 USD/mes o su equivalente local) se procesan directamente por Google Play Store. Uno Más nunca recibe ni almacena los números de tu tarjeta bancaria o Visa. Puedes cancelar o administrar tu suscripción en cualquier momento desde Google Play → Pagos y suscripciones.",
    "5. Eliminación de cuenta y datos" to
        "Puedes eliminar permanentemente tu cuenta de Google vinculada y todos tus datos guardados en la nube en cualquier momento desde la pantalla Tu Cuenta → \"Eliminar cuenta y datos\". También puedes borrar tu avance local desde esa misma sección o escribiendo a poolfabian12@gmail.com.",
    "6. Contacto y menores" to
        "Uno Más está pensado para público general. Si eres padre/madre o tienes dudas sobre tus datos o privacidad, contáctanos en poolfabian12@gmail.com."
)

fun buildPlainPrivacyPolicyText(): String = buildString {
    appendLine("POLÍTICA DE PRIVACIDAD Y TÉRMINOS — UNO MÁS")
    appendLine("Última actualización: 2026")
    appendLine()
    privacySections.forEach { (title, body) ->
        appendLine(title)
        appendLine(body)
        appendLine()
    }
}

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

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
                        .testTag("privacy_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = ComicInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRIVACIDAD Y TÉRMINOS",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = ComicWhite
                    )
                    Text(
                        text = "Política requerida por Google Play Store",
                        style = MaterialTheme.typography.bodySmall,
                        color = ComicWhite.copy(alpha = 0.92f)
                    )
                }
            }

            ComicCard(fillColor = ComicWhite) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    privacySections.forEach { (title, body) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = ComicInk
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = PopMuted
                            )
                        }
                    }
                }
            }

            ArcadeButton(
                text = "COPIAR TEXTO PARA MI WEB",
                leadingEmoji = "📋",
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Política Uno Más", buildPlainPrivacyPolicyText()))
                    onCopiedMessage("Política copiada. Pégala en Google Sites o GitHub Pages para obtener tu enlace HTTPS.")
                },
                containerColor = PopYellow,
                contentColor = ComicInk,
                modifier = Modifier.fillMaxWidth(),
                tag = "copy_privacy_policy_button"
            )

            ArcadeButton(
                text = "ENTENDIDO",
                leadingEmoji = "✓",
                onClick = onBack,
                containerColor = PopLime,
                contentColor = ComicInk,
                modifier = Modifier.fillMaxWidth(),
                tag = "privacy_accept_button"
            )

            Spacer(Modifier.height(14.dp))
        }
    }
}
