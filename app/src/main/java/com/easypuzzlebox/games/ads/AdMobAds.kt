package com.easypuzzlebox.games.ads

import android.app.Activity
import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.getSystemService
import com.easypuzzlebox.games.BuildConfig
import com.easypuzzlebox.games.data.Store
import com.easypuzzlebox.games.ui.Palette
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdPreloader
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.lang.ref.WeakReference
import kotlin.concurrent.thread

/**
 * AdMob, built for an app that is mostly used offline: nothing here is needed to play. Ads wake up when
 * a connection appears and step aside when it goes. SDK callbacks arrive on background threads, so
 * everything that touches our state goes through [onMain].
 */
class AdMobAds(private val app: Application, private val store: Store) : Ads {
    private val main = Handler(Looper.getMainLooper())
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(app)
    private val appStart = SystemClock.elapsedRealtime()
    private var lastFullScreenAd: Long? = null

    private var online by mutableStateOf(false)
    private var sdkReady by mutableStateOf(false)
    private var rewardLoaded by mutableStateOf(false)
    override var privacyOptionsNeeded by mutableStateOf(false)
        private set
    override val rewardReady get() = online && rewardLoaded

    private var sdkStarting = false
    private var askingConsent = false
    private var consentUpToDate = false
    private var consentFailures = 0
    private var currentActivity = WeakReference<Activity>(null)

    private val tryAgain = Runnable { wakeUp() }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else main.post(block)
    }

    init {
        app.registerActivityLifecycleCallbacks(object : SimpleLifecycleCallbacks() {
            override fun onActivityResumed(activity: Activity) {
                // Ad activities come through here too; consent forms belong on our own screen.
                if (activity.javaClass.name.startsWith(APP_PACKAGE)) {
                    currentActivity = WeakReference(activity)
                    wakeUp()
                }
            }
        })
        try {
            app.getSystemService<ConnectivityManager>()?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    val works = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    onMain { connectionChanged(works) }
                }

                override fun onLost(network: Network) = onMain { connectionChanged(false) }
            })
        } catch (e: RuntimeException) {
            // Some phones refuse network callbacks. The game goes on without ads.
            Log.w(TAG, "Cannot watch the connection", e)
        }
    }

    private fun connectionChanged(value: Boolean) {
        if (online == value) return
        online = value
        if (value) {
            wakeUp()
            if (sdkReady) restartIdlePreloaders()
        }
    }

    /** Consent first, then the SDK. Safe to call often. */
    private fun wakeUp() {
        val activity = currentActivity.get() ?: return
        if (!online || askingConsent) return
        if (consentUpToDate) return startSdk()
        askingConsent = true
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                consentUpToDate = true
                consentFailures = 0
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    askingConsent = false
                    startSdk()
                }
            },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                askingConsent = false
                startSdk()
                // Without an answer there are no ads, so try again soon rather than at the next visit.
                val wait = AdPolicy.retryDelayMs(consentFailures++)
                main.removeCallbacks(tryAgain)
                main.postDelayed(tryAgain, wait)
            },
        )
        // A choice from an earlier visit is enough to begin with.
        startSdk()
    }

    private fun startSdk() {
        privacyOptionsNeeded = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (sdkStarting || !consent.canRequestAds()) return
        sdkStarting = true
        thread(name = "ads-start") {
            val requests = RequestConfiguration.Builder()
                // General-audience ads only. Whole topics, such as gambling, are blocked on the AdMob website.
                .setMaxAdContentRating(RequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_PG)
                .build()
            MobileAds.initialize(app, InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).setRequestConfiguration(requests).build())
            onMain {
                sdkReady = true
                startInterstitials()
                startRewards()
            }
        }
    }

    private fun preload(unit: String) = PreloadConfiguration(AdRequest.Builder(unit).build())

    private fun startInterstitials() {
        InterstitialAdPreloader.start(BuildConfig.AD_INTERSTITIAL, preload(BuildConfig.AD_INTERSTITIAL))
    }

    private fun startRewards() {
        RewardedAdPreloader.start(BuildConfig.AD_REWARDED, preload(BuildConfig.AD_REWARDED), object : PreloadCallback {
            override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) = onMain { rewardLoaded = true }
            override fun onAdsExhausted(preloadId: String) = onMain { rewardLoaded = false }
            override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) {
                Log.d(TAG, "No reward ad: ${adError.message}")
            }
        })
    }

    /** After a long time offline the SDK waits a long time before trying again. A new start tries at once. */
    private fun restartIdlePreloaders() {
        if (!InterstitialAdPreloader.isAdAvailable(BuildConfig.AD_INTERSTITIAL)) {
            InterstitialAdPreloader.destroy(BuildConfig.AD_INTERSTITIAL)
            startInterstitials()
        }
        if (!RewardedAdPreloader.isAdAvailable(BuildConfig.AD_REWARDED)) {
            RewardedAdPreloader.destroy(BuildConfig.AD_REWARDED)
            startRewards()
        }
    }

    override fun roundFinished(activity: Activity, then: () -> Unit) {
        store.roundsFinished += 1
        val now = SystemClock.elapsedRealtime()
        val allowed = sdkReady && online &&
            AdPolicy.mayShowFullScreen(store.roundsFinished, now, appStart, lastFullScreenAd)
        val ad = if (allowed) InterstitialAdPreloader.pollAd(BuildConfig.AD_INTERSTITIAL) else null
        if (ad == null) return then()

        val finish = FinishOnce(activity) {
            lastFullScreenAd = SystemClock.elapsedRealtime()
            then()
        }
        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() = onMain { finish.now() }
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = onMain { finish.now() }
        }
        ad.show(activity)
    }

    override fun showReward(activity: Activity, done: (Boolean) -> Unit) {
        val ad = if (sdkReady && online) RewardedAdPreloader.pollAd(BuildConfig.AD_REWARDED) else null
        if (ad == null) return done(false)

        var earned = false
        val finish = FinishOnce(activity) {
            // Someone who just chose to watch an ad is not shown another one right after.
            if (earned) lastFullScreenAd = SystemClock.elapsedRealtime()
            done(earned)
        }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() = onMain { finish.now() }
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = onMain { finish.now() }
        }
        ad.show(activity) { onMain { earned = true } }
    }

    /**
     * Runs [action] exactly once: when the ad says it closed, or, if the ad never says so, shortly after
     * our own screen is back in front. A broken ad must never leave a player stuck.
     */
    private inner class FinishOnce(private val activity: Activity, private val action: () -> Unit) {
        private var finished = false
        private val watcher = object : SimpleLifecycleCallbacks() {
            override fun onActivityResumed(activity: Activity) {
                if (activity === this@FinishOnce.activity) main.postDelayed({ now() }, 800)
            }
        }

        init {
            app.registerActivityLifecycleCallbacks(watcher)
            // The ad never opened at all.
            main.postDelayed({ if (!finished && activity.hasWindowFocus()) now() }, 6000)
        }

        fun now() {
            if (finished) return
            finished = true
            app.unregisterActivityLifecycleCallbacks(watcher)
            action()
        }
    }

    override fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options: ${error.message}")
        }
    }

    @Composable
    override fun Banner(modifier: Modifier) {
        val activity = LocalActivity.current ?: return
        if (!sdkReady) return
        BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val width = maxWidth.value.toInt()
            val adView = remember(width) { AdView(activity) }
            var loaded by remember(width) { mutableStateOf(false) }
            LaunchedEffect(adView, online) {
                if (!online || loaded) return@LaunchedEffect
                // Google would rather have the "large" banner, up to twice as tall. That takes room from
                // the board, and big pieces matter more here.
                @Suppress("DEPRECATION")
                val size = AdSize.getPortraitAnchoredAdaptiveBannerAdSize(activity, width)
                adView.loadAd(BannerAdRequest.Builder(BuildConfig.AD_BANNER, size).build(), object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) = onMain { loaded = true }
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.d(TAG, "No banner: ${adError.message}")
                    }
                })
            }
            DisposableEffect(adView) { onDispose { adView.destroy() } }
            AndroidView(factory = { adView }, modifier = if (loaded) Modifier.background(Palette.card) else Modifier)
        }
    }

    private open class SimpleLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    private companion object {
        const val TAG = "Ads"
        const val APP_PACKAGE = "com.easypuzzlebox.games"
    }
}
