package com.formready.kb.monetization

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.android.billingclient.api.*
import com.formready.kb.BuildConfig
import com.formready.kb.security.IntegrityGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages Google Play Billing (v8) for the lifetime Pro non-consumable product.
 * Verifies RSA purchase signatures (when PLAY_LICENSE_KEY is configured),
 * acknowledges purchases, and reconciles local ProEntitlement on launch/resume.
 */
object BillingManager {

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun showToast(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(context, message, duration).show()
        } else {
            mainHandler.post {
                Toast.makeText(context, message, duration).show()
            }
        }
    }

    private var appContext: Context? = null
    private var billingClient: BillingClient? = null
    private var cachedProductsById: Map<String, ProductDetails> = emptyMap()
    private var connecting = false

    private val _formattedPrices = MutableStateFlow(
        mapOf(
            ProEntitlement.COFFEE_SMALL_ID to "₹49",
            ProEntitlement.COFFEE_MEDIUM_ID to "₹99",
            ProEntitlement.COFFEE_LARGE_ID to "₹199"
        )
    )
    val formattedPrices: StateFlow<Map<String, String>> = _formattedPrices.asStateFlow()

    private val _formattedPrice = MutableStateFlow(ProEntitlement.PRICE_INR)
    val formattedPrice: StateFlow<String> = _formattedPrice.asStateFlow()

    private val _isStoreReady = MutableStateFlow(false)
    val isStoreReady: StateFlow<Boolean> = _isStoreReady.asStateFlow()

    private val _isPurchasing = MutableStateFlow(false)
    val isPurchasing: StateFlow<Boolean> = _isPurchasing.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        _isPurchasing.value = false
        val ctx = appContext ?: return@PurchasesUpdatedListener
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    processPurchases(ctx, purchases, notifyUser = true)
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryOwnedPurchases(ctx, showRestoreToast = true)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // User dismissed Play Billing sheet; no error needed.
            }
            else -> {
                showToast(
                    ctx,
                    "Google Play Billing unavailable (${billingResult.responseCode})"
                )
            }
        }
    }

    fun initialize(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (billingClient == null) {
            billingClient = BillingClient.newBuilder(ctx)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .build()
                )
                .build()
        }
        connectAndSync(ctx)
    }

    fun refreshOnResume(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val client = billingClient ?: run {
            initialize(ctx)
            return
        }
        if (client.isReady) {
            queryProductDetails()
            queryOwnedPurchases(ctx, showRestoreToast = false)
        } else {
            connectAndSync(ctx)
        }
    }

    fun restorePurchases(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val client = billingClient
        if (client == null || !client.isReady) {
            connectAndSync(ctx)
            showToast(ctx, "Connecting to Google Play...")
            return
        }
        queryOwnedPurchases(ctx, showRestoreToast = true)
    }

    fun launchProPurchase(activity: Activity) {
        launchCoffeePurchase(activity, ProEntitlement.COFFEE_LARGE_ID)
    }

    fun launchCoffeePurchase(activity: Activity, productId: String) {
        val ctx = activity.applicationContext
        appContext = ctx

        if (!IntegrityGuard.isAppIntegrityValid(ctx)) {
            showToast(ctx, "App integrity verification failed", Toast.LENGTH_LONG)
            return
        }

        val client = billingClient
        val details = cachedProductsById[productId] ?: cachedProductsById.values.firstOrNull()
        if (client == null || !client.isReady || details == null) {
            connectAndSync(ctx)
            showToast(
                ctx,
                "Store is connecting. Ensure Play Store is installed and try again."
            )
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        _isPurchasing.value = true
        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _isPurchasing.value = false
            showToast(ctx, "Could not open Play Billing (${result.responseCode})")
        }
    }

    private fun connectAndSync(context: Context) {
        val client = billingClient ?: return
        if (client.isReady || connecting) return
        connecting = true

        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                connecting = false
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _isStoreReady.value = true
                    queryProductDetails()
                    queryOwnedPurchases(context, showRestoreToast = false)
                } else {
                    _isStoreReady.value = false
                }
            }

            override fun onBillingServiceDisconnected() {
                connecting = false
                _isStoreReady.value = false
            }
        })
    }

    private fun queryProductDetails() {
        val client = billingClient ?: return
        if (!client.isReady) return

        val products = ProEntitlement.ALL_SUPPORT_PRODUCT_IDS.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val productDetailsList = queryProductDetailsResult.productDetailsList
                val map = productDetailsList.associateBy { it.productId }
                cachedProductsById = map
                val updatedPrices = _formattedPrices.value.toMutableMap()
                map.forEach { (id, details) ->
                    details.oneTimePurchaseOfferDetails?.formattedPrice?.let { livePrice ->
                        if (livePrice.isNotBlank()) {
                            updatedPrices[id] = livePrice
                        }
                    }
                }
                _formattedPrices.value = updatedPrices
                updatedPrices[ProEntitlement.COFFEE_SMALL_ID]?.let { _formattedPrice.value = it }
            }
        }
    }

    private fun queryOwnedPurchases(context: Context, showRestoreToast: Boolean) {
        val client = billingClient ?: return
        if (!client.isReady) return

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                if (showRestoreToast) {
                    showToast(context, "Could not reach Google Play")
                }
                return@queryPurchasesAsync
            }

            val supportPurchases = purchases.filter { purchase ->
                purchase.products.any { it in ProEntitlement.ALL_SUPPORT_PRODUCT_IDS }
            }

            if (supportPurchases.isEmpty()) {
                ProEntitlement.revokeIfNotInPlay(context)
                if (showRestoreToast) {
                    showToast(context, "No previous coffee support found")
                }
            } else {
                processPurchases(context, supportPurchases, notifyUser = showRestoreToast)
            }
        }
    }

    private fun processPurchases(context: Context, purchases: List<Purchase>, notifyUser: Boolean) {
        val client = billingClient ?: return
        for (purchase in purchases) {
            val matchedProduct = purchase.products.firstOrNull { it in ProEntitlement.ALL_SUPPORT_PRODUCT_IDS }
                ?: continue

            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    val signatureOk = IntegrityGuard.verifyPlayPurchaseSignature(
                        signedData = purchase.originalJson,
                        signatureBase64 = purchase.signature,
                        base64PublicKey = BuildConfig.PLAY_LICENSE_KEY
                    )
                    if (!signatureOk || !IntegrityGuard.isAppIntegrityValid(context)) {
                        ProEntitlement.revokeIfNotInPlay(context)
                        showToast(context, "Purchase signature verification failed", Toast.LENGTH_LONG)
                        continue
                    }

                    if (purchase.isAcknowledged) {
                        ProEntitlement.applyVerifiedPurchase(context, purchase.purchaseToken, matchedProduct)
                        if (notifyUser) {
                            showToast(context, "Thank you for buying the developer a coffee!")
                        }
                    } else {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        client.acknowledgePurchase(ackParams) { ackResult ->
                            if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                                ProEntitlement.applyVerifiedPurchase(context, purchase.purchaseToken, matchedProduct)
                                if (notifyUser) {
                                    showToast(context, "Cheers! Thanks for the coffee!")
                                }
                            } else {
                                showToast(
                                    context,
                                    "Could not acknowledge purchase (${ackResult.responseCode})"
                                )
                            }
                        }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    showToast(
                        context,
                        "Purchase pending confirmation from Google Play",
                        Toast.LENGTH_LONG
                    )
                }
                else -> Unit
            }
        }
    }
}
