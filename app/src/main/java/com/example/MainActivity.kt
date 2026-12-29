package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.GameEconomy
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.findActivity
import com.example.monetization.AdMobManager
import com.example.monetization.BillingManager
import com.example.ui.components.ChestRewardDialog
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.MilestoneAdOfferDialog
import com.example.ui.components.PolkaBackdrop
import com.example.ui.components.RewardedVideoPlayerDialog
import com.example.ui.components.StatPill
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.NoPointsDialog
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SkipConfirmDialog
import com.example.ui.screens.StreakWelcomeDialog
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VipSubscriptionScreen
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicWhite
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopYellow
import com.example.ui.theme.UnoMasTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.UnoMasViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: UnoMasViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UnoMasTheme {
                UnoMasApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavEntry(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val navEntries = listOf(
    NavEntry(AppTab.PLAY, "JUGAR", Icons.Rounded.Extension, "nav_play"),
    NavEntry(AppTab.MAP, "MAPA", Icons.Rounded.Map, "nav_map"),
    NavEntry(AppTab.TASKS, "TAREAS", Icons.Rounded.Checklist, "nav_tasks"),
    NavEntry(AppTab.ACHIEVEMENTS, "LOGROS", Icons.Rounded.EmojiEvents, "nav_achievements")
)

@Composable
private fun UnoMasApp(viewModel: UnoMasViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val claimableTasksCount = state.progress.dailyTasks.count { it.isComplete && !it.claimed }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val adMobManager = remember(context) { AdMobManager(context) }
    val adMobStatus by adMobManager.status.collectAsStateWithLifecycle()
    val billingManager = remember(context) {
        BillingManager(
            context = context,
            scope = scope,
            onVerifiedLocalSubscription = { active ->
                if (active && !viewModel.uiState.value.progress.isVip) {
                    viewModel.setVipPreviewEnabled(true)
                }
            },
            onBillingMessage = { msg -> viewModel.showMessage(msg) }
        )
    }
    val billingState by billingManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        billingManager.startConnection()
    }

    DisposableEffect(Unit) {
        onDispose { billingManager.endConnection() }
    }

    val launchRewardedAd: (Boolean) -> Unit = { isMilestone ->
        adMobManager.showRewardedAd(
            activity = activity,
            onRewardEarned = { viewModel.claimCompletedVideoReward() },
            onClosedWithoutReward = { viewModel.cancelVideoAdEarly() },
            onUnavailable = { viewModel.openVideoFallback(isMilestone = isMilestone) }
        )
    }

    // Reactive Firebase Auth state listener (single source of truth)
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            viewModel.onAuthStateChanged(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Silent startup auto sign-in for returning Google users (never blocks guest play!)
    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user -> viewModel.onAuthStateChanged(user) }
        )
    }

    // Track real active play seconds while app is resumed and flush on pause
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.syncToCloudIfSignedIn()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(lifecycleOwner) {
        while (true) {
            delay(5000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                viewModel.addActivePlaySeconds(5L)
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (state.activeTab != AppTab.PLAY &&
        state.activeTab != AppTab.ACCOUNT &&
        state.activeTab != AppTab.ADMIN &&
        state.activeTab != AppTab.VIP &&
        state.activeTab != AppTab.PRIVACY
    ) {
        BackHandler { viewModel.selectTab(AppTab.PLAY) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            PolkaBackdrop()
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopHudBar(
                        points = state.progress.points,
                        streakDays = state.progress.streakDays,
                        muted = state.progress.muted,
                        isLinked = state.signedInUid != null,
                        isVip = state.progress.isVip,
                        onToggleMute = viewModel::toggleMute,
                        onOpenAccount = { viewModel.selectTab(AppTab.ACCOUNT) },
                        onOpenVip = { viewModel.selectTab(AppTab.VIP) }
                    )
                },
                bottomBar = {
                    if (!isWide) {
                        ComicBottomBar(
                            activeTab = state.activeTab,
                            claimableTasks = claimableTasksCount,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWide) {
                        NavigationRail(containerColor = ComicWhite) {
                            navEntries.forEach { entry ->
                                NavigationRailItem(
                                    selected = state.activeTab == entry.tab,
                                    onClick = { viewModel.selectTab(entry.tab) },
                                    icon = { Icon(entry.icon, contentDescription = entry.label) },
                                    label = { Text(entry.label) },
                                    modifier = Modifier.testTag(entry.tag)
                                )
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
                        label = "tab_content",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            AppTab.PLAY -> PlayScreen(
                                state = state,
                                onSubmitText = viewModel::submitTextAnswer,
                                onSelectChoice = viewModel::submitChoice,
                                onTapItem = viewModel::submitTapTarget,
                                onLongPressComplete = viewModel::submitLongPress,
                                onOrderComplete = viewModel::submitOrder,
                                onMemoryNote = viewModel::onMemoryNote,
                                onWrongInteraction = viewModel::onMemoryWrong,
                                onBuyLupaHint = viewModel::buyLupaHint,
                                onDismissHint = viewModel::dismissHintDialog,
                                onRequestSkip = viewModel::requestSkipDialog,
                                onContinueWin = viewModel::continueAfterWin,
                                onOpenAccount = { viewModel.selectTab(AppTab.ACCOUNT) },
                                onDismissLinkBanner = viewModel::dismissLinkBanner,
                                claimableTasksCount = claimableTasksCount,
                                onOpenMissions = { viewModel.selectTab(AppTab.TASKS) },
                                onWatchVideo = { launchRewardedAd(false) },
                                onOpenVip = { viewModel.selectTab(AppTab.VIP) }
                            )
                            AppTab.MAP -> MapScreen(
                                progress = state.progress,
                                onSelectLevel = viewModel::openLevel
                            )
                            AppTab.TASKS -> TasksScreen(
                                progress = state.progress,
                                onClaimTask = viewModel::claimDailyTask
                            )
                            AppTab.ACHIEVEMENTS -> AchievementsScreen(
                                progress = state.progress
                            )
                            AppTab.ACCOUNT -> AccountScreen(
                                isSignedIn = state.signedInUid != null,
                                authEmail = state.signedInEmail,
                                isAdmin = state.isAdmin,
                                isSyncing = state.isSyncing,
                                isAuthLoading = state.isAuthLoading,
                                currentLevel = state.progress.currentLevel,
                                streakDays = state.progress.streakDays,
                                accountPrefs = state.accountPrefs,
                                onBack = { viewModel.selectTab(AppTab.PLAY) },
                                onSignInWithGoogle = {
                                    viewModel.setAuthLoading(true)
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = { user ->
                                            viewModel.setAuthLoading(false)
                                            viewModel.onAuthStateChanged(user)
                                        },
                                        onAuthError = { msg ->
                                            viewModel.setAuthLoading(false)
                                            viewModel.showMessage(msg)
                                        },
                                        onAuthCancelled = {
                                            viewModel.setAuthLoading(false)
                                        }
                                    )
                                },
                                onSignOut = {
                                    viewModel.stopAdminPlayersStream()
                                    GoogleAuthHelper.signOut(credentialManager, scope) {
                                        viewModel.onAuthStateChanged(null)
                                        viewModel.showMessage("Sesión cerrada. Tu avance local sigue aquí.")
                                    }
                                },
                                onSyncNow = { viewModel.syncToCloudIfSignedIn(showConfirmation = true) },
                                onSaveAccountPrefs = viewModel::saveAccountPrefs,
                                onTestNotification = viewModel::sendTestNotification,
                                onOpenAdminPanel = { viewModel.selectTab(AppTab.ADMIN) },
                                onShowMessage = viewModel::showMessage,
                                isVip = state.progress.isVip,
                                onOpenVip = { viewModel.selectTab(AppTab.VIP) },
                                onOpenPrivacy = { viewModel.openPrivacyPolicy(AppTab.ACCOUNT) },
                                onDeleteCloudAccount = {
                                    viewModel.deleteAccountAndData {
                                        GoogleAuthHelper.signOut(credentialManager, scope) {}
                                    }
                                },
                                onResetLocalProgress = viewModel::resetLocalProgress
                            )
                            AppTab.ADMIN -> AdminPanelScreen(
                                adminState = state.adminPlayersState,
                                onBack = { viewModel.selectTab(AppTab.ACCOUNT) },
                                onRefresh = viewModel::refreshAdminPlayers,
                                usingTestAds = adMobStatus.usingTestIds,
                                billingProductLoaded = billingState.productLoaded,
                                vipProductId = BuildConfig.VIP_PRODUCT_ID
                            )
                            AppTab.VIP -> VipSubscriptionScreen(
                                isVip = state.progress.isVip,
                                savedCountryCode = state.progress.vipCountryCode,
                                localizedPlayPrice = billingState.localizedPlayPrice,
                                billingNote = billingState.statusNote,
                                onSelectCountry = viewModel::setVipCountryCode,
                                onToggleVipPreview = viewModel::setVipPreviewEnabled,
                                onSubscribeWithPlay = { billingManager.launchVipPurchase(activity) },
                                onOpenPrivacy = { viewModel.openPrivacyPolicy(AppTab.VIP) },
                                onBack = { viewModel.selectTab(AppTab.PLAY) }
                            )
                            AppTab.PRIVACY -> PrivacyPolicyScreen(
                                onBack = viewModel::closePrivacyPolicy,
                                onCopiedMessage = viewModel::showMessage
                            )
                        }
                    }
                }
            }
            ConfettiBurst(burstKey = state.confettiTrigger)
        }
    }

    if (state.showStreakDialog) {
        StreakWelcomeDialog(
            streakDays = state.progress.streakDays,
            rewardPoints = state.streakRewardToday,
            onClaim = viewModel::claimStreakReward
        )
    }

    state.pendingChestLevel?.let { chestLvl ->
        ChestRewardDialog(
            levelNumber = chestLvl,
            rewardPoints = GameEconomy.chestRewardFor(chestLvl, state.progress.isVip),
            onClaim = viewModel::claimChestReward
        )
    }

    state.pendingAdMilestoneLevel?.let { milestoneLvl ->
        MilestoneAdOfferDialog(
            levelNumber = milestoneLvl,
            rewardPoints = GameEconomy.videoRewardFor(state.progress.isVip),
            onWatchVideo = {
                viewModel.consumeMilestoneLevelAfter()
                launchRewardedAd(true)
            },
            onOpenVip = {
                viewModel.skipMilestoneAdOffer()
                viewModel.selectTab(AppTab.VIP)
            },
            onSkipOffer = viewModel::skipMilestoneAdOffer
        )
    }

    if (state.showRewardedVideoPlayer) {
        RewardedVideoPlayerDialog(
            rewardPoints = GameEconomy.videoRewardFor(state.progress.isVip),
            onCompletedClaim = viewModel::claimCompletedVideoReward,
            onCancelledEarly = viewModel::cancelVideoAdEarly
        )
    }

    if (state.showSkipDialog) {
        SkipConfirmDialog(
            currentPoints = state.progress.points,
            skipCost = GameEconomy.skipCostFor(state.progress.isVip),
            onConfirm = viewModel::confirmSkipLevel,
            onDismiss = viewModel::dismissDialogs
        )
    }

    if (state.showNoPointsDialog) {
        NoPointsDialog(
            videoReward = GameEconomy.videoRewardFor(state.progress.isVip),
            isVip = state.progress.isVip,
            onDismiss = viewModel::dismissDialogs
        )
    }
}

@Composable
private fun TopHudBar(
    points: Int,
    streakDays: Int,
    muted: Boolean,
    isLinked: Boolean,
    isVip: Boolean,
    onToggleMute: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenVip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Bold tilted comic logo stamp (+ quick VIP crown pill)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.graphicsLayer { rotationZ = -3f }) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ComicInk)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PopPink)
                        .border(2.6.dp, ComicInk, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "UNO MÁS!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ComicWhite
                    )
                }
            }
            IconButton(
                onClick = onOpenVip,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_vip_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isVip) PopYellow else ComicWhite)
                        .border(2.2.dp, ComicInk, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "👑",
                        fontSize = 16.sp
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatPill(emoji = "🔥", value = "$streakDays", containerColor = ComicWhite)
            StatPill(
                emoji = "⭐",
                value = "$points",
                containerColor = PopYellow,
                modifier = Modifier.testTag("points_pill")
            )
            IconButton(
                onClick = onOpenAccount,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("account_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ComicInk)
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isLinked) PopLime else ComicWhite)
                            .border(2.2.dp, ComicInk, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Cuenta y recordatorios",
                            tint = ComicInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (!isLinked) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(PopPink)
                                .border(1.4.dp, ComicInk, RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mute_toggle_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ComicInk)
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ComicWhite)
                            .border(2.2.dp, ComicInk, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (muted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = "Activar o silenciar sonidos",
                            tint = ComicInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Custom comic bottom navigation bar with thick ink border & yellow sticker active state. */
@Composable
private fun ComicBottomBar(
    activeTab: AppTab,
    claimableTasks: Int,
    onSelectTab: (AppTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(ComicInk)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navEntries.forEach { entry ->
                val selected = activeTab == entry.tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 3.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) PopYellow else Color.Transparent)
                        .then(
                            if (selected) Modifier.border(2.4.dp, ComicInk, RoundedCornerShape(14.dp))
                            else Modifier
                        )
                        .clickable { onSelectTab(entry.tab) }
                        .padding(vertical = 7.dp)
                        .testTag(entry.tag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = entry.label,
                                tint = if (selected) ComicInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            if (entry.tab == AppTab.TASKS && claimableTasks > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-4).dp)
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PopPink)
                                        .border(1.5.dp, ComicInk, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$claimableTasks", fontSize = 9.sp, color = ComicWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (selected) ComicInk else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
