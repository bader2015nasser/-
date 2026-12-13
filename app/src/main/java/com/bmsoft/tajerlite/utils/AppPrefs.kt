package com.bmsoft.tajerlite.utils

import android.content.Context
import androidx.core.content.edit
import com.bmsoft.tajerlite.data.ClassificationConfig

object AppPrefs {
    private const val PREFS_NAME = "tajer_lite_prefs"
    private const val KEY_EXPIRY_ALERT_DAYS = "expiry_alert_days"
    private const val KEY_STORE_NAME = "store_name"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_STORE_PHONE = "store_phone"
    private const val KEY_SECONDARY_PHONE = "secondary_phone"
    private const val KEY_STORE_EMAIL = "store_email"
    private const val KEY_STORE_ADDRESS = "store_address"
    private const val KEY_CURRENCY = "currency"
    private const val KEY_TAX_ENABLED = "tax_enabled"
    private const val KEY_DEFAULT_TAX_RATE = "default_tax_rate"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_FONT_FAMILY = "font_family"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT_PALETTE = "accent_palette"
    private const val KEY_ALERT_BELOW_COST = "alert_below_cost"
    private const val KEY_ALERT_INSUFFICIENT_STOCK = "alert_insufficient_stock"
    private const val KEY_ALERT_CREDIT_LIMIT = "alert_credit_limit"
    private const val KEY_PDF_COLOR_THEME = "pdf_color_theme"
    private const val KEY_PDF_STYLE = "pdf_style"
    private const val KEY_HIDDEN_HOME_TILES = "hidden_home_tiles"
    private const val KEY_BOTTOM_NAV_TABS = "bottom_nav_tabs"

    // Accounting & Pricing Controls
    private const val KEY_VALUATION_METHOD = "valuation_method"
    private const val KEY_ENFORCE_SYSTEM_PRICE = "enforce_system_price"
    private const val KEY_ENFORCE_MIN_MARGIN = "enforce_min_margin"
    private const val KEY_MIN_MARGIN_PERCENT = "min_margin_percent"

    // Classification Scoring Formula
    private const val KEY_GOLDEN_MIN_PURCHASES = "golden_min_purchases"
    private const val KEY_OVERDUE_GRACE_DAYS = "overdue_grace_days"
    private const val KEY_DEFAULT_PAYMENT_TERM_DAYS = "default_payment_term_days"
    private const val KEY_INACTIVE_DAYS_THRESHOLD = "inactive_days_threshold"
    private const val KEY_COMMITMENT_WEIGHT = "commitment_weight"

    // Onboarding & Legal
    private const val KEY_HAS_SEEN_SPLASH = "has_seen_splash"
    private const val KEY_HAS_SEEN_WELCOME = "has_seen_welcome"
    private const val KEY_HAS_ACCEPTED_DISCLAIMER = "has_accepted_disclaimer"

    // Backup & Alerts Metadata
    private const val KEY_LAST_BACKUP_TIME = "last_backup_time"
    private const val KEY_LAST_BACKUP_TYPE = "last_backup_type"
    private const val KEY_BACKUP_EMAIL = "backup_email"
    private const val KEY_CONNECTED_DRIVE_EMAIL = "connected_drive_email"
    private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
    private const val KEY_LAST_ALERT_NOTIFIED_DATE = "last_alert_notified_date"

    const val DEFAULT_EXPIRY_ALERT_DAYS = 30
    const val DEFAULT_STORE_NAME = "متجر تاجر لايت"
    const val DEFAULT_CURRENCY = "ريال يمني"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getExpiryAlertDays(context: Context): Int =
        prefs(context).getInt(KEY_EXPIRY_ALERT_DAYS, DEFAULT_EXPIRY_ALERT_DAYS).coerceIn(1, 365)

    fun setExpiryAlertDays(context: Context, days: Int) {
        prefs(context).edit { putInt(KEY_EXPIRY_ALERT_DAYS, days.coerceIn(1, 365)) }
    }

    fun getStoreName(context: Context): String =
        prefs(context).getString(KEY_STORE_NAME, DEFAULT_STORE_NAME)?.ifBlank { DEFAULT_STORE_NAME } ?: DEFAULT_STORE_NAME

    fun setStoreName(context: Context, name: String) {
        prefs(context).edit { putString(KEY_STORE_NAME, name.trim().ifBlank { DEFAULT_STORE_NAME }) }
    }

    fun getUserName(context: Context): String =
        prefs(context).getString(KEY_USER_NAME, "") ?: ""

    fun setUserName(context: Context, name: String) {
        prefs(context).edit { putString(KEY_USER_NAME, name.trim()) }
    }

    fun getStorePhone(context: Context): String =
        prefs(context).getString(KEY_STORE_PHONE, "") ?: ""

    fun setStorePhone(context: Context, phone: String) {
        prefs(context).edit { putString(KEY_STORE_PHONE, phone.trim()) }
    }

    fun getSecondaryPhone(context: Context): String =
        prefs(context).getString(KEY_SECONDARY_PHONE, "") ?: ""

    fun setSecondaryPhone(context: Context, phone: String) {
        prefs(context).edit { putString(KEY_SECONDARY_PHONE, phone.trim()) }
    }

    fun getStoreEmail(context: Context): String =
        prefs(context).getString(KEY_STORE_EMAIL, "") ?: ""

    fun setStoreEmail(context: Context, email: String) {
        prefs(context).edit { putString(KEY_STORE_EMAIL, email.trim()) }
    }

    fun getStoreAddress(context: Context): String =
        prefs(context).getString(KEY_STORE_ADDRESS, "") ?: ""

    fun setStoreAddress(context: Context, address: String) {
        prefs(context).edit { putString(KEY_STORE_ADDRESS, address.trim()) }
    }

    fun getCurrency(context: Context): String =
        prefs(context).getString(KEY_CURRENCY, DEFAULT_CURRENCY)?.ifBlank { DEFAULT_CURRENCY } ?: DEFAULT_CURRENCY

    fun setCurrency(context: Context, currency: String) {
        prefs(context).edit { putString(KEY_CURRENCY, currency.trim().ifBlank { DEFAULT_CURRENCY }) }
    }

    fun isTaxEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TAX_ENABLED, getDefaultTaxRate(context) > 0.0)

    fun setTaxEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_TAX_ENABLED, enabled) }
    }

    fun getDefaultTaxRate(context: Context): Double =
        prefs(context).getFloat(KEY_DEFAULT_TAX_RATE, 0f).toDouble().coerceIn(0.0, 50.0)

    fun setDefaultTaxRate(context: Context, rate: Double) {
        prefs(context).edit { putFloat(KEY_DEFAULT_TAX_RATE, rate.coerceIn(0.0, 50.0).toFloat()) }
    }

    fun getLanguage(context: Context): String =
        prefs(context).getString(KEY_LANGUAGE, "ar") ?: "ar"

    fun setLanguage(context: Context, lang: String) {
        prefs(context).edit { putString(KEY_LANGUAGE, if (lang == "en") "en" else "ar") }
    }

    fun getFontFamily(context: Context): String =
        prefs(context).getString(KEY_FONT_FAMILY, "cairo") ?: "cairo"

    fun setFontFamily(context: Context, font: String) {
        prefs(context).edit { putString(KEY_FONT_FAMILY, font) }
    }

    fun getThemeMode(context: Context): String =
        prefs(context).getString(KEY_THEME_MODE, "light") ?: "light"

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit { putString(KEY_THEME_MODE, mode) }
    }

    fun getAccentPalette(context: Context): String =
        prefs(context).getString(KEY_ACCENT_PALETTE, "royal") ?: "royal"

    fun setAccentPalette(context: Context, palette: String) {
        prefs(context).edit { putString(KEY_ACCENT_PALETTE, palette) }
    }

    fun isAlertBelowCostEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ALERT_BELOW_COST, true)

    fun setAlertBelowCostEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ALERT_BELOW_COST, enabled) }
    }

    fun isAlertInsufficientStockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ALERT_INSUFFICIENT_STOCK, true)

    fun setAlertInsufficientStockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ALERT_INSUFFICIENT_STOCK, enabled) }
    }

    fun isAlertCreditLimitEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ALERT_CREDIT_LIMIT, true)

    fun setAlertCreditLimitEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ALERT_CREDIT_LIMIT, enabled) }
    }

    fun getPdfColorTheme(context: Context): String =
        prefs(context).getString(KEY_PDF_COLOR_THEME, "royal") ?: "royal"

    fun setPdfColorTheme(context: Context, theme: String) {
        prefs(context).edit { putString(KEY_PDF_COLOR_THEME, theme) }
    }

    fun getPdfStyle(context: Context): String =
        prefs(context).getString(KEY_PDF_STYLE, "modern") ?: "modern"

    fun setPdfStyle(context: Context, style: String) {
        prefs(context).edit { putString(KEY_PDF_STYLE, style) }
    }

    fun getHiddenHomeTiles(context: Context): Set<String> {
        val raw = prefs(context).getString(KEY_HIDDEN_HOME_TILES, "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun setHiddenHomeTiles(context: Context, hidden: Set<String>) {
        prefs(context).edit { putString(KEY_HIDDEN_HOME_TILES, hidden.joinToString(",")) }
    }

    fun getBottomNavTabs(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_BOTTOM_NAV_TABS, "dashboard,invoices,customers,settings")
            ?: "dashboard,invoices,customers,settings"
        val list = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if ("dashboard" in list) list else listOf("dashboard") + list
    }

    fun setBottomNavTabs(context: Context, tabs: List<String>) {
        val normalized = (listOf("dashboard") + tabs.filter { it != "dashboard" }).distinct().take(4)
        prefs(context).edit { putString(KEY_BOTTOM_NAV_TABS, normalized.joinToString(",")) }
    }

    fun getValuationMethod(context: Context): String {
        val v = prefs(context).getString(KEY_VALUATION_METHOD, "WAC") ?: "WAC"
        return if (v in listOf("WAC", "FIFO", "FEFO")) v else "WAC"
    }

    fun setValuationMethod(context: Context, method: String) {
        val safe = if (method in listOf("WAC", "FIFO", "FEFO")) method else "WAC"
        prefs(context).edit { putString(KEY_VALUATION_METHOD, safe) }
    }

    fun isEnforceSystemPrice(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENFORCE_SYSTEM_PRICE, false)

    fun setEnforceSystemPrice(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ENFORCE_SYSTEM_PRICE, enabled) }
    }

    fun isEnforceMinProfitMargin(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENFORCE_MIN_MARGIN, false)

    fun setEnforceMinProfitMargin(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ENFORCE_MIN_MARGIN, enabled) }
    }

    fun getMinProfitMarginPercent(context: Context): Double =
        prefs(context).getFloat(KEY_MIN_MARGIN_PERCENT, 10f).toDouble().coerceIn(0.0, 500.0)

    fun setMinProfitMarginPercent(context: Context, percent: Double) {
        prefs(context).edit { putFloat(KEY_MIN_MARGIN_PERCENT, percent.coerceIn(0.0, 500.0).toFloat()) }
    }

    fun getClassificationConfig(context: Context): ClassificationConfig {
        val p = prefs(context)
        return ClassificationConfig(
            goldenMinPurchases = p.getFloat(KEY_GOLDEN_MIN_PURCHASES, 5000f).toDouble().coerceAtLeast(0.0),
            overdueGraceDays = p.getInt(KEY_OVERDUE_GRACE_DAYS, 7).coerceIn(0, 120),
            defaultPaymentTermDays = p.getInt(KEY_DEFAULT_PAYMENT_TERM_DAYS, 30).coerceIn(1, 365),
            inactiveDaysThreshold = p.getInt(KEY_INACTIVE_DAYS_THRESHOLD, 45).coerceIn(7, 365),
            commitmentWeight = p.getFloat(KEY_COMMITMENT_WEIGHT, 0.6f).toDouble().coerceIn(0.3, 0.95)
        )
    }

    fun setClassificationConfig(context: Context, config: ClassificationConfig) {
        prefs(context).edit {
            putFloat(KEY_GOLDEN_MIN_PURCHASES, config.goldenMinPurchases.coerceAtLeast(0.0).toFloat())
            putInt(KEY_OVERDUE_GRACE_DAYS, config.overdueGraceDays.coerceIn(0, 120))
            putInt(KEY_DEFAULT_PAYMENT_TERM_DAYS, config.defaultPaymentTermDays.coerceIn(1, 365))
            putInt(KEY_INACTIVE_DAYS_THRESHOLD, config.inactiveDaysThreshold.coerceIn(7, 365))
            putFloat(KEY_COMMITMENT_WEIGHT, config.commitmentWeight.coerceIn(0.3, 0.95).toFloat())
        }
    }

    fun hasSeenSplash(context: Context): Boolean = prefs(context).getBoolean(KEY_HAS_SEEN_SPLASH, false)
    fun setHasSeenSplash(context: Context, seen: Boolean) {
        prefs(context).edit { putBoolean(KEY_HAS_SEEN_SPLASH, seen) }
    }

    fun hasSeenWelcome(context: Context): Boolean = prefs(context).getBoolean(KEY_HAS_SEEN_WELCOME, false)
    fun setHasSeenWelcome(context: Context, seen: Boolean) {
        prefs(context).edit { putBoolean(KEY_HAS_SEEN_WELCOME, seen) }
    }

    fun hasAcceptedDisclaimer(context: Context): Boolean = prefs(context).getBoolean(KEY_HAS_ACCEPTED_DISCLAIMER, false)
    fun setHasAcceptedDisclaimer(context: Context, accepted: Boolean) {
        prefs(context).edit { putBoolean(KEY_HAS_ACCEPTED_DISCLAIMER, accepted) }
    }

    fun getLastBackupTimeMillis(context: Context): Long = prefs(context).getLong(KEY_LAST_BACKUP_TIME, 0L)
    fun getLastBackupType(context: Context): String = prefs(context).getString(KEY_LAST_BACKUP_TYPE, "") ?: ""
    fun setLastBackupInfo(context: Context, timeMillis: Long, typeLabel: String) {
        prefs(context).edit {
            putLong(KEY_LAST_BACKUP_TIME, timeMillis)
            putString(KEY_LAST_BACKUP_TYPE, typeLabel)
        }
    }

    fun getBackupEmail(context: Context): String = prefs(context).getString(KEY_BACKUP_EMAIL, "") ?: ""
    fun setBackupEmail(context: Context, email: String) {
        prefs(context).edit { putString(KEY_BACKUP_EMAIL, email.trim()) }
    }

    fun getConnectedDriveEmail(context: Context): String? =
        prefs(context).getString(KEY_CONNECTED_DRIVE_EMAIL, null)?.takeIf { it.isNotBlank() }

    fun setConnectedDriveEmail(context: Context, email: String?) {
        prefs(context).edit {
            if (email.isNullOrBlank()) remove(KEY_CONNECTED_DRIVE_EMAIL)
            else putString(KEY_CONNECTED_DRIVE_EMAIL, email.trim())
        }
    }

    fun isAutoBackupEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_BACKUP_ENABLED, false)

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled) }
    }

    fun getLastAlertNotifiedDate(context: Context): String =
        prefs(context).getString(KEY_LAST_ALERT_NOTIFIED_DATE, "") ?: ""

    fun setLastAlertNotifiedDate(context: Context, dateStr: String) {
        prefs(context).edit { putString(KEY_LAST_ALERT_NOTIFIED_DATE, dateStr) }
    }

    fun resetPreferencesOnly(context: Context) {
        val seenSplash = hasSeenSplash(context)
        val seenWelcome = hasSeenWelcome(context)
        val acceptedDisclaimer = hasAcceptedDisclaimer(context)
        prefs(context).edit {
            clear()
            putBoolean(KEY_HAS_SEEN_SPLASH, seenSplash)
            putBoolean(KEY_HAS_SEEN_WELCOME, seenWelcome)
            putBoolean(KEY_HAS_ACCEPTED_DISCLAIMER, acceptedDisclaimer)
        }
    }

    fun clearAllPreferences(context: Context, keepOnboarding: Boolean = true) {
        val seenSplash = if (keepOnboarding) hasSeenSplash(context) else false
        val seenWelcome = if (keepOnboarding) hasSeenWelcome(context) else false
        val acceptedDisclaimer = if (keepOnboarding) hasAcceptedDisclaimer(context) else false
        prefs(context).edit {
            clear()
            if (keepOnboarding) {
                putBoolean(KEY_HAS_SEEN_SPLASH, seenSplash)
                putBoolean(KEY_HAS_SEEN_WELCOME, seenWelcome)
                putBoolean(KEY_HAS_ACCEPTED_DISCLAIMER, acceptedDisclaimer)
            }
        }
    }
}
