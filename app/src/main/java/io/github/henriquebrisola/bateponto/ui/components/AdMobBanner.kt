package io.github.henriquebrisola.bateponto.ui.components

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import io.github.henriquebrisola.bateponto.ads.AdConfig

/**
 * Anchored adaptive Google AdMob banner displayed exclusively on Setup / Edit screens.
 * Never rendered on the active full-screen GameScreen.
 */
@Composable
fun AdMobBanner(
    canRequestAds: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!canRequestAds || LocalInspectionMode.current) return

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val adWidthDp = remember(configuration.screenWidthDp) {
        computeAdWidthDp(context, configuration.screenWidthDp)
    }

    val adView = remember(adWidthDp) {
        AdView(context).apply {
            adUnitId = AdConfig.bannerAdUnitId
            setAdSize(
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
            )
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { adView },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun computeAdWidthDp(context: Context, fallbackWidthDp: Int): Int {
    val density = context.resources.displayMetrics.density
    if (density <= 0f) return fallbackWidthDp.coerceAtLeast(320)

    val widthPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val wm = context.getSystemService(WindowManager::class.java)
        wm?.currentWindowMetrics?.bounds?.width() ?: context.resources.displayMetrics.widthPixels
    } else {
        context.resources.displayMetrics.widthPixels
    }
    return (widthPx / density).toInt().coerceAtLeast(320)
}
