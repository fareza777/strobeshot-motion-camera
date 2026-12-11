package com.f7developer.strobeshot.monetization

import com.f7developer.strobeshot.BuildConfig

/** Central monetization configuration backed by build-time production IDs. */
object MonetizationConfig {
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    const val REMOVE_ADS_PRODUCT_ID = "remove_ads"
    const val REMOVE_ADS_PRICE_USD = "\$4.99"
    const val INTERSTITIAL_COOLDOWN_MS = 120_000L
    const val INTERSTITIAL_EXPORT_INTERVAL = 3

    val useTestAdUnits: Boolean
        get() = BuildConfig.DEBUG

    val productionBannerId: String
        get() = BuildConfig.PRODUCTION_ADMOB_BANNER_ID

    val productionInterstitialId: String
        get() = BuildConfig.PRODUCTION_ADMOB_INTERSTITIAL_ID

    val productionRewardedId: String
        get() = BuildConfig.PRODUCTION_ADMOB_REWARDED_ID

    val bannerUnitId: String?
        get() = if (useTestAdUnits) TEST_BANNER_ID else productionBannerId.ifBlank { null }

    val interstitialUnitId: String?
        get() = if (useTestAdUnits) TEST_INTERSTITIAL_ID else productionInterstitialId.ifBlank { null }

    val rewardedUnitId: String?
        get() = if (useTestAdUnits) TEST_REWARDED_ID else productionRewardedId.ifBlank { null }
}
