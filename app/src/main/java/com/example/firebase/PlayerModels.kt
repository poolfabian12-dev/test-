package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.concurrent.TimeUnit

enum class AuthProviderOption(val key: String, val labelEs: String, val emoji: String) {
    GOOGLE("google", "Google", "🔵"),
    CORREO("correo", "Correo", "✉️"),
    CELULAR("celular", "Celular", "📱"),
    FACEBOOK("facebook", "Facebook", "📘");

    companion object {
        fun fromKey(raw: String): AuthProviderOption =
            entries.firstOrNull { it.key == raw } ?: GOOGLE
    }
}

enum class NotificationChannelOption(val key: String, val labelEs: String, val emoji: String) {
    APP("app", "En la app", "🔔"),
    CORREO("correo", "Correo", "✉️"),
    CELULAR("celular", "Celular", "💬"),
    FACEBOOK("facebook", "Facebook", "📘");

    companion object {
        fun fromKey(raw: String): NotificationChannelOption =
            entries.firstOrNull { it.key == raw } ?: APP
    }
}

/** Local + synced account & notification preferences (works seamlessly even before linking Google). */
data class AccountPrefs(
    val displayName: String = "",
    val authProvider: String = AuthProviderOption.GOOGLE.key,
    val linkedContact: String = "",
    val notificationsEnabled: Boolean = false,
    val notificationChannel: String = NotificationChannelOption.APP.key,
    val reminderFrequencyHours: Int = 24,
    val totalPlaySeconds: Long = 0L,
    val linkBannerDismissed: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val authEmail: String = "",
    val authProvider: String = AuthProviderOption.GOOGLE.key,
    val linkedContact: String = "",
    val currentLevel: Long = 1L,
    val highestUnlockedLevel: Long = 1L,
    val points: Long = 0L,
    val streakDays: Long = 1L,
    val solvedCount: Long = 0L,
    val totalPlaySeconds: Long = 0L,
    val notificationsEnabled: Boolean = false,
    val notificationChannel: String = NotificationChannelOption.APP.key,
    val reminderFrequencyHours: Long = 24L,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerGameState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val highestUnlockedLevel: Long = 1L,
    val currentLevel: Long = 1L,
    val points: Long = 0L,
    val streakDays: Long = 1L,
    val lastActiveDate: String = "",
    val lastStreakClaimDate: String = "",
    val totalFirstTryWins: Long = 0L,
    val totalNoHintWins: Long = 0L,
    val totalBossWins: Long = 0L,
    val maxPointsReached: Long = 0L,
    val batchCount: Long = 0L,
    val solvedLevels: List<Long> = emptyList(),
    val skippedLevels: List<Long> = emptyList(),
    val claimedChests: List<Long> = emptyList(),
    val unlockedAchievements: List<String> = emptyList(),
    val softHintsUnlocked: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun formatRelativeTimeEs(timestamp: Timestamp?): String {
    if (timestamp == null) return "Sin registro"
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        minutes < 1 -> "Ahora mismo"
        minutes < 60 -> "Hace $minutes min"
        hours < 24 -> "Hace $hours h"
        days == 1L -> "Hace 1 día"
        days < 30 -> "Hace $days días"
        else -> "Hace ${days / 30} mes(es)"
    }
}

fun formatPlayDurationEs(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return when {
        hours > 0 -> "${hours} h ${mins} min"
        mins > 0 -> "${mins} min"
        else -> "${secs} s"
    }
}
