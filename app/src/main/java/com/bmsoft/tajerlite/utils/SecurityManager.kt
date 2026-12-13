package com.bmsoft.tajerlite.utils

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AppPermissionKey {
    SALES,
    PURCHASES,
    INVENTORY,
    CUSTOMERS,
    VOUCHERS_CASH,
    REPORTS,
    BACKUP,
    CAN_DELETE,
    ADMIN_SETTINGS
}

data class AppUserPermissions(
    val sales: Boolean = true,
    val purchases: Boolean = false,
    val inventory: Boolean = true,
    val customers: Boolean = true,
    val vouchersAndCash: Boolean = false,
    val reports: Boolean = false,
    val backup: Boolean = false,
    val canDelete: Boolean = false
) {
    fun grants(key: AppPermissionKey): Boolean = when (key) {
        AppPermissionKey.SALES -> sales
        AppPermissionKey.PURCHASES -> purchases
        AppPermissionKey.INVENTORY -> inventory
        AppPermissionKey.CUSTOMERS -> customers
        AppPermissionKey.VOUCHERS_CASH -> vouchersAndCash
        AppPermissionKey.REPORTS -> reports
        AppPermissionKey.BACKUP -> backup
        AppPermissionKey.CAN_DELETE -> canDelete
        AppPermissionKey.ADMIN_SETTINGS -> false
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("sales", sales)
        put("purchases", purchases)
        put("inventory", inventory)
        put("customers", customers)
        put("vouchersAndCash", vouchersAndCash)
        put("reports", reports)
        put("backup", backup)
        put("canDelete", canDelete)
    }

    companion object {
        val FULL_ADMIN = AppUserPermissions(
            sales = true,
            purchases = true,
            inventory = true,
            customers = true,
            vouchersAndCash = true,
            reports = true,
            backup = true,
            canDelete = true
        )

        fun fromJson(obj: JSONObject?): AppUserPermissions {
            if (obj == null) return AppUserPermissions()
            return AppUserPermissions(
                sales = obj.optBoolean("sales", true),
                purchases = obj.optBoolean("purchases", false),
                inventory = obj.optBoolean("inventory", true),
                customers = obj.optBoolean("customers", true),
                vouchersAndCash = obj.optBoolean("vouchersAndCash", false),
                reports = obj.optBoolean("reports", false),
                backup = obj.optBoolean("backup", false),
                canDelete = obj.optBoolean("canDelete", false)
            )
        }
    }
}

data class AppUserAccount(
    val id: String,
    val name: String,
    val isAdmin: Boolean = false,
    val passwordHash: String? = null,
    val biometricAllowed: Boolean = true,
    val permissions: AppUserPermissions = if (isAdmin) AppUserPermissions.FULL_ADMIN else AppUserPermissions(),
    val isActive: Boolean = true
) {
    val hasPassword: Boolean get() = !passwordHash.isNullOrBlank()

    fun grants(key: AppPermissionKey): Boolean =
        if (isAdmin) true else permissions.grants(key)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("isAdmin", isAdmin)
        put("passwordHash", passwordHash ?: "")
        put("biometricAllowed", biometricAllowed)
        put("permissions", permissions.toJson())
        put("isActive", isActive)
    }

    companion object {
        const val ADMIN_ID = "admin"

        fun fromJson(obj: JSONObject): AppUserAccount {
            val id = obj.optString("id", "").ifBlank { "user_${System.currentTimeMillis()}" }
            val isAdmin = obj.optBoolean("isAdmin", id == ADMIN_ID)
            val hash = obj.optString("passwordHash", "").takeIf { it.isNotBlank() }
            return AppUserAccount(
                id = id,
                name = obj.optString("name", if (isAdmin) "المدير" else "مستخدم"),
                isAdmin = isAdmin,
                passwordHash = hash,
                biometricAllowed = obj.optBoolean("biometricAllowed", true),
                permissions = if (isAdmin) AppUserPermissions.FULL_ADMIN else AppUserPermissions.fromJson(obj.optJSONObject("permissions")),
                isActive = obj.optBoolean("isActive", true)
            )
        }
    }
}

enum class BiometricStatus {
    READY,
    NO_HARDWARE,
    HW_UNAVAILABLE,
    NONE_ENROLLED
}

object SecurityManager {
    private const val SEC_PREFS = "tajer_lite_security_prefs"
    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
    private const val KEY_ADMIN_NAME = "admin_name"
    private const val KEY_ADMIN_PASSWORD_HASH = "admin_password_hash"
    private const val KEY_ADMIN_BIOMETRIC = "admin_biometric"
    private const val KEY_USERS_JSON = "users_json"
    private const val KEY_ACTIVE_ACCOUNT_ID = "active_account_id"

    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val HASH_PREFIX = "PBKDF2_V1:"

    const val ALLOWED_BIOMETRIC_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    private fun prefs(context: Context) = context.getSharedPreferences(SEC_PREFS, Context.MODE_PRIVATE)

    fun hashPassword(password: String): String {
        val clean = password.trim()
        require(clean.isNotEmpty()) { "Password must not be empty" }
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(clean.toCharArray(), salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$HASH_PREFIX$saltB64:$hashB64"
    }

    fun verifyPassword(password: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank() || !storedHash.startsWith(HASH_PREFIX)) return false
        val parts = storedHash.removePrefix(HASH_PREFIX).split(":")
        if (parts.size != 2) return false
        return try {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val actual = deriveKey(password.trim().toCharArray(), salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback for older crypto providers in unit test environments
            val md = MessageDigest.getInstance("SHA-256")
            md.update(salt)
            md.update(String(chars).toByteArray(Charsets.UTF_8))
            md.digest()
        } finally {
            spec.clearPassword()
        }
    }

    fun isAppLockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_APP_LOCK_ENABLED, false)

    fun setAppLockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_APP_LOCK_ENABLED, enabled) }
    }

    fun isBiometricEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_BIOMETRIC_ENABLED, enabled) }
    }

    fun getAdminAccount(context: Context): AppUserAccount {
        val p = prefs(context)
        val name = p.getString(KEY_ADMIN_NAME, null)?.takeIf { it.isNotBlank() } ?: "المدير"
        val hash = p.getString(KEY_ADMIN_PASSWORD_HASH, null)?.takeIf { it.isNotBlank() }
        val bio = p.getBoolean(KEY_ADMIN_BIOMETRIC, true)
        return AppUserAccount(
            id = AppUserAccount.ADMIN_ID,
            name = name,
            isAdmin = true,
            passwordHash = hash,
            biometricAllowed = bio,
            permissions = AppUserPermissions.FULL_ADMIN,
            isActive = true
        )
    }

    fun updateAdminProfile(
        context: Context,
        name: String? = null,
        newPassword: String? = null,
        clearPassword: Boolean = false,
        biometricAllowed: Boolean? = null
    ) {
        prefs(context).edit {
            if (!name.isNullOrBlank()) putString(KEY_ADMIN_NAME, name.trim())
            if (clearPassword) {
                remove(KEY_ADMIN_PASSWORD_HASH)
            } else if (!newPassword.isNullOrBlank()) {
                putString(KEY_ADMIN_PASSWORD_HASH, hashPassword(newPassword))
            }
            if (biometricAllowed != null) putBoolean(KEY_ADMIN_BIOMETRIC, biometricAllowed)
        }
    }

    fun getStaffUsers(context: Context): List<AppUserAccount> {
        val raw = prefs(context).getString(KEY_USERS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { AppUserAccount.fromJson(it) }
            }.filter { !it.isAdmin }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveStaffUsers(context: Context, users: List<AppUserAccount>) {
        val arr = JSONArray()
        users.filter { !it.isAdmin }.forEach { arr.put(it.toJson()) }
        prefs(context).edit { putString(KEY_USERS_JSON, arr.toString()) }
    }

    fun getAllAccounts(context: Context): List<AppUserAccount> =
        listOf(getAdminAccount(context)) + getStaffUsers(context).filter { it.isActive }

    fun getActiveAccountId(context: Context): String =
        prefs(context).getString(KEY_ACTIVE_ACCOUNT_ID, AppUserAccount.ADMIN_ID) ?: AppUserAccount.ADMIN_ID

    fun setActiveAccountId(context: Context, accountId: String) {
        prefs(context).edit { putString(KEY_ACTIVE_ACCOUNT_ID, accountId) }
    }

    fun getActiveAccount(context: Context): AppUserAccount {
        val activeId = getActiveAccountId(context)
        return getAllAccounts(context).firstOrNull { it.id == activeId } ?: getAdminAccount(context)
    }

    fun shouldRequireLockOnStart(context: Context): Boolean {
        if (isAppLockEnabled(context)) return true
        val active = getActiveAccount(context)
        return active.hasPassword
    }

    fun getBiometricStatus(context: Context): BiometricStatus {
        return try {
            when (BiometricManager.from(context).canAuthenticate(ALLOWED_BIOMETRIC_AUTHENTICATORS)) {
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.READY
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HW_UNAVAILABLE
                else -> BiometricStatus.NO_HARDWARE
            }
        } catch (_: Exception) {
            BiometricStatus.NO_HARDWARE
        }
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(ALLOWED_BIOMETRIC_AUTHENTICATORS)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(info)
    }
}
