package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ReminderManager {
    const val CHANNEL_ID = "uno_mas_reminders"
    private const val PREFS_NAME = "uno_mas_reminder_prefs"
    private const val KEY_LAST_INDEX = "last_msg_index"
    private const val KEY_NAME = "reminder_name"
    private const val KEY_LEVEL = "reminder_level"
    private const val KEY_STREAK = "reminder_streak"
    private const val KEY_FREQ_HOURS = "reminder_freq_hours"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val NOTIFICATION_ID = 7042
    private const val REQUEST_CODE = 7042

    /** 18 varied, natural, non-spammy messages personalized with real player name, level & streak. */
    private val templates: List<(String, Int, Int) -> Pair<String, String>> = listOf(
        { name, lvl, _ -> "Hola, $name 👀" to "El nivel $lvl sigue esperando tu jugada. ¿Lo sacas en un intento?" },
        { name, lvl, _ -> "Un reto rápido, $name 🧠" to "Llevas buen camino hasta el nivel $lvl. ¡Un acertijo corto hoy!" },
        { name, lvl, streak -> "Tu racha de $streak día(s) 🔥" to "$name, pasa un minuto por el nivel $lvl y mantén la mente activa." },
        { name, lvl, _ -> "Pipo te guardó el nivel $lvl" to "Cuando tengas un rato libre, $name, prueba una idea distinta." },
        { name, lvl, _ -> "¿Una revancha mental? ⚡" to "$name, en el nivel $lvl hay un detalle que muchos pasan por alto." },
        { name, lvl, _ -> "Pausa para pensar, $name ☕" to "El nivel $lvl no se resuelve solo… pero con ojo fino sale rápido." },
        { name, lvl, _ -> "Sigues muy cerca 🎯" to "$name, deja el teléfono en pausa y dale una vuelta al nivel $lvl." },
        { name, lvl, streak -> "Racha activa: $streak día(s) ⭐" to "Un solo acierto en el nivel $lvl y sumas camino al siguiente cofre, $name." },
        { name, lvl, _ -> "Acertijo del día 🧩" to "¿Te acuerdas de dónde te quedaste? Nivel $lvl listo para ti, $name." },
        { name, lvl, _ -> "Ojo de lince requerido 🔍" to "$name, el nivel $lvl es más trampa de lo que parece. ¿Entras?" },
        { name, lvl, _ -> "Solo un nivel más, $name 😄" to "Con un par de minutos basta para superar el nivel $lvl hoy." },
        { name, lvl, _ -> "La respuesta está frente a ti" to "$name, regresa al nivel $lvl con la mente fresca y seguro lo ves." },
        { name, lvl, _ -> "Desafío tranquilo, $name 🌟" to "Sin apuros: tu progreso en el nivel $lvl sigue intacto." },
        { name, lvl, _ -> "Pregunta capciosa esperando 🎭" to "El nivel $lvl te espera con una trampa buena. ¡Tú puedes, $name!" },
        { name, lvl, _ -> "Entrena tu ingenio hoy 💡" to "$name, resuelve el nivel $lvl y descubre qué sorpresa viene después." },
        { name, lvl, _ -> "Tu mente lo va a notar 🚀" to "Cada nivel superado cuesta menos. Vamos a por el nivel $lvl, $name." },
        { name, lvl, _ -> "Un saludo desde Uno Más ✨" to "$name, ¿listo para mirar el nivel $lvl desde otro ángulo?" },
        { name, lvl, _ -> "Sigue avanzando, $name 🏆" to "Tu partida está guardada en el nivel $lvl. ¡Vuelve cuando quieras!" }
    )

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorios de Uno Más",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Avisos espaciados y personalizados para continuar tu partida."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleNextReminder(
        context: Context,
        frequencyHours: Int,
        displayName: String,
        currentLevel: Int,
        streakDays: Int
    ) {
        val safeHours = if (frequencyHours in listOf(24, 48, 72)) frequencyHours else 24
        val cleanName = displayName.trim().ifBlank { "Jugador" }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_NAME, cleanName)
            .putInt(KEY_LEVEL, currentLevel.coerceAtLeast(1))
            .putInt(KEY_STREAK, streakDays.coerceAtLeast(1))
            .putInt(KEY_FREQ_HOURS, safeHours)
            .putBoolean(KEY_ENABLED, true)
            .apply()

        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildReceiverPendingIntent(context)
        val triggerAtMs = System.currentTimeMillis() + safeHours * 60L * 60L * 1000L

        alarmManager.cancel(pendingIntent)
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    fun cancelReminders(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLED, false).apply()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildReceiverPendingIntent(context))
    }

    /** Posts a varied personalized reminder immediately (used by receiver and test button). */
    fun showReminderNotificationNow(
        context: Context,
        displayName: String,
        currentLevel: Int,
        streakDays: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastIdx = prefs.getInt(KEY_LAST_INDEX, -1)
        val poolIndices = templates.indices.filter { it != lastIdx }
        val nextIdx = poolIndices.random()
        prefs.edit().putInt(KEY_LAST_INDEX, nextIdx).apply()

        val cleanName = displayName.trim().ifBlank { "Jugador" }
        val (title, body) = templates[nextIdx](cleanName, currentLevel.coerceAtLeast(1), streakDays.coerceAtLeast(1))

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE + 1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    internal fun onAlarmFired(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return
        val name = prefs.getString(KEY_NAME, "Jugador") ?: "Jugador"
        val level = prefs.getInt(KEY_LEVEL, 1)
        val streak = prefs.getInt(KEY_STREAK, 1)
        val freq = prefs.getInt(KEY_FREQ_HOURS, 24)

        showReminderNotificationNow(context, name, level, streak)
        // Chain next calm reminder without spamming
        scheduleNextReminder(context, freq, name, level, streak)
    }

    private fun buildReceiverPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderManager.onAlarmFired(context)
    }
}
