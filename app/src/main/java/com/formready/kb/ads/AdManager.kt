package com.formready.kb.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.formready.kb.BuildConfig
import com.formready.kb.ui.theme.RetroPalette
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * AdMob integration. Debug builds use Google's official Test Ad Unit IDs via BuildConfig;
 * release builds use your live AdMob IDs configured in app/build.gradle.kts.
 */
object AdManager {
    private val rewardedAdUnitId: String get() = BuildConfig.ADMOB_REWARDED_UNIT_ID

    @Volatile
    private var initialized = false
    private var cachedRewardedAd: RewardedAd? = null
    private var loadingRewarded = false

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        runCatching {
            MobileAds.initialize(context.applicationContext) {}
        }
    }

    fun preloadRewardedAd(context: Context) {
        if (loadingRewarded || cachedRewardedAd != null) return
        loadingRewarded = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            context.applicationContext,
            rewardedAdUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    cachedRewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    cachedRewardedAd = null
                }
            }
        )
    }

    fun showRewardedUnlock(
        context: Context,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val activity = context.findActivity()
        val ad = cachedRewardedAd
        if (activity == null || ad == null) {
            preloadRewardedAd(context)
            onUnavailable()
            return
        }

        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                cachedRewardedAd = null
                preloadRewardedAd(context)
                if (rewarded) onRewardEarned()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                cachedRewardedAd = null
                preloadRewardedAd(context)
                onUnavailable()
            }
        }
        ad.show(activity) {
            rewarded = true
        }
    }
}

@Composable
fun AdBannerBar(
    visible: Boolean,
    onRemoveAds: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val context = LocalContext.current
    val adView = remember {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(Unit) {
        onDispose { adView.destroy() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(RetroPalette.SurfaceLowest)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
        ) {
            drawLine(
                color = RetroPalette.OutlineVariant,
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(RetroPalette.SurfaceLow)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "AD",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = RetroPalette.InkSecondary
                    )
                }
                Text(
                    text = "Sponsored banner",
                    style = MaterialTheme.typography.bodySmall,
                    color = RetroPalette.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = RetroPalette.SurfaceLow,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onRemoveAds)
            ) {
                Text(
                    text = "Buy a coffee",
                    style = MaterialTheme.typography.labelMedium,
                    color = RetroPalette.Ink,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(factory = { adView })
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
