package com.bmsoft.tajerlite.utils

import android.content.Context
import android.provider.Settings
import android.util.Base64
import androidx.core.content.edit
import org.json.JSONObject
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.UUID

data class LicenseClaims(
    val subject: String,
    val licenseId: String,
    val plan: String,
    val deviceId: String,
    val issuedAtSeconds: Long?,
    val expiresAtSeconds: Long?,
    val rawPayload: JSONObject
)

sealed class LicenseVerificationResult {
    data class Valid(val claims: LicenseClaims) : LicenseVerificationResult()
    data class Invalid(val reason: String) : LicenseVerificationResult()
}

enum class SubscriptionMode {
    TRIAL,
    SUBSCRIBED,
    READ_ONLY
}

data class SubscriptionState(
    val mode: SubscriptionMode,
    val remainingDays: Long,
    val remainingHours: Long,
    val trialStartDate: Long,
    val trialEndDate: Long,
    val plan: String? = null
)

class JwtLicenseKeyVerifyingReader(
    private val publicKeyPem: String = PUBLIC_KEY_PEM
) {
    companion object {
        const val PUBLIC_KEY_PEM: String = """-----BEGIN PUBLIC KEY-----
MIIBITANBgkqhkiG9w0BAQEFAAOCAQ4AMIIBCQKCAQBUkIelwMuCQ7M2ohjg76cv
EC/i83pK3Ax+iouGgCMT2YwA9xwTywrAaxZCLs2Cc1dLGF7OrEoj2R5nToIxNPmu
kSdKNgzJuA7qkZYUN59nN+zlsJRtvBrRKsA2/0fptRhqryegS3g2GvhaAEHD/7hT
i3Nz9q4GgTQzOgCArJICf4SL46w4/IoIXIRKSVrG+MGg08KsqGXZ4lulQ1B26hEk
xtn/8lEd4rf3BO5zzV6Q8UlbcueHkCAdXApJElFo8zsGXNYvj+/MCmtQiTBCbWpj
r7DGu+dwg1ELO8R5AGRUXJD2zHVvBkSDWF8+fI71JZKTtzniJVAqJEY4FyINBZkl
AgMBAAE=
-----END PUBLIC KEY-----"""
    }

    fun loadPublicKey(): PublicKey {
        val cleaned = publicKeyPem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("\\s".toRegex(), "")
        val keyBytes = Base64.decode(cleaned, Base64.DEFAULT)
        val spec = X509EncodedKeySpec(keyBytes)
        return KeyFactory.getInstance("RSA").generatePublic(spec)
    }

    fun verifyAndRead(
        token: String,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): LicenseVerificationResult {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            return LicenseVerificationResult.Invalid("Empty license token")
        }
        val parts = trimmed.split(".")
        if (parts.size != 3) {
            return LicenseVerificationResult.Invalid("Malformed JWT structure")
        }

        return try {
            val headerBytes = decodeBase64Url(parts[0])
            val headerJson = JSONObject(String(headerBytes, Charsets.UTF_8))
            val alg = headerJson.optString("alg", "")
            if (alg != "RS256") {
                return LicenseVerificationResult.Invalid("Unsupported JWT algorithm: $alg")
            }

            val signingInput = "${parts[0]}.${parts[1]}".toByteArray(Charsets.US_ASCII)
            val signatureBytes = decodeBase64Url(parts[2])

            val verifier = Signature.getInstance("SHA256withRSA")
            verifier.initVerify(loadPublicKey())
            verifier.update(signingInput)
            if (!verifier.verify(signatureBytes)) {
                return LicenseVerificationResult.Invalid("Invalid license signature")
            }

            val payloadBytes = decodeBase64Url(parts[1])
            val payloadJson = JSONObject(String(payloadBytes, Charsets.UTF_8))

            if (payloadJson.has("nbf")) {
                val nbf = payloadJson.optLong("nbf", 0L)
                if (nowSeconds < nbf) {
                    return LicenseVerificationResult.Invalid("License token is not active yet")
                }
            }
            val exp = if (payloadJson.has("exp")) payloadJson.optLong("exp", 0L) else null
            if (exp != null && nowSeconds >= exp) {
                return LicenseVerificationResult.Invalid("License token has expired")
            }

            val iat = if (payloadJson.has("iat")) payloadJson.optLong("iat", 0L) else null
            val claims = LicenseClaims(
                subject = payloadJson.optString("sub", ""),
                licenseId = payloadJson.optString("jti", payloadJson.optString("license_id", "")),
                plan = payloadJson.optString("plan", "pro"),
                deviceId = payloadJson.optString("device_id", ""),
                issuedAtSeconds = iat,
                expiresAtSeconds = exp,
                rawPayload = payloadJson
            )
            LicenseVerificationResult.Valid(claims)
        } catch (e: Exception) {
            LicenseVerificationResult.Invalid(e.localizedMessage ?: "License verification failed")
        }
    }

    private fun decodeBase64Url(input: String): ByteArray =
        Base64.decode(input, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}

object LicenseManager {
    private const val PREFS_NAME = "tajer_lite_license_prefs"
    private const val KEY_LICENSE_TOKEN = "jwt_license_token"
    private const val KEY_TRIAL_START_DATE = "trial_start_date"
    private const val KEY_TRIAL_END_DATE = "trial_end_date"
    private const val KEY_IS_SUBSCRIBED = "is_subscribed"
    private const val KEY_SUBSCRIPTION_PLAN = "subscription_plan"

    const val TRIAL_DURATION_DAYS = 14L
    private const val HOUR_MILLIS = 60L * 60L * 1000L
    private const val DAY_MILLIS = 24L * HOUR_MILLIS
    const val TRIAL_DURATION_MILLIS = TRIAL_DURATION_DAYS * DAY_MILLIS

    const val PUBLIC_KEY_PEM: String = JwtLicenseKeyVerifyingReader.PUBLIC_KEY_PEM

    private val reader = JwtLicenseKeyVerifyingReader(PUBLIC_KEY_PEM)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureTrialInitialized(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        val p = prefs(context)
        val existingStart = p.getLong(KEY_TRIAL_START_DATE, -1L)
        val existingEnd = p.getLong(KEY_TRIAL_END_DATE, -1L)
        if (existingStart > 0L && existingEnd > 0L) {
            return existingStart to existingEnd
        }
        val start = if (existingStart > 0L) existingStart else nowMillis
        val end = if (existingEnd > 0L) existingEnd else (start + TRIAL_DURATION_MILLIS)
        p.edit {
            putLong(KEY_TRIAL_START_DATE, start)
            putLong(KEY_TRIAL_END_DATE, end)
        }
        return start to end
    }

    fun getTrialStartDate(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long = ensureTrialInitialized(context, nowMillis).first

    fun getTrialEndDate(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long = ensureTrialInitialized(context, nowMillis).second

    fun getRemainingDays(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val endDate = getTrialEndDate(context, nowMillis)
        val diff = endDate - nowMillis
        if (diff <= 0L) return 0L
        return (diff + DAY_MILLIS - 1L) / DAY_MILLIS
    }

    fun getRemainingHours(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val endDate = getTrialEndDate(context, nowMillis)
        val diff = endDate - nowMillis
        if (diff <= 0L) return 0L
        return (diff + HOUR_MILLIS - 1L) / HOUR_MILLIS
    }

    fun isSubscribed(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val p = prefs(context)
        if (!p.getBoolean(KEY_IS_SUBSCRIBED, false)) return false
        val endDate = getTrialEndDate(context, nowMillis)
        return nowMillis < endDate
    }

    fun isTrialActive(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val p = prefs(context)
        if (p.getBoolean(KEY_IS_SUBSCRIBED, false)) return false
        val endDate = getTrialEndDate(context, nowMillis)
        return nowMillis < endDate
    }

    fun isReadOnly(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val endDate = getTrialEndDate(context, nowMillis)
        return nowMillis >= endDate
    }

    fun getExpiryDate(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val endDate = getTrialEndDate(context, nowMillis)
        val fmt = java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.US)
        return fmt.format(java.util.Date(endDate))
    }

    fun getSubscriptionState(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionState {
        val (startDate, endDate) = ensureTrialInitialized(context, nowMillis)
        val p = prefs(context)
        val subscribedFlag = p.getBoolean(KEY_IS_SUBSCRIBED, false)
        val remDays = getRemainingDays(context, nowMillis)
        val remHours = getRemainingHours(context, nowMillis)
        val mode = when {
            nowMillis >= endDate -> SubscriptionMode.READ_ONLY
            subscribedFlag -> SubscriptionMode.SUBSCRIBED
            else -> SubscriptionMode.TRIAL
        }
        val plan = p.getString(KEY_SUBSCRIPTION_PLAN, null)?.takeIf { it.isNotBlank() }
        return SubscriptionState(
            mode = mode,
            remainingDays = remDays,
            remainingHours = remHours,
            trialStartDate = startDate,
            trialEndDate = endDate,
            plan = plan
        )
    }

    fun verifyToken(
        token: String,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): LicenseVerificationResult = reader.verifyAndRead(token, nowSeconds)

    fun verifyCode(
        context: Context,
        code: String,
        nowMillis: Long = System.currentTimeMillis(),
        customReader: JwtLicenseKeyVerifyingReader = reader
    ): LicenseVerificationResult {
        ensureTrialInitialized(context, nowMillis)
        val result = customReader.verifyAndRead(code, nowMillis / 1000L)
        if (result is LicenseVerificationResult.Valid) {
            val claims = result.claims
            val expectedDevice = getDeviceId(context)
            if (claims.deviceId.isNotBlank() && !claims.deviceId.equals(expectedDevice, ignoreCase = true)) {
                return LicenseVerificationResult.Invalid("Device ID mismatch")
            }
            val newEndMillis = resolveNewEndDateMillis(claims, nowMillis)
            if (newEndMillis <= nowMillis) {
                return LicenseVerificationResult.Invalid("License code has expired")
            }
            prefs(context).edit {
                putString(KEY_LICENSE_TOKEN, code.trim())
                putLong(KEY_TRIAL_END_DATE, newEndMillis)
                putBoolean(KEY_IS_SUBSCRIBED, true)
                putString(KEY_SUBSCRIPTION_PLAN, claims.plan.ifBlank { "pro" })
            }
        }
        return result
    }

    private fun resolveNewEndDateMillis(claims: LicenseClaims, nowMillis: Long): Long {
        claims.expiresAtSeconds?.let { expSec ->
            if (expSec > 0L) return expSec * 1000L
        }
        val payload = claims.rawPayload
        if (payload.has("trial_end_date")) {
            val raw = payload.optLong("trial_end_date", 0L)
            if (raw > 0L) return if (raw < 10_000_000_000L) raw * 1000L else raw
        }
        if (payload.has("end_date")) {
            val raw = payload.optLong("end_date", 0L)
            if (raw > 0L) return if (raw < 10_000_000_000L) raw * 1000L else raw
        }
        if (payload.has("days")) {
            val days = payload.optLong("days", 0L)
            if (days > 0L) return nowMillis + (days * DAY_MILLIS)
        }
        return nowMillis + (365L * DAY_MILLIS)
    }

    fun activateLicense(
        context: Context,
        token: String,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): LicenseVerificationResult = verifyCode(context, token, nowSeconds * 1000L)

    fun getStoredLicense(
        context: Context,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): LicenseVerificationResult {
        val token = prefs(context).getString(KEY_LICENSE_TOKEN, null)
            ?: return LicenseVerificationResult.Invalid("No license stored")
        return verifyToken(token, nowSeconds)
    }

    fun clearLicense(context: Context) {
        prefs(context).edit {
            remove(KEY_LICENSE_TOKEN)
            putBoolean(KEY_IS_SUBSCRIBED, false)
            remove(KEY_SUBSCRIPTION_PLAN)
        }
    }

    fun getDeviceId(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )
        }.getOrNull()?.trim().orEmpty()

        if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            return androidId.uppercase()
        }

        val p = prefs(context)
        val cached = p.getString("fallback_device_id", null)?.trim()
        if (!cached.isNullOrBlank()) return cached

        val generated = UUID.randomUUID().toString()
            .replace("-", "")
            .take(16)
            .uppercase()
        p.edit { putString("fallback_device_id", generated) }
        return generated
    }
}
