package com.example.monetization

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AdMobStatus(
    val initialized: Boolean = false,
    val isLoading: Boolean = false,
    val isReady: Boolean = false,
    val usingTestIds: Boolean = BuildConfig.IS_TEST_AD_CONFIG,
    val lastError: String? = null
)

/**
 * Manages real Google AdMob Rewarded Ads.
 * Uses official Google test IDs by default (safe during development/preview)
 * and automatically swaps to production IDs supplied via Secrets (.env).
 */
class AdMobManager(context: Context) {
    private val appContext = context.applicationContext
    private val rewardedUnitId: String = BuildConfig.ADMOB_REWARDED_UNIT_ID
    private var rewardedAd: RewardedAd? = null

    private val _status = MutableStateFlow(AdMobStatus())
    val status: StateFlow<AdMobStatus> = _status.asStateFlow()

    private var isInitializing = false
    private val mainHandler = Handler(Looper.getMainLooper())

    fun initialize(onReady: (() -> Unit)? = null) {
        if (_status.value.initialized) {
            mainHandler.post { loadRewardedAd() }
            onReady?.invoke()
            return
        }
        if (isInitializing) return
        isInitializing = true
        Thread {
            try {
                MobileAds.initialize(appContext) {
                    isInitializing = false
                    _status.value = _status.value.copy(initialized = true, lastError = null)
                    mainHandler.post {
                        loadRewardedAd()
                        onReady?.invoke()
                    }
                }
            } catch (e: Exception) {
                isInitializing = false
                Log.w(TAG, "AdMob init skipped: ${e.message}")
                _status.value = _status.value.copy(initialized = false, lastError = e.message)
            }
        }.start()
    }

    fun loadRewardedAd() {
        if (!_status.value.initialized || rewardedAd != null || _status.value.isLoading) return
        _status.value = _status.value.copy(isLoading = true, lastError = null)
        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                rewardedUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _status.value = _status.value.copy(
                            isLoading = false,
                            isReady = true,
                            lastError = null
                        )
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _status.value = _status.value.copy(
                            isLoading = false,
                            isReady = false,
                            lastError = error.message
                        )
                        Log.w(TAG, "RewardedAd failed to load: ${error.message}")
                    }
                }
            )
        } catch (e: Exception) {
            rewardedAd = null
            _status.value = _status.value.copy(isLoading = false, isReady = false, lastError = e.message)
        }
    }

    /**
     * Shows a loaded AdMob RewardedAd if available.
     * Grants reward strictly inside OnUserEarnedRewardListener when user finishes watching.
     * Calls [onUnavailable] when offline/no-fill so the app can gracefully show its validated preview ad.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onClosedWithoutReward: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (activity == null || ad == null) {
            if (!_status.value.initialized) initialize() else loadRewardedAd()
            onUnavailable()
            return
        }

        var earnedReward = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _status.value = _status.value.copy(isReady = false)
                loadRewardedAd()
                if (earnedReward) {
                    onRewardEarned()
                } else {
                    onClosedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _status.value = _status.value.copy(isReady = false, lastError = adError.message)
                loadRewardedAd()
                onUnavailable()
            }
        }

        try {
            ad.show(activity) {
                earnedReward = true
            }
        } catch (e: Exception) {
            Log.w(TAG, "RewardedAd show error: ${e.message}")
            rewardedAd = null
            _status.value = _status.value.copy(isReady = false, lastError = e.message)
            onUnavailable()
        }
    }

    companion object {
        private const val TAG = "AdMobManager"
    }
}
