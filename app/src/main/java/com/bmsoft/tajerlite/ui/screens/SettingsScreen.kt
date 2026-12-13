package com.bmsoft.tajerlite.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.AccountingAnalytics
import com.bmsoft.tajerlite.data.ClassificationConfig
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.components.SUPPORTED_CURRENCIES
import com.bmsoft.tajerlite.ui.components.SectionHeader
import com.bmsoft.tajerlite.ui.theme.APP_COLOR_PALETTES
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.BackupWorker
import com.bmsoft.tajerlite.utils.ExcelHelper
import com.bmsoft.tajerlite.utils.LicenseManager
import com.bmsoft.tajerlite.utils.NotificationHelper
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.bmsoft.tajerlite.utils.PDF_COLOR_THEMES
import com.bmsoft.tajerlite.utils.ShareHelper
import com.bmsoft.tajerlite.utils.SubscriptionMode
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onOpenBackup: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenDisclaimer: () -> Unit = {},
    onOpenActivation: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish

    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val lowStock by vm.lowStockProducts.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val journalEntries by vm.journalEntries.collectAsStateWithLifecycle()
    val expiryAlertDays by vm.expiryAlertDays.collectAsStateWithLifecycle()

    val savedStoreName by vm.storeName.collectAsStateWithLifecycle()
    val savedUserName by vm.userName.collectAsStateWithLifecycle()
    val savedStorePhone by vm.storePhone.collectAsStateWithLifecycle()
    val savedSecondaryPhone by vm.secondaryPhone.collectAsStateWithLifecycle()
    val savedStoreEmail by vm.storeEmail.collectAsStateWithLifecycle()
    val savedStoreAddress by vm.storeAddress.collectAsStateWithLifecycle()
    val savedCurrency by vm.currency.collectAsStateWithLifecycle()
    val savedBackupEmail by vm.backupEmail.collectAsStateWithLifecycle()
    val taxEnabled by vm.taxEnabled.collectAsStateWithLifecycle()
    val savedTaxRate by vm.defaultTaxRate.collectAsStateWithLifecycle()

    val language by vm.language.collectAsStateWithLifecycle()
    val fontFamily by vm.fontFamily.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val accentPalette by vm.accentPalette.collectAsStateWithLifecycle()
    val pdfColorTheme by vm.pdfColorTheme.collectAsStateWithLifecycle()
    val pdfStyle by vm.pdfStyle.collectAsStateWithLifecycle()
    val hiddenHomeTiles by vm.hiddenHomeTiles.collectAsStateWithLifecycle()
    val bottomNavTabs by vm.bottomNavTabs.collectAsStateWithLifecycle()

    val valuationMethod by vm.valuationMethod.collectAsStateWithLifecycle()
    val enforceSystemPrice by vm.enforceSystemPrice.collectAsStateWithLifecycle()
    val enforceMinProfitMargin by vm.enforceMinProfitMargin.collectAsStateWithLifecycle()
    val savedMinMarginPct by vm.minProfitMarginPercent.collectAsStateWithLifecycle()
    val alertBelowCost by vm.alertBelowCost.collectAsStateWithLifecycle()
    val alertInsufficientStock by vm.alertInsufficientStock.collectAsStateWithLifecycle()
    val alertCreditLimit by vm.alertCreditLimit.collectAsStateWithLifecycle()
    val savedClassConfig by vm.classificationConfig.collectAsStateWithLifecycle()

    val lastBackupTime by vm.lastBackupTimeMillis.collectAsStateWithLifecycle()
    val lastBackupType by vm.lastBackupType.collectAsStateWithLifecycle()
    val connectedDriveEmail = remember(lastBackupTime) { BackupWorker.getConnectedDriveEmail(context) }

    val scrollState = rememberScrollState()

    var storeNameInput by remember(savedStoreName) { mutableStateOf(savedStoreName) }
    var userNameInput by remember(savedUserName) { mutableStateOf(savedUserName) }
    var storePhoneInput by remember(savedStorePhone) { mutableStateOf(savedStorePhone) }
    var secondaryPhoneInput by remember(savedSecondaryPhone) { mutableStateOf(savedSecondaryPhone) }
    var storeEmailInput by remember(savedStoreEmail) { mutableStateOf(savedStoreEmail) }
    var storeAddressInput by remember(savedStoreAddress) { mutableStateOf(savedStoreAddress) }
    var currencyInput by remember(savedCurrency) { mutableStateOf(savedCurrency) }
    var taxRateInput by remember(savedTaxRate) { mutableStateOf(if (savedTaxRate > 0) savedTaxRate.toString() else "15") }

    var minMarginInput by remember(savedMinMarginPct) { mutableStateOf(savedMinMarginPct.toInt().toString()) }
    var goldenMinInput by remember(savedClassConfig) { mutableStateOf(savedClassConfig.goldenMinPurchases.toInt().toString()) }
    var termDaysInput by remember(savedClassConfig) { mutableStateOf(savedClassConfig.defaultPaymentTermDays.toString()) }
    var graceDaysInput by remember(savedClassConfig) { mutableStateOf(savedClassConfig.overdueGraceDays.toString()) }
    var inactiveDaysInput by remember(savedClassConfig) { mutableStateOf(savedClassConfig.inactiveDaysThreshold.toString()) }

    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    // Reset & Section Clear Dialog State
    var showResetSettingsConfirm by remember { mutableStateOf(false) }
    var showClearSectionPicker by remember { mutableStateOf(false) }
    var selectedSectionToClear by remember { mutableStateOf<String?>(null) }
    var showFullResetConfirm by remember { mutableStateOf(false) }

    fun sendStockAlertNotification() {
        val now = System.currentTimeMillis()
        val expiring = products.count {
            it.expiryDate != null && ((it.expiryDate - now) / 86_400_000L) <= expiryAlertDays.toLong()
        }
        val msg = if (isEn) {
            "Low stock: ${lowStock.size} • Expiring within $expiryAlertDays d: $expiring"
        } else {
            "أصناف منخفضة المخزون: ${lowStock.size} • أصناف تنتهي خلال $expiryAlertDays يوم: $expiring"
        }
        NotificationHelper.showNotification(
            context,
            1002,
            if (isEn) "Stock & Expiry Alert" else "تقرير حالة المخزون والصلاحية",
            msg
        )
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) sendStockAlertNotification()
        else Toast.makeText(
            context,
            if (isEn) "Please allow notifications to receive alerts" else "يرجى السماح بالإشعارات لاستلام التنبيهات",
            Toast.LENGTH_SHORT
        ).show()
    }

    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            scope.launch {
                val ok = vm.saveJsonBackupToUri(it)
                Toast.makeText(
                    context,
                    if (ok) {
                        if (isEn) "JSON backup saved successfully!" else "تم حفظ النسخة الاحتياطية JSON بنجاح!"
                    } else {
                        if (isEn) "Failed to save JSON backup" else "تعذر حفظ النسخة الاحتياطية JSON"
                    },
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val restoreJsonBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                val ok = vm.restoreFromUri(it)
                Toast.makeText(
                    context,
                    if (ok) {
                        if (isEn) "Backup restored successfully!" else "تمت استعادة النسخة الاحتياطية بنجاح!"
                    } else {
                        if (isEn) "Invalid or corrupted backup file" else "ملف النسخة الاحتياطية غير صالح"
                    },
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importCustomersLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val imported = withContext(Dispatchers.IO) { ExcelHelper.importCustomers(context, it) }
                    val res = vm.importCustomers(imported)
                    val msg = if (isEn) {
                        "Imported ${res.addedCount} customers (${res.skippedCount} duplicates skipped)"
                    } else {
                        "تم استيراد ${res.addedCount} عميل جديد (تخطي ${res.skippedCount} مكرر)"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(context, if (isEn) "Failed to read customers Excel" else "تعذر قراءة ملف Excel للعملاء", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importSuppliersLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val imported = withContext(Dispatchers.IO) { ExcelHelper.importSuppliers(context, it) }
                    val res = vm.importSuppliers(imported)
                    val msg = if (isEn) {
                        "Imported ${res.addedCount} suppliers (${res.skippedCount} duplicates skipped)"
                    } else {
                        "تم استيراد ${res.addedCount} مورد جديد (تخطي ${res.skippedCount} مكرر)"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(context, if (isEn) "Failed to read suppliers Excel" else "تعذر قراءة ملف Excel للموردين", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importProductsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val imported = withContext(Dispatchers.IO) { ExcelHelper.importProducts(context, it) }
                    val res = vm.importProducts(imported)
                    val msg = if (isEn) {
                        "Imported ${res.addedCount} items (${res.skippedCount} duplicates skipped)"
                    } else {
                        "تم استيراد ${res.addedCount} صنف جديد (تخطي ${res.skippedCount} مكرر)"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(context, if (isEn) "Failed to read products Excel" else "تعذر قراءة ملف Excel للأصناف", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val excelMimeTypes = arrayOf(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-excel"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProIcon(resId = R.drawable.ic_pro_settings, contentDescription = null, size = 28.dp)
                        Text(strings.settingsTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(14.dp)
                .verticalScroll(scrollState)
                .testTag("settings_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ==================== GENERAL SETTINGS SECTION ====================

            // 1. Store Identity & Contacts
            ExpandableSettingsCard(
                title = if (isEn) "Store Identity & Contacts" else "بيانات المتجر والعملة والتواصل",
                iconRes = R.drawable.ic_pro_store,
                subtitle = "$savedStoreName • $savedCurrency",
                initiallyExpanded = false
            ) {
                OutlinedTextField(
                    value = storeNameInput,
                    onValueChange = { storeNameInput = it },
                    label = { Text(if (isEn) "Store Name" else "اسم المتجر / النشاط التجاري") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = userNameInput,
                    onValueChange = { userNameInput = it },
                    label = { Text(if (isEn) "Owner / User Name" else "اسم المستخدم / التاجر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = storePhoneInput,
                        onValueChange = { storePhoneInput = it },
                        label = { Text(if (isEn) "Phone 1" else "رقم التواصل 1") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secondaryPhoneInput,
                        onValueChange = { secondaryPhoneInput = it },
                        label = { Text(if (isEn) "Phone 2" else "رقم إضافي") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = storeEmailInput,
                        onValueChange = { storeEmailInput = it },
                        label = { Text(if (isEn) "Email" else "البريد الإلكتروني") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = storeAddressInput,
                        onValueChange = { storeAddressInput = it },
                        label = { Text(if (isEn) "Address" else "العنوان") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(if (isEn) "Base Currency:" else "العملة الافتراضية:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SUPPORTED_CURRENCIES.forEach { curr ->
                        FilterChip(
                            selected = currencyInput == curr,
                            onClick = { currencyInput = curr },
                            label = { Text(curr) }
                        )
                    }
                }
                Button(
                    onClick = {
                        vm.updateStoreProfile(
                            name = storeNameInput,
                            userName = userNameInput,
                            phone = storePhoneInput,
                            secondaryPhone = secondaryPhoneInput,
                            email = storeEmailInput,
                            address = storeAddressInput,
                            currency = currencyInput,
                            taxRate = if (taxEnabled) (taxRateInput.toDoubleOrNull() ?: 0.0) else 0.0
                        )
                        Toast.makeText(context, if (isEn) "Store profile saved" else "تم حفظ بيانات المتجر والعملة", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_store_profile_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Save Store Identity" else "حفظ هوية المتجر", fontWeight = FontWeight.Bold)
                }
            }

            // 2. Appearance & Language (Dark Mode, Palette, Font, Language)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = if (isEn) "Appearance & Language" else "المظهر واللغة",
                        iconRes = R.drawable.ic_pro_settings,
                        subtitle = if (isEn) "Dark mode, theme color, font & language" else "الوضع الليلي، لون التطبيق، الخط واللغة"
                    )

                    Text(if (isEn) "App Language:" else "لغة التطبيق والتقارير:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ar" to "العربية (RTL)", "en" to "English (LTR)").forEach { (code, label) ->
                            FilterChip(
                                selected = language == code,
                                onClick = { vm.setLanguage(code) },
                                label = { Text(label, fontSize = 12.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("language_chip_$code")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isEn) "Dark Mode" else "الوضع الليلي", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(if (isEn) "Switch between light and dark interface" else "التبديل السريع بين الوضع النهاري والليلي", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = themeMode == "dark",
                            onCheckedChange = { vm.setThemeMode(if (it) "dark" else "light") },
                            modifier = Modifier.testTag("switch_dark_mode")
                        )
                    }

                    Text(if (isEn) "App Theme Color:" else "لون التطبيق:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        APP_COLOR_PALETTES.forEach { pal ->
                            FilterChip(
                                selected = accentPalette == pal.key,
                                onClick = { vm.setAccentPalette(pal.key) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(pal.primary)
                                    )
                                },
                                label = { Text(if (isEn) pal.labelEn else pal.labelAr, fontSize = 11.5.sp) },
                                modifier = Modifier.testTag("app_palette_${pal.key}")
                            )
                        }
                    }

                    Text(if (isEn) "Font Family:" else "نوع الخط:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "system" to if (isEn) "System" else "خط النظام",
                            "cairo" to "Cairo",
                            "tajawal" to "Tajawal",
                            "almarai" to "Almarai"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = fontFamily == key,
                                onClick = { vm.setFontFamily(key) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            // 3. Backup & Restore (JSON, Restore, Email Backup, Google Drive)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = if (isEn) "Backup & Restore" else "النسخ الاحتياطي والاستعادة",
                            iconRes = R.drawable.ic_pro_drive,
                            subtitle = if (lastBackupTime > 0L) {
                                val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
                                "${if (isEn) "Last:" else "آخر نسخة:"} ${fmt.format(Date(lastBackupTime))} ($lastBackupType)"
                            } else {
                                if (isEn) "Protect your ledger via JSON, Email & Drive" else "احفظ نسخة من بياناتك عبر الملف أو الإيميل أو Drive"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (connectedDriveEmail != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrandGreen.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(14.dp))
                                    Text(if (isEn) "Drive" else "متصل", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                                }
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                createJsonBackupLauncher.launch("tajer_lite_backup_$stamp.json")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_backup_json_button")
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEn) "JSON Backup" else "نسخ احتياطي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { restoreJsonBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_restore_json_button")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEn) "Restore" else "استعادة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = vm.exportEncryptedJsonFile()
                                    if (file != null) {
                                        val targetEmail = savedBackupEmail.ifBlank { storeEmailInput }
                                        ShareHelper.shareEncryptedBackupToEmail(context, file, targetEmail)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            if (isEn) "Failed to export encrypted backup" else "تعذر إنشاء النسخة المشفرة",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            border = BorderStroke(1.2.dp, BrandBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_email_backup_button")
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "Email Backup" else "نسخة عبر الإيميل",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = BrandBlue
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenBackup,
                            border = BorderStroke(1.2.dp, BrandGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_connect_drive_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (connectedDriveEmail != null) {
                                    if (isEn) "Drive Ready" else "Drive متصل"
                                } else {
                                    if (isEn) "Google Drive" else "Google Drive"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 4. Data Management (Excel) — Export & Import Customers, Suppliers, Products
            ExpandableSettingsCard(
                title = if (isEn) "Data Management (Excel)" else "إدارة البيانات (Excel)",
                iconRes = R.drawable.ic_pro_reports,
                subtitle = if (isEn) "Export & import Customers, Suppliers & Products" else "تصدير واستيراد العملاء والموردين والأصناف",
                initiallyExpanded = false
            ) {
                // Customers Excel
                Text(if (isEn) "Customers (${customers.size})" else "العملاء (${customers.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { ExcelHelper.exportCustomers(context, customers) }
                                    ShareHelper.shareExcel(context, file)
                                } catch (_: Exception) {
                                    Toast.makeText(context, if (isEn) "Export error" else "حدث خطأ أثناء التصدير", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_excel_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Export" else "تصدير", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { importCustomersLauncher.launch(excelMimeTypes) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("import_excel_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Import" else "استيراد", fontSize = 12.sp)
                    }
                }

                HorizontalDivider()

                // Suppliers Excel
                Text(if (isEn) "Suppliers (${suppliers.size})" else "الموردون (${suppliers.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { ExcelHelper.exportSuppliers(context, suppliers) }
                                    ShareHelper.shareExcel(context, file)
                                } catch (_: Exception) {
                                    Toast.makeText(context, if (isEn) "Export error" else "تعذر تصدير الموردين", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_suppliers_excel_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Export" else "تصدير", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { importSuppliersLauncher.launch(excelMimeTypes) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("import_suppliers_excel_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Import" else "استيراد", fontSize = 12.sp)
                    }
                }

                HorizontalDivider()

                // Products Excel
                Text(if (isEn) "Products (${products.size})" else "الأصناف والمخزون (${products.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { ExcelHelper.exportProducts(context, products) }
                                    ShareHelper.shareExcel(context, file)
                                } catch (_: Exception) {
                                    Toast.makeText(context, if (isEn) "Export error" else "تعذر تصدير المخزون", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_products_excel_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Export" else "تصدير", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { importProductsLauncher.launch(excelMimeTypes) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("import_products_excel_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Import" else "استيراد", fontSize = 12.sp)
                    }
                }

                HorizontalDivider()

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) { ExcelHelper.exportTransactions(context, transactions) }
                                ShareHelper.shareExcel(context, file)
                            } catch (_: Exception) {
                                Toast.makeText(context, if (isEn) "Export error" else "تعذر تصدير العمليات", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEn) "Export All Operations (Excel)" else "تصدير سجل العمليات الكامل (Excel)", fontSize = 12.sp)
                }
            }

            // 5. Interface Customization Card
            ExpandableSettingsCard(
                title = if (isEn) "Interface Customization" else "تخصيص الواجهة",
                iconRes = R.drawable.ic_pro_dashboard,
                subtitle = "${ALL_HOME_TILE_META.size - hiddenHomeTiles.size}/${ALL_HOME_TILE_META.size} ${if (isEn) "visible" else "ظاهرة"}",
                initiallyExpanded = false
            ) {
                Text(if (isEn) "Bottom Bar Tabs (max 4):" else "تبويبات الشريط السفلي (حد أقصى 4):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "products" to strings.navInventory,
                        "invoices" to strings.navInvoices,
                        "customers" to strings.navCustomers,
                        "reports" to strings.reportsTitle,
                        "settings" to strings.navSettings
                    ).forEach { (route, label) ->
                        FilterChip(
                            selected = route in bottomNavTabs,
                            onClick = { vm.toggleBottomNavTab(route) },
                            label = { Text(label, fontSize = 11.5.sp) },
                            modifier = Modifier.testTag("bottom_tab_toggle_$route")
                        )
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Dashboard Icons" else "أيقونات الشاشة الرئيسية", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    if (hiddenHomeTiles.isNotEmpty()) {
                        TextButton(onClick = { vm.showAllHomeTiles() }) {
                            Text(if (isEn) "Show All" else "إظهار الكل", fontSize = 11.5.sp)
                        }
                    }
                }
                ALL_HOME_TILE_META.forEach { (tileId, labels) ->
                    val (titleAr, titleEn) = labels
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) titleEn else titleAr, fontSize = 13.sp)
                        Switch(
                            checked = tileId !in hiddenHomeTiles,
                            onCheckedChange = { vm.toggleHomeTileVisibility(tileId) },
                            modifier = Modifier.testTag("home_tile_switch_$tileId")
                        )
                    }
                }
            }

            // 6. Flexible Reset Options Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = if (isEn) "Flexible Reset Options" else "خيارات إعادة الضبط المرنة",
                        iconRes = R.drawable.ic_pro_alert,
                        subtitle = if (isEn) "Reset preferences, clear a section or wipe app" else "إرجاع الإعدادات مع بقاء البيانات، مسح قسم محدد أو المسح الكامل"
                    )

                    OutlinedButton(
                        onClick = { showResetSettingsConfirm = true },
                        border = BorderStroke(1.dp, BrandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_settings_only_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Reset Settings Only (Keep Data)" else "إعادة ضبط الإعدادات فقط (مع بقاء البيانات)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue
                        )
                    }

                    OutlinedButton(
                        onClick = { showClearSectionPicker = true },
                        border = BorderStroke(1.dp, BrandGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_section_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = BrandGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Clear Specific Section Data" else "مسح بيانات قسم محدد",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Button(
                        onClick = { showFullResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_full_app_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Full App Reset (Wipe All)" else "مسح التطبيق بالكامل",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 7. User Guide & Legal Disclaimer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onOpenGuide, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.guideTitle, fontSize = 11.5.sp)
                    }
                    OutlinedButton(onClick = onOpenDisclaimer, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Disclaimer" else "إخلاء المسؤولية", fontSize = 11.5.sp)
                    }
                }
            }

            // ==================== ADVANCED - ACCOUNTANT SECTION (Collapsed by default) ====================

            ExpandableSettingsCard(
                title = if (isEn) "Advanced - Accountant" else "متقدم - للمحاسب",
                iconRes = R.drawable.ic_pro_reports,
                subtitle = if (isEn) "Costing ($valuationMethod), Tax, Guardrails, PDF & Lock" else "التقييم ($valuationMethod)، الضريبة، الضوابط، PDF، القفل وإصلاح الميزان",
                initiallyExpanded = false,
                headerModifier = Modifier.testTag("advanced_accountant_settings")
            ) {
                // Accounting Valuation & Tax
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isEn) "Enable Tax (VAT)" else "تفعيل الضريبة", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text(
                            if (isEn) "Apply default tax rate automatically to new invoices" else "تطبيق نسبة الضريبة تلقائياً على الفواتير الجديدة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = taxEnabled,
                        onCheckedChange = { enabled ->
                            vm.setTaxEnabled(enabled)
                            if (enabled && savedTaxRate <= 0.0) {
                                val rate = (taxRateInput.toDoubleOrNull() ?: 15.0).coerceIn(0.0, 50.0)
                                vm.setDefaultTaxRate(rate)
                            }
                        },
                        modifier = Modifier.testTag("switch_enable_tax")
                    )
                }

                AnimatedVisibility(visible = taxEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = taxRateInput,
                            onValueChange = { taxRateInput = it },
                            label = { Text(if (isEn) "Default Tax %" else "نسبة الضريبة الافتراضية %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_tax_rate_input")
                        )
                        Button(
                            onClick = {
                                val rate = (taxRateInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
                                vm.setTaxEnabled(true)
                                vm.setDefaultTaxRate(rate)
                                Toast.makeText(
                                    context,
                                    if (isEn) "Tax rate saved: $rate%" else "تم حفظ نسبة الضريبة: $rate%",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text(strings.saveLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider()

                Text(if (isEn) "Inventory Valuation Method:" else "طريقة تقييم المخزون (FIFO / WAC):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "WAC" to if (isEn) "WAC (Weighted)" else "WAC متوسط مرجح",
                        "FIFO" to if (isEn) "FIFO (First-In)" else "FIFO الوارد أولاً",
                        "FEFO" to "FEFO"
                    ).forEach { (method, label) ->
                        FilterChip(
                            selected = valuationMethod == method,
                            onClick = { vm.setValuationMethod(method) },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("valuation_$method")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isEn) "Enforce System Selling Price" else "إلزام سعر البيع بالنظام", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text(if (isEn) "Prevents manual price overrides in POS" else "يمنع تعديل سعر الصنف يدوياً أثناء الفاتورة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = enforceSystemPrice,
                        onCheckedChange = { vm.setEnforceSystemPrice(it) },
                        modifier = Modifier.testTag("switch_enforce_system_price")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isEn) "Minimum Profit Margin %" else "حد أدنى لهامش الربح %", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text(if (isEn) "Blocks sales below target margin" else "يمنع البيع بأقل من هامش الربح المحدد", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = enforceMinProfitMargin,
                        onCheckedChange = { vm.setEnforceMinProfitMargin(it) },
                        modifier = Modifier.testTag("switch_enforce_min_margin")
                    )
                }

                if (enforceMinProfitMargin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = minMarginInput,
                            onValueChange = { minMarginInput = it },
                            label = { Text(if (isEn) "Min Margin %" else "نسبة الحد الأدنى %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val pct = (minMarginInput.toDoubleOrNull() ?: 10.0).coerceIn(0.0, 500.0)
                                vm.setMinProfitMarginPercent(pct)
                                Toast.makeText(context, "تم حفظ نسبة هامش الربح: $pct%", Toast.LENGTH_SHORT).show()
                            }
                        ) { Text(strings.saveLabel) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Below-Cost Sale Alert" else "تنبيه البيع بأقل من التكلفة", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = alertBelowCost,
                        onCheckedChange = { vm.setAlertBelowCost(it) },
                        modifier = Modifier.testTag("switch_alert_below_cost")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Insufficient Stock Alert" else "تنبيه نقص المخزون", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = alertInsufficientStock,
                        onCheckedChange = { vm.setAlertInsufficientStock(it) },
                        modifier = Modifier.testTag("switch_alert_insufficient_stock")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Credit Limit Alert" else "تنبيه تجاوز السقف التأميني للعميل", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = alertCreditLimit,
                        onCheckedChange = { vm.setAlertCreditLimit(it) },
                        modifier = Modifier.testTag("switch_alert_credit_limit")
                    )
                }

                Text(
                    if (isEn) "Expiry alert window: $expiryAlertDays days" else "تنبيه قبل انتهاء الصلاحية بـ: $expiryAlertDays يوم",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 15, 30, 60, 90).forEach { days ->
                        FilterChip(
                            selected = expiryAlertDays == days,
                            onClick = { vm.setExpiryAlertDays(days) },
                            label = { Text("$days ${if (isEn) "d" else "يوم"}") }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) sendStockAlertNotification()
                            else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            sendStockAlertNotification()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold, contentColor = Color(0xFF0A2458))
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Check Stock & Expiry Alerts" else "فحص تنبيهات المخزون والصلاحية", fontWeight = FontWeight.Bold)
                }

                HorizontalDivider()

                // Classification Formula
                Text(if (isEn) "Customer Classification Formula:" else "معادلة تصنيف العملاء:", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goldenMinInput,
                        onValueChange = { goldenMinInput = it },
                        label = { Text(if (isEn) "Golden Min" else "حد الذهبي") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = termDaysInput,
                        onValueChange = { termDaysInput = it },
                        label = { Text(if (isEn) "Term (d)" else "السداد (يوم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = graceDaysInput,
                        onValueChange = { graceDaysInput = it },
                        label = { Text(if (isEn) "Grace (d)" else "السماح (يوم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = inactiveDaysInput,
                        onValueChange = { inactiveDaysInput = it },
                        label = { Text(if (isEn) "Inactive (d)" else "التوقف (يوم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        vm.setClassificationConfig(
                            ClassificationConfig(
                                goldenMinPurchases = (goldenMinInput.toDoubleOrNull() ?: 5000.0).coerceAtLeast(0.0),
                                defaultPaymentTermDays = (termDaysInput.toIntOrNull() ?: 30).coerceIn(1, 365),
                                overdueGraceDays = (graceDaysInput.toIntOrNull() ?: 7).coerceIn(0, 120),
                                inactiveDaysThreshold = (inactiveDaysInput.toIntOrNull() ?: 45).coerceIn(7, 365),
                                commitmentWeight = savedClassConfig.commitmentWeight
                            )
                        )
                        Toast.makeText(context, if (isEn) "Formula updated" else "تم تحديث معادلة تصنيف العملاء", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isEn) "Save Classification Formula" else "حفظ معادلة تصنيف العملاء") }

                HorizontalDivider()

                // PDF Colors & Header Style
                Text(if (isEn) "PDF Color Palette:" else "ألوان تقارير الطباعة PDF:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PDF_COLOR_THEMES.forEach { pt ->
                        FilterChip(
                            selected = pdfColorTheme == pt.key,
                            onClick = { vm.setPdfColorTheme(pt.key) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(pt.primaryHex)))
                                )
                            },
                            label = { Text(if (isEn) pt.labelEn else pt.labelAr, fontSize = 11.5.sp) },
                            modifier = Modifier.testTag("pdf_theme_${pt.key}")
                        )
                    }
                }

                Text(if (isEn) "PDF Header Style:" else "نمط ترويسة الطباعة:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "modern" to if (isEn) "Modern" else "حديث",
                        "classic" to if (isEn) "Classic" else "كلاسيكي",
                        "minimal" to if (isEn) "Minimal" else "بسيط"
                    ).forEach { (styleKey, label) ->
                        FilterChip(
                            selected = pdfStyle == styleKey,
                            onClick = { vm.setPdfStyle(styleKey) },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val summary = AccountingAnalytics.computeTrialBalance(journalEntries)
                        val file = OfficialReportsPdfHelper.generateTrialBalancePdf(context, summary)
                        previewFile = file to (if (isEn) "Sample Official PDF Preview" else "معاينة نموذج التقرير الرسمي PDF")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("preview_sample_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Live Print / PDF Preview" else "معاينة وطباعة نموذج PDF")
                }

                HorizontalDivider()

                // Repair Trial Balance
                Button(
                    onClick = {
                        scope.launch {
                            val res = vm.repairOldBalances()
                            val totalFixed = res.repairedCustomers + res.repairedSuppliers
                            val msg = if (totalFixed > 0) {
                                if (isEn) {
                                    "Repaired opening journals for ${res.repairedCustomers} customers and ${res.repairedSuppliers} suppliers (${res.totalAmountRepaired})"
                                } else {
                                    "تم إصلاح القيود الافتتاحية لـ ${res.repairedCustomers} عميل و ${res.repairedSuppliers} مورد بنجاح"
                                }
                            } else {
                                if (isEn) "Trial balance is already balanced — no missing opening entries."
                                else "ميزان المراجعة سليم ومتوازن — لا توجد أرصدة قديمة ناقصة"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("repair_trial_balance_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isEn) "Repair Trial Balance" else "إصلاح ميزان المراجعة",
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider()

                // Security & Multi-User Role Management
                SecuritySettingsCard(vm = vm)
            }

            // 8. Subscription & Activation (Compact Status Card + WhatsApp Renewal)
            val deviceId = remember { LicenseManager.getDeviceId(context) }
            val subState = remember { LicenseManager.getSubscriptionState(context) }
            val expiryDateStr = remember { LicenseManager.getExpiryDate(context) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = if (isEn) "Subscription" else "الاشتراك",
                        iconRes = R.drawable.ic_pro_settings,
                        subtitle = if (isEn) "Device ID: $deviceId" else "معرف الجهاز: $deviceId"
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (subState.mode) {
                            SubscriptionMode.SUBSCRIBED -> Color(0xFFECFDF5)
                            SubscriptionMode.TRIAL -> Color(0xFFEEF3FB)
                            SubscriptionMode.READ_ONLY -> Color(0xFFFEF2F2)
                        },
                        border = BorderStroke(
                            1.dp,
                            when (subState.mode) {
                                SubscriptionMode.SUBSCRIBED -> BrandGreen.copy(alpha = 0.4f)
                                SubscriptionMode.TRIAL -> BrandGold.copy(alpha = 0.5f)
                                SubscriptionMode.READ_ONLY -> BrandRed.copy(alpha = 0.5f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_subscription_status_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isEn) "Subscription Status" else "حالة الاشتراك",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (subState.mode) {
                                        SubscriptionMode.SUBSCRIBED -> BrandGreen
                                        SubscriptionMode.TRIAL -> BrandBlue
                                        SubscriptionMode.READ_ONLY -> BrandRed
                                    }
                                )
                                Text(
                                    text = when (subState.mode) {
                                        SubscriptionMode.TRIAL ->
                                            if (isEn) "Trial period, ends on: $expiryDateStr"
                                            else "فترة تجريبية، تنتهي في: $expiryDateStr"
                                        SubscriptionMode.SUBSCRIBED ->
                                            if (isEn) "Active subscription, ends on: $expiryDateStr"
                                            else "اشتراك نشط، ينتهي في: $expiryDateStr"
                                        SubscriptionMode.READ_ONLY ->
                                            if (isEn) "Expired on: $expiryDateStr — renew now"
                                            else "انتهى الاشتراك في: $expiryDateStr"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { ShareHelper.openWhatsAppSubscriptionRenewal(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF16A34A),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("whatsapp_renew_settings_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isEn) "Renew Now" else "تجديد الآن",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenActivation,
                        border = BorderStroke(1.dp, BrandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_activation_screen_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Enter Activation Code" else "إدخال كود التفعيل",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BrandBlue
                        )
                    }
                }
            }

            // Developer Info Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = "معلومات المطور", tint = BrandGold)
                    Text("BM-SOFT®", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        if (isEn) "Tajer Lite - Certified Accounting Edition (IAS 2 & CPA)" else "تاجر لايت - الإصدار المحاسبي المعتمد (IAS 2 & CPA)",
                        fontSize = 12.sp
                    )
                    Text("bm.2026.soft@gmail.com", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+967717806060", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // ==================== DIALOGS ====================

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(
            file = file,
            title = title,
            onDismiss = { previewFile = null }
        )
    }

    if (showResetSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSettingsConfirm = false },
            title = { Text(if (isEn) "Reset Settings Only?" else "إعادة ضبط الإعدادات فقط؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isEn) "All theme, tax, language, and UI preferences will return to defaults. Your customers, products, and invoices will stay intact."
                    else "ستعود جميع إعدادات المظهر واللغة والضريبة وتخصيص الواجهة إلى الوضع الافتراضي، مع بقاء جميع عملائك وأصنافك وفواتيرك بأمان."
                )
            },
            dismissButton = { TextButton(onClick = { showResetSettingsConfirm = false }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.resetSettingsOnly()
                        showResetSettingsConfirm = false
                        Toast.makeText(
                            context,
                            if (isEn) "Settings reset (data preserved)" else "تمت إعادة ضبط الإعدادات مع بقاء البيانات",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold)
                ) { Text(if (isEn) "Reset Settings" else "تأكيد إعادة الضبط") }
            }
        )
    }

    if (showClearSectionPicker) {
        val sections = listOf(
            "customers" to (if (isEn) "Customers (${customers.size})" else "العملاء (${customers.size})"),
            "suppliers" to (if (isEn) "Suppliers (${suppliers.size})" else "الموردون (${suppliers.size})"),
            "inventory" to (if (isEn) "Products & Batches (${products.size})" else "الأصناف والمخزون (${products.size})"),
            "transactions" to (if (isEn) "Invoices & Journals (${transactions.size})" else "الفواتير والعمليات (${transactions.size})"),
            "cards" to (if (isEn) "Cards Vault" else "صندوق الكروت"),
            "daily" to (if (isEn) "Daily Cash & Expenses" else "المصروفات واليومية")
        )
        var pickedKey by remember { mutableStateOf(sections.first().first) }

        AlertDialog(
            onDismissRequest = { showClearSectionPicker = false },
            title = { Text(if (isEn) "Select Section to Clear" else "اختر القسم المراد مسح بياناته", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sections.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pickedKey = key }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = pickedKey == key, onClick = { pickedKey = key })
                            Spacer(Modifier.width(6.dp))
                            Text(label, fontSize = 13.5.sp)
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showClearSectionPicker = false }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        showClearSectionPicker = false
                        selectedSectionToClear = pickedKey
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Continue" else "متابعة") }
            }
        )
    }

    selectedSectionToClear?.let { secKey ->
        val secName = when (secKey) {
            "customers" -> if (isEn) "Customers" else "العملاء"
            "suppliers" -> if (isEn) "Suppliers" else "الموردين"
            "inventory" -> if (isEn) "Products & Inventory" else "الأصناف والمخزون"
            "transactions" -> if (isEn) "Invoices & Operations" else "الفواتير والعمليات"
            "cards" -> if (isEn) "Cards Vault" else "صندوق الكروت"
            else -> if (isEn) "Daily Entries" else "اليومية والمصروفات"
        }
        AlertDialog(
            onDismissRequest = { selectedSectionToClear = null },
            title = { Text(if (isEn) "Confirm Section Clear" else "تأكيد مسح القسم", fontWeight = FontWeight.Bold, color = BrandRed) },
            text = {
                Text(
                    if (isEn) "Permanently delete all data in \"$secName\"? This cannot be undone."
                    else "هل أنت متأكد من مسح جميع بيانات قسم \"$secName\" نهائياً؟ لا يمكن التراجع عن هذه الخطوة."
                )
            },
            dismissButton = { TextButton(onClick = { selectedSectionToClear = null }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            vm.clearSection(secKey)
                            selectedSectionToClear = null
                            Toast.makeText(
                                context,
                                if (isEn) "Section cleared: $secName" else "تم مسح بيانات قسم: $secName",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Clear Data" else "تأكيد المسح") }
            }
        )
    }

    if (showFullResetConfirm) {
        AlertDialog(
            onDismissRequest = { showFullResetConfirm = false },
            title = { Text(if (isEn) "Full App Wipe!" else "تحذير: مسح التطبيق بالكامل!", fontWeight = FontWeight.Bold, color = BrandRed) },
            text = {
                Text(
                    if (isEn) "This will permanently delete ALL customers, suppliers, inventory, invoices, treasury records, and settings."
                    else "سيتم حذف جميع العملاء والموردين والأصناف والفواتير وسجل الصندوق والإعدادات بشكل نهائي. تأكد من أخذ نسخة احتياطية قبل المتابعة."
                )
            },
            dismissButton = { TextButton(onClick = { showFullResetConfirm = false }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            vm.resetFullApp()
                            showFullResetConfirm = false
                            Toast.makeText(
                                context,
                                if (isEn) "Application reset completed" else "تم مسح التطبيق وإعادة ضبطه بالكامل",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Wipe Everything" else "مسح الكل نهائياً") }
            }
        )
    }
}

@Composable
private fun ExpandableSettingsCard(
    title: String,
    iconRes: Int,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    headerModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = headerModifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeader(
                    title = title,
                    iconRes = iconRes,
                    subtitle = subtitle,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            }
        }
    }
}
