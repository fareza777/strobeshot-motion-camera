package com.f7developer.strobeshot.monetization

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Safe-area friendly banner. The caller decides placement; it is never used over the camera controls. */
@Composable
fun StrobeBannerAd(
    adsRemoved: Boolean,
    modifier: Modifier = Modifier,
) {
    if (adsRemoved) return
    val unitId = MonetizationConfig.bannerUnitId ?: return
    val context = LocalContext.current
    val adView = remember(unitId) {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = unitId
        }
    }
    DisposableEffect(adView) {
        adView.loadAd(AdRequest.Builder().build())
        onDispose { adView.destroy() }
    }
    AndroidView(factory = { adView }, modifier = modifier)
}

class AdsController(private val context: Context) {

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var lastInterstitialAtMs = 0L

    private val _interstitialReady = MutableStateFlow(false)
    val interstitialReady: StateFlow<Boolean> = _interstitialReady.asStateFlow()

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    fun initialize() {
        if (MonetizationConfig.bannerUnitId == null &&
            MonetizationConfig.interstitialUnitId == null &&
            MonetizationConfig.rewardedUnitId == null
        ) return
        runCatching {
            MobileAds.initialize(context) {
                Handler(Looper.getMainLooper()).post {
                    preloadInterstitial()
                    preloadRewarded()
                }
            }
        }
    }

    fun preloadInterstitial() {
        if (interstitialAd != null) return
        val unitId = MonetizationConfig.interstitialUnitId ?: return
        InterstitialAd.load(
            context,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    _interstitialReady.value = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    _interstitialReady.value = false
                }
            }
        )
    }

    fun preloadRewarded() {
        if (rewardedAd != null) return
        val unitId = MonetizationConfig.rewardedUnitId ?: return
        RewardedAd.load(
            context,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    _rewardedReady.value = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    _rewardedReady.value = false
                }
            }
        )
    }

    /** Shows an interstitial only at natural completion moments and after a conservative cooldown. */
    fun maybeShowInterstitial(activity: Activity, exportCount: Int, adsRemoved: Boolean): Boolean {
        if (adsRemoved || exportCount % MonetizationConfig.INTERSTITIAL_EXPORT_INTERVAL != 0) return false
        val now = System.currentTimeMillis()
        if (now - lastInterstitialAtMs < MonetizationConfig.INTERSTITIAL_COOLDOWN_MS) return false
        val ad = interstitialAd ?: run {
            preloadInterstitial()
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _interstitialReady.value = false
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                interstitialAd = null
                _interstitialReady.value = false
                preloadInterstitial()
            }
        }
        lastInterstitialAtMs = now
        interstitialAd = null
        _interstitialReady.value = false
        ad.show(activity)
        return true
    }

    /** Rewarded ads are strictly opt-in. The reward callback is invoked only after the user earns the reward. */
    fun showRewardedForDouble(
        activity: Activity,
        adsRemoved: Boolean,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit = {},
    ) {
        val ad = rewardedAd
        // Rewarded ads remain available after Remove Ads because they are explicitly opt-in.
        if (ad == null) {
            onUnavailable()
            preloadRewarded()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (earned) onRewardEarned()
                rewardedAd = null
                _rewardedReady.value = false
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                rewardedAd = null
                _rewardedReady.value = false
                preloadRewarded()
                onUnavailable()
            }
        }
        rewardedAd = null
        _rewardedReady.value = false
        ad.show(activity) {
            earned = true
        }
    }
}
