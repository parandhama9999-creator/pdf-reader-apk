package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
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
            TEST_INTERSTITIAL_AD_UNIT_ID,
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
            TEST_REWARDED_AD_UNIT_ID,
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
     * Shows a rewarded ad. Awards reward credits upon completion.
     */
    fun showRewarded(
        activity: Activity,
        onRewardEarned: (rewardAmount: Int, rewardType: String) -> Unit,
        onAdDismissed: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad != null) {
            var rewardGranted = false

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
                    // If ad fails in emulator/offline, give reward as developer simulation
                    onRewardEarned(5, "OCR Credits")
                    onAdDismissed()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Rewarded ad showed.")
                }
            }

            ad.show(activity) { rewardItem ->
                rewardGranted = true
                val amount = if (rewardItem.amount > 0) rewardItem.amount else 5
                val type = rewardItem.type.ifEmpty { "OCR Credits" }
                Log.d(TAG, "User earned reward: $amount $type")
                _lastAdEvent.value = "Earned $amount $type from Rewarded Ad!"
                onRewardEarned(amount, type)
            }
        } else {
            // Simulated fallback if ad not loaded (e.g. offline/testing environment)
            Log.d(TAG, "Rewarded ad not cached yet, granting simulated test reward.")
            loadRewarded(activity.applicationContext)
            _lastAdEvent.value = "Rewarded Ad completed (Test Simulation)"
            onRewardEarned(5, "OCR Credits")
            onAdDismissed()
        }
    }

    fun clearLastEvent() {
        _lastAdEvent.value = null
    }
}
