package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GameProgress {
        val raw = prefs.getString(KEY_STATE, null)
        val base = if (raw.isNullOrBlank()) {
            GameProgress()
        } else {
            runCatching { decode(raw) }.getOrElse { GameProgress() }
        }
        return refreshDailyState(base)
    }

    fun save(progress: GameProgress) {
        prefs.edit().putString(KEY_STATE, encode(progress)).apply()
    }

    fun loadAccountPrefs(): com.example.firebase.AccountPrefs {
        val raw = prefs.getString(KEY_ACCOUNT_PREFS, null) ?: return com.example.firebase.AccountPrefs()
        return runCatching {
            val o = JSONObject(raw)
            com.example.firebase.AccountPrefs(
                displayName = o.optString("displayName", ""),
                authProvider = o.optString("authProvider", "google"),
                linkedContact = o.optString("linkedContact", ""),
                notificationsEnabled = o.optBoolean("notificationsEnabled", false),
                notificationChannel = o.optString("notificationChannel", "app"),
                reminderFrequencyHours = o.optInt("reminderFrequencyHours", 24),
                totalPlaySeconds = o.optLong("totalPlaySeconds", 0L).coerceAtLeast(0L),
                linkBannerDismissed = o.optBoolean("linkBannerDismissed", false)
            )
        }.getOrElse { com.example.firebase.AccountPrefs() }
    }

    fun saveAccountPrefs(accountPrefs: com.example.firebase.AccountPrefs) {
        val o = JSONObject().apply {
            put("displayName", accountPrefs.displayName.take(60))
            put("authProvider", accountPrefs.authProvider)
            put("linkedContact", accountPrefs.linkedContact.take(120))
            put("notificationsEnabled", accountPrefs.notificationsEnabled)
            put("notificationChannel", accountPrefs.notificationChannel)
            put("reminderFrequencyHours", accountPrefs.reminderFrequencyHours)
            put("totalPlaySeconds", accountPrefs.totalPlaySeconds.coerceAtLeast(0L))
            put("linkBannerDismissed", accountPrefs.linkBannerDismissed)
        }
        prefs.edit().putString(KEY_ACCOUNT_PREFS, o.toString()).apply()
    }

    fun todayKey(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    private fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun refreshDailyState(state: GameProgress): GameProgress {
        val today = todayKey()
        var next = state

        if (next.lastActiveDate != today) {
            val newStreak = if (next.lastActiveDate == yesterdayKey()) {
                next.streakDays + 1
            } else {
                1
            }
            next = next.copy(
                streakDays = newStreak,
                lastActiveDate = today
            )
        }

        // Free players get 4 daily tasks (5, 10, 10, 15). VIP players get 6 daily tasks with DOUBLE rewards!
        val expectedRewards = if (next.isVip) {
            listOf(10, 20, 20, 30, 20, 30)
        } else {
            listOf(5, 10, 10, 15)
        }
        val rewardsMatch = next.dailyTasks.size == expectedRewards.size &&
            next.dailyTasks.map { it.reward } == expectedRewards
        if (next.dailyTaskDate != today || !rewardsMatch) {
            next = next.copy(
                dailyTaskDate = today,
                dailyTasks = generateDailyTasks(today, next.isVip)
            )
        }

        return next
    }

    fun generateDailyTasks(dateKey: String, isVip: Boolean = false): List<DailyTask> {
        val mult = if (isVip) 2 else 1
        val seed = abs(dateKey.hashCode())
        val easy = listOf(
            DailyTask("easy_solve2_$dateKey", DailyTaskType.SOLVE_ANY, "Resuelve 2 preguntas hoy", 2, 0, 5 * mult),
            DailyTask("easy_nohint1_$dateKey", DailyTaskType.SOLVE_NO_HINT, "Supera 1 nivel sin pistas", 1, 0, 5 * mult)
        )[seed % 2]

        val medPool = listOf(
            DailyTask("med_first3_$dateKey", DailyTaskType.SOLVE_FIRST_TRY, "Acierta 3 al primer intento", 3, 0, 10 * mult),
            DailyTask("med_nohint3_$dateKey", DailyTaskType.SOLVE_NO_HINT, "Supera 3 niveles sin pistas", 3, 0, 10 * mult),
            DailyTask("med_logic2_$dateKey", DailyTaskType.SOLVE_LOGIC_OR_MEMORY, "Completa 2 de lógica o memoria", 2, 0, 10 * mult),
            DailyTask("med_vis2_$dateKey", DailyTaskType.SOLVE_BOSS_OR_VISUAL, "Supera 2 visuales o de jefe", 2, 0, 10 * mult)
        )
        val medA = medPool[seed % medPool.size]
        val medB = medPool[(seed + 1 + (seed % 3)) % medPool.size]

        val hard = listOf(
            DailyTask("hard_solve6_$dateKey", DailyTaskType.SOLVE_ANY, "Resuelve 6 preguntas hoy", 6, 0, 15 * mult),
            DailyTask("hard_first5_$dateKey", DailyTaskType.SOLVE_FIRST_TRY, "Acierta 5 al primer intento", 5, 0, 15 * mult)
        )[seed % 2]

        if (!isVip) {
            return listOf(easy, medA, medB, hard)
        }
        val vipBonusA = DailyTask(
            "vip_boss1_$dateKey",
            DailyTaskType.SOLVE_BOSS_OR_VISUAL,
            "👑 VIP: Supera 3 retos visuales/jefe",
            3,
            0,
            20
        )
        val vipBonusB = DailyTask(
            "vip_solve8_$dateKey",
            DailyTaskType.SOLVE_ANY,
            "👑 VIP: Resuelve 8 niveles hoy",
            8,
            0,
            30
        )
        return listOf(easy, medA, medB, hard, vipBonusA, vipBonusB)
    }

    private fun encode(p: GameProgress): String {
        val o = JSONObject()
        o.put("highestUnlockedLevel", p.highestUnlockedLevel)
        o.put("currentLevel", p.currentLevel)
        o.put("points", p.points.coerceAtLeast(0))
        o.put("muted", p.muted)
        o.put("streakDays", p.streakDays)
        o.put("lastActiveDate", p.lastActiveDate)
        o.put("lastStreakClaimDate", p.lastStreakClaimDate)
        o.put("dailyTaskDate", p.dailyTaskDate)
        o.put("totalFirstTryWins", p.totalFirstTryWins)
        o.put("totalNoHintWins", p.totalNoHintWins)
        o.put("totalBossWins", p.totalBossWins)
        o.put("maxPointsReached", p.maxPointsReached)
        o.put("batchCount", p.batchCount)
        o.put("isVip", p.isVip)
        o.put("vipCountryCode", p.vipCountryCode)
        o.put("videosWatched", p.videosWatched)
        o.put("adMilestonesShown", JSONArray(p.adMilestonesShown.toList()))
        o.put("solvedLevels", JSONArray(p.solvedLevels.toList()))
        o.put("skippedLevels", JSONArray(p.skippedLevels.toList()))
        o.put("claimedChests", JSONArray(p.claimedChests.toList()))
        o.put("unlockedAchievements", JSONArray(p.unlockedAchievements.toList()))
        o.put("softHintsUnlocked", JSONArray(p.softHintsUnlocked.toList()))
        val tasksArr = JSONArray()
        p.dailyTasks.forEach { t ->
            tasksArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type.name)
                    put("title", t.title)
                    put("target", t.target)
                    put("progress", t.progress)
                    put("reward", t.reward)
                    put("claimed", t.claimed)
                }
            )
        }
        o.put("dailyTasks", tasksArr)
        return o.toString()
    }

    private fun decode(raw: String): GameProgress {
        val o = JSONObject(raw)
        val tasksArr = o.optJSONArray("dailyTasks") ?: JSONArray()
        val tasks = buildList {
            for (i in 0 until tasksArr.length()) {
                val t = tasksArr.getJSONObject(i)
                val type = runCatching { DailyTaskType.valueOf(t.getString("type")) }
                    .getOrDefault(DailyTaskType.SOLVE_ANY)
                add(
                    DailyTask(
                        id = t.getString("id"),
                        type = type,
                        title = t.getString("title"),
                        target = t.getInt("target"),
                        progress = t.optInt("progress", 0),
                        reward = t.optInt("reward", 5),
                        claimed = t.optBoolean("claimed", false)
                    )
                )
            }
        }
        val loadedSolved = o.optIntSet("solvedLevels")
        val loadedHighest = o.optInt("highestUnlockedLevel", 1).coerceAtLeast(1)
        val defaultBatch = loadedSolved.size % GameEconomy.questionsPerRewardFor(loadedHighest)
        return GameProgress(
            highestUnlockedLevel = loadedHighest,
            currentLevel = o.optInt("currentLevel", 1).coerceAtLeast(1),
            points = o.optInt("points", GameEconomy.START_POINTS).coerceAtLeast(0),
            muted = o.optBoolean("muted", false),
            streakDays = o.optInt("streakDays", 1).coerceAtLeast(1),
            lastActiveDate = o.optString("lastActiveDate", ""),
            lastStreakClaimDate = o.optString("lastStreakClaimDate", ""),
            dailyTaskDate = o.optString("dailyTaskDate", ""),
            dailyTasks = tasks,
            solvedLevels = loadedSolved,
            skippedLevels = o.optIntSet("skippedLevels"),
            claimedChests = o.optIntSet("claimedChests"),
            unlockedAchievements = o.optStringSet("unlockedAchievements"),
            totalFirstTryWins = o.optInt("totalFirstTryWins", 0),
            totalNoHintWins = o.optInt("totalNoHintWins", 0),
            totalBossWins = o.optInt("totalBossWins", 0),
            softHintsUnlocked = o.optIntSet("softHintsUnlocked"),
            maxPointsReached = o.optInt("maxPointsReached", GameEconomy.START_POINTS),
            batchCount = o.optInt("batchCount", defaultBatch).coerceAtLeast(0),
            isVip = o.optBoolean("isVip", false),
            vipCountryCode = o.optString("vipCountryCode", ""),
            videosWatched = o.optInt("videosWatched", 0).coerceAtLeast(0),
            adMilestonesShown = o.optIntSet("adMilestonesShown")
        )
    }

    private fun JSONObject.optIntSet(key: String): Set<Int> {
        val arr = optJSONArray(key) ?: return emptySet()
        return buildSet {
            for (i in 0 until arr.length()) add(arr.getInt(i))
        }
    }

    private fun JSONObject.optStringSet(key: String): Set<String> {
        val arr = optJSONArray(key) ?: return emptySet()
        return buildSet {
            for (i in 0 until arr.length()) add(arr.getString(i))
        }
    }

    companion object {
        private const val PREFS_NAME = "uno_mas_game_prefs"
        private const val KEY_STATE = "game_progress_v2"
        private const val KEY_ACCOUNT_PREFS = "account_prefs_v1"
    }
}
