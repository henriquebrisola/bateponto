package com.bateponto.app.ads

import com.bateponto.app.BuildConfig

object AdConfig {
    val bannerAdUnitId: String
        get() = BuildConfig.ADMOB_BANNER_AD_UNIT_ID

    const val PRIVACY_POLICY_URL = "https://henriquebrisola.github.io/bateponto/privacy.html"
}
