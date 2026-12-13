package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.BuildConfig
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Represents a purchasable product in the app.
 */
data class AppProductItem(
    val productId: String,
    val title: String,
    val description: String,
    val formattedPrice: String,
    val isSubscription: Boolean,
    val billingPeriod: String = "",
    val badge: String? = null,
    val productDetails: ProductDetails? = null
)

/**
 * Record of a completed purchase.
 */
data class PurchaseRecord(
    val orderId: String,
    val productId: String,
    val productName: String,
    val purchaseTimeFormatted: String,
    val isAcknowledged: Boolean
)

/**
 * Manages Google Play Billing lifecycle, purchases, subscriptions,
 * consumables (OCR credits), and local persistence.
 */
class BillingManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) : PurchasesUpdatedListener {

    companion object {
        private const val TAG = "BillingManager"
        private const val PREFS_NAME = "pdf_studio_billing_prefs"
        private const val KEY_IS_PRO = "key_is_pro"
        private const val KEY_IS_AD_FREE = "key_is_ad_free"
        private const val KEY_ACTIVE_PLAN = "key_active_plan"
        private const val KEY_OCR_CREDITS = "key_ocr_credits"
        private const val KEY_SANDBOX = "key_sandbox_purchase"


        // Subscription Product IDs
        const val SUB_PRO_MONTHLY = "pdf_studio_pro_monthly"
        const val SUB_PRO_YEARLY = "pdf_studio_pro_yearly"

        // In-App Product IDs (Non-consumable)
        const val INAPP_LIFETIME_PRO = "pdf_studio_lifetime_pro"
        const val INAPP_REMOVE_ADS = "pdf_studio_remove_ads"

        // In-App Product IDs (Consumable)
        const val CONSUMABLE_OCR_50 = "ocr_credits_50"
        const val CONSUMABLE_OCR_200 = "ocr_credits_200"

        private val PRO_PRODUCTS = setOf(SUB_PRO_YEARLY, SUB_PRO_MONTHLY, INAPP_LIFETIME_PRO)
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // State flows
    private val _isPro = MutableStateFlow(prefs.getBoolean(KEY_IS_PRO, false))
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _isAdFree = MutableStateFlow(prefs.getBoolean(KEY_IS_AD_FREE, false))
    val isAdFree: StateFlow<Boolean> = _isAdFree.asStateFlow()

    private val _activePlan = MutableStateFlow(prefs.getString(KEY_ACTIVE_PLAN, "Free Tier") ?: "Free Tier")
    val activePlan: StateFlow<String> = _activePlan.asStateFlow()

    private val _ocrCredits = MutableStateFlow(prefs.getInt(KEY_OCR_CREDITS, 10))
    val ocrCredits: StateFlow<Int> = _ocrCredits.asStateFlow()

    private val _availableProducts = MutableStateFlow<List<AppProductItem>>(emptyList())
    val availableProducts: StateFlow<List<AppProductItem>> = _availableProducts.asStateFlow()

    private val _purchaseHistory = MutableStateFlow<List<PurchaseRecord>>(emptyList())
    val purchaseHistory: StateFlow<List<PurchaseRecord>> = _purchaseHistory.asStateFlow()

    private val _billingStatusMessage = MutableStateFlow<String?>(null)
    val billingStatusMessage: StateFlow<String?> = _billingStatusMessage.asStateFlow()

    private val _isBillingReady = MutableStateFlow(false)
    val isBillingReady: StateFlow<Boolean> = _isBillingReady.asStateFlow()

    private var billingClient: BillingClient? = null

    init {
        initDefaultCatalog()
        setupBillingClient()
    }

    private fun initDefaultCatalog() {
        val defaultItems = listOf(
            AppProductItem(
                productId = SUB_PRO_YEARLY,
                title = "VIP Pro Annual",
                description = "No ads and unlimited Photo to Text scans. Renews every year until cancelled in Google Play.",
                formattedPrice = "$29.99 / year",
                isSubscription = true,
                billingPeriod = "Billed yearly",
                badge = "BEST VALUE"
            ),
            AppProductItem(
                productId = SUB_PRO_MONTHLY,
                title = "Pro Monthly",
                description = "No ads and unlimited Photo to Text scans. Renews every month until cancelled in Google Play.",
                formattedPrice = "$4.99 / month",
                isSubscription = true,
                billingPeriod = "Billed monthly",
                badge = "POPULAR"
            ),
            AppProductItem(
                productId = INAPP_LIFETIME_PRO,
                title = "Lifetime VIP License",
                description = "One-time payment: no ads and unlimited Photo to Text scans on this Google account.",
                formattedPrice = "$49.99",
                isSubscription = false,
                badge = "LIFETIME"
            ),
            AppProductItem(
                productId = INAPP_REMOVE_ADS,
                title = "Remove Ads Forever",
                description = "One-time payment that removes all ads on this Google account.",
                formattedPrice = "$1.99",
                isSubscription = false,
                badge = "ESSENTIAL"
            ),
            AppProductItem(
                productId = CONSUMABLE_OCR_50,
                title = "50 OCR Conversion Credits",
                description = "50 Photo to Text scans. Credits never expire.",
                formattedPrice = "$2.99",
                isSubscription = false,
                badge = "50 CREDITS"
            ),
            AppProductItem(
                productId = CONSUMABLE_OCR_200,
                title = "200 OCR Mega Pack",
                description = "200 Photo to Text scans. Credits never expire.",
                formattedPrice = "$7.99",
                isSubscription = false,
                badge = "MEGA PACK"
            )
        )
        _availableProducts.value = defaultItems
    }

    private fun setupBillingClient() {
        try {
            val pendingPurchasesParams = PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()

            billingClient = BillingClient.newBuilder(context)
                .setListener(this)
                .enablePendingPurchases(pendingPurchasesParams)
                .build()

            billingClient?.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        Log.d(TAG, "BillingClient connected successfully.")
                        _isBillingReady.value = true
                        queryAvailableProducts()
                        restorePurchases(silent = true)
                    } else {
                        Log.w(TAG, "Billing setup finished with code: ${billingResult.responseCode}")
                        _isBillingReady.value = false
                    }
                }

                override fun onBillingServiceDisconnected() {
                    Log.w(TAG, "Billing service disconnected. Will retry on next request.")
                    _isBillingReady.value = false
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize BillingClient", e)
        }
    }

    private fun queryAvailableProducts() {
        val client = billingClient ?: return
        if (!client.isReady) return

        coroutineScope.launch(Dispatchers.IO) {
            val subsList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(SUB_PRO_YEARLY)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build(),
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(SUB_PRO_MONTHLY)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            )

            val inAppList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(INAPP_LIFETIME_PRO)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(INAPP_REMOVE_ADS)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(CONSUMABLE_OCR_50)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(CONSUMABLE_OCR_200)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )

            val subsParams = QueryProductDetailsParams.newBuilder().setProductList(subsList).build()
            val inAppParams = QueryProductDetailsParams.newBuilder().setProductList(inAppList).build()

            val fetchedDetails = mutableMapOf<String, ProductDetails>()

            client.queryProductDetailsAsync(subsParams) { result, productDetailsList ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    for (details in productDetailsList) {
                        fetchedDetails[details.productId] = details
                    }
                }

                client.queryProductDetailsAsync(inAppParams) { inAppResult, inAppDetailsList ->
                    if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        for (details in inAppDetailsList) {
                            fetchedDetails[details.productId] = details
                        }
                    }

                    // Update catalog with live Google Play prices if available
                    if (fetchedDetails.isNotEmpty()) {
                        val updated = _availableProducts.value.map { item ->
                            val liveDetails = fetchedDetails[item.productId]
                            if (liveDetails != null) {
                                // Subscriptions: the last phase is the recurring price; a first
                                // phase costing 0 is a free trial configured in Play Console.
                                val phases = liveDetails.subscriptionOfferDetails?.firstOrNull()
                                    ?.pricingPhases?.pricingPhaseList.orEmpty()
                                val price = liveDetails.oneTimePurchaseOfferDetails?.formattedPrice
                                    ?: phases.lastOrNull()?.formattedPrice
                                    ?: item.formattedPrice
                                val hasTrial = phases.size > 1 && phases.first().priceAmountMicros == 0L
                                item.copy(
                                    formattedPrice = price,
                                    billingPeriod = if (hasTrial) "Free trial, then ${item.billingPeriod.lowercase()}" else item.billingPeriod,
                                    productDetails = liveDetails
                                )
                            } else {
                                item
                            }
                        }
                        _availableProducts.value = updated
                    }
                }
            }
        }
    }

    /**
     * Launch the Google Play purchase flow. Nothing is granted here: privileges are applied only
     * when Google Play reports a completed purchase in [onPurchasesUpdated]. Debug builds fall back
     * to a local sandbox so the store screen can be tested on emulators without Play products.
     */
    fun launchPurchase(activity: Activity, item: AppProductItem) {
        val client = billingClient
        val details = item.productDetails

        if (client != null && client.isReady && details != null) {
            val productDetailsParams = if (item.isSubscription) {
                val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                if (offerToken == null) {
                    _billingStatusMessage.value = "This subscription is not available right now. Please try again later."
                    return
                }
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                    .setOfferToken(offerToken)
                    .build()
            } else {
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                    .build()
            }

            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productDetailsParams))
                .build()

            val result = client.launchBillingFlow(activity, flowParams)
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "Billing flow failed: ${result.responseCode} ${result.debugMessage}")
                _billingStatusMessage.value = "Could not open Google Play checkout. Please try again."
            }
        } else if (BuildConfig.DEBUG) {
            simulatePurchase(item)
        } else {
            _billingStatusMessage.value = "Google Play Store is not available right now. Check your connection and try again."
            if (client != null && !client.isReady) reconnect()
        }
    }

    private fun reconnect() {
        val client = billingClient ?: return
        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _isBillingReady.value = true
                        queryAvailableProducts()
                        restorePurchases(silent = true)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isBillingReady.value = false
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Billing reconnect failed", e)
        }
    }

    /**
     * Local sandbox purchase for debug builds only (emulators without Play products).
     * Release builds never grant anything without a Google Play purchase.
     */
    fun simulatePurchase(item: AppProductItem) {
        if (!BuildConfig.DEBUG) return
        coroutineScope.launch(Dispatchers.Main) {
            val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date())
            val testOrderId = "TEST-" + System.currentTimeMillis()
            prefs.edit().putBoolean(KEY_SANDBOX, true).apply()
            applyProductPrivileges(item.productId, item.title, testOrderId, dateStr)
            _billingStatusMessage.value = "[Debug sandbox] ${item.title} unlocked for testing."
        }
    }

    private fun applyProductPrivileges(
        productId: String,
        productName: String,
        orderId: String,
        dateFormatted: String
    ) {
        when (productId) {
            SUB_PRO_YEARLY, SUB_PRO_MONTHLY, INAPP_LIFETIME_PRO -> {
                val plan = planName(productId)
                _isPro.value = true
                _isAdFree.value = true
                _activePlan.value = plan
                prefs.edit()
                    .putBoolean(KEY_IS_PRO, true)
                    .putBoolean(KEY_IS_AD_FREE, true)
                    .putString(KEY_ACTIVE_PLAN, plan)
                    .apply()
            }
            INAPP_REMOVE_ADS -> {
                _isAdFree.value = true
                if (!_isPro.value) {
                    _activePlan.value = planName(INAPP_REMOVE_ADS)
                }
                prefs.edit()
                    .putBoolean(KEY_IS_AD_FREE, true)
                    .putString(KEY_ACTIVE_PLAN, _activePlan.value)
                    .apply()
            }
            CONSUMABLE_OCR_50 -> addCredits(50)
            CONSUMABLE_OCR_200 -> addCredits(200)
        }

        // One history row per order (restores re-deliver the same purchases)
        if (_purchaseHistory.value.none { it.orderId == orderId && it.productId == productId }) {
            val record = PurchaseRecord(
                orderId = orderId,
                productId = productId,
                productName = productName,
                purchaseTimeFormatted = dateFormatted,
                isAcknowledged = true
            )
            _purchaseHistory.value = listOf(record) + _purchaseHistory.value
        }
    }

    private fun planName(productId: String): String = when (productId) {
        INAPP_LIFETIME_PRO -> "Lifetime VIP"
        SUB_PRO_YEARLY -> "VIP Pro Annual"
        SUB_PRO_MONTHLY -> "Pro Monthly"
        INAPP_REMOVE_ADS -> "Ad-Free License"
        else -> "Free Tier"
    }

    /**
     * Makes the stored entitlements match what Google Play says the user owns right now, so an
     * expired or refunded subscription / purchase is taken away again.
     */
    private fun syncEntitlements(owned: Set<String>) {
        if (BuildConfig.DEBUG && prefs.getBoolean(KEY_SANDBOX, false)) return // keep debug sandbox unlocks
        val pro = owned.any { it in PRO_PRODUCTS }
        val adFree = pro || INAPP_REMOVE_ADS in owned
        val plan = listOf(INAPP_LIFETIME_PRO, SUB_PRO_YEARLY, SUB_PRO_MONTHLY, INAPP_REMOVE_ADS)
            .firstOrNull { it in owned }?.let { planName(it) } ?: "Free Tier"
        _isPro.value = pro
        _isAdFree.value = adFree
        _activePlan.value = plan
        prefs.edit()
            .putBoolean(KEY_IS_PRO, pro)
            .putBoolean(KEY_IS_AD_FREE, adFree)
            .putString(KEY_ACTIVE_PLAN, plan)
            .apply()
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _billingStatusMessage.value = "Purchase cancelled."
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            _billingStatusMessage.value = "You already own this item. Restoring it now."
            restorePurchases()
        } else {
            _billingStatusMessage.value = "Billing error: ${billingResult.debugMessage}"
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _billingStatusMessage.value = "Payment is pending. Your purchase unlocks as soon as Google Play confirms it."
            return
        }
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        val client = billingClient ?: return
        val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date(purchase.purchaseTime))
        val orderId = purchase.orderId ?: purchase.purchaseToken.take(16)

        for (product in purchase.products) {
            val matchingItem = _availableProducts.value.find { it.productId == product }
            val name = matchingItem?.title ?: product

            if (product == CONSUMABLE_OCR_50 || product == CONSUMABLE_OCR_200) {
                // Consume consumable product so user can buy again; credit only once consumed
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()

                client.consumeAsync(consumeParams) { result, _ ->
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        repeat(purchase.quantity.coerceAtLeast(1)) {
                            applyProductPrivileges(product, name, orderId, dateStr)
                        }
                    }
                }
            } else if (!purchase.isAcknowledged) {
                // Acknowledge non-consumable / subscription (Play refunds unacknowledged purchases)
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()

                client.acknowledgePurchase(ackParams) { result ->
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        applyProductPrivileges(product, name, orderId, dateStr)
                    }
                }
            } else {
                applyProductPrivileges(product, name, orderId, dateStr)
            }
        }
    }

    /**
     * Restore purchases from Google Play and drop entitlements that are no longer owned.
     * [silent] is used for the automatic check at start-up, which should not show a message.
     */
    fun restorePurchases(silent: Boolean = false) {
        val client = billingClient
        if (client == null || !client.isReady) {
            if (!silent) {
                _billingStatusMessage.value = "Google Play is not connected. Please check your connection and try again."
            }
            if (client != null) reconnect()
            return
        }

        coroutineScope.launch(Dispatchers.IO) {
            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            val subsParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()

            client.queryPurchasesAsync(subsParams) { result, purchases ->
                val subsOk = result.responseCode == BillingClient.BillingResponseCode.OK
                val owned = mutableSetOf<String>()
                var restoredCount = 0
                if (subsOk) {
                    for (purchase in purchases) {
                        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                            owned += purchase.products
                            handlePurchase(purchase)
                            restoredCount++
                        }
                    }
                }

                client.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                    val inAppOk = inAppResult.responseCode == BillingClient.BillingResponseCode.OK
                    if (inAppOk) {
                        for (purchase in inAppPurchases) {
                            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                                owned += purchase.products
                                handlePurchase(purchase)
                                restoredCount++
                            }
                        }
                    }

                    // Only revoke when Google Play answered both queries
                    if (subsOk && inAppOk) syncEntitlements(owned)

                    if (!silent) {
                        _billingStatusMessage.value = when {
                            !subsOk || !inAppOk -> "Could not reach Google Play. Please try again."
                            restoredCount > 0 -> "Restored $restoredCount purchase(s) successfully!"
                            else -> "No previous purchases found on this Google account."
                        }
                    }
                }
            }
        }
    }

    /** True when the user may run one more Photo to Text scan (Pro, or at least one credit). */
    fun hasOcrCredit(): Boolean = _isPro.value || _ocrCredits.value > 0

    /**
     * Deduct one OCR credit. Returns true if permitted.
     */
    fun useOcrCredit(): Boolean {
        if (_isPro.value) return true // Pro users have unlimited credits
        val current = _ocrCredits.value
        return if (current > 0) {
            val updated = current - 1
            _ocrCredits.value = updated
            prefs.edit().putInt(KEY_OCR_CREDITS, updated).apply()
            true
        } else {
            false
        }
    }

    /**
     * Add OCR credits (e.g. from rewarded ad or purchase).
     */
    fun addCredits(amount: Int) {
        val updated = _ocrCredits.value + amount
        _ocrCredits.value = updated
        prefs.edit().putInt(KEY_OCR_CREDITS, updated).apply()
        _billingStatusMessage.value = "+$amount OCR credits added to your account!"
    }

    /**
     * Reset Pro state (debug sandbox only).
     */
    fun resetToFreeTier() {
        if (!BuildConfig.DEBUG) return
        _isPro.value = false
        _isAdFree.value = false
        _activePlan.value = "Free Tier"
        prefs.edit()
            .putBoolean(KEY_IS_PRO, false)
            .putBoolean(KEY_IS_AD_FREE, false)
            .putString(KEY_ACTIVE_PLAN, "Free Tier")
            .putBoolean(KEY_SANDBOX, false)
            .apply()
        _billingStatusMessage.value = "[Debug sandbox] Account reset to Free Tier."
    }

    fun dismissMessage() {
        _billingStatusMessage.value = null
    }

    fun destroy() {
        billingClient?.endConnection()
        billingClient = null
    }
}
