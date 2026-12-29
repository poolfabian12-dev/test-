package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementDef
import com.example.data.AchievementsCatalog
import com.example.data.AnswerMatcher
import com.example.data.DailyTaskType
import com.example.data.GameEconomy
import com.example.data.GameProgress
import com.example.data.GameStorage
import com.example.data.LevelCategory
import com.example.data.LevelDef
import com.example.data.MascotMood
import com.example.data.RewardSummary
import com.example.data.SoundManager
import com.example.firebase.AccountPrefs
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.PlayerGameState
import com.example.firebase.PlayerRepository
import com.example.levels.LevelRepository
import com.example.notifications.ReminderManager
import com.example.ui.screens.AdminPlayersState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab { PLAY, MAP, TASKS, ACHIEVEMENTS, ACCOUNT, ADMIN, VIP, PRIVACY }

data class UnoMasUiState(
    val progress: GameProgress = GameProgress(),
    val activeTab: AppTab = AppTab.PLAY,
    val currentLevel: LevelDef = LevelRepository.getLevel(1),
    val mascotMood: MascotMood = MascotMood.IDLE,
    val mascotMessage: String = "¡Piensa bien antes de tocar!",
    val attemptsOnLevel: Int = 0,
    val usedHintOnLevel: Boolean = false,
    val shakeTrigger: Int = 0,
    val confettiTrigger: Int = 0,
    val rewardSummary: RewardSummary? = null,
    val pendingChestLevel: Int? = null,
    val showSkipDialog: Boolean = false,
    val showNoPointsDialog: Boolean = false,
    val showHintDialog: Boolean = false,
    val showStreakDialog: Boolean = false,
    val streakRewardToday: Int = 5,
    val toastMessage: String? = null,
    // Rewarded Video Ads (every 15 levels + manual +25/+50 button)
    val pendingAdMilestoneLevel: Int? = null,
    val showRewardedVideoPlayer: Boolean = false,
    val videoSourceLevelAfter: Int? = null,
    // Account, Firebase Sync, Reminders & Admin
    val accountPrefs: AccountPrefs = AccountPrefs(),
    val signedInUid: String? = null,
    val signedInEmail: String = "",
    val isAdmin: Boolean = false,
    val isSyncing: Boolean = false,
    val isAuthLoading: Boolean = false,
    val adminPlayersState: AdminPlayersState = AdminPlayersState.Loading,
    val privacyReturnTab: AppTab = AppTab.ACCOUNT
)

class UnoMasViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val storage = GameStorage(appContext)
    private val playerRepository = PlayerRepository(appContext)
    private val sound = SoundManager()
    private var adminStreamJob: Job? = null
    private var pendingCloudSeconds: Long = 0L

    private val _uiState = MutableStateFlow(UnoMasUiState())
    val uiState: StateFlow<UnoMasUiState> = _uiState.asStateFlow()

    init {
        val loaded = storage.load()
        val loadedPrefs = storage.loadAccountPrefs()
        sound.isMuted = loaded.muted
        val level = LevelRepository.getLevel(loaded.currentLevel)
        val today = storage.todayKey()
        val canClaimStreak = loaded.lastStreakClaimDate != today
        val streakBonus = GameEconomy.streakRewardFor(loaded.streakDays, loaded.isVip)
        _uiState.value = UnoMasUiState(
            progress = loaded,
            currentLevel = level,
            mascotMood = if (level.isBoss) MascotMood.BOSS else MascotMood.IDLE,
            mascotMessage = LevelRepository.mascotLine(
                if (level.isBoss) MascotMood.BOSS else MascotMood.IDLE,
                level.isBoss,
                0
            ),
            usedHintOnLevel = level.number in loaded.softHintsUnlocked,
            showStreakDialog = canClaimStreak,
            streakRewardToday = streakBonus,
            accountPrefs = loadedPrefs
        )
        storage.save(loaded)
    }

    fun selectTab(tab: AppTab) {
        sound.playTap()
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == AppTab.ADMIN && _uiState.value.isAdmin) {
            startAdminPlayersStream()
        } else if (tab != AppTab.ADMIN) {
            stopAdminPlayersStream()
        }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.progress.muted
        sound.isMuted = nextMuted
        if (!nextMuted) sound.playTap()
        updateProgress { it.copy(muted = nextMuted) }
    }

    fun claimStreakReward() {
        val today = storage.todayKey()
        val current = _uiState.value.progress
        if (current.lastStreakClaimDate == today) {
            _uiState.update { it.copy(showStreakDialog = false) }
            return
        }
        val reward = GameEconomy.streakRewardFor(current.streakDays, current.isVip)
        sound.playChest()
        val updated = current.copy(
            points = current.points + reward,
            maxPointsReached = maxOf(current.maxPointsReached, current.points + reward),
            lastStreakClaimDate = today
        )
        val (withAch, _) = checkAchievements(updated)
        storage.save(withAch)
        _uiState.update {
            it.copy(
                progress = withAch,
                showStreakDialog = false,
                confettiTrigger = it.confettiTrigger + 1,
                mascotMood = MascotMood.HAPPY,
                mascotMessage = "¡+$reward pts por tu racha! 🔥"
            )
        }
    }

    fun openLevel(levelNumber: Int) {
        val highest = _uiState.value.progress.highestUnlockedLevel
        if (levelNumber > highest) {
            _uiState.update { it.copy(toastMessage = "Resuelve el nivel anterior primero 🔒") }
            return
        }
        sound.playTap()
        val level = LevelRepository.getLevel(levelNumber)
        val prog = _uiState.value.progress.copy(currentLevel = levelNumber)
        storage.save(prog)
        _uiState.update {
            it.copy(
                progress = prog,
                activeTab = AppTab.PLAY,
                currentLevel = level,
                attemptsOnLevel = 0,
                usedHintOnLevel = levelNumber in prog.softHintsUnlocked,
                showHintDialog = false,
                rewardSummary = null,
                mascotMood = if (level.isBoss) MascotMood.BOSS else MascotMood.IDLE,
                mascotMessage = LevelRepository.mascotLine(
                    if (level.isBoss) MascotMood.BOSS else MascotMood.IDLE,
                    level.isBoss,
                    levelNumber
                )
            )
        }
        refreshScheduledReminder()
    }

    fun submitTextAnswer(raw: String) {
        if (AnswerMatcher.matches(raw, _uiState.value.currentLevel.acceptedAnswers)) {
            onLevelSolved()
        } else {
            onWrongAttempt()
        }
    }

    fun submitChoice(index: Int) {
        if (index == _uiState.value.currentLevel.correctOptionIndex) {
            onLevelSolved()
        } else {
            onWrongAttempt()
        }
    }

    fun submitTapTarget(itemId: String) {
        if (itemId == _uiState.value.currentLevel.targetId) {
            onLevelSolved()
        } else {
            onWrongAttempt()
        }
    }

    fun submitLongPress() = onLevelSolved()

    fun submitOrder(ids: List<String>) {
        if (ids == _uiState.value.currentLevel.expectedOrderIds) {
            onLevelSolved()
        } else {
            onWrongAttempt()
        }
    }

    fun onMemoryWrong() = onWrongAttempt()

    fun onMemoryNote(index: Int) = sound.playMemoryNote(index)

    /** Single lightbulb hint costing 10 points ONCE per level; subsequent taps reopen the popup for free. */
    fun buyLupaHint() {
        val state = _uiState.value
        val levelNum = state.currentLevel.number
        if (levelNum in state.progress.softHintsUnlocked) {
            sound.playHint()
            _uiState.update {
                it.copy(
                    showHintDialog = true,
                    mascotMood = MascotMood.THINKING,
                    mascotMessage = "Aquí tienes tu pista 💡"
                )
            }
            return
        }
        val hintCost = GameEconomy.hintCostFor(state.progress.isVip)
        if (state.progress.points < hintCost) {
            sound.playWrong()
            _uiState.update { it.copy(showNoPointsDialog = true) }
            return
        }
        sound.playHint()
        val updated = state.progress.copy(
            points = (state.progress.points - hintCost).coerceAtLeast(0),
            softHintsUnlocked = state.progress.softHintsUnlocked + levelNum
        )
        storage.save(updated)
        _uiState.update {
            it.copy(
                progress = updated,
                usedHintOnLevel = true,
                showHintDialog = true,
                mascotMood = MascotMood.THINKING,
                mascotMessage = "¡Pista desbloqueada! 💡"
            )
        }
    }

    fun dismissHintDialog() {
        _uiState.update { it.copy(showHintDialog = false) }
    }

    fun requestSkipDialog() {
        sound.playTap()
        val skipCost = GameEconomy.skipCostFor(_uiState.value.progress.isVip)
        if (_uiState.value.progress.points < skipCost) {
            _uiState.update { it.copy(showNoPointsDialog = true) }
        } else {
            _uiState.update { it.copy(showSkipDialog = true) }
        }
    }

    fun dismissDialogs() {
        _uiState.update { it.copy(showSkipDialog = false, showNoPointsDialog = false, showHintDialog = false) }
    }

    fun confirmSkipLevel() {
        val state = _uiState.value
        val skipCost = GameEconomy.skipCostFor(state.progress.isVip)
        if (state.progress.points < skipCost) {
            _uiState.update { it.copy(showSkipDialog = false, showNoPointsDialog = true) }
            return
        }
        sound.playHint()
        val currentNum = state.currentLevel.number
        val nextNum = currentNum + 1
        val nextLevel = LevelRepository.getLevel(nextNum)
        val updated = state.progress.copy(
            points = (state.progress.points - skipCost).coerceAtLeast(0),
            skippedLevels = state.progress.skippedLevels + currentNum,
            highestUnlockedLevel = maxOf(state.progress.highestUnlockedLevel, nextNum),
            currentLevel = nextNum
        )
        storage.save(updated)
        _uiState.update {
            it.copy(
                progress = updated,
                currentLevel = nextLevel,
                showSkipDialog = false,
                showHintDialog = false,
                attemptsOnLevel = 0,
                usedHintOnLevel = nextNum in updated.softHintsUnlocked,
                mascotMood = if (nextLevel.isBoss) MascotMood.BOSS else MascotMood.IDLE,
                mascotMessage = "¡Pasado! Vamos por el nivel $nextNum."
            )
        }
    }

    private fun onWrongAttempt() {
        sound.playWrong()
        _uiState.update {
            val nextAttempts = it.attemptsOnLevel + 1
            it.copy(
                attemptsOnLevel = nextAttempts,
                shakeTrigger = it.shakeTrigger + 1,
                mascotMood = MascotMood.TEASE,
                mascotMessage = LevelRepository.mascotLine(MascotMood.TEASE, it.currentLevel.isBoss, nextAttempts)
            )
        }
    }

    private fun onLevelSolved() {
        val state = _uiState.value
        val level = state.currentLevel
        val alreadySolved = level.number in state.progress.solvedLevels
        val firstTry = state.attemptsOnLevel == 0 && !alreadySolved
        val noHint = !state.usedHintOnLevel && !alreadySolved

        val newSolvedSet = state.progress.solvedLevels + level.number
        val batchTarget = GameEconomy.questionsPerRewardFor(level.number)
        val incrementedCount = if (alreadySolved) state.progress.batchCount else state.progress.batchCount + 1
        val hitBatchReward = !alreadySolved && incrementedCount >= batchTarget
        val batchReward = if (hitBatchReward) GameEconomy.batchRewardFor(state.progress.isVip) else 0
        val nextBatchCount = if (hitBatchReward) 0 else incrementedCount
        val batchDisplayCount = if (hitBatchReward) batchTarget else incrementedCount.coerceAtMost(batchTarget)

        if (level.isBoss || hitBatchReward) sound.playBossWin() else sound.playWin()

        val nextUnlocked = maxOf(state.progress.highestUnlockedLevel, level.number + 1)
        val newPoints = state.progress.points + batchReward

        val updatedTasks = if (alreadySolved) {
            state.progress.dailyTasks
        } else {
            advanceDailyTasks(state.progress, level, firstTry, noHint)
        }

        val chestToTrigger = if (level.isChestMilestone && level.number !in state.progress.claimedChests) {
            level.number
        } else {
            null
        }

        val provisional = state.progress.copy(
            points = newPoints,
            maxPointsReached = maxOf(state.progress.maxPointsReached, newPoints),
            highestUnlockedLevel = nextUnlocked,
            solvedLevels = newSolvedSet,
            batchCount = nextBatchCount,
            totalFirstTryWins = state.progress.totalFirstTryWins + if (firstTry) 1 else 0,
            totalNoHintWins = state.progress.totalNoHintWins + if (noHint) 1 else 0,
            totalBossWins = state.progress.totalBossWins + if (!alreadySolved && level.isBoss) 1 else 0,
            dailyTasks = updatedTasks
        )

        val (finalProgress, unlockedAchs) = checkAchievements(provisional)
        storage.save(finalProgress)

        _uiState.update {
            it.copy(
                progress = finalProgress,
                mascotMood = MascotMood.HAPPY,
                mascotMessage = if (hitBatchReward) {
                    "¡$batchTarget respondidas! +$batchReward focos 🎉"
                } else {
                    LevelRepository.mascotLine(MascotMood.HAPPY, level.isBoss, level.number)
                },
                confettiTrigger = it.confettiTrigger + 1,
                rewardSummary = RewardSummary(
                    levelNumber = level.number,
                    isBoss = level.isBoss,
                    batchRewardEarned = batchReward,
                    batchCurrent = batchDisplayCount,
                    batchTarget = batchTarget,
                    alreadySolved = alreadySolved,
                    explanation = level.explanation,
                    newlyUnlockedAchievements = unlockedAchs,
                    triggersChestLevel = chestToTrigger
                )
            )
        }
        refreshScheduledReminder()
        syncToCloudIfSignedIn()
    }

    fun continueAfterWin() {
        val state = _uiState.value
        val summary = state.rewardSummary
        val currentNum = state.currentLevel.number
        val chest = summary?.triggersChestLevel
        val nextNum = currentNum + 1
        if (chest != null) {
            sound.playChest()
            _uiState.update {
                it.copy(
                    rewardSummary = null,
                    pendingChestLevel = chest,
                    mascotMood = MascotMood.CHEST,
                    mascotMessage = LevelRepository.mascotLine(MascotMood.CHEST, false, 0)
                )
            }
        } else if (!state.progress.isVip &&
            currentNum % GameEconomy.AD_MILESTONE_INTERVAL == 0 &&
            currentNum !in state.progress.adMilestonesShown
        ) {
            val updated = state.progress.copy(adMilestonesShown = state.progress.adMilestonesShown + currentNum)
            storage.save(updated)
            _uiState.update {
                it.copy(
                    progress = updated,
                    rewardSummary = null,
                    pendingAdMilestoneLevel = currentNum,
                    videoSourceLevelAfter = nextNum
                )
            }
        } else {
            openLevel(nextNum)
        }
    }

    fun claimChestReward() {
        val chestLevel = _uiState.value.pendingChestLevel ?: return
        val reward = GameEconomy.chestRewardFor(chestLevel, _uiState.value.progress.isVip)
        sound.playChest()
        val cur = _uiState.value.progress
        val updated = cur.copy(
            points = cur.points + reward,
            maxPointsReached = maxOf(cur.maxPointsReached, cur.points + reward),
            claimedChests = cur.claimedChests + chestLevel
        )
        val (withAch, _) = checkAchievements(updated)
        storage.save(withAch)
        _uiState.update {
            it.copy(
                progress = withAch,
                pendingChestLevel = null,
                confettiTrigger = it.confettiTrigger + 1
            )
        }
        openLevel(chestLevel + 1)
    }

    fun claimDailyTask(taskId: String) {
        val cur = _uiState.value.progress
        val task = cur.dailyTasks.firstOrNull { it.id == taskId } ?: return
        if (!task.isComplete || task.claimed) return
        sound.playChest()
        val newTasks = cur.dailyTasks.map { if (it.id == taskId) it.copy(claimed = true) else it }
        val newPoints = cur.points + task.reward
        val updated = cur.copy(
            dailyTasks = newTasks,
            points = newPoints,
            maxPointsReached = maxOf(cur.maxPointsReached, newPoints)
        )
        val (withAch, _) = checkAchievements(updated)
        storage.save(withAch)
        _uiState.update {
            it.copy(
                progress = withAch,
                confettiTrigger = it.confettiTrigger + 1,
                toastMessage = "¡+${task.reward} pts de tarea diaria! 🎉"
            )
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun advanceDailyTasks(
        progress: GameProgress,
        level: LevelDef,
        firstTry: Boolean,
        noHint: Boolean
    ) = progress.dailyTasks.map { task ->
        if (task.isComplete) {
            task
        } else {
            val inc = when (task.type) {
                DailyTaskType.SOLVE_ANY -> 1
                DailyTaskType.SOLVE_FIRST_TRY -> if (firstTry) 1 else 0
                DailyTaskType.SOLVE_NO_HINT -> if (noHint) 1 else 0
                DailyTaskType.SOLVE_LOGIC_OR_MEMORY ->
                    if (level.category == LevelCategory.LOGIC || level.category == LevelCategory.MEMORY) 1 else 0
                DailyTaskType.SOLVE_BOSS_OR_VISUAL ->
                    if (level.isBoss || level.category == LevelCategory.VISUAL) 1 else 0
            }
            task.copy(progress = (task.progress + inc).coerceAtMost(task.target))
        }
    }

    private fun checkAchievements(p: GameProgress): Pair<GameProgress, List<AchievementDef>> {
        val newly = mutableListOf<AchievementDef>()
        val unlocked = p.unlockedAchievements.toMutableSet()
        var bonus = 0

        fun grant(id: String, cond: Boolean) {
            if (cond && id !in unlocked) {
                val def = AchievementsCatalog.all.firstOrNull { it.id == id } ?: return
                unlocked.add(id)
                newly.add(def)
                bonus += def.reward
            }
        }

        grant("first_win", p.solvedLevels.isNotEmpty())
        grant("five_first_try", p.totalFirstTryWins >= 5)
        grant("boss_1", p.totalBossWins >= 1)
        grant("level_10", p.highestUnlockedLevel >= 11)
        grant("level_25", p.highestUnlockedLevel >= 25)
        grant("level_50", p.highestUnlockedLevel >= 50)
        grant("level_100", p.highestUnlockedLevel >= 100)
        grant("no_hints_10", p.totalNoHintWins >= 10)
        grant("streak_3", p.streakDays >= 3)
        grant("streak_7", p.streakDays >= 7)
        grant("rich_200", p.maxPointsReached >= 200)
        grant("chest_1", p.claimedChests.isNotEmpty())

        return if (newly.isEmpty()) {
            p to emptyList()
        } else {
            val np = p.points + bonus
            p.copy(
                unlockedAchievements = unlocked,
                points = np,
                maxPointsReached = maxOf(p.maxPointsReached, np)
            ) to newly
        }
    }

    private fun updateProgress(transform: (GameProgress) -> GameProgress) {
        val next = transform(_uiState.value.progress)
        storage.save(next)
        _uiState.update { it.copy(progress = next) }
    }

    // --- Account, Firebase Sync, Active Play Time, Reminders & Admin Panel ---

    fun setAuthLoading(loading: Boolean) {
        _uiState.update { it.copy(isAuthLoading = loading) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun dismissLinkBanner() {
        val next = _uiState.value.accountPrefs.copy(linkBannerDismissed = true)
        storage.saveAccountPrefs(next)
        _uiState.update { it.copy(accountPrefs = next) }
    }

    fun onAuthStateChanged(user: FirebaseUser?) {
        if (user == null) {
            stopAdminPlayersStream()
            _uiState.update {
                it.copy(
                    signedInUid = null,
                    signedInEmail = "",
                    isAdmin = false,
                    isAuthLoading = false,
                    adminPlayersState = AdminPlayersState.Loading,
                    activeTab = if (it.activeTab == AppTab.ADMIN) AppTab.ACCOUNT else it.activeTab
                )
            }
            return
        }

        val currentUid = _uiState.value.signedInUid
        if (currentUid == user.uid) return

        val primaryAdmin = GoogleAuthHelper.isVerifiedPrimaryAdmin(user)
        val mergedPrefs = _uiState.value.accountPrefs.let { p ->
            if (p.displayName.isBlank()) {
                val fallbackName = user.displayName.orEmpty()
                    .ifBlank { user.email?.substringBefore("@").orEmpty() }
                    .take(60)
                p.copy(displayName = fallbackName)
            } else {
                p
            }
        }
        storage.saveAccountPrefs(mergedPrefs)
        _uiState.update {
            it.copy(
                signedInUid = user.uid,
                signedInEmail = user.email.orEmpty(),
                isAdmin = primaryAdmin,
                isAuthLoading = false,
                accountPrefs = mergedPrefs
            )
        }

        viewModelScope.launch {
            val extraAdmin = if (primaryAdmin) true else playerRepository.hasAdminMarker(user.uid)
            if (extraAdmin != _uiState.value.isAdmin) {
                _uiState.update { it.copy(isAdmin = extraAdmin) }
            }
            mergeAndSyncOnSignIn(user.uid)
        }
    }

    private suspend fun mergeAndSyncOnSignIn(uid: String) {
        _uiState.update { it.copy(isSyncing = true) }
        val profileRes = playerRepository.fetchPlayerProfile(uid)
        val cloudStateRes = playerRepository.fetchGameState(uid)

        val curState = _uiState.value
        val cloudProfile = profileRes.getOrNull()
        val cloudProgress = cloudStateRes.getOrNull()

        val mergedProgress = if (cloudProgress != null) {
            mergeProgress(curState.progress, cloudProgress)
        } else {
            curState.progress
        }

        val mergedPrefs = if (cloudProfile != null) {
            curState.accountPrefs.copy(
                displayName = curState.accountPrefs.displayName.ifBlank { cloudProfile.displayName },
                authProvider = curState.accountPrefs.authProvider.ifBlank { cloudProfile.authProvider },
                linkedContact = curState.accountPrefs.linkedContact.ifBlank { cloudProfile.linkedContact },
                totalPlaySeconds = maxOf(curState.accountPrefs.totalPlaySeconds, cloudProfile.totalPlaySeconds),
                notificationsEnabled = curState.accountPrefs.notificationsEnabled || cloudProfile.notificationsEnabled,
                notificationChannel = if (curState.accountPrefs.notificationsEnabled) {
                    curState.accountPrefs.notificationChannel
                } else {
                    cloudProfile.notificationChannel
                },
                reminderFrequencyHours = cloudProfile.reminderFrequencyHours.toInt()
                    .takeIf { it in listOf(24, 48, 72) } ?: curState.accountPrefs.reminderFrequencyHours
            )
        } else {
            curState.accountPrefs
        }

        storage.save(mergedProgress)
        storage.saveAccountPrefs(mergedPrefs)
        val levelDef = LevelRepository.getLevel(mergedProgress.currentLevel)
        _uiState.update {
            it.copy(
                progress = mergedProgress,
                currentLevel = levelDef,
                accountPrefs = mergedPrefs
            )
        }

        val pWrite = playerRepository.syncPlayerProfile(mergedProgress, mergedPrefs)
        val gWrite = playerRepository.syncGameState(mergedProgress)
        _uiState.update {
            it.copy(
                isSyncing = false,
                toastMessage = if (pWrite.isSuccess && gWrite.isSuccess) {
                    "¡Cuenta vinculada y guardada en Firebase! ☁️"
                } else {
                    "Sesión iniciada. Reintentaremos sincronizar pronto."
                }
            )
        }
        refreshScheduledReminder()
    }

    private fun mergeProgress(local: GameProgress, cloud: PlayerGameState): GameProgress {
        val mergedSolved = local.solvedLevels + cloud.solvedLevels.map { it.toInt() }.toSet()
        val mergedSkipped = local.skippedLevels + cloud.skippedLevels.map { it.toInt() }.toSet()
        val mergedChests = local.claimedChests + cloud.claimedChests.map { it.toInt() }.toSet()
        val mergedAch = local.unlockedAchievements + cloud.unlockedAchievements.toSet()
        val mergedHints = local.softHintsUnlocked + cloud.softHintsUnlocked.map { it.toInt() }.toSet()
        val mergedHighest = maxOf(local.highestUnlockedLevel, cloud.highestUnlockedLevel.toInt())
        val mergedCurrent = maxOf(local.currentLevel, cloud.currentLevel.toInt()).coerceIn(1, mergedHighest)
        return local.copy(
            highestUnlockedLevel = mergedHighest,
            currentLevel = mergedCurrent,
            points = maxOf(local.points, cloud.points.toInt()),
            streakDays = maxOf(local.streakDays, cloud.streakDays.toInt()),
            solvedLevels = mergedSolved,
            skippedLevels = mergedSkipped,
            claimedChests = mergedChests,
            unlockedAchievements = mergedAch,
            softHintsUnlocked = mergedHints,
            totalFirstTryWins = maxOf(local.totalFirstTryWins, cloud.totalFirstTryWins.toInt()),
            totalNoHintWins = maxOf(local.totalNoHintWins, cloud.totalNoHintWins.toInt()),
            totalBossWins = maxOf(local.totalBossWins, cloud.totalBossWins.toInt()),
            maxPointsReached = maxOf(local.maxPointsReached, cloud.maxPointsReached.toInt())
        )
    }

    fun saveAccountPrefs(prefs: AccountPrefs) {
        val sanitized = prefs.copy(
            displayName = prefs.displayName.trim().take(60),
            linkedContact = prefs.linkedContact.trim().take(120)
        )
        storage.saveAccountPrefs(sanitized)
        _uiState.update { it.copy(accountPrefs = sanitized) }
        refreshScheduledReminder()
        if (_uiState.value.signedInUid != null) {
            syncToCloudIfSignedIn(showConfirmation = true)
        } else {
            showMessage("Datos guardados. Vincula Google para respaldarlos en Firebase.")
        }
    }

    fun syncToCloudIfSignedIn(showConfirmation: Boolean = false) {
        val state = _uiState.value
        if (state.signedInUid == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val pRes = playerRepository.syncPlayerProfile(state.progress, state.accountPrefs)
            val gRes = playerRepository.syncGameState(state.progress)
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    toastMessage = when {
                        showConfirmation && pRes.isSuccess && gRes.isSuccess ->
                            "¡Sincronizado con Firebase! ☁️"
                        showConfirmation ->
                            "No se pudo sincronizar. Revisa tu conexión."
                        else -> it.toastMessage
                    }
                )
            }
        }
    }

    fun addActivePlaySeconds(seconds: Long, flushCloud: Boolean = false) {
        if (seconds <= 0L) return
        val nextPrefs = _uiState.value.accountPrefs.copy(
            totalPlaySeconds = (_uiState.value.accountPrefs.totalPlaySeconds + seconds).coerceAtLeast(0L)
        )
        storage.saveAccountPrefs(nextPrefs)
        _uiState.update { it.copy(accountPrefs = nextPrefs) }
        pendingCloudSeconds += seconds
        if ((flushCloud || pendingCloudSeconds >= 60L) && _uiState.value.signedInUid != null) {
            pendingCloudSeconds = 0L
            syncToCloudIfSignedIn()
        }
    }

    fun sendTestNotification() {
        val state = _uiState.value
        val name = state.accountPrefs.displayName.ifBlank { "Jugador" }
        val sent = ReminderManager.showReminderNotificationNow(
            context = appContext,
            displayName = name,
            currentLevel = state.progress.currentLevel,
            streakDays = state.progress.streakDays
        )
        showMessage(
            if (sent) "¡Notificación de prueba enviada! 🔔"
            else "Activa el permiso de notificaciones en Ajustes."
        )
    }

    private fun refreshScheduledReminder() {
        val state = _uiState.value
        if (state.accountPrefs.notificationsEnabled && ReminderManager.hasNotificationPermission(appContext)) {
            ReminderManager.scheduleNextReminder(
                context = appContext,
                frequencyHours = state.accountPrefs.reminderFrequencyHours,
                displayName = state.accountPrefs.displayName.ifBlank { "Jugador" },
                currentLevel = state.progress.currentLevel,
                streakDays = state.progress.streakDays
            )
        }
    }

    fun startAdminPlayersStream() {
        if (!_uiState.value.isAdmin) return
        adminStreamJob?.cancel()
        _uiState.update { it.copy(adminPlayersState = AdminPlayersState.Loading) }
        adminStreamJob = viewModelScope.launch {
            playerRepository.observeAllPlayersForAdmin()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    _uiState.update {
                        it.copy(
                            adminPlayersState = AdminPlayersState.Error(
                                rootError.message ?: "Error al consultar jugadores."
                            )
                        )
                    }
                }
                .collect { players ->
                    _uiState.update { it.copy(adminPlayersState = AdminPlayersState.Success(players)) }
                }
        }
    }

    fun refreshAdminPlayers() {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(adminPlayersState = AdminPlayersState.Loading) }
            val result = playerRepository.fetchAllPlayersOnce()
            _uiState.update {
                it.copy(
                    adminPlayersState = result.fold(
                        onSuccess = { list -> AdminPlayersState.Success(list) },
                        onFailure = { err -> AdminPlayersState.Error(err.message ?: "Error al actualizar.") }
                    )
                )
            }
        }
    }

    fun stopAdminPlayersStream() {
        adminStreamJob?.cancel()
        adminStreamJob = null
    }

    // --- Rewarded Video Ads & VIP Subscription Controls ---

    fun openManualVideoAd() {
        sound.playTap()
        _uiState.update { it.copy(showRewardedVideoPlayer = true, videoSourceLevelAfter = null) }
    }

    fun startMilestoneVideoAd() {
        sound.playTap()
        _uiState.update {
            it.copy(
                pendingAdMilestoneLevel = null,
                showRewardedVideoPlayer = true
            )
        }
    }

    fun skipMilestoneAdOffer() {
        val next = _uiState.value.videoSourceLevelAfter
        _uiState.update { it.copy(pendingAdMilestoneLevel = null, videoSourceLevelAfter = null) }
        if (next != null) openLevel(next)
    }

    fun claimCompletedVideoReward() {
        val state = _uiState.value
        val reward = GameEconomy.videoRewardFor(state.progress.isVip)
        val nextLevelAfter = state.videoSourceLevelAfter
        sound.playChest()
        val updated = state.progress.copy(
            points = state.progress.points + reward,
            maxPointsReached = maxOf(state.progress.maxPointsReached, state.progress.points + reward),
            videosWatched = state.progress.videosWatched + 1
        )
        val (withAch, _) = checkAchievements(updated)
        storage.save(withAch)
        _uiState.update {
            it.copy(
                progress = withAch,
                showRewardedVideoPlayer = false,
                pendingAdMilestoneLevel = null,
                videoSourceLevelAfter = null,
                confettiTrigger = it.confettiTrigger + 1,
                mascotMood = MascotMood.HAPPY,
                mascotMessage = "¡Video validado! +$reward focos 💡",
                toastMessage = "¡+$reward focos añadidos! 💡"
            )
        }
        syncToCloudIfSignedIn()
        if (nextLevelAfter != null) openLevel(nextLevelAfter)
    }

    fun cancelVideoAdEarly() {
        val nextLevelAfter = _uiState.value.videoSourceLevelAfter
        sound.playWrong()
        _uiState.update {
            it.copy(
                showRewardedVideoPlayer = false,
                pendingAdMilestoneLevel = null,
                videoSourceLevelAfter = null,
                toastMessage = "Debes ver el video completo para recibir tus focos."
            )
        }
        if (nextLevelAfter != null) openLevel(nextLevelAfter)
    }

    fun setVipCountryCode(countryCode: String) {
        val next = _uiState.value.progress.copy(vipCountryCode = countryCode)
        storage.save(next)
        _uiState.update { it.copy(progress = next) }
    }

    fun setVipPreviewEnabled(enabled: Boolean) {
        val cur = _uiState.value.progress
        val today = storage.todayKey()
        val newTasks = storage.generateDailyTasks(today, isVip = enabled)
        val updated = cur.copy(
            isVip = enabled,
            dailyTaskDate = today,
            dailyTasks = newTasks
        )
        storage.save(updated)
        _uiState.update {
            it.copy(
                progress = updated,
                pendingAdMilestoneLevel = if (enabled) null else it.pendingAdMilestoneLevel,
                toastMessage = if (enabled) {
                    "👑 ¡VIP activado en modo demo! Sin anuncios, x2 premios y 6 misiones."
                } else {
                    "Volviste al modo estándar."
                },
                confettiTrigger = if (enabled) it.confettiTrigger + 1 else it.confettiTrigger
            )
        }
    }

    fun openPrivacyPolicy(returnTab: AppTab) {
        sound.playTap()
        _uiState.update { it.copy(privacyReturnTab = returnTab, activeTab = AppTab.PRIVACY) }
    }

    fun closePrivacyPolicy() {
        val back = _uiState.value.privacyReturnTab
        _uiState.update { it.copy(activeTab = back) }
    }

    fun consumeMilestoneLevelAfter(): Int? {
        val cur = _uiState.value.videoSourceLevelAfter
        _uiState.update { it.copy(pendingAdMilestoneLevel = null) }
        return cur
    }

    fun openVideoFallback(isMilestone: Boolean) {
        if (isMilestone) {
            _uiState.update { it.copy(pendingAdMilestoneLevel = null, showRewardedVideoPlayer = true) }
        } else {
            _uiState.update { it.copy(showRewardedVideoPlayer = true, videoSourceLevelAfter = null) }
        }
    }

    fun deleteAccountAndData(onSignedOutComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            val result = playerRepository.deleteAccountAndCloudData()
            result.fold(
                onSuccess = {
                    stopAdminPlayersStream()
                    ReminderManager.cancelReminders(appContext)
                    val freshPrefs = AccountPrefs()
                    val today = storage.todayKey()
                    val freshProgress = GameProgress(
                        dailyTaskDate = today,
                        dailyTasks = storage.generateDailyTasks(today, isVip = false)
                    )
                    storage.saveAccountPrefs(freshPrefs)
                    storage.save(freshProgress)
                    val level1 = LevelRepository.getLevel(1)
                    _uiState.update {
                        it.copy(
                            progress = freshProgress,
                            accountPrefs = freshPrefs,
                            currentLevel = level1,
                            signedInUid = null,
                            signedInEmail = "",
                            isAdmin = false,
                            isAuthLoading = false,
                            activeTab = AppTab.PLAY,
                            toastMessage = "Tu cuenta y todos tus datos han sido eliminados."
                        )
                    }
                    onSignedOutComplete()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            toastMessage = err.message ?: "No se pudo eliminar la cuenta."
                        )
                    }
                }
            )
        }
    }

    fun resetLocalProgress() {
        ReminderManager.cancelReminders(appContext)
        val freshPrefs = AccountPrefs()
        val today = storage.todayKey()
        val freshProgress = GameProgress(
            dailyTaskDate = today,
            dailyTasks = storage.generateDailyTasks(today, isVip = false)
        )
        storage.saveAccountPrefs(freshPrefs)
        storage.save(freshProgress)
        val level1 = LevelRepository.getLevel(1)
        _uiState.update {
            it.copy(
                progress = freshProgress,
                accountPrefs = freshPrefs,
                currentLevel = level1,
                activeTab = AppTab.PLAY,
                toastMessage = "Avance local reiniciado al nivel 1."
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopAdminPlayersStream()
    }
}
