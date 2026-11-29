package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.example.data.MonetizationDefaults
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

/**
 * Manages Google Mobile Ads Rewarded Ads using Google's official Android Test IDs.
 *
 * IMPORTANT:
 * - Official Android AdMob Test App ID (configured in AndroidManifest.xml):
 *   ca-app-pub-3940256099942544~3347511713
 * - Official Android Rewarded Ad Test Unit ID:
 *   ca-app-pub-3940256099942544/5224354917
 *
 * Replace these test IDs with your production AdMob App ID and Rewarded Ad Unit ID
 * only when the app is ready to publish to Google Play.
 */
object AdMobTestConfig {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
}

enum class RewardedAdStatus {
    IDLE,
    LOADING,
    READY,
    UNAVAILABLE_SIMULATED_FALLBACK,
}

class RewardedAdManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private var rewardedAd: RewardedAd? = null
    private var initialized = false

    private val _adStatus = MutableStateFlow(RewardedAdStatus.IDLE)
    val adStatus: StateFlow<RewardedAdStatus> = _adStatus.asStateFlow()

    fun initializeAndPreload() {
        if (!initialized) {
            initialized = true
            runCatching {
                MobileAds.initialize(appContext) {
                    preloadRewardedAd()
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds SDK unavailable; simulated fallback ready", err)
                _adStatus.value = RewardedAdStatus.UNAVAILABLE_SIMULATED_FALLBACK
            }
        } else if (rewardedAd == null && _adStatus.value != RewardedAdStatus.LOADING) {
            preloadRewardedAd()
        }
    }

    fun preloadRewardedAd() {
        if (_adStatus.value == RewardedAdStatus.LOADING) return
        _adStatus.value = RewardedAdStatus.LOADING
        runCatching {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                AdMobTestConfig.TEST_REWARDED_AD_UNIT_ID,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _adStatus.value = RewardedAdStatus.READY
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "Test rewarded ad failed to load (${error.code}): ${error.message}")
                        rewardedAd = null
                        _adStatus.value = RewardedAdStatus.UNAVAILABLE_SIMULATED_FALLBACK
                    }
                }
            )
        }.onFailure { err ->
            Log.w(TAG, "RewardedAd.load threw; using simulated fallback", err)
            rewardedAd = null
            _adStatus.value = RewardedAdStatus.UNAVAILABLE_SIMULATED_FALLBACK
        }
    }

    fun showOrFallback(
        activity: Activity?,
        onEarnedReward: (coinsAwarded: Int, fromRealSdk: Boolean) -> Unit,
        onLaunchSimulatedAd: () -> Unit,
        onDismissedWithoutReward: () -> Unit = {},
    ) {
        val currentAd = rewardedAd
        if (activity == null || currentAd == null) {
            preloadRewardedAd()
            onLaunchSimulatedAd()
            return
        }

        var rewardGranted = false
        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preloadRewardedAd()
                if (!rewardGranted) {
                    onDismissedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Test rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                preloadRewardedAd()
                onLaunchSimulatedAd()
            }
        }

        runCatching {
            currentAd.show(activity) {
                rewardGranted = true
                onEarnedReward(MonetizationDefaults.REWARDED_AD_COIN_REWARD, true)
            }
        }.onFailure {
            rewardedAd = null
            preloadRewardedAd()
            onLaunchSimulatedAd()
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
