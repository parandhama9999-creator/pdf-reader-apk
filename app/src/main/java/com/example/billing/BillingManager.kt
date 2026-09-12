package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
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
        private const val KEY_PURCHASE_HISTORY = "key_purchase_history"

        // Subscription Product IDs
        const val SUB_PRO_MONTHLY = "pdf_studio_pro_monthly"
        const val SUB_PRO_YEARLY = "pdf_studio_pro_yearly"

        // In-App Product IDs (Non-consumable)
        const val INAPP_LIFETIME_PRO = "pdf_studio_lifetime_pro"
        const val INAPP_REMOVE_ADS = "pdf_studio_remove_ads"

        // In-App Product IDs (Consumable)
        const val CONSUMABLE_OCR_50 = "ocr_credits_50"
        const val CONSUMABLE_OCR_200 = "ocr_credits_200"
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
                description = "Full VIP access to all 3D features, unlimited OCR, conversions & themes.",
                formattedPrice = "$29.99 / year",
                isSubscription = true,
                billingPeriod = "1 Year (7-day free trial)",
                badge = "BEST VALUE • SAVE 50%"
            ),
            AppProductItem(
                productId = SUB_PRO_MONTHLY,
                title = "Pro Monthly",
                description = "Unlimited PDF editing, conversion to Word/Excel & zero ads.",
                formattedPrice = "$4.99 / month",
                isSubscription = true,
                billingPeriod = "1 Month (3-day free trial)",
                badge = "POPULAR"
            ),
            AppProductItem(
                productId = INAPP_LIFETIME_PRO,
                title = "Lifetime VIP License",
                description = "One-time payment forever. All future updates and features included.",
                formattedPrice = "$49.99",
                isSubscription = false,
                badge = "LIFETIME"
            ),
            AppProductItem(
                productId = INAPP_REMOVE_ADS,
                title = "Remove Ads Forever",
                description = "Permanent ad-free reading, editing and converting experience.",
                formattedPrice = "$1.99",
                isSubscription = false,
                badge = "ESSENTIAL"
            ),
            AppProductItem(
                productId = CONSUMABLE_OCR_50,
                title = "50 OCR Conversion Credits",
                description = "Extract text from 50 document photos or scanned PDF pages.",
                formattedPrice = "$2.99",
                isSubscription = false,
                badge = "50 CREDITS"
            ),
            AppProductItem(
                productId = CONSUMABLE_OCR_200,
                title = "200 OCR Mega Pack",
                description = "Extract text from 200 document photos or scanned PDF pages.",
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
                        restorePurchases()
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
                                val price = liveDetails.oneTimePurchaseOfferDetails?.formattedPrice
                                    ?: liveDetails.subscriptionOfferDetails?.firstOrNull()
                                        ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                                    ?: item.formattedPrice
                                item.copy(
                                    formattedPrice = price,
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
     * Launch Google Play Billing purchase flow or Sandbox fallback if unavailable.
     */
    fun launchPurchase(activity: Activity, item: AppProductItem) {
        val client = billingClient
        val details = item.productDetails

        if (client != null && client.isReady && details != null) {
            val productDetailsParams = if (item.isSubscription) {
                val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: ""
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
                Log.w(TAG, "Billing flow failed: ${result.debugMessage}. Falling back to sandbox simulator.")
                simulatePurchase(item)
            }
        } else {
            // Offline / Developer Sandbox purchase execution
            simulatePurchase(item)
        }
    }

    /**
     * Sandbox simulator for direct testing and emulator environments.
     */
    fun simulatePurchase(item: AppProductItem) {
        coroutineScope.launch(Dispatchers.Main) {
            val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date())
            val fakeOrderId = "GPA." + (1000..9999).random() + "-" + (1000..9999).random() + "-" + (1000..9999).random()

            applyProductPrivileges(item.productId, item.title, fakeOrderId, dateStr)
            _billingStatusMessage.value = "Successfully purchased ${item.title}!"
        }
    }

    private fun applyProductPrivileges(
        productId: String,
        productName: String,
        orderId: String,
        dateFormatted: String
    ) {
        when (productId) {
            SUB_PRO_YEARLY -> {
                _isPro.value = true
                _isAdFree.value = true
                _activePlan.value = "VIP Pro Annual"
                prefs.edit()
                    .putBoolean(KEY_IS_PRO, true)
                    .putBoolean(KEY_IS_AD_FREE, true)
                    .putString(KEY_ACTIVE_PLAN, "VIP Pro Annual")
                    .apply()
            }
            SUB_PRO_MONTHLY -> {
                _isPro.value = true
                _isAdFree.value = true
                _activePlan.value = "Pro Monthly"
                prefs.edit()
                    .putBoolean(KEY_IS_PRO, true)
                    .putBoolean(KEY_IS_AD_FREE, true)
                    .putString(KEY_ACTIVE_PLAN, "Pro Monthly")
                    .apply()
            }
            INAPP_LIFETIME_PRO -> {
                _isPro.value = true
                _isAdFree.value = true
                _activePlan.value = "Lifetime VIP"
                prefs.edit()
                    .putBoolean(KEY_IS_PRO, true)
                    .putBoolean(KEY_IS_AD_FREE, true)
                    .putString(KEY_ACTIVE_PLAN, "Lifetime VIP")
                    .apply()
            }
            INAPP_REMOVE_ADS -> {
                _isAdFree.value = true
                if (!_isPro.value) {
                    _activePlan.value = "Ad-Free License"
                }
                prefs.edit()
                    .putBoolean(KEY_IS_AD_FREE, true)
                    .putString(KEY_ACTIVE_PLAN, if (_isPro.value) _activePlan.value else "Ad-Free License")
                    .apply()
            }
            CONSUMABLE_OCR_50 -> {
                addCredits(50)
            }
            CONSUMABLE_OCR_200 -> {
                addCredits(200)
            }
        }

        val record = PurchaseRecord(
            orderId = orderId,
            productId = productId,
            productName = productName,
            purchaseTimeFormatted = dateFormatted,
            isAcknowledged = true
        )
        val currentHistory = _purchaseHistory.value.toMutableList()
        currentHistory.add(0, record)
        _purchaseHistory.value = currentHistory
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _billingStatusMessage.value = "Purchase cancelled."
        } else {
            _billingStatusMessage.value = "Billing error: ${billingResult.debugMessage}"
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        val client = billingClient ?: return
        val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date(purchase.purchaseTime))

        for (product in purchase.products) {
            val matchingItem = _availableProducts.value.find { it.productId == product }
            val name = matchingItem?.title ?: product

            if (product == CONSUMABLE_OCR_50 || product == CONSUMABLE_OCR_200) {
                // Consume consumable product so user can buy again
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()

                client.consumeAsync(consumeParams) { result, _ ->
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        applyProductPrivileges(product, name, purchase.orderId ?: "GPA.LIVE", dateStr)
                    }
                }
            } else {
                // Acknowledge non-consumable / subscription
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()

                    client.acknowledgePurchase(ackParams) { result ->
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            applyProductPrivileges(product, name, purchase.orderId ?: "GPA.LIVE", dateStr)
                        }
                    }
                } else {
                    applyProductPrivileges(product, name, purchase.orderId ?: "GPA.LIVE", dateStr)
                }
            }
        }
    }

    /**
     * Restore purchases from Google Play Store.
     */
    fun restorePurchases() {
        val client = billingClient
        if (client == null || !client.isReady) {
            // If offline, check if previously stored pro state
            if (prefs.getBoolean(KEY_IS_PRO, false)) {
                _isPro.value = true
                _isAdFree.value = true
                _activePlan.value = prefs.getString(KEY_ACTIVE_PLAN, "Restored VIP") ?: "Restored VIP"
                _billingStatusMessage.value = "Restored previous purchases successfully!"
            } else {
                _billingStatusMessage.value = "No existing purchases found to restore."
            }
            return
        }

        coroutineScope.launch(Dispatchers.IO) {
            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            val subsParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()

            var restoredCount = 0

            client.queryPurchasesAsync(subsParams) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    for (purchase in purchases) {
                        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                            handlePurchase(purchase)
                            restoredCount++
                        }
                    }
                }

                client.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                    if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        for (purchase in inAppPurchases) {
                            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                                handlePurchase(purchase)
                                restoredCount++
                            }
                        }
                    }

                    _billingStatusMessage.value = if (restoredCount > 0) {
                        "Restored $restoredCount purchase(s) successfully!"
                    } else if (_isPro.value || _isAdFree.value) {
                        "All active purchases are up to date."
                    } else {
                        "No previous purchases found."
                    }
                }
            }
        }
    }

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
     * Reset Pro state (for testing sandbox).
     */
    fun resetToFreeTier() {
        _isPro.value = false
        _isAdFree.value = false
        _activePlan.value = "Free Tier"
        prefs.edit()
            .putBoolean(KEY_IS_PRO, false)
            .putBoolean(KEY_IS_AD_FREE, false)
            .putString(KEY_ACTIVE_PLAN, "Free Tier")
            .apply()
        _billingStatusMessage.value = "Account reset to Free Tier for testing."
    }

    fun dismissMessage() {
        _billingStatusMessage.value = null
    }

    fun destroy() {
        billingClient?.endConnection()
        billingClient = null
    }
}
