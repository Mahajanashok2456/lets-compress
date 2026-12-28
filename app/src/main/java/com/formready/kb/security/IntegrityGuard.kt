package com.formready.kb.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.formready.kb.BuildConfig
import java.security.KeyFactory
import java.security.KeyStore
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/**
 * Runtime integrity, Google Play RSA purchase signature verification,
 * and AndroidKeyStore-backed HMAC binding for local entitlement caching.
 */
object IntegrityGuard {

    private const val EXPECTED_PACKAGE = "com.formready.kb"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val HMAC_KEY_ALIAS = "lc_entitlement_hmac_v1"

    fun isAppIntegrityValid(context: Context): Boolean {
        if (context.packageName != EXPECTED_PACKAGE) return false

        if (BuildConfig.DEBUG) {
            return true
        }

        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable || Debug.isDebuggerConnected()) {
            return false
        }

        val expectedCert = BuildConfig.RELEASE_CERT_SHA256
            .replace(":", "")
            .trim()
            .uppercase()
        if (expectedCert.isNotEmpty()) {
            val actualCert = getSigningCertSha256(context)
            if (actualCert.isEmpty() || !constantTimeEquals(actualCert, expectedCert)) {
                return false
            }
        }

        return true
    }

    /**
     * Verifies Google Play's SHA1withRSA signature on [signedData] when [base64PublicKey]
     * is configured in BuildConfig.PLAY_LICENSE_KEY.
     */
    fun verifyPlayPurchaseSignature(
        signedData: String,
        signatureBase64: String,
        base64PublicKey: String = BuildConfig.PLAY_LICENSE_KEY
    ): Boolean {
        val trimmedKey = base64PublicKey.trim()
        if (trimmedKey.isEmpty()) {
            // Key not yet configured in gradle.properties; rely on Play Store queryPurchasesAsync + Keystore HMAC
            return signedData.isNotBlank()
        }
        if (signedData.isBlank() || signatureBase64.isBlank()) {
            return false
        }
        return runCatching {
            val decodedKey = Base64.decode(trimmedKey, Base64.DEFAULT)
            val keySpec = X509EncodedKeySpec(decodedKey)
            val publicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec)
            val verifier = Signature.getInstance("SHA1withRSA")
            verifier.initVerify(publicKey)
            verifier.update(signedData.toByteArray(Charsets.UTF_8))
            val decodedSig = Base64.decode(signatureBase64, Base64.DEFAULT)
            verifier.verify(decodedSig)
        }.getOrDefault(false)
    }

    fun computeEntitlementHmac(context: Context, productId: String, purchaseToken: String): String? {
        if (purchaseToken.isBlank()) return null
        return runCatching {
            val key = getOrCreateHmacKey()
            val payload = buildEntitlementPayload(context, productId, purchaseToken)
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(key)
            val digest = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(digest, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun verifyEntitlementHmac(
        context: Context,
        productId: String,
        purchaseToken: String,
        storedMac: String?
    ): Boolean {
        if (purchaseToken.isBlank() || storedMac.isNullOrBlank()) return false
        val expected = computeEntitlementHmac(context, productId, purchaseToken) ?: return false
        return constantTimeEquals(expected, storedMac)
    }

    private fun buildEntitlementPayload(
        context: Context,
        productId: String,
        purchaseToken: String
    ): String {
        val certDigest = getSigningCertSha256(context)
        return "${context.packageName}|$productId|$purchaseToken|$certDigest|PRO_V1"
    }

    private fun getOrCreateHmacKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(HMAC_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            HMAC_KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    @Suppress("DEPRECATION")
    fun getSigningCertSha256(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return ""
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString("") { "%02X".format(it) }
        }.getOrDefault("")
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }
}
