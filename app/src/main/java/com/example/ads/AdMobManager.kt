package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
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

object AdMobManager {

    private const val TAG = "AdMobManager"

    // Official Google Mobile Ads Test Ad Unit IDs
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    /** Credits granted for one fully watched rewarded video (matches the "+5" shown in the UI). */
    const val REWARD_CREDITS = 5

    // Debug builds always use Google's test units (clicking live ads in testing breaks AdMob policy).
    // Release builds use the IDs from .env (ADMOB_*), see .env.example.
    val bannerAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_AD_UNIT_ID else BuildConfig.ADMOB_BANNER_ID
    private val interstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_INTERSTITIAL_AD_UNIT_ID else BuildConfig.ADMOB_INTERSTITIAL_ID
    private val rewardedAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_AD_UNIT_ID else BuildConfig.ADMOB_REWARDED_ID

    private var isInitialized = false

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false

    private var rewardedAd: RewardedAd? = null
    private var isRewardedLoading = false

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _lastAdEvent = MutableStateFlow<String?>(null)
    val lastAdEvent: StateFlow<String?> = _lastAdEvent.asStateFlow()

    /**
     * Initializes the Google Mobile Ads SDK and pre-loads initial ads.
     */
    fun initialize(context: Context) {
        if (isInitialized) return
        try {
            MobileAds.initialize(context) { status ->
                Log.d(TAG, "AdMob SDK Initialized: ${status.adapterStatusMap}")
                isInitialized = true
                loadInterstitial(context)
                loadRewarded(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing MobileAds SDK", e)
        }
    }

    /**
     * Pre-loads an interstitial ad.
     */
    fun loadInterstitial(context: Context, isAdFree: Boolean = false) {
        if (isAdFree) {
            interstitialAd = null
            return
        }
        if (interstitialAd != null || isInterstitialLoading) return

        isInterstitialLoading = true
        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context,
            interstitialAdUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isInterstitialLoading = false
                    Log.d(TAG, "Interstitial ad loaded successfully.")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    interstitialAd = null
                    isInterstitialLoading = false
                    Log.w(TAG, "Failed to load interstitial ad: ${loadAdError.message}")
                }
            }
        )
    }

    /**
     * Shows the interstitial ad if available and user is not ad-free.
     */
    fun showInterstitial(
        activity: Activity,
        isAdFree: Boolean,
        onAdClosed: () -> Unit
    ) {
        if (isAdFree) {
            onAdClosed()
            return
        }

        val ad = interstitialAd
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Interstitial ad dismissed.")
                    interstitialAd = null
                    _lastAdEvent.value = "Interstitial Ad completed"
                    loadInterstitial(activity.applicationContext, isAdFree)
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Interstitial failed to show: ${adError.message}")
                    interstitialAd = null
                    loadInterstitial(activity.applicationContext, isAdFree)
                    onAdClosed()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Interstitial ad showed.")
                }
            }
            ad.show(activity)
        } else {
            Log.d(TAG, "Interstitial ad not ready, invoking callback immediately.")
            loadInterstitial(activity.applicationContext, isAdFree)
            onAdClosed()
        }
    }

    /**
     * Pre-loads a rewarded ad.
     */
    fun loadRewarded(context: Context) {
        if (rewardedAd != null || isRewardedLoading) return

        isRewardedLoading = true
        val adRequest = AdRequest.Builder().build()

        RewardedAd.load(
            context,
            rewardedAdUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isRewardedLoading = false
                    _isRewardedReady.value = true
                    Log.d(TAG, "Rewarded ad loaded successfully.")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    rewardedAd = null
                    isRewardedLoading = false
                    _isRewardedReady.value = false
                    Log.w(TAG, "Failed to load rewarded ad: ${loadAdError.message}")
                }
            }
        )
    }

    /**
     * Shows a rewarded ad. Credits are granted only when the user has watched the ad to the end
     * (AdMob's reward callback); a missing or failed ad grants nothing and calls [onUnavailable].
     */
    fun showRewarded(
        activity: Activity,
        onRewardEarned: (rewardAmount: Int, rewardType: String) -> Unit,
        onAdDismissed: () -> Unit,
        onUnavailable: () -> Unit = {}
    ) {
        val ad = rewardedAd
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Rewarded ad dismissed.")
                    rewardedAd = null
                    _isRewardedReady.value = false
                    loadRewarded(activity.applicationContext)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                    rewardedAd = null
                    _isRewardedReady.value = false
                    loadRewarded(activity.applicationContext)
                    _lastAdEvent.value = "The ad could not be shown. Please try again."
                    onUnavailable()
                    onAdDismissed()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Rewarded ad showed.")
                }
            }

            ad.show(activity) { rewardItem ->
                val type = rewardItem.type.ifEmpty { "OCR Credits" }
                Log.d(TAG, "User earned reward: $REWARD_CREDITS $type")
                _lastAdEvent.value = "Earned $REWARD_CREDITS credits from a rewarded ad!"
                onRewardEarned(REWARD_CREDITS, type)
            }
        } else {
            Log.d(TAG, "Rewarded ad not loaded yet; no reward granted.")
            loadRewarded(activity.applicationContext)
            _lastAdEvent.value = "No ad is available right now. Please try again shortly."
            onUnavailable()
            onAdDismissed()
        }
    }

    fun clearLastEvent() {
        _lastAdEvent.value = null
    }
}
