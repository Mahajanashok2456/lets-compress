package com.formready.kb.monetization

import android.content.Context
import com.formready.kb.BuildConfig
import com.formready.kb.security.IntegrityGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Voluntary "Buy a developer a coffee" support state.
 * Unlimited photos & multi-file batch compression are always 100% free for everyone.
 * Coffee support status is bound with an AndroidKeyStore HMAC + APK signing certificate
 * digest and reconciled against Google Play Billing via BillingManager.
 */
object ProEntitlement {
    const val PRO_PRODUCT_ID = "formready_pro_lifetime_199"
    const val COFFEE_SMALL_ID = "coffee_small_49"
    const val COFFEE_MEDIUM_ID = "coffee_medium_99"
    const val COFFEE_LARGE_ID = PRO_PRODUCT_ID

    val ALL_SUPPORT_PRODUCT_IDS = listOf(
        COFFEE_SMALL_ID,
        COFFEE_MEDIUM_ID,
        COFFEE_LARGE_ID
    )

    const val PRICE_INR = "₹49"
    const val PRICE_USD = "$0.99"

    private const val PREFS = "formready_entitlement"
    private const val KEY_TOKEN = "verified_purchase_token"
    private const val KEY_MAC = "verified_entitlement_mac"
    private const val KEY_COFFEE_COUNT = "coffee_support_count"
    private const val KEY_DEBUG_OVERRIDE = "debug_test_override"

    private val _proUnlockedFlow = MutableStateFlow(false)
    val proUnlockedFlow: StateFlow<Boolean> = _proUnlockedFlow.asStateFlow()

    // Unlimited batch photos & PDFs are always unlocked for everyone.
    private val _batchAccessFlow = MutableStateFlow(true)
    val batchAccessFlow: StateFlow<Boolean> = _batchAccessFlow.asStateFlow()

    private val _coffeeCountFlow = MutableStateFlow(0)
    val coffeeCountFlow: StateFlow<Int> = _coffeeCountFlow.asStateFlow()

    var isProUnlocked: Boolean = false
        private set

    var isBatchUnlockedThisSession: Boolean = true
        private set

    fun init(context: Context) {
        if (!IntegrityGuard.isAppIntegrityValid(context)) {
            updateState(pro = false, coffeeCount = 0)
            return
        }

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedCount = prefs.getInt(KEY_COFFEE_COUNT, 0).coerceAtLeast(0)
        if (BuildConfig.DEBUG && prefs.getBoolean(KEY_DEBUG_OVERRIDE, false)) {
            updateState(pro = true, coffeeCount = maxOf(1, savedCount))
            return
        }

        val token = prefs.getString(KEY_TOKEN, null)
        val mac = prefs.getString(KEY_MAC, null)
        val valid = !token.isNullOrBlank() &&
            IntegrityGuard.verifyEntitlementHmac(context, PRO_PRODUCT_ID, token, mac)

        if (!valid && (!token.isNullOrBlank() || !mac.isNullOrBlank())) {
            prefs.edit().remove(KEY_TOKEN).remove(KEY_MAC).apply()
        }

        updateState(pro = valid, coffeeCount = if (valid) maxOf(1, savedCount) else 0)
    }

    fun hasBatchAccess(): Boolean = true

    fun grantBatchAccessFromRewardedAd() {
        isBatchUnlockedThisSession = true
        _batchAccessFlow.value = true
    }

    fun applyVerifiedPurchase(context: Context, purchaseToken: String, productId: String = PRO_PRODUCT_ID) {
        if (!IntegrityGuard.isAppIntegrityValid(context) || purchaseToken.isBlank()) {
            return
        }
        val mac = IntegrityGuard.computeEntitlementHmac(context, PRO_PRODUCT_ID, purchaseToken)
            ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cupsToAdd = when (productId) {
            COFFEE_MEDIUM_ID -> 2
            COFFEE_LARGE_ID -> 3
            else -> 1
        }
        val nextCount = maxOf(1, prefs.getInt(KEY_COFFEE_COUNT, 0) + cupsToAdd)
        prefs.edit()
            .putString(KEY_TOKEN, purchaseToken)
            .putString(KEY_MAC, mac)
            .putInt(KEY_COFFEE_COUNT, nextCount)
            .remove(KEY_DEBUG_OVERRIDE)
            .apply()
        updateState(pro = true, coffeeCount = nextCount)
    }

    fun revokeIfNotInPlay(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (BuildConfig.DEBUG && prefs.getBoolean(KEY_DEBUG_OVERRIDE, false)) {
            return
        }
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_MAC)
            .remove(KEY_COFFEE_COUNT)
            .apply()
        updateState(pro = false, coffeeCount = 0)
    }

    /**
     * Strictly debug-only helper so developers can preview the coffee thank-you celebration
     * without Play Billing. Ignored completely in release builds.
     */
    fun setDebugProOverride(context: Context, unlocked: Boolean) {
        if (!BuildConfig.DEBUG) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_DEBUG_OVERRIDE, unlocked)
            .putInt(KEY_COFFEE_COUNT, if (unlocked) 1 else 0)
            .apply()
        updateState(pro = unlocked, coffeeCount = if (unlocked) 1 else 0)
    }

    private fun updateState(pro: Boolean, coffeeCount: Int) {
        isProUnlocked = pro
        isBatchUnlockedThisSession = true
        _proUnlockedFlow.value = pro
        _batchAccessFlow.value = true
        _coffeeCountFlow.value = coffeeCount
    }
}
