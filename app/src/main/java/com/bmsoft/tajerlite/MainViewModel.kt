package com.bmsoft.tajerlite

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bmsoft.tajerlite.data.AccountingAnalytics
import com.bmsoft.tajerlite.data.AppDatabase
import com.bmsoft.tajerlite.data.CardItem
import com.bmsoft.tajerlite.data.CardTransaction
import com.bmsoft.tajerlite.data.ClassificationConfig
import com.bmsoft.tajerlite.data.Customer
import com.bmsoft.tajerlite.data.CustomerAssessment
import com.bmsoft.tajerlite.data.CustomerTier
import com.bmsoft.tajerlite.data.DailyEntry
import com.bmsoft.tajerlite.data.InventoryBatch
import com.bmsoft.tajerlite.data.InvoiceLineInput
import com.bmsoft.tajerlite.data.InvoiceSubmitResult
import com.bmsoft.tajerlite.data.JournalEntry
import com.bmsoft.tajerlite.data.Product
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.data.TajerRepository
import com.bmsoft.tajerlite.data.Transaction
import com.bmsoft.tajerlite.utils.AppPermissionKey
import com.bmsoft.tajerlite.utils.AppPrefs
import com.bmsoft.tajerlite.utils.AppUserAccount
import com.bmsoft.tajerlite.utils.BackupWorker
import com.bmsoft.tajerlite.utils.DriveBackupResult
import com.bmsoft.tajerlite.utils.NotificationHelper
import com.bmsoft.tajerlite.utils.SecurityManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppSettingsUiState(
    val storeName: String,
    val currency: String,
    val defaultTaxRate: BigDecimal,
    val valuationMethod: String,
    val enforceSystemPrice: Boolean,
    val alertBelowCost: Boolean,
    val alertInsufficientStock: Boolean,
    val alertCreditLimit: Boolean,
    val language: String,
    val expiryAlertDays: Int
)

data class AccountingAlertsUiState(
    val lowStockCount: Int = 0,
    val expiringBatchesCount: Int = 0,
    val overdueCustomersCount: Int = 0,
    val dueSoonCustomersCount: Int = 0,
    val blockedCustomersCount: Int = 0,
    val lastErrorMessage: String? = null
)

data class TrialBalanceBigDecimalRow(
    val accountName: String,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal
) {
    val netDebit: BigDecimal
        get() = (totalDebit.subtract(totalCredit)).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val netCredit: BigDecimal
        get() = (totalCredit.subtract(totalDebit)).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
}

data class TrialBalanceBigDecimalSummary(
    val rows: List<TrialBalanceBigDecimalRow> = emptyList(),
    val totalDebits: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
    val totalCredits: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
    val difference: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
    val isBalanced: Boolean = true
)

sealed class AccountingActionResult {
    data class Success(
        val reference: String,
        val netTotal: BigDecimal,
        val cogsTotal: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
        val invoiceResult: InvoiceSubmitResult? = null,
        val message: String = ""
    ) : AccountingActionResult()

    data class Error(val message: String) : AccountingActionResult()
}

data class ImportCustomersResult(
    val addedCount: Int,
    val skippedCount: Int
)

data class RepairBalancesResult(
    val repairedCustomers: Int,
    val repairedSuppliers: Int,
    val totalAmountRepaired: BigDecimal
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TajerRepository(AppDatabase.getDatabase(application))

    companion object {
        private const val MONEY_SCALE = 2
        private const val RATE_SCALE = 6

        fun bd(value: Double): BigDecimal =
            BigDecimal.valueOf(if (value.isFinite()) value else 0.0).setScale(MONEY_SCALE, RoundingMode.HALF_UP)

        fun bd(value: String): BigDecimal =
            value.trim().toBigDecimalOrNull()?.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
                ?: BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)

        fun bdQty(quantity: Int): BigDecimal = BigDecimal(quantity.coerceAtLeast(0))
    }

    val customers: StateFlow<List<Customer>> = repository.allCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<Supplier>> = repository.allSuppliers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryBatches: StateFlow<List<InventoryBatch>> = repository.allBatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<Product>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<Transaction>> = transactions
        .map { list ->
            list.filter { it.type in setOf("sale", "purchase", "sale_return", "purchase_return") }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cardItems: StateFlow<List<CardItem>> = repository.allCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cardTransactions: StateFlow<List<CardTransaction>> = repository.allCardTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyEntries: StateFlow<List<DailyEntry>> = repository.allDailyEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journalEntries: StateFlow<List<JournalEntry>> = repository.allJournalEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trialBalanceState: StateFlow<TrialBalanceBigDecimalSummary> = journalEntries
        .map { computeTrialBalanceBigDecimal(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            TrialBalanceBigDecimalSummary()
        )

    private val _lastAccountingError = MutableStateFlow<String?>(null)
    val lastAccountingError: StateFlow<String?> = _lastAccountingError.asStateFlow()

    fun clearAccountingError() {
        _lastAccountingError.value = null
    }

    private val _expiryAlertDays = MutableStateFlow(AppPrefs.getExpiryAlertDays(application))
    val expiryAlertDays: StateFlow<Int> = _expiryAlertDays.asStateFlow()

    private val _storeName = MutableStateFlow(AppPrefs.getStoreName(application))
    val storeName: StateFlow<String> = _storeName.asStateFlow()

    private val _userName = MutableStateFlow(AppPrefs.getUserName(application))
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _storePhone = MutableStateFlow(AppPrefs.getStorePhone(application))
    val storePhone: StateFlow<String> = _storePhone.asStateFlow()

    private val _secondaryPhone = MutableStateFlow(AppPrefs.getSecondaryPhone(application))
    val secondaryPhone: StateFlow<String> = _secondaryPhone.asStateFlow()

    private val _storeEmail = MutableStateFlow(AppPrefs.getStoreEmail(application))
    val storeEmail: StateFlow<String> = _storeEmail.asStateFlow()

    private val _storeAddress = MutableStateFlow(AppPrefs.getStoreAddress(application))
    val storeAddress: StateFlow<String> = _storeAddress.asStateFlow()

    private val _currency = MutableStateFlow(AppPrefs.getCurrency(application))
    val currency: StateFlow<String> = _currency.asStateFlow()

    private val _taxEnabled = MutableStateFlow(AppPrefs.isTaxEnabled(application))
    val taxEnabled: StateFlow<Boolean> = _taxEnabled.asStateFlow()

    private val _defaultTaxRate = MutableStateFlow(AppPrefs.getDefaultTaxRate(application))
    val defaultTaxRate: StateFlow<Double> = _defaultTaxRate.asStateFlow()

    private val _language = MutableStateFlow(AppPrefs.getLanguage(application))
    val language: StateFlow<String> = _language.asStateFlow()

    private val _fontFamily = MutableStateFlow(AppPrefs.getFontFamily(application))
    val fontFamily: StateFlow<String> = _fontFamily.asStateFlow()

    private val _themeMode = MutableStateFlow(AppPrefs.getThemeMode(application))
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _accentPalette = MutableStateFlow(AppPrefs.getAccentPalette(application))
    val accentPalette: StateFlow<String> = _accentPalette.asStateFlow()

    private val _alertBelowCost = MutableStateFlow(AppPrefs.isAlertBelowCostEnabled(application))
    val alertBelowCost: StateFlow<Boolean> = _alertBelowCost.asStateFlow()

    private val _alertInsufficientStock = MutableStateFlow(AppPrefs.isAlertInsufficientStockEnabled(application))
    val alertInsufficientStock: StateFlow<Boolean> = _alertInsufficientStock.asStateFlow()

    private val _alertCreditLimit = MutableStateFlow(AppPrefs.isAlertCreditLimitEnabled(application))
    val alertCreditLimit: StateFlow<Boolean> = _alertCreditLimit.asStateFlow()

    private val _pdfColorTheme = MutableStateFlow(AppPrefs.getPdfColorTheme(application))
    val pdfColorTheme: StateFlow<String> = _pdfColorTheme.asStateFlow()

    private val _pdfStyle = MutableStateFlow(AppPrefs.getPdfStyle(application))
    val pdfStyle: StateFlow<String> = _pdfStyle.asStateFlow()

    private val _hiddenHomeTiles = MutableStateFlow(AppPrefs.getHiddenHomeTiles(application))
    val hiddenHomeTiles: StateFlow<Set<String>> = _hiddenHomeTiles.asStateFlow()

    private val _bottomNavTabs = MutableStateFlow(AppPrefs.getBottomNavTabs(application))
    val bottomNavTabs: StateFlow<List<String>> = _bottomNavTabs.asStateFlow()

    // Accounting Valuation & Pricing Rules
    private val _valuationMethod = MutableStateFlow(AppPrefs.getValuationMethod(application))
    val valuationMethod: StateFlow<String> = _valuationMethod.asStateFlow()

    private val _enforceSystemPrice = MutableStateFlow(AppPrefs.isEnforceSystemPrice(application))
    val enforceSystemPrice: StateFlow<Boolean> = _enforceSystemPrice.asStateFlow()

    private val _enforceMinProfitMargin = MutableStateFlow(AppPrefs.isEnforceMinProfitMargin(application))
    val enforceMinProfitMargin: StateFlow<Boolean> = _enforceMinProfitMargin.asStateFlow()

    private val _minProfitMarginPercent = MutableStateFlow(AppPrefs.getMinProfitMarginPercent(application))
    val minProfitMarginPercent: StateFlow<Double> = _minProfitMarginPercent.asStateFlow()

    val settingsState: StateFlow<AppSettingsUiState> = combine(
        combine(storeName, currency, defaultTaxRate, valuationMethod, enforceSystemPrice) { store, curr, tax, valMethod, enforcePrice ->
            Triple(store, curr, Triple(tax, valMethod, enforcePrice))
        },
        combine(alertBelowCost, alertInsufficientStock, alertCreditLimit, language, expiryAlertDays) { belowCost, lowStockAlert, creditAlert, lang, alertDays ->
            Triple(belowCost, lowStockAlert, Triple(creditAlert, lang, alertDays))
        }
    ) { firstGroup, secondGroup ->
        AppSettingsUiState(
            storeName = firstGroup.first,
            currency = firstGroup.second,
            defaultTaxRate = bd(firstGroup.third.first),
            valuationMethod = firstGroup.third.second,
            enforceSystemPrice = firstGroup.third.third,
            alertBelowCost = secondGroup.first,
            alertInsufficientStock = secondGroup.second,
            alertCreditLimit = secondGroup.third.first,
            language = secondGroup.third.second,
            expiryAlertDays = secondGroup.third.third
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettingsUiState(
            storeName = _storeName.value,
            currency = _currency.value,
            defaultTaxRate = bd(_defaultTaxRate.value),
            valuationMethod = _valuationMethod.value,
            enforceSystemPrice = _enforceSystemPrice.value,
            alertBelowCost = _alertBelowCost.value,
            alertInsufficientStock = _alertInsufficientStock.value,
            alertCreditLimit = _alertCreditLimit.value,
            language = _language.value,
            expiryAlertDays = _expiryAlertDays.value
        )
    )

    // Customer Classification Formula
    private val _classificationConfig = MutableStateFlow(AppPrefs.getClassificationConfig(application))
    val classificationConfig: StateFlow<ClassificationConfig> = _classificationConfig.asStateFlow()

    val customerAssessments: StateFlow<List<CustomerAssessment>> = combine(
        customers,
        transactions,
        classificationConfig
    ) { custs, txs, cfg ->
        custs.map { c -> AccountingAnalytics.assessCustomer(c, txs, cfg) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assessmentByCustomerId: StateFlow<Map<Long, CustomerAssessment>> = combine(
        customerAssessments
    ) { arr ->
        arr[0].associateBy { it.customer.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val alertsState: StateFlow<AccountingAlertsUiState> = combine(
        lowStockProducts,
        inventoryBatches,
        customerAssessments,
        expiryAlertDays,
        lastAccountingError
    ) { lowStock, batches, assessments, alertDays, lastErr ->
        val windowEnd = System.currentTimeMillis() + alertDays.toLong() * 86_400_000L
        val expiringCount = batches.count { it.remainingQty > 0 && it.expiryDate != null && it.expiryDate <= windowEnd }
        AccountingAlertsUiState(
            lowStockCount = lowStock.size,
            expiringBatchesCount = expiringCount,
            overdueCustomersCount = assessments.count { it.isOverdue },
            dueSoonCustomersCount = assessments.count { it.isDueSoon },
            blockedCustomersCount = assessments.count { it.tier == CustomerTier.BLOCKED },
            lastErrorMessage = lastErr
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccountingAlertsUiState())

    // Onboarding & Legal Flows
    private val _hasSeenSplash = MutableStateFlow(AppPrefs.hasSeenSplash(application))
    val hasSeenSplash: StateFlow<Boolean> = _hasSeenSplash.asStateFlow()

    private val _hasSeenWelcome = MutableStateFlow(AppPrefs.hasSeenWelcome(application))
    val hasSeenWelcome: StateFlow<Boolean> = _hasSeenWelcome.asStateFlow()

    private val _hasAcceptedDisclaimer = MutableStateFlow(AppPrefs.hasAcceptedDisclaimer(application))
    val hasAcceptedDisclaimer: StateFlow<Boolean> = _hasAcceptedDisclaimer.asStateFlow()

    // Backup Metadata
    private val _lastBackupTimeMillis = MutableStateFlow(AppPrefs.getLastBackupTimeMillis(application))
    val lastBackupTimeMillis: StateFlow<Long> = _lastBackupTimeMillis.asStateFlow()

    private val _lastBackupType = MutableStateFlow(AppPrefs.getLastBackupType(application))
    val lastBackupType: StateFlow<String> = _lastBackupType.asStateFlow()

    private val _backupEmail = MutableStateFlow(AppPrefs.getBackupEmail(application))
    val backupEmail: StateFlow<String> = _backupEmail.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(AppPrefs.isAutoBackupEnabled(application))
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    // App Lock, Biometrics & Multi-User Roles
    private val _appLockEnabled = MutableStateFlow(SecurityManager.isAppLockEnabled(application))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(SecurityManager.isBiometricEnabled(application))
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _adminAccount = MutableStateFlow(SecurityManager.getAdminAccount(application))
    val adminAccount: StateFlow<AppUserAccount> = _adminAccount.asStateFlow()

    private val _staffUsers = MutableStateFlow(SecurityManager.getStaffUsers(application))
    val staffUsers: StateFlow<List<AppUserAccount>> = _staffUsers.asStateFlow()

    private val _activeUser = MutableStateFlow(SecurityManager.getActiveAccount(application))
    val activeUser: StateFlow<AppUserAccount> = _activeUser.asStateFlow()

    private val _isAppLocked = MutableStateFlow(SecurityManager.shouldRequireLockOnStart(application))
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _pendingLockAccountId = MutableStateFlow<String?>(null)
    val pendingLockAccountId: StateFlow<String?> = _pendingLockAccountId.asStateFlow()

    private val _failedUnlockAttempts = MutableStateFlow(0)
    val failedUnlockAttempts: StateFlow<Int> = _failedUnlockAttempts.asStateFlow()

    private val _unlockCooldownUntilMillis = MutableStateFlow(0L)
    val unlockCooldownUntilMillis: StateFlow<Long> = _unlockCooldownUntilMillis.asStateFlow()

    fun hasPermission(key: AppPermissionKey): Boolean = _activeUser.value.grants(key)

    private fun refreshSecurityState() {
        val app = getApplication<Application>()
        _appLockEnabled.value = SecurityManager.isAppLockEnabled(app)
        _biometricEnabled.value = SecurityManager.isBiometricEnabled(app)
        _adminAccount.value = SecurityManager.getAdminAccount(app)
        _staffUsers.value = SecurityManager.getStaffUsers(app)
        _activeUser.value = SecurityManager.getActiveAccount(app)
    }

    fun lockApp(preselectAccountId: String? = null) {
        _pendingLockAccountId.value = preselectAccountId
        _isAppLocked.value = true
    }

    fun unlockAccountWithPassword(accountId: String, password: String): Boolean {
        val now = System.currentTimeMillis()
        if (now < _unlockCooldownUntilMillis.value) return false
        val app = getApplication<Application>()
        val target = SecurityManager.getAllAccounts(app).firstOrNull { it.id == accountId } ?: return false
        val ok = if (!target.hasPassword) {
            true
        } else {
            SecurityManager.verifyPassword(password, target.passwordHash)
        }
        if (ok) {
            SecurityManager.setActiveAccountId(app, target.id)
            refreshSecurityState()
            _failedUnlockAttempts.value = 0
            _unlockCooldownUntilMillis.value = 0L
            _pendingLockAccountId.value = null
            _isAppLocked.value = false
            return true
        } else {
            val attempts = _failedUnlockAttempts.value + 1
            _failedUnlockAttempts.value = attempts
            if (attempts >= 5) {
                _unlockCooldownUntilMillis.value = now + 15_000L
            }
            return false
        }
    }

    fun unlockWithBiometric(accountId: String): Boolean {
        val app = getApplication<Application>()
        if (!SecurityManager.isBiometricEnabled(app)) return false
        val target = SecurityManager.getAllAccounts(app).firstOrNull { it.id == accountId } ?: return false
        if (!target.biometricAllowed) return false
        SecurityManager.setActiveAccountId(app, target.id)
        refreshSecurityState()
        _failedUnlockAttempts.value = 0
        _unlockCooldownUntilMillis.value = 0L
        _pendingLockAccountId.value = null
        _isAppLocked.value = false
        return true
    }

    fun switchToAccount(accountId: String) {
        val app = getApplication<Application>()
        val target = SecurityManager.getAllAccounts(app).firstOrNull { it.id == accountId } ?: return
        if (!target.hasPassword && !SecurityManager.isAppLockEnabled(app)) {
            SecurityManager.setActiveAccountId(app, target.id)
            refreshSecurityState()
            _pendingLockAccountId.value = null
            _isAppLocked.value = false
        } else {
            _pendingLockAccountId.value = target.id
            _isAppLocked.value = true
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        SecurityManager.setAppLockEnabled(getApplication(), enabled)
        refreshSecurityState()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        SecurityManager.setBiometricEnabled(getApplication(), enabled)
        refreshSecurityState()
    }

    fun updateAdminSecurity(
        name: String? = null,
        newPassword: String? = null,
        clearPassword: Boolean = false,
        biometricAllowed: Boolean? = null
    ) {
        SecurityManager.updateAdminProfile(
            context = getApplication(),
            name = name,
            newPassword = newPassword,
            clearPassword = clearPassword,
            biometricAllowed = biometricAllowed
        )
        refreshSecurityState()
    }

    fun upsertStaffUser(
        user: AppUserAccount,
        newPassword: String? = null,
        clearPassword: Boolean = false
    ) {
        val app = getApplication<Application>()
        val list = SecurityManager.getStaffUsers(app).toMutableList()
        val updatedHash = when {
            clearPassword -> null
            !newPassword.isNullOrBlank() -> SecurityManager.hashPassword(newPassword)
            else -> list.firstOrNull { it.id == user.id }?.passwordHash ?: user.passwordHash
        }
        val cleanUser = user.copy(
            isAdmin = false,
            name = user.name.trim().ifBlank { "مستخدم" },
            passwordHash = updatedHash
        )
        val idx = list.indexOfFirst { it.id == cleanUser.id }
        if (idx >= 0) list[idx] = cleanUser else list.add(cleanUser)
        SecurityManager.saveStaffUsers(app, list)
        refreshSecurityState()
    }

    fun deleteStaffUser(userId: String) {
        val app = getApplication<Application>()
        val list = SecurityManager.getStaffUsers(app).filterNot { it.id == userId }
        SecurityManager.saveStaffUsers(app, list)
        if (SecurityManager.getActiveAccountId(app) == userId) {
            SecurityManager.setActiveAccountId(app, AppUserAccount.ADMIN_ID)
            if (SecurityManager.getAdminAccount(app).hasPassword || SecurityManager.isAppLockEnabled(app)) {
                _isAppLocked.value = true
            }
        }
        refreshSecurityState()
    }

    fun markSplashSeen() {
        AppPrefs.setHasSeenSplash(getApplication(), true)
        _hasSeenSplash.value = true
    }

    fun markWelcomeSeen() {
        AppPrefs.setHasSeenWelcome(getApplication(), true)
        _hasSeenWelcome.value = true
    }

    fun acceptDisclaimer() {
        AppPrefs.setHasAcceptedDisclaimer(getApplication(), true)
        _hasAcceptedDisclaimer.value = true
    }

    fun refreshBackupMeta() {
        val app = getApplication<Application>()
        _lastBackupTimeMillis.value = AppPrefs.getLastBackupTimeMillis(app)
        _lastBackupType.value = AppPrefs.getLastBackupType(app)
    }

    fun setBackupEmail(email: String) {
        AppPrefs.setBackupEmail(getApplication(), email)
        _backupEmail.value = AppPrefs.getBackupEmail(getApplication())
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        AppPrefs.setAutoBackupEnabled(app, enabled)
        BackupWorker.schedulePeriodicBackup(app, enabled)
        _autoBackupEnabled.value = enabled
    }

    fun triggerDailyAlertsIfNeeded() {
        val app = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (AppPrefs.getLastAlertNotifiedDate(app) == todayKey) return

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val alertDays = _expiryAlertDays.value.toLong()
            val alertWindowEnd = now + alertDays * 86_400_000L

            val allProds = repository.allProducts.first()
            val allBatches = repository.allBatches.first()
            val allCusts = repository.allCustomers.first()
            val allTxs = repository.allTransactions.first()

            val activeExpiringBatchProds = allBatches
                .filter { it.remainingQty > 0 && it.expiryDate != null && it.expiryDate <= alertWindowEnd }
                .map { it.productId }
                .toSet()
            val expiringProdIds = allProds
                .filter { it.quantity > 0 && it.expiryDate != null && it.expiryDate <= alertWindowEnd }
                .map { it.id }
                .toSet() + activeExpiringBatchProds

            val cfg = _classificationConfig.value
            val dueSoonCount = allCusts.count { c ->
                AccountingAnalytics.assessCustomer(c, allTxs, cfg).isDueSoon
            }

            if (expiringProdIds.isNotEmpty() || dueSoonCount > 0) {
                val isEn = _language.value == "en"
                val title = if (isEn) "Tajer Lite Daily Alerts" else "تنبيهات تاجر لايت اليومية"
                val parts = buildList {
                    if (expiringProdIds.isNotEmpty()) {
                        add(
                            if (isEn) "${expiringProdIds.size} item(s) expiring within $alertDays days"
                            else "${expiringProdIds.size} صنف قارب على الانتهاء خلال $alertDays يوم"
                        )
                    }
                    if (dueSoonCount > 0) {
                        add(
                            if (isEn) "$dueSoonCount customer(s) due within 2-3 days"
                            else "$dueSoonCount عميل مستحق السداد خلال 2-3 أيام"
                        )
                    }
                }
                NotificationHelper.showNotification(app, 1003, title, parts.joinToString(" • "))
            }
            AppPrefs.setLastAlertNotifiedDate(app, todayKey)
        }
    }

    fun setExpiryAlertDays(days: Int) {
        val clamped = days.coerceIn(1, 365)
        AppPrefs.setExpiryAlertDays(getApplication(), clamped)
        _expiryAlertDays.value = clamped
    }

    fun updateStoreProfile(
        name: String,
        userName: String,
        phone: String,
        secondaryPhone: String,
        email: String,
        address: String,
        currency: String,
        taxRate: Double
    ) {
        val app = getApplication<Application>()
        AppPrefs.setStoreName(app, name)
        AppPrefs.setUserName(app, userName)
        AppPrefs.setStorePhone(app, phone)
        AppPrefs.setSecondaryPhone(app, secondaryPhone)
        AppPrefs.setStoreEmail(app, email)
        AppPrefs.setStoreAddress(app, address)
        AppPrefs.setCurrency(app, currency)
        AppPrefs.setDefaultTaxRate(app, taxRate)

        _storeName.value = AppPrefs.getStoreName(app)
        _userName.value = AppPrefs.getUserName(app)
        _storePhone.value = AppPrefs.getStorePhone(app)
        _secondaryPhone.value = AppPrefs.getSecondaryPhone(app)
        _storeEmail.value = AppPrefs.getStoreEmail(app)
        _storeAddress.value = AppPrefs.getStoreAddress(app)
        _currency.value = AppPrefs.getCurrency(app)
        _defaultTaxRate.value = AppPrefs.getDefaultTaxRate(app)
    }

    fun setTaxEnabled(enabled: Boolean) {
        AppPrefs.setTaxEnabled(getApplication(), enabled)
        _taxEnabled.value = enabled
        if (!enabled) {
            AppPrefs.setDefaultTaxRate(getApplication(), 0.0)
            _defaultTaxRate.value = 0.0
        }
    }

    fun setDefaultTaxRate(rate: Double) {
        AppPrefs.setDefaultTaxRate(getApplication(), rate)
        _defaultTaxRate.value = AppPrefs.getDefaultTaxRate(getApplication())
    }

    fun setLanguage(lang: String) {
        AppPrefs.setLanguage(getApplication(), lang)
        _language.value = AppPrefs.getLanguage(getApplication())
    }

    fun setFontFamily(font: String) {
        AppPrefs.setFontFamily(getApplication(), font)
        _fontFamily.value = font
    }

    fun setThemeMode(mode: String) {
        AppPrefs.setThemeMode(getApplication(), mode)
        _themeMode.value = mode
    }

    fun setAccentPalette(palette: String) {
        AppPrefs.setAccentPalette(getApplication(), palette)
        _accentPalette.value = palette
    }

    fun setAlertBelowCost(enabled: Boolean) {
        AppPrefs.setAlertBelowCostEnabled(getApplication(), enabled)
        _alertBelowCost.value = enabled
    }

    fun setAlertInsufficientStock(enabled: Boolean) {
        AppPrefs.setAlertInsufficientStockEnabled(getApplication(), enabled)
        _alertInsufficientStock.value = enabled
    }

    fun setAlertCreditLimit(enabled: Boolean) {
        AppPrefs.setAlertCreditLimitEnabled(getApplication(), enabled)
        _alertCreditLimit.value = enabled
    }

    fun setPdfColorTheme(theme: String) {
        AppPrefs.setPdfColorTheme(getApplication(), theme)
        _pdfColorTheme.value = theme
    }

    fun setPdfStyle(style: String) {
        AppPrefs.setPdfStyle(getApplication(), style)
        _pdfStyle.value = style
    }

    fun setValuationMethod(method: String) {
        AppPrefs.setValuationMethod(getApplication(), method)
        _valuationMethod.value = AppPrefs.getValuationMethod(getApplication())
    }

    fun setEnforceSystemPrice(enabled: Boolean) {
        AppPrefs.setEnforceSystemPrice(getApplication(), enabled)
        _enforceSystemPrice.value = enabled
    }

    fun setEnforceMinProfitMargin(enabled: Boolean) {
        AppPrefs.setEnforceMinProfitMargin(getApplication(), enabled)
        _enforceMinProfitMargin.value = enabled
    }

    fun setMinProfitMarginPercent(percent: Double) {
        AppPrefs.setMinProfitMarginPercent(getApplication(), percent)
        _minProfitMarginPercent.value = AppPrefs.getMinProfitMarginPercent(getApplication())
    }

    fun setClassificationConfig(config: ClassificationConfig) {
        AppPrefs.setClassificationConfig(getApplication(), config)
        _classificationConfig.value = AppPrefs.getClassificationConfig(getApplication())
    }

    fun toggleHomeTileVisibility(tileId: String) {
        val current = _hiddenHomeTiles.value.toMutableSet()
        if (tileId in current) current.remove(tileId) else current.add(tileId)
        AppPrefs.setHiddenHomeTiles(getApplication(), current)
        _hiddenHomeTiles.value = current
    }

    fun showAllHomeTiles() {
        AppPrefs.setHiddenHomeTiles(getApplication(), emptySet())
        _hiddenHomeTiles.value = emptySet()
    }

    fun toggleBottomNavTab(route: String) {
        if (route == "dashboard") return
        val current = _bottomNavTabs.value.toMutableList()
        if (route in current) {
            current.remove(route)
        } else if (current.size < 4) {
            current.add(route)
        }
        AppPrefs.setBottomNavTabs(getApplication(), current)
        _bottomNavTabs.value = AppPrefs.getBottomNavTabs(getApplication())
    }

    fun refreshAllPrefs() {
        val app = getApplication<Application>()
        _expiryAlertDays.value = AppPrefs.getExpiryAlertDays(app)
        _storeName.value = AppPrefs.getStoreName(app)
        _userName.value = AppPrefs.getUserName(app)
        _storePhone.value = AppPrefs.getStorePhone(app)
        _secondaryPhone.value = AppPrefs.getSecondaryPhone(app)
        _storeEmail.value = AppPrefs.getStoreEmail(app)
        _storeAddress.value = AppPrefs.getStoreAddress(app)
        _currency.value = AppPrefs.getCurrency(app)
        _taxEnabled.value = AppPrefs.isTaxEnabled(app)
        _defaultTaxRate.value = AppPrefs.getDefaultTaxRate(app)
        _language.value = AppPrefs.getLanguage(app)
        _fontFamily.value = AppPrefs.getFontFamily(app)
        _themeMode.value = AppPrefs.getThemeMode(app)
        _accentPalette.value = AppPrefs.getAccentPalette(app)
        _alertBelowCost.value = AppPrefs.isAlertBelowCostEnabled(app)
        _alertInsufficientStock.value = AppPrefs.isAlertInsufficientStockEnabled(app)
        _alertCreditLimit.value = AppPrefs.isAlertCreditLimitEnabled(app)
        _pdfColorTheme.value = AppPrefs.getPdfColorTheme(app)
        _pdfStyle.value = AppPrefs.getPdfStyle(app)
        _hiddenHomeTiles.value = AppPrefs.getHiddenHomeTiles(app)
        _bottomNavTabs.value = AppPrefs.getBottomNavTabs(app)
        _valuationMethod.value = AppPrefs.getValuationMethod(app)
        _enforceSystemPrice.value = AppPrefs.isEnforceSystemPrice(app)
        _enforceMinProfitMargin.value = AppPrefs.isEnforceMinProfitMargin(app)
        _minProfitMarginPercent.value = AppPrefs.getMinProfitMarginPercent(app)
        _classificationConfig.value = AppPrefs.getClassificationConfig(app)
        _backupEmail.value = AppPrefs.getBackupEmail(app)
        _autoBackupEnabled.value = AppPrefs.isAutoBackupEnabled(app)
        refreshBackupMeta()
        refreshSecurityState()
    }

    fun resetSettingsOnly() {
        val app = getApplication<Application>()
        AppPrefs.resetPreferencesOnly(app)
        BackupWorker.schedulePeriodicBackup(app, false)
        refreshAllPrefs()
    }

    suspend fun clearSection(sectionKey: String): Boolean {
        return when (sectionKey) {
            "customers" -> {
                repository.clearCustomers()
                true
            }
            "suppliers" -> {
                repository.clearSuppliers()
                true
            }
            "inventory" -> {
                repository.clearInventoryAndBatches()
                true
            }
            "transactions" -> {
                repository.clearTransactionsAndJournals()
                true
            }
            "cards" -> {
                repository.clearCardsVault()
                true
            }
            "daily" -> {
                repository.clearDailyEntries()
                true
            }
            else -> false
        }
    }

    suspend fun resetFullApp() {
        val app = getApplication<Application>()
        repository.clearAllDatabaseData()
        AppPrefs.clearAllPreferences(app, keepOnboarding = true)
        BackupWorker.schedulePeriodicBackup(app, false)
        refreshAllPrefs()
    }

    // ==================== Core CPA Accounting Engine (BigDecimal) ====================

    suspend fun addCustomer(customer: Customer): String? {
        val isEn = _language.value == "en"
        val cleanName = customer.name.trim()
        val cleanPhone = customer.phone.trim()
        if (cleanName.isBlank()) {
            val msg = if (isEn) "Customer name is required." else "يرجى إدخال اسم العميل."
            _lastAccountingError.value = msg
            return msg
        }
        val existing = repository.findCustomer(cleanName, cleanPhone)
        if (existing != null) {
            val msg = if (isEn) {
                "Customer '$cleanName' with the same phone number already exists!"
            } else {
                "العميل ($cleanName) مسجل مسبقاً بنفس رقم الهاتف!"
            }
            _lastAccountingError.value = msg
            return msg
        }
        repository.insertCustomerWithOpeningEntry(
            customer = customer.copy(
                name = cleanName,
                phone = cleanPhone,
                balance = bd(customer.balance).toDouble(),
                creditLimit = bd(customer.creditLimit).max(BigDecimal.ZERO).toDouble()
            ),
            currency = _currency.value,
            recordOpeningJournal = true
        )
        _lastAccountingError.value = null
        return null
    }

    suspend fun importCustomers(customersList: List<Customer>): ImportCustomersResult {
        var added = 0
        var skipped = 0
        for (raw in customersList) {
            val err = addCustomer(raw)
            if (err == null) {
                added++
            } else {
                skipped++
            }
        }
        _lastAccountingError.value = null
        return ImportCustomersResult(addedCount = added, skippedCount = skipped)
    }

    suspend fun repairOldBalances(): RepairBalancesResult {
        val customersList = repository.getAllCustomersOnce()
        val suppliersList = repository.getAllSuppliersOnce()
        val existingJournals = repository.getAllJournalEntriesOnce()
        val defaultCurr = _currency.value

        var repairedCustomers = 0
        var repairedSuppliers = 0
        var totalRepaired = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)

        for (customer in customersList) {
            val balBd = bd(customer.balance)
            if (balBd <= BigDecimal.ZERO) continue

            val openRef = "OPEN-CUST-${customer.id}"
            val acctName = "ذمم العملاء - ${customer.name}"
            val hasOpening = existingJournals.any {
                it.invoiceRef == openRef ||
                    (it.debitAccount == acctName && it.creditAccount == "رأس المال (3000)")
            }
            if (hasOpening) continue

            val ledgerNet = existingJournals.fold(BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)) { acc, je ->
                when {
                    je.debitAccount == acctName -> acc.add(bd(je.amount))
                    je.creditAccount == acctName -> acc.subtract(bd(je.amount))
                    else -> acc
                }
            }
            val missingBd = balBd.subtract(ledgerNet).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
            if (missingBd > BigDecimal.ZERO) {
                repository.insertJournalEntry(
                    JournalEntry(
                        transactionId = 0L,
                        invoiceRef = openRef,
                        debitAccount = acctName,
                        creditAccount = "رأس المال (3000)",
                        amount = missingBd.toDouble(),
                        date = customer.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        currency = defaultCurr,
                        note = "رصيد افتتاحي للعميل (1000 - إصلاح الرصيد): ${customer.name}"
                    )
                )
                repairedCustomers++
                totalRepaired = totalRepaired.add(missingBd)
            }
        }

        for (supplier in suppliersList) {
            val balBd = bd(supplier.balance)
            if (balBd <= BigDecimal.ZERO) continue

            val openRef = "OPEN-SUP-${supplier.id}"
            val acctName = "ذمم الموردين - ${supplier.name}"
            val hasOpening = existingJournals.any {
                it.invoiceRef == openRef ||
                    (it.creditAccount == acctName && it.debitAccount == "رأس المال (3000)")
            }
            if (hasOpening) continue

            val ledgerNet = existingJournals.fold(BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)) { acc, je ->
                when {
                    je.creditAccount == acctName -> acc.add(bd(je.amount))
                    je.debitAccount == acctName -> acc.subtract(bd(je.amount))
                    else -> acc
                }
            }
            val missingBd = balBd.subtract(ledgerNet).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
            if (missingBd > BigDecimal.ZERO) {
                repository.insertJournalEntry(
                    JournalEntry(
                        transactionId = 0L,
                        invoiceRef = openRef,
                        debitAccount = "رأس المال (3000)",
                        creditAccount = acctName,
                        amount = missingBd.toDouble(),
                        date = supplier.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        currency = defaultCurr,
                        note = "رصيد افتتاحي للمورد (2000 - إصلاح الرصيد): ${supplier.name}"
                    )
                )
                repairedSuppliers++
                totalRepaired = totalRepaired.add(missingBd)
            }
        }

        return RepairBalancesResult(
            repairedCustomers = repairedCustomers,
            repairedSuppliers = repairedSuppliers,
            totalAmountRepaired = totalRepaired
        )
    }

    suspend fun addCustomerAndGetId(customer: Customer): Long {
        val cleanName = customer.name.trim()
        val cleanPhone = customer.phone.trim()
        val existing = repository.findCustomer(cleanName, cleanPhone)
        if (existing != null) return existing.id
        return repository.insertCustomerWithOpeningEntry(
            customer = customer.copy(
                name = cleanName,
                phone = cleanPhone,
                balance = bd(customer.balance).toDouble(),
                creditLimit = bd(customer.creditLimit).max(BigDecimal.ZERO).toDouble()
            ),
            currency = _currency.value,
            recordOpeningJournal = true
        )
    }

    fun updateCustomer(customer: Customer) = viewModelScope.launch { repository.updateCustomer(customer) }
    fun updateCustomerManualTier(customerId: Long, manualTier: String?) = viewModelScope.launch {
        repository.updateCustomerManualTier(customerId, manualTier)
    }
    fun deleteCustomer(customer: Customer) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.deleteCustomer(customer)
    }

    fun addSupplier(supplier: Supplier) = viewModelScope.launch {
        repository.insertSupplierWithOpeningEntry(
            supplier = supplier.copy(balance = bd(supplier.balance).toDouble()),
            currency = _currency.value,
            recordOpeningJournal = true
        )
    }

    suspend fun importSuppliers(suppliersList: List<Supplier>): ImportCustomersResult {
        var added = 0
        var skipped = 0
        for (raw in suppliersList) {
            val cleanName = raw.name.trim()
            val cleanPhone = raw.phone.trim()
            if (cleanName.isBlank()) {
                skipped++
                continue
            }
            val existing = if (cleanPhone.isNotBlank()) {
                repository.findSupplier(cleanName, cleanPhone)
                    ?: repository.findSupplierByName(cleanName)?.takeIf { it.phone.isBlank() }
            } else {
                repository.findSupplierByName(cleanName)
            }
            if (existing != null) {
                skipped++
                continue
            }
            repository.insertSupplierWithOpeningEntry(
                supplier = raw.copy(
                    name = cleanName,
                    phone = cleanPhone,
                    balance = bd(raw.balance).toDouble()
                ),
                currency = _currency.value,
                recordOpeningJournal = true
            )
            added++
        }
        _lastAccountingError.value = null
        return ImportCustomersResult(addedCount = added, skippedCount = skipped)
    }

    suspend fun addSupplierAndGetId(supplier: Supplier): Long =
        repository.insertSupplierWithOpeningEntry(
            supplier = supplier.copy(balance = bd(supplier.balance).toDouble()),
            currency = _currency.value,
            recordOpeningJournal = true
        )

    fun updateSupplier(supplier: Supplier) = viewModelScope.launch { repository.updateSupplier(supplier) }
    fun deleteSupplier(supplier: Supplier) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.deleteSupplier(supplier)
    }

    fun addProduct(product: Product) = viewModelScope.launch {
        repository.insertProductWithOpeningEntry(
            product = product.copy(
                costPrice = bd(product.costPrice).max(BigDecimal.ZERO).toDouble(),
                price = bd(product.price).max(BigDecimal.ZERO).toDouble(),
                wholesalePrice = bd(product.wholesalePrice).max(BigDecimal.ZERO).toDouble(),
                specialPrice = bd(product.specialPrice).max(BigDecimal.ZERO).toDouble()
            ),
            currency = _currency.value,
            recordOpeningJournal = true
        )
    }

    suspend fun importProducts(productsList: List<Product>): ImportCustomersResult {
        var added = 0
        var skipped = 0
        for (raw in productsList) {
            val cleanName = raw.name.trim()
            val cleanBarcode = raw.barcode.trim()
            if (cleanName.isBlank()) {
                skipped++
                continue
            }
            val existing = cleanBarcode.takeIf { it.isNotBlank() }?.let { repository.findProductByBarcode(it) }
                ?: repository.findProductByName(cleanName)
            if (existing != null) {
                skipped++
                continue
            }
            repository.insertProductWithOpeningEntry(
                product = raw.copy(
                    name = cleanName,
                    barcode = cleanBarcode,
                    costPrice = bd(raw.costPrice).max(BigDecimal.ZERO).toDouble(),
                    price = bd(raw.price).max(BigDecimal.ZERO).toDouble(),
                    wholesalePrice = bd(raw.wholesalePrice).max(BigDecimal.ZERO).toDouble(),
                    specialPrice = bd(raw.specialPrice).max(BigDecimal.ZERO).toDouble(),
                    quantity = raw.quantity.coerceAtLeast(0),
                    minQuantity = raw.minQuantity.coerceAtLeast(0),
                    carQuantity = raw.carQuantity.coerceAtLeast(0)
                ),
                currency = _currency.value,
                recordOpeningJournal = true
            )
            added++
        }
        _lastAccountingError.value = null
        return ImportCustomersResult(addedCount = added, skippedCount = skipped)
    }

    suspend fun addProductAndGetId(product: Product): Long =
        repository.insertProductWithOpeningEntry(
            product = product.copy(
                costPrice = bd(product.costPrice).max(BigDecimal.ZERO).toDouble(),
                price = bd(product.price).max(BigDecimal.ZERO).toDouble(),
                wholesalePrice = bd(product.wholesalePrice).max(BigDecimal.ZERO).toDouble(),
                specialPrice = bd(product.specialPrice).max(BigDecimal.ZERO).toDouble()
            ),
            currency = _currency.value,
            recordOpeningJournal = true
        )

    fun updateProduct(product: Product) = viewModelScope.launch { repository.updateProduct(product) }
    fun deleteProduct(product: Product) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.deleteProduct(product)
    }

    suspend fun transferStockToCar(productId: Long, qty: Int, toCar: Boolean): AccountingActionResult {
        val isEn = _language.value == "en"
        if (qty <= 0) {
            return AccountingActionResult.Error(
                if (isEn) "Transfer quantity must be greater than zero." else "يجب أن تكون الكمية أكبر من صفر."
            )
        }
        val ok = repository.transferProductCarStock(productId, qty, toCar)
        return if (ok) {
            AccountingActionResult.Success(
                reference = "TRF-${System.currentTimeMillis()}",
                netTotal = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                message = if (isEn) "Stock transferred successfully." else "تم نقل الكمية بنجاح."
            )
        } else {
            AccountingActionResult.Error(
                if (isEn) "Insufficient stock available for transfer." else "الكمية المتاحة غير كافية للنقل."
            )
        }
    }

    suspend fun createInvoice(
        type: String,
        partyId: Long,
        partyName: String,
        lines: List<InvoiceLineInput>,
        discount: BigDecimal = BigDecimal.ZERO,
        taxPercent: BigDecimal = BigDecimal.ZERO,
        paymentMethod: String = "cash",
        paidNow: BigDecimal = BigDecimal.ZERO,
        paidNowChannel: String = "cash",
        date: Long = System.currentTimeMillis(),
        note: String = "",
        currency: String = _currency.value,
        valuationMethod: String = _valuationMethod.value
    ): AccountingActionResult {
        val isEn = _language.value == "en"
        val validLines = lines.filter { it.quantity > 0 && bd(it.unitPrice) >= BigDecimal.ZERO }
        if (validLines.isEmpty()) {
            val msg = if (isEn) "Invoice must contain at least one valid item." else "يجب إضافة صنف واحد على الأقل بكمية صحيحة."
            _lastAccountingError.value = msg
            return AccountingActionResult.Error(msg)
        }

        val subtotalBd = validLines.fold(BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)) { acc, line ->
            acc.add(bdQty(line.quantity).multiply(bd(line.unitPrice))).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        }
        val discountBd = discount.max(BigDecimal.ZERO).min(subtotalBd).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        val taxableBd = subtotalBd.subtract(discountBd).max(BigDecimal.ZERO)
        val taxRateFactor = taxPercent.max(BigDecimal.ZERO).divide(BigDecimal("100"), RATE_SCALE, RoundingMode.HALF_UP)
        val taxBd = taxableBd.multiply(taxRateFactor).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        val netTotalBd = taxableBd.add(taxBd).setScale(MONEY_SCALE, RoundingMode.HALF_UP)

        val paidAppliedBd = if (paymentMethod == "credit" && partyId > 0L) {
            paidNow.max(BigDecimal.ZERO).min(netTotalBd).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        }
        val creditAddedBd = netTotalBd.subtract(paidAppliedBd).max(BigDecimal.ZERO)

        // CPA Credit Limit & Blocked Customer Control
        if (type == "sale" && paymentMethod == "credit" && partyId > 0L) {
            val allCusts = repository.allCustomers.first()
            val customer = allCusts.firstOrNull { it.id == partyId }
            if (customer != null) {
                val allTxs = repository.allTransactions.first()
                val assessment = AccountingAnalytics.assessCustomer(customer, allTxs, _classificationConfig.value)
                if (customer.manualTier == "blocked" || assessment.tier == CustomerTier.BLOCKED) {
                    val msg = if (isEn) {
                        "Credit sale blocked: Customer '${customer.name}' is credit-blocked."
                    } else {
                        "تم إيقاف البيع الآجل: العميل (${customer.name}) محظور ائتمانياً."
                    }
                    _lastAccountingError.value = msg
                    return AccountingActionResult.Error(msg)
                }
                val limitBd = bd(customer.creditLimit)
                if (limitBd > BigDecimal.ZERO) {
                    val projectedBalanceBd = bd(customer.balance).add(creditAddedBd)
                    if (projectedBalanceBd > limitBd) {
                        val msg = if (isEn) {
                            "Credit limit exceeded for '${customer.name}' ($projectedBalanceBd > $limitBd)."
                        } else {
                            "تجاوز السقف التأميني للعميل (${customer.name}): الرصيد المتوقع $projectedBalanceBd يتجاوز الحد $limitBd."
                        }
                        _lastAccountingError.value = msg
                        return AccountingActionResult.Error(msg)
                    }
                }
            }
        }

        val effectiveValuation = if (valuationMethod in listOf("WAC", "FIFO", "FEFO")) valuationMethod else "FIFO"
        val res = repository.processMultiItemInvoice(
            type = type,
            partyId = partyId,
            partyName = partyName,
            lines = validLines,
            discount = discountBd.toDouble(),
            taxPercent = taxPercent.max(BigDecimal.ZERO).toDouble(),
            paymentMethod = paymentMethod,
            paidNow = paidAppliedBd.toDouble(),
            paidNowChannel = paidNowChannel,
            date = date,
            note = note,
            currency = currency,
            valuationMethod = effectiveValuation,
            defaultPaymentTermDays = _classificationConfig.value.defaultPaymentTermDays
        )
        val savedRows = repository.getTransactionsByInvoiceRef(res.invoiceRef)
        val cogsTotalBd = savedRows.fold(BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)) { acc, tx ->
            acc.add(bd(tx.costAmount)).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        }
        _lastAccountingError.value = null
        return AccountingActionResult.Success(
            reference = res.invoiceRef,
            netTotal = bd(res.netTotal),
            cogsTotal = cogsTotalBd,
            invoiceResult = res,
            message = if (isEn) "Invoice ${res.invoiceRef} posted." else "تم ترحيل الفاتورة ${res.invoiceRef} والقيد المزدوج بنجاح."
        )
    }

    suspend fun recordPayment(
        partyId: Long,
        partyName: String,
        amount: BigDecimal,
        paymentMethod: String = "cash",
        invoiceRef: String = "",
        note: String = "",
        currency: String = _currency.value,
        date: Long = System.currentTimeMillis(),
        isSupplierPayment: Boolean = false
    ): AccountingActionResult {
        val isEn = _language.value == "en"
        val safeAmtBd = amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        if (safeAmtBd <= BigDecimal.ZERO) {
            val msg = if (isEn) "Payment amount must be greater than zero." else "يجب أن يكون مبلغ السند أكبر من صفر."
            _lastAccountingError.value = msg
            return AccountingActionResult.Error(msg)
        }
        val ref = invoiceRef.ifBlank {
            val prefix = if (isSupplierPayment) "PV" else "RV"
            "$prefix-${System.currentTimeMillis()}"
        }
        repository.processTransaction(
            Transaction(
                type = if (isSupplierPayment) "supplier_payment" else "payment",
                partyId = partyId,
                partyName = partyName.ifBlank { if (isSupplierPayment) "مورد" else "عميل" },
                amount = safeAmtBd.toDouble(),
                paymentMethod = paymentMethod,
                date = date,
                invoiceRef = ref,
                note = note,
                currency = currency
            )
        )
        _lastAccountingError.value = null
        return AccountingActionResult.Success(
            reference = ref,
            netTotal = safeAmtBd,
            message = if (isEn) "Payment $ref recorded." else "تم تسجيل السند $ref بنجاح."
        )
    }

    suspend fun recordExpense(
        expenseTitle: String,
        amount: BigDecimal,
        paymentMethod: String = "cash",
        note: String = "",
        currency: String = _currency.value,
        date: Long = System.currentTimeMillis(),
        invoiceRef: String = ""
    ): AccountingActionResult {
        val isEn = _language.value == "en"
        val safeAmtBd = amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        if (safeAmtBd <= BigDecimal.ZERO) {
            val msg = if (isEn) "Expense amount must be greater than zero." else "يجب أن يكون مبلغ المصروف أكبر من صفر."
            _lastAccountingError.value = msg
            return AccountingActionResult.Error(msg)
        }
        val ref = invoiceRef.ifBlank { "EXP-${System.currentTimeMillis()}" }
        repository.processTransaction(
            Transaction(
                type = "supplier_payment",
                partyId = 0L,
                partyName = expenseTitle.ifBlank { "مصروفات تشغيلية" },
                amount = safeAmtBd.toDouble(),
                paymentMethod = paymentMethod,
                date = date,
                invoiceRef = ref,
                note = note,
                currency = currency
            )
        )
        _lastAccountingError.value = null
        return AccountingActionResult.Success(
            reference = ref,
            netTotal = safeAmtBd,
            message = if (isEn) "Expense $ref posted." else "تم قيد المصروف $ref في الصندوق بنجاح."
        )
    }

    suspend fun reverseEntry(
        invoiceRef: String,
        reason: String = ""
    ): AccountingActionResult {
        val isEn = _language.value == "en"
        if (invoiceRef.isBlank()) {
            val msg = if (isEn) "Reference is required for reversal." else "يرجى تحديد مرجع الفاتورة لعكس القيد."
            _lastAccountingError.value = msg
            return AccountingActionResult.Error(msg)
        }
        val count = repository.reverseInvoiceWithContraEntries(invoiceRef, reason)
        if (count == 0) {
            val msg = if (isEn) "No journal entries found for reference $invoiceRef." else "لم يتم العثور على قيود للرقم المرجعي $invoiceRef."
            _lastAccountingError.value = msg
            return AccountingActionResult.Error(msg)
        }
        _lastAccountingError.value = null
        return AccountingActionResult.Success(
            reference = "REV-$invoiceRef",
            netTotal = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
            message = if (isEn) "Contra reversal posted for $invoiceRef." else "تم إنشاء قيد عكسي كامل وإلغاء أثر $invoiceRef بنجاح."
        )
    }

    fun reverseEntry(transaction: Transaction, reason: String = "") = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        if (transaction.invoiceRef.isNotBlank()) {
            repository.reverseInvoiceWithContraEntries(transaction.invoiceRef, reason)
        } else {
            repository.reverseAndDeleteTransaction(transaction)
        }
    }

    fun computeTrialBalanceBigDecimal(entries: List<JournalEntry>): TrialBalanceBigDecimalSummary {
        val zero = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        val debitsMap = linkedMapOf<String, BigDecimal>()
        val creditsMap = linkedMapOf<String, BigDecimal>()
        val accounts = linkedSetOf<String>()

        entries.forEach { je ->
            val amtBd = bd(je.amount).max(BigDecimal.ZERO)
            if (amtBd > BigDecimal.ZERO) {
                accounts.add(je.debitAccount)
                accounts.add(je.creditAccount)
                debitsMap[je.debitAccount] = (debitsMap[je.debitAccount] ?: zero).add(amtBd)
                creditsMap[je.creditAccount] = (creditsMap[je.creditAccount] ?: zero).add(amtBd)
            }
        }

        val rows = accounts.sorted().map { acct ->
            TrialBalanceBigDecimalRow(
                accountName = acct,
                totalDebit = (debitsMap[acct] ?: zero).setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                totalCredit = (creditsMap[acct] ?: zero).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
            )
        }
        val totalDr = rows.fold(zero) { acc, r -> acc.add(r.totalDebit) }.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        val totalCr = rows.fold(zero) { acc, r -> acc.add(r.totalCredit) }.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        val diff = totalDr.subtract(totalCr).abs().setScale(MONEY_SCALE, RoundingMode.HALF_UP)

        return TrialBalanceBigDecimalSummary(
            rows = rows,
            totalDebits = totalDr,
            totalCredits = totalCr,
            difference = diff,
            isBalanced = diff.compareTo(zero) == 0
        )
    }

    suspend fun getTrialBalance(): TrialBalanceBigDecimalSummary {
        val allEntries = repository.getAllJournalEntriesOnce()
        return computeTrialBalanceBigDecimal(allEntries)
    }

    // ==================== Cards Vault, Daily Entries & Invoice Submissions ====================

    fun addCardItem(card: CardItem) = viewModelScope.launch { repository.insertCard(card) }
    fun updateCardItem(card: CardItem) = viewModelScope.launch {
        repository.updateCard(card.copy(updatedAt = System.currentTimeMillis()))
    }
    fun deleteCardItem(card: CardItem) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.deleteCard(card)
    }

    suspend fun submitCardOperation(
        type: String,
        cardId: Long,
        quantity: Int,
        unitAmount: Double = 0.0,
        paymentMethod: String = "cash",
        partyId: Long = 0L,
        partyName: String = "",
        note: String = "",
        currency: String = _currency.value,
        date: Long = System.currentTimeMillis()
    ): CardTransaction? = repository.processCardOperation(
        type = type,
        cardId = cardId,
        quantity = quantity,
        unitAmount = unitAmount,
        paymentMethod = paymentMethod,
        partyId = partyId,
        partyName = partyName,
        note = note,
        currency = currency,
        date = date
    )

    fun reverseAndDeleteCardTransaction(tx: CardTransaction) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.reverseAndDeleteCardTransaction(tx)
    }

    fun addDailyEntry(entry: DailyEntry) = viewModelScope.launch { repository.insertDailyEntry(entry) }
    fun deleteDailyEntry(entry: DailyEntry) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.deleteDailyEntry(entry)
    }

    fun getPartyTransactions(partyId: Long): Flow<List<Transaction>> =
        repository.getTransactionsByParty(partyId)

    fun getCustomerTransactions(customerId: Long): Flow<List<Transaction>> =
        repository.getCustomerTransactions(customerId)

    fun getSupplierTransactions(supplierId: Long): Flow<List<Transaction>> =
        repository.getSupplierTransactions(supplierId)

    suspend fun getTransactionsByInvoiceRef(invoiceRef: String): List<Transaction> =
        repository.getTransactionsByInvoiceRef(invoiceRef)

    fun processTransaction(transaction: Transaction, newExpiryDate: Long? = null) = viewModelScope.launch {
        repository.processTransaction(
            transaction = transaction,
            newExpiryDate = newExpiryDate,
            valuationMethod = _valuationMethod.value
        )
    }

    fun reverseAndDeleteTransaction(transaction: Transaction) = viewModelScope.launch {
        if (!hasPermission(AppPermissionKey.CAN_DELETE)) return@launch
        repository.reverseAndDeleteTransaction(transaction)
    }

    suspend fun submitMultiItemInvoice(
        type: String,
        partyId: Long,
        partyName: String,
        lines: List<InvoiceLineInput>,
        discount: Double,
        taxPercent: Double,
        paymentMethod: String,
        paidNow: Double,
        paidNowChannel: String,
        date: Long,
        note: String,
        currency: String = _currency.value,
        overrideInvoiceRef: String? = null
    ): InvoiceSubmitResult {
        val subtotalBd = lines.fold(BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)) { acc, line ->
            acc.add(bdQty(line.quantity).multiply(bd(line.unitPrice))).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        }
        val discountBd = bd(discount).max(BigDecimal.ZERO).min(subtotalBd)
        val paidNowBd = bd(paidNow).max(BigDecimal.ZERO)

        return repository.processMultiItemInvoice(
            type = type,
            partyId = partyId,
            partyName = partyName,
            lines = lines,
            discount = discountBd.toDouble(),
            taxPercent = taxPercent,
            paymentMethod = paymentMethod,
            paidNow = paidNowBd.toDouble(),
            paidNowChannel = paidNowChannel,
            date = date,
            note = note,
            currency = currency,
            valuationMethod = _valuationMethod.value,
            defaultPaymentTermDays = _classificationConfig.value.defaultPaymentTermDays,
            overrideInvoiceRef = overrideInvoiceRef
        )
    }

    suspend fun editMultiItemInvoice(
        existingInvoiceRef: String,
        type: String,
        partyId: Long,
        partyName: String,
        lines: List<InvoiceLineInput>,
        discount: Double,
        taxPercent: Double,
        paymentMethod: String,
        paidNow: Double,
        paidNowChannel: String,
        date: Long,
        note: String,
        currency: String = _currency.value
    ): InvoiceSubmitResult = submitMultiItemInvoice(
        type = type,
        partyId = partyId,
        partyName = partyName,
        lines = lines,
        discount = discount,
        taxPercent = taxPercent,
        paymentMethod = paymentMethod,
        paidNow = paidNow,
        paidNowChannel = paidNowChannel,
        date = date,
        note = note,
        currency = currency,
        overrideInvoiceRef = existingInvoiceRef
    )

    suspend fun backupNowToDrive(accessToken: String? = null): DriveBackupResult {
        val res = BackupWorker.uploadJsonBackupToDriveNow(getApplication(), accessToken)
        refreshBackupMeta()
        return res
    }

    suspend fun restoreFromDrive(accessToken: String? = null): DriveBackupResult {
        val res = BackupWorker.restoreLatestFromDrive(getApplication(), accessToken)
        refreshBackupMeta()
        return res
    }

    suspend fun saveJsonBackupToUri(uri: Uri): Boolean {
        val ok = BackupWorker.writeJsonBackupToUri(getApplication(), uri)
        refreshBackupMeta()
        return ok
    }

    suspend fun exportJsonFile(): File? {
        val file = BackupWorker.exportLocalJsonBackupFile(getApplication())
        refreshBackupMeta()
        return file
    }

    suspend fun exportEncryptedJsonFile(): File? {
        val file = BackupWorker.exportEncryptedJsonBackupFile(getApplication())
        refreshBackupMeta()
        return file
    }

    suspend fun restoreFromUri(uri: Uri): Boolean {
        val ok = BackupWorker.restoreFromLocalUri(getApplication(), uri)
        refreshBackupMeta()
        return ok
    }
}
