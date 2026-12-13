package com.bmsoft.tajerlite.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.components.ThreeDHomeTile
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandBlueDark
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.AppPermissionKey
import com.bmsoft.tajerlite.utils.LicenseManager
import com.bmsoft.tajerlite.utils.SubscriptionMode
import com.example.R
import androidx.compose.runtime.DisposableEffect
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HomeTileDef(
    val id: String,
    val groupKey: String,
    val titleAr: String,
    val titleEn: String,
    val iconRes: Int,
    val accent: Color,
    val metric: String,
    val badgeCount: Int = 0,
    val tag: String,
    val onClick: () -> Unit
)

private data class ExpiryAlertRow(
    val idKey: String,
    val title: String,
    val qty: Int,
    val daysLeft: Int,
    val expiryMillis: Long
)

val ALL_HOME_TILE_META = listOf(
    "pos_sale" to ("زر بيع سريع" to "Quick Sale Button"),
    "pos_purchase" to ("زر شراء سريع" to "Quick Purchase Button"),
    "sale_return" to ("زر مرتجع سريع" to "Quick Return Button"),
    "products" to ("بطاقة الأصناف" to "Products Tile"),
    "reports" to ("بطاقة التقارير" to "Reports Tile"),
    "vouchers" to ("سند قبض وصرف" to "Vouchers"),
    "stocktaking" to ("جرد المخزون" to "Stocktaking"),
    "cards_vault" to ("صندوق الكروت" to "Cards Vault"),
    "expenses_cash" to ("المصروفات والدخل" to "Cash & Expenses"),
    "customers" to ("العملاء والتصنيف" to "Customers"),
    "suppliers" to ("الموردون" to "Suppliers"),
    "credit_purchases" to ("المشتريات الآجلة" to "Credit Purchases"),
    "batch_expiry" to ("دفعات الصلاحية" to "Batch Expiry"),
    "payments_log" to ("سجل التسديدات" to "Payments Log"),
    "operations_log" to ("سجل العمليات" to "Operations Log"),
    "bulk_messaging" to ("الرسائل الجماعية" to "Bulk Messaging"),
    "purchase_return" to ("مرتجع شراء" to "Purchase Return"),
    "backup" to ("النسخ الاحتياطي" to "Backup"),
    "guide" to ("دليل التاجر" to "Guide"),
    "settings" to ("الإعدادات" to "Settings")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onOpenInvoiceType: (String) -> Unit = {},
    onOpenSection: (String) -> Unit = {},
    onOpenProducts: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenCards: () -> Unit = {},
    onOpenDailyReport: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenVouchers: () -> Unit = {},
    onOpenMessaging: () -> Unit = {},
    onOpenStocktaking: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenActivation: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var subscriptionState by remember { mutableStateOf(LicenseManager.getSubscriptionState(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                subscriptionState = LicenseManager.getSubscriptionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val cardTransactions by vm.cardTransactions.collectAsStateWithLifecycle()
    val dailyEntries by vm.dailyEntries.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val batches by vm.inventoryBatches.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val cards by vm.cardItems.collectAsStateWithLifecycle()
    val assessments by vm.customerAssessments.collectAsStateWithLifecycle()
    val expiryAlertDays by vm.expiryAlertDays.collectAsStateWithLifecycle()
    val storeName by vm.storeName.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val hiddenTiles by vm.hiddenHomeTiles.collectAsStateWithLifecycle()
    val lastBackupTime by vm.lastBackupTimeMillis.collectAsStateWithLifecycle()
    val activeUser by vm.activeUser.collectAsStateWithLifecycle()
    val adminAccount by vm.adminAccount.collectAsStateWithLifecycle()
    val staffUsers by vm.staffUsers.collectAsStateWithLifecycle()
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showReturnChooser by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish

    val now = System.currentTimeMillis()
    val todayStart = now - 86_400_000L
    val todayTx = remember(transactions, todayStart) { transactions.filter { it.date >= todayStart } }
    val todayManual = remember(dailyEntries, todayStart) { dailyEntries.filter { it.date >= todayStart } }
    val productMap = remember(products) { products.associateBy { it.id } }

    // Background CPA calculations cleanly summarized into 4 simple business numbers
    val kpiSummary = remember(transactions, cardTransactions, dailyEntries, productMap, todayStart) {
        var grossSales = BigDecimal.ZERO
        var saleReturns = BigDecimal.ZERO
        var soldCogs = BigDecimal.ZERO
        var returnedCogs = BigDecimal.ZERO
        var operatingExpenses = BigDecimal.ZERO
        var cashBoxNet = BigDecimal.ZERO
        var todaySales = BigDecimal.ZERO

        transactions.forEach { tx ->
            val amt = MainViewModel.bd(tx.amount)
            val isToday = tx.date >= todayStart
            when (tx.type) {
                "sale" -> {
                    grossSales = grossSales.add(amt)
                    if (isToday) todaySales = todaySales.add(amt)
                    val lineCost = if (tx.costAmount > 0.0) {
                        MainViewModel.bd(tx.costAmount)
                    } else {
                        val fallbackUnitCost = tx.productId?.let { productMap[it]?.costPrice } ?: 0.0
                        MainViewModel.bd(fallbackUnitCost).multiply(MainViewModel.bdQty(tx.quantity))
                    }
                    soldCogs = soldCogs.add(lineCost)
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.add(amt)
                }
                "sale_return" -> {
                    saleReturns = saleReturns.add(amt)
                    if (isToday) todaySales = todaySales.subtract(amt)
                    val retCost = if (tx.costAmount > 0.0) {
                        MainViewModel.bd(tx.costAmount)
                    } else {
                        val fallbackUnitCost = tx.productId?.let { productMap[it]?.costPrice } ?: 0.0
                        MainViewModel.bd(fallbackUnitCost).multiply(MainViewModel.bdQty(tx.quantity))
                    }
                    returnedCogs = returnedCogs.add(retCost)
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.subtract(amt)
                }
                "purchase" -> {
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.subtract(amt)
                }
                "purchase_return" -> {
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.add(amt)
                }
                "payment" -> {
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.add(amt)
                }
                "supplier_payment" -> {
                    if (tx.partyId == 0L && tx.paymentMethod != "credit") {
                        operatingExpenses = operatingExpenses.add(amt)
                    }
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.subtract(amt)
                }
                "customer_disbursement" -> {
                    if (tx.paymentMethod != "credit") cashBoxNet = cashBoxNet.subtract(amt)
                }
            }
        }

        var cardSales = BigDecimal.ZERO
        var cardCost = BigDecimal.ZERO
        cardTransactions.forEach { ctx ->
            val amt = MainViewModel.bd(ctx.totalAmount)
            when (ctx.type) {
                "sale" -> {
                    cardSales = cardSales.add(amt)
                    cardCost = cardCost.add(MainViewModel.bd(ctx.costTotal))
                    if (ctx.date >= todayStart) todaySales = todaySales.add(amt)
                    if (ctx.paymentMethod != "credit") cashBoxNet = cashBoxNet.add(amt)
                }
                "purchase" -> {
                    if (ctx.paymentMethod != "credit") cashBoxNet = cashBoxNet.subtract(amt)
                }
            }
        }

        dailyEntries.forEach { entry ->
            val amt = MainViewModel.bd(entry.amount)
            when (entry.category) {
                "cash_in", "jaib_in", "wallet_in", "transfer_in" -> cashBoxNet = cashBoxNet.add(amt)
                "expense_out" -> {
                    operatingExpenses = operatingExpenses.add(amt)
                    cashBoxNet = cashBoxNet.subtract(amt)
                }
                "purchase_out" -> cashBoxNet = cashBoxNet.subtract(amt)
            }
        }

        val netProductSales = grossSales.subtract(saleReturns).max(BigDecimal.ZERO)
        val netCogs = soldCogs.subtract(returnedCogs).max(BigDecimal.ZERO).add(cardCost)
        val netProfit = netProductSales.add(cardSales).subtract(netCogs).subtract(operatingExpenses).toDouble()
        Triple(todaySales.max(BigDecimal.ZERO).toDouble(), netProfit, cashBoxNet.toDouble())
    }

    val todaySalesTotal = kpiSummary.first
    val netProfit = kpiSummary.second
    val cashBoxTotal = kpiSummary.third

    val income24h = todayTx.filter {
        (it.type == "sale" && it.paymentMethod != "credit") ||
            (it.type == "payment" && it.paymentMethod != "credit") ||
            (it.type == "purchase_return" && it.paymentMethod != "credit")
    }.sumOf { it.amount } + todayManual.filter { it.category in listOf("cash_in", "jaib_in", "wallet_in", "transfer_in") }.sumOf { it.amount }

    val outcome24h = todayTx.filter {
        (it.type == "purchase" && it.paymentMethod != "credit") ||
            (it.type == "supplier_payment" && it.paymentMethod != "credit") ||
            (it.type == "customer_disbursement" && it.paymentMethod != "credit") ||
            (it.type == "sale_return" && it.paymentMethod != "credit")
    }.sumOf { it.amount } + todayManual.filter { it.category in listOf("expense_out", "purchase_out") }.sumOf { it.amount }

    val net24h = income24h - outcome24h
    val inventoryValue = remember(products) { products.sumOf { it.costPrice * it.quantity } }
    val cardsValue = remember(cards) { cards.sumOf { (if (it.costPrice > 0.0) it.costPrice else it.price) * it.quantity } }
    val receivables = remember(customers) { customers.filter { it.balance > 0.0 }.sumOf { it.balance } }
    val payables = remember(suppliers) { suppliers.filter { it.balance > 0.0 }.sumOf { it.balance } }

    val creditPurchTotal = transactions.filter { it.type == "purchase" && it.paymentMethod == "credit" }.sumOf { it.amount }
    val paymentsTotal = transactions.filter { it.type in listOf("payment", "supplier_payment", "customer_disbursement") }.sumOf { it.amount }
    val voucherCount = transactions.count { it.type in listOf("payment", "supplier_payment", "customer_disbursement") }

    val lowStockList = remember(products) {
        products.filter { it.quantity <= it.minQuantity }.sortedBy { it.quantity }
    }
    val lowStockCards = remember(cards) {
        cards.filter { it.quantity <= it.minQuantity }.sortedBy { it.quantity }
    }
    val expiringAlerts = remember(batches, products, now, expiryAlertDays) {
        val windowEnd = now + expiryAlertDays.toLong() * 86_400_000L
        val fromBatches = batches
            .filter { it.remainingQty > 0 && it.expiryDate != null && it.expiryDate <= windowEnd }
            .map { b ->
                val exp = b.expiryDate!!
                ExpiryAlertRow(
                    idKey = "batch_${b.id}",
                    title = b.productName,
                    qty = b.remainingQty,
                    daysLeft = ((exp - now) / 86_400_000L).toInt(),
                    expiryMillis = exp
                )
            }
        val batchProductIds = batches
            .filter { it.remainingQty > 0 && it.expiryDate != null && it.expiryDate <= windowEnd }
            .map { it.productId }
            .toSet()
        val fromProducts = products
            .filter {
                it.quantity > 0 &&
                    it.expiryDate != null &&
                    it.expiryDate <= windowEnd &&
                    it.id !in batchProductIds
            }
            .map { p ->
                val exp = p.expiryDate!!
                ExpiryAlertRow(
                    idKey = "prod_${p.id}",
                    title = p.name,
                    qty = p.quantity,
                    daysLeft = ((exp - now) / 86_400_000L).toInt(),
                    expiryMillis = exp
                )
            }
        (fromBatches + fromProducts).sortedBy { it.expiryMillis }
    }

    val dueSoonCount = remember(assessments) { assessments.count { it.isDueSoon } }
    val overdueCount = remember(assessments) { assessments.count { it.isOverdue } }

    val shortFmt = remember { SimpleDateFormat("MM/dd", Locale.US) }
    val backupStatusText = if (lastBackupTime > 0L) {
        shortFmt.format(Date(lastBackupTime))
    } else if (isEn) "Not Saved" else "غير محفوظ"

    val secondaryTiles = listOf(
        HomeTileDef("vouchers", "tools", "سند قبض وصرف", "Vouchers", R.drawable.ic_pro_voucher, BrandBlue, "$voucherCount", 0, "open_vouchers_card") { onOpenVouchers() },
        HomeTileDef("expenses_cash", "tools", "المصروفات والدخل", "Cash & Exp.", R.drawable.ic_pro_profit, Color(0xFF059669), formatMoney(net24h, currency), 0, "open_daily_report_card") { onOpenDailyReport() },
        HomeTileDef("stocktaking", "tools", "جرد المخزون", "Stocktaking", R.drawable.ic_pro_stocktake, Color(0xFF0F766E), "${products.size}", 0, "open_stocktaking_card") { onOpenStocktaking() },
        HomeTileDef("cards_vault", "tools", "صندوق الكروت", "Cards Vault", R.drawable.ic_pro_cards, Color(0xFF4338CA), formatMoney(cardsValue, currency), lowStockCards.size, "open_cards_card") { onOpenCards() },
        HomeTileDef("suppliers", "tools", "الموردون", "Suppliers", R.drawable.ic_pro_store, BrandRed, formatMoney(payables, currency), 0, "tile_suppliers") { onOpenSection("suppliers") },
        HomeTileDef("bulk_messaging", "tools", "تذكير العملاء", "Reminders", R.drawable.ic_pro_messages, BrandGold, "${customers.count { it.balance > 0 }}", dueSoonCount + overdueCount, "open_messaging_card") { onOpenMessaging() },
        HomeTileDef("credit_purchases", "tools", "المشتريات الآجلة", "Credit Purch.", R.drawable.ic_pro_voucher, Color(0xFF7C3AED), formatMoney(creditPurchTotal, currency), 0, "tile_credit_purchases") { onOpenSection("credit_purchases") },
        HomeTileDef("batch_expiry", "tools", "دفعات الصلاحية", "Batch Expiry", R.drawable.ic_pro_alert, BrandRed, "${batches.count { it.remainingQty > 0 }}", expiringAlerts.size, "tile_batch_expiry") { onOpenSection("batches") },
        HomeTileDef("operations_log", "tools", "سجل الفواتير", "Invoices Log", R.drawable.ic_pro_reports, MaterialTheme.colorScheme.primary, "${transactions.size}", 0, "tile_operations_log") { onOpenSection("operations") },
        HomeTileDef("payments_log", "tools", "سجل التحصيل", "Payments Log", R.drawable.ic_pro_cashbox, BrandBlue, formatMoney(paymentsTotal, currency), 0, "tile_payments_log") { onOpenSection("payments") },
        HomeTileDef("backup", "tools", "النسخ الاحتياطي", "Backup", R.drawable.ic_pro_drive, Color(0xFF0284C7), backupStatusText, 0, "tile_backup") { onOpenBackup() },
        HomeTileDef("guide", "tools", "دليل الاستخدام", "User Guide", R.drawable.ic_pro_store, Color(0xFFD97706), if (isEn) "5 Steps" else "دليل سريع", 0, "tile_guide") { onOpenGuide() }
    ).filter { tile ->
        val requiredPerm = when (tile.id) {
            "operations_log" -> AppPermissionKey.SALES
            "credit_purchases", "suppliers" -> AppPermissionKey.PURCHASES
            "batch_expiry", "stocktaking", "cards_vault" -> AppPermissionKey.INVENTORY
            "bulk_messaging" -> AppPermissionKey.CUSTOMERS
            "vouchers", "payments_log", "expenses_cash" -> AppPermissionKey.VOUCHERS_CASH
            "backup" -> AppPermissionKey.BACKUP
            else -> null
        }
        tile.id !in hiddenTiles && (requiredPerm == null || activeUser.grants(requiredPerm))
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProIcon(resId = R.drawable.ic_pro_store, contentDescription = null, size = 32.dp)
                        Column {
                            Text(
                                text = storeName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val roleLabel = if (activeUser.isAdmin) {
                                if (isEn) "Owner" else "الإدارة"
                            } else {
                                activeUser.name
                            }
                            Text(
                                text = "${strings.appTitle} • $roleLabel",
                                color = BrandGold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAccountSwitcher = true },
                        modifier = Modifier.testTag("top_lock_switch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = if (isEn) "Lock / Switch Account" else "قفل التطبيق وتبديل الحساب",
                            tint = BrandGold
                        )
                    }
                    IconButton(onClick = onOpenGuide, modifier = Modifier.testTag("top_guide_button")) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = strings.guideTitle, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("dashboard_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. Expired Subscription Red Banner (shown ONLY in read-only mode)
            val isReadOnly = subscriptionState.mode == SubscriptionMode.READ_ONLY
            if (isReadOnly) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                        border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.55f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_subscription_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BrandRed.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = BrandRed,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (isEn) {
                                        "Your subscription has expired, please renew to add items"
                                    } else {
                                        "انتهى اشتراكك، يرجى التجديد للإضافة"
                                    },
                                    color = BrandRed,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("dashboard_subscription_text")
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onOpenActivation,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dashboard_upgrade_now_button")
                            ) {
                                Text(
                                    text = if (isEn) "Renew" else "تجديد",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 1. Clean Apple-style 4 KPI Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_hero_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_merchant_hero_1796852238821),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            BrandBlueDark.copy(alpha = 0.92f),
                                            BrandBlue.copy(alpha = 0.95f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "Business Overview" else "ملخص نشاطك اليوم",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BrandGold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (isEn) "Stock: ${formatMoney(inventoryValue, currency)}"
                                        else "المخزون: ${formatMoney(inventoryValue, currency)}",
                                        color = BrandGold,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HeroKpiTile(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hero_total_sales"),
                                    label = if (isEn) "Today's Sales" else "مبيعات اليوم",
                                    value = formatMoney(todaySalesTotal, currency),
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    accent = Color(0xFF5CF2B0)
                                )
                                HeroKpiTile(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hero_net_profit"),
                                    label = if (isEn) "Net Profit" else "صافي الربح",
                                    value = formatMoney(netProfit, currency),
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    accent = if (netProfit >= 0.0) Color(0xFF93C5FD) else Color(0xFFFF8A80)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HeroKpiTile(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hero_cash_box"),
                                    label = if (isEn) "Cash Box" else "الصندوق",
                                    value = formatMoney(cashBoxTotal, currency),
                                    icon = Icons.Filled.Savings,
                                    accent = Color(0xFFFDE68A)
                                )
                                HeroKpiTile(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hero_customer_debts"),
                                    label = if (isEn) "Customer Debts" else "الديون",
                                    value = formatMoney(receivables, currency),
                                    icon = Icons.Filled.CreditScore,
                                    accent = BrandGold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Three Giant Clear POS Action Buttons: Sale, Purchase, Return
            val canSell = activeUser.grants(AppPermissionKey.SALES) && "pos_sale" !in hiddenTiles
            val canPurchase = activeUser.grants(AppPermissionKey.PURCHASES) && "pos_purchase" !in hiddenTiles
            val canReturn = (activeUser.grants(AppPermissionKey.SALES) || activeUser.grants(AppPermissionKey.PURCHASES)) && "sale_return" !in hiddenTiles
            if (canSell || canPurchase || canReturn) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (canSell) {
                            GiantActionButton(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_sale_btn"),
                                label = if (isEn) "Sale" else "بيع",
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                containerColor = BrandBlue,
                                contentColor = Color.White,
                                onClick = { onOpenInvoiceType("sale") }
                            )
                        }
                        if (canPurchase) {
                            GiantActionButton(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_purchase_btn"),
                                label = if (isEn) "Purchase" else "شراء",
                                icon = Icons.Filled.AddShoppingCart,
                                containerColor = BrandGold,
                                contentColor = BrandBlueDark,
                                onClick = { onOpenInvoiceType("purchase") }
                            )
                        }
                        if (canReturn) {
                            GiantActionButton(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_return_btn"),
                                label = if (isEn) "Return" else "مرتجع",
                                icon = Icons.AutoMirrored.Filled.AssignmentReturn,
                                containerColor = BrandRed,
                                contentColor = Color.White,
                                onClick = {
                                    if (activeUser.grants(AppPermissionKey.SALES) && activeUser.grants(AppPermissionKey.PURCHASES)) {
                                        showReturnChooser = true
                                    } else if (activeUser.grants(AppPermissionKey.SALES)) {
                                        onOpenInvoiceType("sale_return")
                                    } else {
                                        onOpenInvoiceType("purchase_return")
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 3. Prominent Centered Tiles: Products & Reports
            val showProductsTile = activeUser.grants(AppPermissionKey.INVENTORY) && "products" !in hiddenTiles
            val showReportsTile = activeUser.grants(AppPermissionKey.REPORTS) && "reports" !in hiddenTiles
            if (showProductsTile || showReportsTile) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        if (showProductsTile) {
                            ThreeDHomeTile(
                                title = if (isEn) "Products" else "الأصناف",
                                metricText = if (isEn) "${products.size} items" else "${products.size} صنف",
                                iconRes = R.drawable.ic_pro_inventory,
                                accentColor = BrandBlue,
                                badgeCount = lowStockList.size,
                                onClick = onOpenProducts,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tile_products")
                            )
                        }
                        if (showReportsTile) {
                            ThreeDHomeTile(
                                title = if (isEn) "Reports" else "التقارير",
                                metricText = if (isEn) "Simple & Pro" else "بسيط ومحاسبي",
                                iconRes = R.drawable.ic_pro_reports,
                                accentColor = BrandGreen,
                                badgeCount = 0,
                                onClick = onOpenReports,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_reports_card")
                            )
                        }
                    }
                }
            }

            // 4. Concise Alerts Card (Low Stock & Expiring Soon)
            if (lowStockList.isNotEmpty() || lowStockCards.isNotEmpty() || expiringAlerts.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F1)),
                        border = BorderStroke(1.2.dp, BrandRed.copy(alpha = 0.45f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_alerts_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BrandRed.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = BrandRed,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isEn) "Store Alerts" else "تنبيهات مهمة",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = BrandRed
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Low stock: ${lowStockList.size + lowStockCards.size} • Expiring: ${expiringAlerts.size}"
                                        } else {
                                            "نقص مخزون: ${lowStockList.size + lowStockCards.size} • قرب انتهاء: ${expiringAlerts.size}"
                                        },
                                        fontSize = 11.sp,
                                        color = Color(0xFF9A3412)
                                    )
                                }
                            }

                            lowStockList.take(2).forEach { prod ->
                                AlertWarningRow(
                                    icon = Icons.Filled.Inventory2,
                                    title = prod.name,
                                    subtitle = if (isEn) "Left: ${prod.quantity} (Min: ${prod.minQuantity})"
                                    else "المتبقي: ${prod.quantity} • الحد الأدنى: ${prod.minQuantity}",
                                    badgeText = if (prod.quantity <= 0) (if (isEn) "Out" else "نفد") else (if (isEn) "Low" else "منخفض"),
                                    badgeColor = if (prod.quantity <= 0) BrandRed else Color(0xFFD97706),
                                    onClick = onOpenProducts
                                )
                            }
                            expiringAlerts.take(2).forEach { row ->
                                val expired = row.daysLeft < 0
                                AlertWarningRow(
                                    icon = Icons.Filled.EventBusy,
                                    title = row.title,
                                    subtitle = if (isEn) "Qty: ${row.qty} • Exp: ${shortFmt.format(Date(row.expiryMillis))}"
                                    else "الكمية: ${row.qty} • الصلاحية: ${shortFmt.format(Date(row.expiryMillis))}",
                                    badgeText = when {
                                        expired -> if (isEn) "Expired" else "منتهي"
                                        row.daysLeft == 0 -> if (isEn) "Today" else "اليوم"
                                        else -> if (isEn) "${row.daysLeft}d" else "${row.daysLeft} ي"
                                    },
                                    badgeColor = if (expired || row.daysLeft <= 7) BrandRed else Color(0xFFD97706),
                                    onClick = { onOpenSection("batches") }
                                )
                            }
                        }
                    }
                }
            }

            // 5. Smart Collection Reminder Banner
            if (dueSoonCount > 0 || overdueCount > 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(22.dp))
                                Column {
                                    Text(
                                        text = if (isEn) "Upcoming Collections" else "مواعيد تحصيل الديون",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF7C2D12)
                                    )
                                    Text(
                                        text = if (isEn) "Due soon: $dueSoonCount • Overdue: $overdueCount"
                                        else "قريب الاستحقاق: $dueSoonCount • متأخر: $overdueCount",
                                        fontSize = 11.sp,
                                        color = Color(0xFF9A3412)
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenMessaging,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(if (isEn) "Remind" else "تذكير", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 6. Clean Secondary Shortcuts Grid (Zero Repetition)
            if (secondaryTiles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isEn) "More Tools" else "أدوات المتجر",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        secondaryTiles.chunked(2).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTiles.forEach { tile ->
                                    ThreeDHomeTile(
                                        title = if (isEn) tile.titleEn else tile.titleAr,
                                        metricText = tile.metric,
                                        iconRes = tile.iconRes,
                                        accentColor = tile.accent,
                                        badgeCount = tile.badgeCount,
                                        onClick = tile.onClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag(tile.tag)
                                    )
                                }
                                if (rowTiles.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReturnChooser) {
        AlertDialog(
            onDismissRequest = { showReturnChooser = false },
            title = {
                Text(
                    text = if (isEn) "Select Return Type" else "اختر نوع المرتجع",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showReturnChooser = false
                            onOpenInvoiceType("sale_return")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEn) "Customer Sale Return" else "مرتجع مبيعات (من عميل)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showReturnChooser = false
                            onOpenInvoiceType("purchase_return")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEn) "Supplier Purchase Return" else "مرتجع مشتريات (إلى مورد)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showReturnChooser = false }) {
                    Text(if (isEn) "Cancel" else "إلغاء")
                }
            }
        )
    }

    if (showAccountSwitcher) {
        val allAccounts = listOf(adminAccount) + staffUsers.filter { it.isActive }
        AlertDialog(
            onDismissRequest = { showAccountSwitcher = false },
            title = {
                Text(
                    text = if (isEn) "App Lock & Accounts" else "القفل وتبديل الحساب",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEn) "Signed in as: ${activeUser.name}" else "الحساب الحالي: ${activeUser.name}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Button(
                        onClick = {
                            showAccountSwitcher = false
                            vm.lockApp()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_app_now_button")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEn) "Lock App Now" else "قفل التطبيق الآن", fontWeight = FontWeight.Bold)
                    }

                    if (allAccounts.size > 1) {
                        HorizontalDivider()
                        Text(
                            text = if (isEn) "Switch Account:" else "التبديل إلى حساب:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        allAccounts.forEach { acct ->
                            val isCurrent = acct.id == activeUser.id
                            OutlinedButton(
                                onClick = {
                                    showAccountSwitcher = false
                                    if (!isCurrent) vm.switchToAccount(acct.id)
                                },
                                enabled = !isCurrent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("switch_account_${acct.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (acct.isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (acct.isAdmin) "${acct.name} (${if (isEn) "Owner" else "مدير"})" else acct.name,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Icon(
                                        imageVector = if (acct.hasPassword) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountSwitcher = false }) {
                    Text(if (isEn) "Close" else "إغلاق")
                }
            }
        )
    }
}

@Composable
private fun HeroKpiTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GiantActionButton(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 5.dp,
        modifier = modifier.height(68.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlertWarningRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1F2937),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 10.5.sp,
                        color = Color(0xFF6B7280),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
