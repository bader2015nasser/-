package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.AccountingAnalytics
import com.bmsoft.tajerlite.data.Transaction
import com.bmsoft.tajerlite.ui.components.ChannelBreakdownChart
import com.bmsoft.tajerlite.ui.components.ChannelCashColor
import com.bmsoft.tajerlite.ui.components.ChannelCreditColor
import com.bmsoft.tajerlite.ui.components.ChannelJaibColor
import com.bmsoft.tajerlite.ui.components.ChannelSlice
import com.bmsoft.tajerlite.ui.components.ChannelWalletColor
import com.bmsoft.tajerlite.ui.components.CompactDatePreset
import com.bmsoft.tajerlite.ui.components.CompactFilterState
import com.bmsoft.tajerlite.ui.components.CompactSearchFilterBar
import com.bmsoft.tajerlite.ui.components.CompactSortBy
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.components.SearchableEntityPickerDialog
import com.bmsoft.tajerlite.ui.components.SectionHeader
import com.bmsoft.tajerlite.ui.components.StatementRowAction
import com.bmsoft.tajerlite.ui.components.StatementTableHeader
import com.bmsoft.tajerlite.ui.components.StatementTableRow
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.components.matchesCompactFilter
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.BrandRedContainer
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.ExcelHelper
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.bmsoft.tajerlite.utils.PdfHelper
import com.bmsoft.tajerlite.utils.ShareHelper
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class ActiveReportType {
    TRIAL_BALANCE,
    INCOME_STATEMENT,
    INVENTORY_MOVEMENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onEditInvoice: (String) -> Unit = {}
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val dailyEntries by vm.dailyEntries.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val batches by vm.inventoryBatches.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val cards by vm.cardItems.collectAsStateWithLifecycle()
    val cardTransactions by vm.cardTransactions.collectAsStateWithLifecycle()
    val journalEntries by vm.journalEntries.collectAsStateWithLifecycle()
    val assessments by vm.customerAssessments.collectAsStateWithLifecycle()
    val expiryAlertDays by vm.expiryAlertDays.collectAsStateWithLifecycle()
    val valuationMethod by vm.valuationMethod.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeReport by remember { mutableStateOf(ActiveReportType.TRIAL_BALANCE) }
    var moreReportsExpanded by remember { mutableStateOf(false) }
    var ledgerExpanded by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var typeFilter by remember { mutableStateOf("all") }
    var txToDelete by remember { mutableStateOf<Transaction?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val dayFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
    val shortDateFmt = remember { SimpleDateFormat("MM/dd", Locale.US) }

    val (periodTransactions, periodEntries) = remember(transactions, dailyEntries, filterState, currency) {
        val txs = transactions.filter { tx ->
            matchesCompactFilter(
                dateMillis = tx.date,
                searchableTexts = listOf(tx.partyName, tx.productName.orEmpty(), tx.invoiceRef, tx.note),
                filter = filterState.copy(query = ""),
                currency = tx.currency.ifBlank { currency }
            )
        }
        val entries = dailyEntries.filter { e ->
            matchesCompactFilter(
                dateMillis = e.date,
                searchableTexts = listOf(e.note, e.category),
                filter = filterState.copy(query = "")
            )
        }
        txs to entries
    }

    val periodCardTxs = remember(cardTransactions, filterState, currency) {
        cardTransactions.filter { ctx ->
            matchesCompactFilter(
                dateMillis = ctx.date,
                searchableTexts = listOf(ctx.cardName, ctx.partyName, ctx.invoiceRef, ctx.note),
                filter = filterState.copy(query = ""),
                currency = ctx.currency.ifBlank { currency }
            )
        }
    }

    val filteredTransactions = remember(transactions, typeFilter, filterState, currency) {
        val byType = when (typeFilter) {
            "all" -> transactions
            "payment" -> transactions.filter { it.type in listOf("payment", "supplier_payment", "customer_disbursement") }
            "return" -> transactions.filter { it.type == "sale_return" || it.type == "purchase_return" }
            else -> transactions.filter { it.type == typeFilter }
        }
        byType.filter { tx ->
            matchesCompactFilter(
                dateMillis = tx.date,
                searchableTexts = listOf(tx.partyName, tx.productName.orEmpty(), tx.invoiceRef, tx.note),
                filter = filterState,
                currency = tx.currency.ifBlank { currency }
            )
        }.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
    }

    val trialSummary = remember(journalEntries) {
        AccountingAnalytics.computeTrialBalance(journalEntries)
    }

    // P&L (Income Statement) metrics
    val grossSales = periodTransactions.filter { it.type == "sale" }.sumOf { it.amount }
    val salesReturns = periodTransactions.filter { it.type == "sale_return" }.sumOf { it.amount }
    val netSales = (grossSales - salesReturns).coerceAtLeast(0.0)

    val productMap = remember(products) { products.associateBy { it.id } }
    val netCogs = remember(periodTransactions, productMap) {
        val soldCost = periodTransactions.filter { it.type == "sale" }.sumOf { tx ->
            if (tx.costAmount > 0.0) tx.costAmount else (tx.productId?.let { productMap[it]?.costPrice } ?: 0.0) * tx.quantity
        }
        val returnedCost = periodTransactions.filter { it.type == "sale_return" }.sumOf { tx ->
            if (tx.costAmount > 0.0) tx.costAmount else (tx.productId?.let { productMap[it]?.costPrice } ?: 0.0) * tx.quantity
        }
        (soldCost - returnedCost).coerceAtLeast(0.0)
    }
    val belowCostLosses = periodTransactions.filter { it.type == "sale" }.sumOf { it.belowCostLoss }
    val periodCardSales = periodCardTxs.filter { it.type == "sale" }.sumOf { it.totalAmount }
    val periodCardProfit = periodCardTxs.filter { it.type == "sale" }.sumOf { it.profit }
    val grossProfit = netSales - netCogs
    val profitMarginPct = if (netSales > 0.0) (grossProfit / netSales * 100.0) else 0.0
    val operatingExpenses = periodEntries.filter { it.category == "expense_out" }.sumOf { it.amount } +
        periodTransactions.filter { it.type == "supplier_payment" && it.partyId == 0L && it.paymentMethod != "credit" }.sumOf { it.amount }
    val netAccountingProfit = grossProfit + periodCardProfit - operatingExpenses
    val totalPurchases = periodTransactions.filter { it.type == "purchase" }.sumOf { it.amount } -
        periodTransactions.filter { it.type == "purchase_return" }.sumOf { it.amount }

    val periodCashIn = periodTransactions.filter {
        (it.type == "sale" || it.type == "payment" || it.type == "purchase_return") && it.paymentMethod == "cash"
    }.sumOf { it.amount } + periodEntries.filter { it.category == "cash_in" }.sumOf { it.amount }
    val periodJaibIn = periodTransactions.filter {
        (it.type == "sale" || it.type == "payment" || it.type == "purchase_return") && it.paymentMethod == "jaib"
    }.sumOf { it.amount } + periodEntries.filter { it.category == "jaib_in" }.sumOf { it.amount }
    val periodWalletIn = periodTransactions.filter {
        (it.type == "sale" || it.type == "payment" || it.type == "purchase_return") && it.paymentMethod == "wallet"
    }.sumOf { it.amount } + periodEntries.filter { it.category == "wallet_in" }.sumOf { it.amount }
    val periodTransferIn = periodTransactions.filter {
        (it.type == "sale" || it.type == "payment" || it.type == "purchase_return") && it.paymentMethod == "transfer"
    }.sumOf { it.amount } + periodEntries.filter { it.category == "transfer_in" }.sumOf { it.amount }
    val periodPurchasesOut = periodEntries.filter { it.category == "purchase_out" }.sumOf { it.amount } +
        periodTransactions.filter {
            (it.type == "purchase" || it.type == "sale_return" || it.type == "customer_disbursement" || (it.type == "supplier_payment" && it.partyId != 0L)) &&
                it.paymentMethod != "credit"
        }.sumOf { it.amount }
    val periodTotalCashIn = periodCashIn + periodJaibIn + periodWalletIn + periodTransferIn
    val periodTotalCashOut = operatingExpenses + periodPurchasesOut
    val lowStockCount = remember(products) { products.count { it.quantity <= it.minQuantity } }

    val inventoryMovementRows = remember(products, periodTransactions) {
        products.map { prod ->
            val pTxs = periodTransactions.filter { it.productId == prod.id }
            val qtyIn = pTxs.filter { it.type == "purchase" || it.type == "sale_return" }.sumOf { it.quantity }
            val qtyOut = pTxs.filter { it.type == "sale" || it.type == "purchase_return" }.sumOf { it.quantity }
            val value = prod.costPrice * prod.quantity
            InventoryMovementTableRow(
                name = prod.name,
                qtyIn = qtyIn,
                qtyOut = qtyOut,
                stockQty = prod.quantity,
                stockValue = value
            )
        }
    }

    val channelSlices = remember(periodTransactions, isEn) {
        val sales = periodTransactions.filter { it.type == "sale" }
        listOf(
            ChannelSlice(if (isEn) "Cash" else "نقدي", sales.filter { it.paymentMethod == "cash" }.sumOf { it.amount }, ChannelCashColor),
            ChannelSlice(if (isEn) "Jaib" else "محفظة جيب", sales.filter { it.paymentMethod == "jaib" }.sumOf { it.amount }, ChannelJaibColor),
            ChannelSlice(if (isEn) "Wallets" else "محافظ أخرى", sales.filter { it.paymentMethod == "wallet" }.sumOf { it.amount }, ChannelWalletColor),
            ChannelSlice(if (isEn) "Credit" else "آجل", sales.filter { it.paymentMethod == "credit" }.sumOf { it.amount }, ChannelCreditColor)
        )
    }

    // Cumulative Treasury & Equity Balance Sheet
    val cumCash = remember(transactions, dailyEntries, cardTransactions) {
        val inCash = transactions.filter {
            (it.type == "sale" && it.paymentMethod == "cash") ||
                (it.type == "payment" && it.paymentMethod == "cash") ||
                (it.type == "purchase_return" && it.paymentMethod == "cash")
        }.sumOf { it.amount } +
            dailyEntries.filter { it.category == "cash_in" }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "sale" && it.paymentMethod == "cash" }.sumOf { it.totalAmount }
        val outCash = transactions.filter {
            (it.type == "purchase" && it.paymentMethod == "cash") ||
                (it.type == "supplier_payment" && it.paymentMethod == "cash") ||
                (it.type == "customer_disbursement" && it.paymentMethod == "cash") ||
                (it.type == "sale_return" && it.paymentMethod == "cash")
        }.sumOf { it.amount } +
            dailyEntries.filter { it.category == "expense_out" || it.category == "purchase_out" }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "purchase" && it.paymentMethod == "cash" }.sumOf { it.totalAmount }
        inCash - outCash
    }
    val cumJaib = remember(transactions, dailyEntries, cardTransactions) {
        val inJ = transactions.filter {
            (it.type == "sale" && it.paymentMethod == "jaib") ||
                (it.type == "payment" && it.paymentMethod == "jaib") ||
                (it.type == "purchase_return" && it.paymentMethod == "jaib")
        }.sumOf { it.amount } +
            dailyEntries.filter { it.category == "jaib_in" }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "sale" && it.paymentMethod == "jaib" }.sumOf { it.totalAmount }
        val outJ = transactions.filter {
            (it.type == "purchase" && it.paymentMethod == "jaib") ||
                (it.type == "supplier_payment" && it.paymentMethod == "jaib") ||
                (it.type == "customer_disbursement" && it.paymentMethod == "jaib") ||
                (it.type == "sale_return" && it.paymentMethod == "jaib")
        }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "purchase" && it.paymentMethod == "jaib" }.sumOf { it.totalAmount }
        inJ - outJ
    }
    val cumWallet = remember(transactions, dailyEntries, cardTransactions) {
        val inW = transactions.filter {
            (it.type == "sale" && it.paymentMethod == "wallet") ||
                (it.type == "payment" && it.paymentMethod == "wallet") ||
                (it.type == "purchase_return" && it.paymentMethod == "wallet")
        }.sumOf { it.amount } +
            dailyEntries.filter { it.category == "wallet_in" }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "sale" && it.paymentMethod == "wallet" }.sumOf { it.totalAmount }
        val outW = transactions.filter {
            (it.type == "purchase" && it.paymentMethod == "wallet") ||
                (it.type == "supplier_payment" && it.paymentMethod == "wallet") ||
                (it.type == "customer_disbursement" && it.paymentMethod == "wallet") ||
                (it.type == "sale_return" && it.paymentMethod == "wallet")
        }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "purchase" && it.paymentMethod == "wallet" }.sumOf { it.totalAmount }
        inW - outW
    }
    val cumTransfer = remember(transactions, dailyEntries, cardTransactions) {
        val inT = transactions.filter {
            (it.type == "sale" && it.paymentMethod == "transfer") ||
                (it.type == "payment" && it.paymentMethod == "transfer") ||
                (it.type == "purchase_return" && it.paymentMethod == "transfer")
        }.sumOf { it.amount } +
            dailyEntries.filter { it.category == "transfer_in" }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "sale" && it.paymentMethod == "transfer" }.sumOf { it.totalAmount }
        val outT = transactions.filter {
            (it.type == "purchase" && it.paymentMethod == "transfer") ||
                (it.type == "supplier_payment" && it.paymentMethod == "transfer") ||
                (it.type == "customer_disbursement" && it.paymentMethod == "transfer") ||
                (it.type == "sale_return" && it.paymentMethod == "transfer")
        }.sumOf { it.amount } +
            cardTransactions.filter { it.type == "purchase" && it.paymentMethod == "transfer" }.sumOf { it.totalAmount }
        inT - outT
    }

    val inventoryCostValue = products.sumOf { it.costPrice * it.quantity }
    val inventorySaleValue = products.sumOf { it.price * it.quantity }
    val cardsCostValue = cards.sumOf { (if (it.costPrice > 0.0) it.costPrice else it.price) * it.quantity }
    val cardsTotalValue = cards.sumOf { it.price * it.quantity }
    val totalWeightTons = products.sumOf { it.weightPerUnit * it.quantity }
    val grossCustomerReceivables = customers.filter { it.balance > 0.0 }.sumOf { it.balance }
    val customerCreditAdvances = customers.filter { it.balance < 0.0 }.sumOf { abs(it.balance) }
    val grossSupplierPayables = suppliers.filter { it.balance > 0.0 }.sumOf { it.balance }
    val supplierAdvanceCredits = suppliers.filter { it.balance < 0.0 }.sumOf { abs(it.balance) }
    val netEquity = cumCash + cumJaib + cumWallet + cumTransfer + inventoryCostValue + cardsCostValue +
        grossCustomerReceivables - customerCreditAdvances - grossSupplierPayables + supplierAdvanceCredits

    val topProducts = remember(periodTransactions) {
        periodTransactions.filter { it.type == "sale" && !it.productName.isNullOrBlank() }
            .groupBy { it.productName!! }
            .map { (name, txs) -> Triple(name, txs.sumOf { it.quantity }, txs.sumOf { it.amount }) }
            .sortedByDescending { it.third }
            .take(5)
    }

    val expiringBatches = remember(batches, now, expiryAlertDays) {
        batches.filter { b ->
            b.remainingQty > 0 && b.expiryDate != null && ((b.expiryDate - now) / 86_400_000L) <= expiryAlertDays.toLong()
        }.sortedBy { it.expiryDate }
    }

    val periodLabel = when (filterState.preset) {
        CompactDatePreset.TODAY -> strings.periodToday
        CompactDatePreset.WEEK -> strings.periodWeek
        CompactDatePreset.MONTH -> strings.periodMonth
        CompactDatePreset.YEAR -> strings.periodYear
        CompactDatePreset.SPECIFIC_DATE -> dayFormat.format(Date(filterState.fromMillis.takeIf { it > 0L } ?: now))
        CompactDatePreset.RANGE -> "${dayFormat.format(Date(filterState.fromMillis.takeIf { it > 0L } ?: now))} - ${dayFormat.format(Date(filterState.toMillis))}"
        CompactDatePreset.ALL -> strings.periodAll
    }

    fun buildActiveReportPdf(): Pair<File, String> {
        return when (activeReport) {
            ActiveReportType.TRIAL_BALANCE -> {
                val file = OfficialReportsPdfHelper.generateTrialBalancePdf(context, trialSummary)
                file to (if (isEn) "Trial Balance Report" else "تقرير ميزان المراجعة")
            }
            ActiveReportType.INCOME_STATEMENT -> {
                val title = if (isEn) "Income Statement ($periodLabel)" else "قائمة الدخل والأرباح والخسائر ($periodLabel)"
                val lines = listOf(
                    if (isEn) "Gross Sales: ${formatMoney(grossSales, currency)}" else "إجمالي المبيعات: ${formatMoney(grossSales, currency)}",
                    if (isEn) "Sales Returns: ${formatMoney(salesReturns, currency)}" else "مرتجعات المبيعات: ${formatMoney(salesReturns, currency)}",
                    if (isEn) "Net Sales: ${formatMoney(netSales, currency)}" else "صافي المبيعات: ${formatMoney(netSales, currency)}",
                    if (isEn) "COGS ($valuationMethod): ${formatMoney(netCogs, currency)}" else "تكلفة المبيعات ($valuationMethod): ${formatMoney(netCogs, currency)}",
                    if (isEn) "Gross Profit: ${formatMoney(grossProfit, currency)} (${String.format(Locale.US, "%.1f", profitMarginPct)}%)"
                    else "مجمل الربح: ${formatMoney(grossProfit, currency)} (${String.format(Locale.US, "%.1f", profitMarginPct)}%)",
                    if (isEn) "Cards Profit: ${formatMoney(periodCardProfit, currency)}" else "صافي ربح الكروت: ${formatMoney(periodCardProfit, currency)}",
                    if (isEn) "Operating Expenses: ${formatMoney(operatingExpenses, currency)}" else "المصاريف التشغيلية: ${formatMoney(operatingExpenses, currency)}",
                    if (isEn) "Net Accounting Profit: ${formatMoney(netAccountingProfit, currency)}" else "صافي الربح المحاسبي: ${formatMoney(netAccountingProfit, currency)}"
                )
                val file = PdfHelper.generateGeneralReportPdf(
                    context = context,
                    reportTitle = title,
                    summaryLines = lines,
                    transactions = periodTransactions.reversed()
                )
                file to title
            }
            ActiveReportType.INVENTORY_MOVEMENT -> {
                val title = if (isEn) "Inventory Movement Report ($valuationMethod)" else "تقرير حركة الأصناف ($valuationMethod)"
                val file = OfficialReportsPdfHelper.generateInventoryValuationPdf(
                    context = context,
                    products = products,
                    transactions = periodTransactions,
                    valuationMethod = valuationMethod
                )
                file to title
            }
        }
    }

    fun openGeneralPdfPreview() {
        val summary = listOf(
            "الفترة: $periodLabel | سياسة التقييم: $valuationMethod",
            "صافي المبيعات: ${formatMoney(netSales, currency)} (مرتجعات: ${formatMoney(salesReturns, currency)})",
            "مجمل الربح: ${formatMoney(grossProfit, currency)} (هامش ${String.format(Locale.US, "%.1f", profitMarginPct)}%)",
            "خسائر البيع دون التكلفة: ${formatMoney(belowCostLosses, currency)}",
            "المصاريف التشغيلية: ${formatMoney(operatingExpenses, currency)} | صافي الربح: ${formatMoney(netAccountingProfit, currency)}",
            "قيمة المخزون (تكلفة/بيع): ${formatMoney(inventoryCostValue, currency)} / ${formatMoney(inventorySaleValue, currency)}",
            "قيمة صندوق الكروت: ${formatMoney(cardsTotalValue, currency)} | الوزن: ${String.format(Locale.US, "%.2f", totalWeightTons)} طن",
            "ديون العملاء: ${formatMoney(grossCustomerReceivables, currency)} | مستحقات الموردين: ${formatMoney(grossSupplierPayables, currency)}",
            "صافي حقوق الملكية: ${formatMoney(netEquity, currency)}"
        )
        val file = PdfHelper.generateGeneralReportPdf(
            context = context,
            reportTitle = if (isEn) "Comprehensive Accounting Report ($periodLabel)" else "التقرير المحاسبي الشامل ($periodLabel)",
            summaryLines = summary,
            transactions = filteredTransactions.reversed()
        )
        previewFile = file to (if (isEn) "Comprehensive Report" else "التقرير المحاسبي الشامل")
    }

    var ledgerRunning = 0.0
    val chronoLedger = filteredTransactions.map { tx ->
        val signed = when (tx.type) {
            "sale", "payment", "purchase_return" -> tx.amount
            "purchase", "supplier_payment", "customer_disbursement", "sale_return" -> -tx.amount
            else -> 0.0
        }
        ledgerRunning += signed
        Triple(tx, signed, ledgerRunning)
    }
    val ledgerWithBalance = when (filterState.sortBy) {
        CompactSortBy.DATE -> if (filterState.ascending) chronoLedger else chronoLedger.reversed()
        CompactSortBy.AMOUNT -> if (filterState.ascending) chronoLedger.sortedBy { it.first.amount } else chronoLedger.sortedByDescending { it.first.amount }
        CompactSortBy.NAME -> if (filterState.ascending) chronoLedger.sortedBy { it.first.partyName } else chronoLedger.sortedByDescending { it.first.partyName }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProIcon(resId = R.drawable.ic_pro_reports, contentDescription = null, size = 26.dp)
                        Text(strings.reportsTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { searchVisible = !searchVisible }, modifier = Modifier.testTag("reports_search_toggle")) {
                        Icon(Icons.Filled.Search, contentDescription = strings.searchHint, tint = if (searchVisible) BrandGold else Color.White)
                    }
                    IconButton(onClick = { openGeneralPdfPreview() }, modifier = Modifier.testTag("reports_pdf_action")) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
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
                .testTag("reports_screen")
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("reports_tab_simple"),
                    text = {
                        Text(
                            text = if (isEn) "Simple" else "بسيط",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("reports_tab_accountant"),
                    text = {
                        Text(
                            text = if (isEn) "Advanced - Accountant" else "متقدم - للمحاسب",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CompactSearchFilterBar(
                        state = filterState,
                        onStateChange = { filterState = it },
                        visible = searchVisible,
                        showCurrencyFilter = true
                    )
                }

                if (selectedTab == 0) {
                    // Tab 0: Simple Business Summary (No complex accounting jargon)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = if (isEn) "Business Snapshot ($periodLabel)" else "ملخص النشاط ($periodLabel)",
                                    iconRes = R.drawable.ic_pro_reports,
                                    subtitle = if (isEn) "Clear overview of sales, profit, debts & stock" else "نظرة سريعة ومبسطة على المبيعات والأرباح والديون والمخزون"
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SimpleReportMetricCard(
                                        label = if (isEn) "Sales" else "المبيعات",
                                        value = formatMoney(netSales, currency),
                                        accent = BrandGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SimpleReportMetricCard(
                                        label = if (isEn) "Net Profit" else "صافي الربح",
                                        value = formatMoney(netAccountingProfit, currency),
                                        accent = if (netAccountingProfit >= 0) BrandBlue else BrandRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SimpleReportMetricCard(
                                        label = if (isEn) "Customer Debts" else "ديون العملاء",
                                        value = formatMoney(grossCustomerReceivables, currency),
                                        accent = BrandGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SimpleReportMetricCard(
                                        label = if (isEn) "Low Stock" else "نواقص المخزون",
                                        value = "$lowStockCount ${if (isEn) "items" else "صنف"}",
                                        accent = if (lowStockCount > 0) BrandRed else BrandGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Daily Cash In / Out Summary Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader(
                                    title = if (isEn) "Daily Cash In & Out" else "ملخص الدخل والخرج",
                                    iconRes = R.drawable.ic_pro_cashbox,
                                    subtitle = if (isEn) "Money collected vs paid out during $periodLabel" else "المبالغ الواردة والمصروفة خلال ($periodLabel)"
                                )
                                ReportRow(if (isEn) "Cash Collected" else "الوارد نقداً (الكاش)", formatMoney(periodCashIn, currency), BrandGreen)
                                if (periodJaibIn > 0.0) {
                                    ReportRow(if (isEn) "Jaib Wallet Inflow" else "الوارد عبر محفظة جيب", formatMoney(periodJaibIn, currency), BrandBlue)
                                }
                                if (periodWalletIn > 0.0) {
                                    ReportRow(if (isEn) "Other Wallets Inflow" else "الوارد عبر المحافظ", formatMoney(periodWalletIn, currency), BrandGold)
                                }
                                if (periodTransferIn > 0.0) {
                                    ReportRow(if (isEn) "Bank Transfers Inflow" else "الوارد عبر الحوالات", formatMoney(periodTransferIn, currency), BrandBlue)
                                }
                                HorizontalDivider()
                                ReportRow(if (isEn) "Total Collected (In)" else "إجمالي الدخل الوارد", formatMoney(periodTotalCashIn, currency), BrandGreen)
                                ReportRow(if (isEn) "Purchases & Supplier Pay" else "المشتريات وسداد الموردين", formatMoney(periodPurchasesOut, currency), BrandRed)
                                ReportRow(if (isEn) "Daily Expenses" else "المصاريف اليومية", formatMoney(operatingExpenses, currency), BrandRed)
                                HorizontalDivider()
                                val netCashPeriod = periodTotalCashIn - periodTotalCashOut
                                ReportRow(
                                    if (isEn) "Net Cash Flow" else "صافي حركة الصندوق",
                                    formatMoney(netCashPeriod, currency),
                                    if (netCashPeriod >= 0) BrandGreen else BrandRed
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val file = OfficialReportsPdfHelper.generateCashExpensesPdf(
                                                context = context,
                                                dateLabel = periodLabel,
                                                cashIn = periodCashIn,
                                                jaibIn = periodJaibIn,
                                                walletIn = periodWalletIn,
                                                expensesOut = operatingExpenses,
                                                purchasesOut = periodPurchasesOut,
                                                entries = periodEntries,
                                                cashTransactions = periodTransactions.filter { it.paymentMethod != "credit" },
                                                transferIn = periodTransferIn
                                            )
                                            previewFile = file to (if (isEn) "Cash & Expenses" else "تقرير الدخل والخرج")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Cash PDF" else "PDF الدخل والخرج", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { openGeneralPdfPreview() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Full PDF" else "التقرير الشامل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        ChannelBreakdownChart(
                            title = if (isEn) "Sales Channels ($periodLabel)" else "توزيع طرق البيع ($periodLabel)",
                            slices = channelSlices,
                            currency = currency
                        )
                    }

                    if (topProducts.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SectionHeader(if (isEn) "Top Selling Items" else "الأصناف الأكثر مبيعاً", R.drawable.ic_pro_cards)
                                    topProducts.forEachIndexed { idx, (name, qtySold, rev) ->
                                        ReportRow("${idx + 1}. $name (×$qtySold)", formatMoney(rev, currency), BrandGreen)
                                    }
                                }
                            }
                        }
                    }

                    if (expiringBatches.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = BrandRedContainer)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ProIcon(resId = R.drawable.ic_pro_alert, contentDescription = null, size = 24.dp)
                                        Text(
                                            if (isEn) "Batch Expiry Alerts within $expiryAlertDays days (${expiringBatches.size})"
                                            else "تنبيهات صلاحية الدفعات خلال $expiryAlertDays يوم (${expiringBatches.size})",
                                            fontWeight = FontWeight.Bold,
                                            color = BrandRed,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    expiringBatches.take(8).forEach { b ->
                                        val daysLeft = ((b.expiryDate!! - now) / 86_400_000L).toInt()
                                        Text(
                                            text = "• ${b.productName} [${b.remainingQty}]: ${if (daysLeft <= 0) (if (isEn) "Expired" else "منتهي الصلاحية") else (if (isEn) "$daysLeft days left" else "متبقي $daysLeft يوم")}",
                                            fontSize = 12.5.sp,
                                            color = BrandRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedTab == 1) {
                    // Tab 1: Advanced - For Accountant (Trial Balance, Income Statement, Stock Movement, Balance Sheet, Official Exports & Expandable Ledger)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = if (isEn) "Certified Accounting Reports" else "التقارير المحاسبية المعتمدة",
                                    iconRes = R.drawable.ic_pro_reports,
                                    subtitle = if (isEn) "Select a report to view table, export PDF or share via WhatsApp" else "اختر التقرير لعرض الجدول وتصدير PDF أو Excel"
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReportGeneratorChip(
                                        selected = activeReport == ActiveReportType.TRIAL_BALANCE,
                                        icon = Icons.Filled.Assessment,
                                        label = if (isEn) "Trial Balance" else "ميزان المراجعة",
                                        tag = "generate_trial_balance_btn",
                                        modifier = Modifier.weight(1f),
                                        onClick = { activeReport = ActiveReportType.TRIAL_BALANCE }
                                    )
                                    ReportGeneratorChip(
                                        selected = activeReport == ActiveReportType.INCOME_STATEMENT,
                                        icon = Icons.Filled.TrendingUp,
                                        label = if (isEn) "Income Stmt" else "قائمة الدخل",
                                        tag = "generate_income_statement_btn",
                                        modifier = Modifier.weight(1f),
                                        onClick = { activeReport = ActiveReportType.INCOME_STATEMENT }
                                    )
                                    ReportGeneratorChip(
                                        selected = activeReport == ActiveReportType.INVENTORY_MOVEMENT,
                                        icon = Icons.Filled.Inventory2,
                                        label = if (isEn) "Stock Move" else "حركة الأصناف",
                                        tag = "generate_inventory_movement_btn",
                                        modifier = Modifier.weight(1f),
                                        onClick = { activeReport = ActiveReportType.INVENTORY_MOVEMENT }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_report_table_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                when (activeReport) {
                                    ActiveReportType.TRIAL_BALANCE -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) "Trial Balance (${trialSummary.rows.size} accounts)" else "جدول ميزان المراجعة (${trialSummary.rows.size} حساب)",
                                                fontWeight = FontWeight.Bold,
                                                color = BrandBlue,
                                                fontSize = 14.5.sp
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (trialSummary.isBalanced) BrandGreen.copy(alpha = 0.14f) else BrandRedContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (trialSummary.isBalanced) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                                        contentDescription = null,
                                                        tint = if (trialSummary.isBalanced) BrandGreen else BrandRed,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = if (trialSummary.isBalanced) (if (isEn) "Balanced" else "متوازن 100%") else (if (isEn) "Diff" else "فرق"),
                                                        color = if (trialSummary.isBalanced) BrandGreen else BrandRed,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                        }

                                        ReportTableHeader(
                                            columns = listOf(
                                                (if (isEn) "Account" else "الحساب") to 1.45f,
                                                (if (isEn) "Debit" else "مدين") to 1.05f,
                                                (if (isEn) "Credit" else "دائن") to 1.05f
                                            )
                                        )

                                        if (trialSummary.rows.isEmpty()) {
                                            EmptyReportTableHint(
                                                text = if (isEn) "No journal entries recorded yet." else "لا توجد قيود محاسبية مسجلة بعد."
                                            )
                                        } else {
                                            trialSummary.rows.forEachIndexed { idx, row ->
                                                ReportTableDataRow(
                                                    cells = listOf(
                                                        Triple(row.accountName, 1.45f, MaterialTheme.colorScheme.onSurface),
                                                        Triple(formatMoney(row.totalDebit, currency), 1.05f, BrandGreen),
                                                        Triple(formatMoney(row.totalCredit, currency), 1.05f, BrandBlue)
                                                    ),
                                                    isAlternate = idx % 2 == 1
                                                )
                                            }
                                            ReportTableFooterRow(
                                                cells = listOf(
                                                    Triple(if (isEn) "Total" else "الإجمالي", 1.45f, BrandGold),
                                                    Triple(formatMoney(trialSummary.totalDebits, currency), 1.05f, Color.White),
                                                    Triple(formatMoney(trialSummary.totalCredits, currency), 1.05f, BrandGold)
                                                )
                                            )
                                        }
                                    }

                                    ActiveReportType.INCOME_STATEMENT -> {
                                        Text(
                                            text = if (isEn) "Income Statement Table ($periodLabel)" else "جدول قائمة الدخل ($periodLabel)",
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue,
                                            fontSize = 14.5.sp
                                        )

                                        ReportTableHeader(
                                            columns = listOf(
                                                (if (isEn) "Account Item" else "البند المحاسبي") to 1.65f,
                                                (if (isEn) "Amount" else "المبلغ") to 1.15f,
                                                "%" to 0.55f
                                            )
                                        )

                                        val pctOfSales: (Double) -> String = { amount ->
                                            if (netSales > 0.0) String.format(Locale.US, "%.1f%%", (amount / netSales) * 100.0) else "0%"
                                        }
                                        val plRows = buildList {
                                            add(Triple(if (isEn) "Gross Sales" else "إجمالي المبيعات", formatMoney(grossSales, currency), BrandGreen) to pctOfSales(grossSales))
                                            if (salesReturns > 0.0) {
                                                add(Triple(if (isEn) "(-) Sales Returns" else "(-) مرتجعات المبيعات", formatMoney(salesReturns, currency), BrandRed) to pctOfSales(salesReturns))
                                            }
                                            add(Triple(if (isEn) "(=) Net Sales" else "(=) صافي المبيعات", formatMoney(netSales, currency), BrandBlue) to "100%")
                                            add(Triple(if (isEn) "(-) COGS ($valuationMethod)" else "(-) تكلفة المبيعات ($valuationMethod)", formatMoney(netCogs, currency), MaterialTheme.colorScheme.onSurfaceVariant) to pctOfSales(netCogs))
                                            add(Triple(if (isEn) "(=) Gross Profit" else "(=) مجمل الربح", formatMoney(grossProfit, currency), BrandGreen) to pctOfSales(grossProfit))
                                            if (periodCardProfit != 0.0) {
                                                add(Triple(if (isEn) "(+) Cards Profit" else "(+) ربح صندوق الكروت", formatMoney(periodCardProfit, currency), BrandGreen) to pctOfSales(periodCardProfit))
                                            }
                                            add(Triple(if (isEn) "(-) Expenses" else "(-) المصاريف التشغيلية", formatMoney(operatingExpenses, currency), BrandRed) to pctOfSales(operatingExpenses))
                                        }

                                        plRows.forEachIndexed { idx, (triple, pctText) ->
                                            ReportTableDataRow(
                                                cells = listOf(
                                                    Triple(triple.first, 1.65f, MaterialTheme.colorScheme.onSurface),
                                                    Triple(triple.second, 1.15f, triple.third),
                                                    Triple(pctText, 0.55f, MaterialTheme.colorScheme.onSurfaceVariant)
                                                ),
                                                isAlternate = idx % 2 == 1
                                            )
                                        }
                                        ReportTableFooterRow(
                                            cells = listOf(
                                                Triple(if (isEn) "Net Profit" else "صافي الربح", 1.65f, BrandGold),
                                                Triple(
                                                    formatMoney(netAccountingProfit, currency),
                                                    1.15f,
                                                    if (netAccountingProfit >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                                ),
                                                Triple(pctOfSales(netAccountingProfit), 0.55f, BrandGold)
                                            )
                                        )
                                    }

                                    ActiveReportType.INVENTORY_MOVEMENT -> {
                                        Text(
                                            text = if (isEn) "Inventory Movement ($valuationMethod • ${inventoryMovementRows.size} items)" else "جدول حركة الأصناف ($valuationMethod • ${inventoryMovementRows.size} صنف)",
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue,
                                            fontSize = 14.5.sp
                                        )

                                        ReportTableHeader(
                                            columns = listOf(
                                                (if (isEn) "Item" else "الصنف") to 1.4f,
                                                (if (isEn) "In" else "وارد") to 0.55f,
                                                (if (isEn) "Out" else "صادر") to 0.55f,
                                                (if (isEn) "Stock" else "الرصيد") to 0.6f,
                                                (if (isEn) "Value" else "القيمة") to 1.05f
                                            )
                                        )

                                        if (inventoryMovementRows.isEmpty()) {
                                            EmptyReportTableHint(
                                                text = if (isEn) "No products registered in warehouse yet." else "لا توجد أصناف مسجلة في المخزون بعد."
                                            )
                                        } else {
                                            inventoryMovementRows.forEachIndexed { idx, row ->
                                                ReportTableDataRow(
                                                    cells = listOf(
                                                        Triple(row.name, 1.4f, MaterialTheme.colorScheme.onSurface),
                                                        Triple("+${row.qtyIn}", 0.55f, BrandGreen),
                                                        Triple("-${row.qtyOut}", 0.55f, BrandRed),
                                                        Triple("${row.stockQty}", 0.6f, BrandBlue),
                                                        Triple(formatMoney(row.stockValue, currency), 1.05f, MaterialTheme.colorScheme.onSurface)
                                                    ),
                                                    isAlternate = idx % 2 == 1
                                                )
                                            }
                                            ReportTableFooterRow(
                                                cells = listOf(
                                                    Triple(if (isEn) "Total Value" else "إجمالي قيمة المخزون", 2.5f, BrandGold),
                                                    Triple("${products.sumOf { it.quantity }}", 0.6f, Color.White),
                                                    Triple(formatMoney(inventoryCostValue, currency), 1.05f, BrandGold)
                                                )
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { previewFile = buildActiveReportPdf() },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("export_active_report_pdf_btn")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEn) "Export PDF" else "تصدير PDF", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            val (file, title) = buildActiveReportPdf()
                                            ShareHelper.sharePdfToWhatsApp(context, file, title)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("share_active_report_whatsapp_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEn) "WhatsApp" else "مشاركة واتساب", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Cumulative Treasury & Equity Balance Sheet
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader(
                                    title = if (isEn) "Treasury, Inventory & Equity" else "أرصدة الصناديق والميزانية التقديرية",
                                    iconRes = R.drawable.ic_pro_cashbox
                                )
                                ReportRow(if (isEn) "Cash Treasury" else "صندوق النقد التراكمي", formatMoney(cumCash, currency), BrandGreen)
                                ReportRow(if (isEn) "Jaib Wallet" else "رصيد محفظة جيب", formatMoney(cumJaib, currency), MaterialTheme.colorScheme.primary)
                                ReportRow(if (isEn) "Other Wallets" else "رصيد المحافظ الأخرى", formatMoney(cumWallet, currency), BrandGold)
                                if (cumTransfer != 0.0) {
                                    ReportRow(if (isEn) "Bank / Transfers" else "رصيد الحوالات والبنك", formatMoney(cumTransfer, currency), MaterialTheme.colorScheme.primary)
                                }
                                ReportRow(if (isEn) "Cards Vault (Cost / Sale)" else "صندوق الكروت (تكلفة / بيع)", "${formatMoney(cardsCostValue, currency)} / ${formatMoney(cardsTotalValue, currency)}", MaterialTheme.colorScheme.primary)
                                HorizontalDivider()
                                ReportRow(if (isEn) "Inventory (Cost)" else "المخزون (بالتكلفة)", formatMoney(inventoryCostValue, currency), MaterialTheme.colorScheme.primary)
                                ReportRow(if (isEn) "Inventory (Sale)" else "المخزون (بسعر البيع)", formatMoney(inventorySaleValue, currency), BrandGreen)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.Scale, contentDescription = null, tint = BrandGold, modifier = Modifier.size(16.dp))
                                        Text(if (isEn) "Total Stock Weight" else "إجمالي الوزن بالمخزون", fontSize = 13.5.sp)
                                    }
                                    Text("${String.format(Locale.US, "%.2f", totalWeightTons)} ${if (isEn) "t" else "طن"}", fontWeight = FontWeight.Bold, color = BrandGold)
                                }
                                HorizontalDivider()
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(if (isEn) "Receivables & Payables" else "الذمم المدينة والدائنة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                ReportRow(if (isEn) "Customer Receivables (Dr)" else "مستحقات لنا لدى العملاء (مدين)", formatMoney(grossCustomerReceivables, currency), BrandGreen)
                                if (customerCreditAdvances > 0.0) {
                                    ReportRow(if (isEn) "Customer Advances (Cr)" else "أرصدة دائنة للعملاء (لهم)", formatMoney(customerCreditAdvances, currency), BrandGold)
                                }
                                ReportRow(if (isEn) "Supplier Payables (Cr)" else "مستحقات علينا للموردين (دائن)", formatMoney(grossSupplierPayables, currency), BrandRed)
                                if (supplierAdvanceCredits > 0.0) {
                                    ReportRow(if (isEn) "Supplier Advances (Dr)" else "دفعات مقدمة لدى الموردين (لنا)", formatMoney(supplierAdvanceCredits, currency), BrandGreen)
                                }
                                HorizontalDivider()
                                ReportRow(if (isEn) "Estimated Net Equity" else "صافي حقوق الملكية (رأس المال)", formatMoney(netEquity, currency), MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Additional Official PDF & Excel Reports (Expandable)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { moreReportsExpanded = !moreReportsExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeader(
                                        title = if (isEn) "More Official PDF & Excel Reports" else "تقارير رسمية إضافية وملفات Excel",
                                        iconRes = R.drawable.ic_pro_reports,
                                        subtitle = if (isEn) "Batch expiry, customers, suppliers, cashbox & cards vault" else "الصلاحية، سحبيات العملاء، الموردين، الصندوق والكروت",
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (moreReportsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = BrandBlue
                                    )
                                }

                                AnimatedVisibility(visible = moreReportsExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OfficialReportButton(
                                            number = 1,
                                            title = if (isEn) "Inventory Batch Expiry Report" else "تقرير صلاحية دفعات المخزون",
                                            tag = "official_report_batch_expiry"
                                        ) {
                                            val file = OfficialReportsPdfHelper.generateBatchExpiryPdf(context, batches, expiryAlertDays)
                                            previewFile = file to (if (isEn) "Batch Expiry" else "صلاحية دفعات المخزون")
                                        }
                                        OfficialReportButton(
                                            number = 2,
                                            title = if (isEn) "Customer Item-Level Withdrawals" else "سحبيات العميل على مستوى الصنف",
                                            tag = "official_report_customer_withdrawals"
                                        ) {
                                            if (customers.isEmpty()) {
                                                Toast.makeText(context, if (isEn) "No customers found" else "لا يوجد عملاء مسجلون", Toast.LENGTH_SHORT).show()
                                            } else {
                                                showCustomerPicker = true
                                            }
                                        }
                                        OfficialReportButton(
                                            number = 3,
                                            title = if (isEn) "Customer Classification & Commitment" else "تقرير التزام وتصنيف العملاء",
                                            tag = "official_report_customer_tiers"
                                        ) {
                                            val file = OfficialReportsPdfHelper.generateCustomerClassificationPdf(context, assessments)
                                            previewFile = file to (if (isEn) "Customer Commitment" else "التزام وتصنيف العملاء")
                                        }
                                        OfficialReportButton(
                                            number = 4,
                                            title = if (isEn) "Suppliers, Credit Purchases & Payments" else "تقرير الموردين والمشتريات والمسددات",
                                            tag = "official_report_suppliers"
                                        ) {
                                            val file = OfficialReportsPdfHelper.generateSuppliersPayablesPdf(context, suppliers, transactions)
                                            previewFile = file to (if (isEn) "Suppliers Payables" else "تقرير الموردين والمشتريات")
                                        }
                                        OfficialReportButton(
                                            number = 5,
                                            title = if (isEn) "Cash Expenses & Daily Inflow/Outflow" else "تقرير المصروفات والدخل والخرج",
                                            tag = "official_report_cash_expenses"
                                        ) {
                                            val file = OfficialReportsPdfHelper.generateCashExpensesPdf(
                                                context = context,
                                                dateLabel = periodLabel,
                                                cashIn = periodCashIn,
                                                jaibIn = periodJaibIn,
                                                walletIn = periodWalletIn,
                                                expensesOut = operatingExpenses,
                                                purchasesOut = periodPurchasesOut,
                                                entries = periodEntries,
                                                cashTransactions = periodTransactions.filter { it.paymentMethod != "credit" },
                                                transferIn = periodTransferIn
                                            )
                                            previewFile = file to (if (isEn) "Cash & Expenses" else "المصروفات والدخل والخرج")
                                        }
                                        OfficialReportButton(
                                            number = 6,
                                            title = if (isEn) "Cards Vault Sales, Profit & Count" else "تقرير مبيعات وأرباح وجرد الكروت",
                                            tag = "official_report_cards_vault"
                                        ) {
                                            val file = PdfHelper.generateCardsVaultFullPdf(context, cards, periodCardTxs)
                                            previewFile = file to (if (isEn) "Cards Vault Report" else "تقرير صندوق الكروت الشامل")
                                        }

                                        HorizontalDivider()

                                        Button(
                                            onClick = { openGeneralPdfPreview() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("export_general_pdf_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold)
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf)
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (isEn) "Comprehensive Report PDF" else "معاينة التقرير الشامل (PDF)")
                                        }

                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        try {
                                                            val file = withContext(Dispatchers.IO) {
                                                                ExcelHelper.exportTransactions(context, filteredTransactions)
                                                            }
                                                            ShareHelper.shareExcel(context, file)
                                                        } catch (_: Exception) {
                                                            Toast.makeText(context, if (isEn) "Export failed" else "تعذر تصدير العمليات", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                            ) {
                                                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isEn) "Ledger Excel" else "العمليات Excel", fontSize = 11.5.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        try {
                                                            val file = withContext(Dispatchers.IO) {
                                                                ExcelHelper.exportProducts(context, products)
                                                            }
                                                            ShareHelper.shareExcel(context, file)
                                                        } catch (_: Exception) {
                                                            Toast.makeText(context, if (isEn) "Export failed" else "تعذر تصدير المخزون", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                            ) {
                                                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isEn) "Stock Excel" else "المخزون Excel", fontSize = 11.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible General Ledger & Operations inside Accountant Tab
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { ledgerExpanded = !ledgerExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeader(
                                        title = if (isEn) "Operations Ledger (${filteredTransactions.size})" else "سجل القيود والعمليات (${filteredTransactions.size})",
                                        iconRes = R.drawable.ic_pro_reports,
                                        subtitle = if (isEn) "Tap to expand detailed ledger & PDF actions" else "اضغط لعرض دفتر العمليات المفصل وعكس القيود",
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (ledgerExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = BrandBlue
                                    )
                                }
                            }
                        }
                    }

                    if (ledgerExpanded) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "all" to strings.periodAll,
                                        "sale" to if (isEn) "Sales" else "مبيعات",
                                        "purchase" to if (isEn) "Purchases" else "مشتريات",
                                        "return" to if (isEn) "Returns" else "مرتجعات",
                                        "payment" to if (isEn) "Vouchers" else "سندات",
                                        "adjustment" to if (isEn) "Adjustments" else "جرد"
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = typeFilter == key,
                                            onClick = { typeFilter = key },
                                            label = { Text(label, fontSize = 11.5.sp) }
                                        )
                                    }
                                }
                                StatementTableHeader(
                                    colDate = strings.colDate,
                                    colStatement = strings.colStatement,
                                    colMovement = strings.colMovement,
                                    colBalance = strings.colBalance
                                )
                            }
                        }

                        if (ledgerWithBalance.isEmpty()) {
                            item {
                                Text(
                                    text = if (isEn) "No matching transactions found." else "لا توجد عمليات مسجلة مطابقة للبحث أو التاريخ المحدد.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            itemsIndexed(ledgerWithBalance, key = { _, triple -> triple.first.id }) { idx, (tx, signed, runBal) ->
                                val txCurr = tx.currency.ifBlank { currency }
                                val stmt = when (tx.type) {
                                    "sale" -> "${if (isEn) "Sale" else "بيع"}: ${tx.productName ?: "-"} (×${tx.quantity})"
                                    "purchase" -> "${if (isEn) "Purchase" else "شراء"}: ${tx.productName ?: "-"} (×${tx.quantity})"
                                    "sale_return" -> "${if (isEn) "Sale Return" else "مرتجع بيع"}: ${tx.productName ?: "-"} (×${tx.quantity})"
                                    "purchase_return" -> "${if (isEn) "Purch. Return" else "مرتجع شراء"}: ${tx.productName ?: "-"} (×${tx.quantity})"
                                    "payment" -> if (isEn) "Receipt Voucher" else "سند قبض"
                                    "supplier_payment" -> if (isEn) "Payment Voucher" else "سند صرف"
                                    "customer_disbursement" -> if (isEn) "Cust. Disbursement" else "سند صرف لعميل"
                                    "adjustment" -> "${if (isEn) "Stocktake" else "تسوية جرد"}: ${tx.productName ?: "-"}"
                                    else -> tx.type
                                }
                                val payTag = when (tx.paymentMethod) {
                                    "credit" -> if (isEn) "Credit" else "آجل"
                                    "jaib" -> if (isEn) "Jaib" else "جيب"
                                    "wallet" -> if (isEn) "Wallet" else "محفظة"
                                    "transfer" -> if (isEn) "Transfer" else "حوالة"
                                    else -> if (isEn) "Cash" else "نقدي"
                                }
                                val sub = listOfNotNull(
                                    tx.partyName.takeIf { it.isNotBlank() },
                                    tx.invoiceRef.takeIf { it.isNotBlank() },
                                    payTag
                                ).joinToString(" • ")

                                val isInvoice = tx.type in listOf("sale", "purchase", "sale_return", "purchase_return") && tx.invoiceRef.isNotBlank()
                                val actions = buildList {
                                    if (isInvoice) {
                                        add(StatementRowAction(if (isEn) "Edit Invoice" else "تعديل الفاتورة") {
                                            onEditInvoice(tx.invoiceRef)
                                        })
                                    }
                                    add(StatementRowAction(if (isEn) "Preview PDF" else "معاينة PDF / طباعة") {
                                        val file = if (tx.type in listOf("payment", "supplier_payment", "customer_disbursement")) {
                                            PdfHelper.generateVoucherPdf(context, tx)
                                        } else {
                                            PdfHelper.generateInvoicePdf(context, tx)
                                        }
                                        previewFile = file to (tx.invoiceRef.ifBlank { stmt })
                                    })
                                    add(StatementRowAction(if (isEn) "Reverse & Delete" else "عكس القيد وحذف", isDestructive = true) {
                                        txToDelete = tx
                                    })
                                }

                                StatementTableRow(
                                    dateText = shortDateFmt.format(Date(tx.date)),
                                    statement = stmt,
                                    subStatement = sub,
                                    movementText = "${if (signed >= 0) "+" else "-"}${formatMoney(tx.amount, txCurr)}",
                                    movementColor = if (signed >= 0) BrandGreen else BrandRed,
                                    balanceText = formatMoney(runBal, currency),
                                    balanceColor = if (runBal >= 0) MaterialTheme.colorScheme.primary else BrandRed,
                                    isAlternate = idx % 2 == 1,
                                    actions = actions
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(
            file = file,
            title = title,
            onDismiss = { previewFile = null }
        )
    }

    if (showCustomerPicker) {
        SearchableEntityPickerDialog(
            title = if (isEn) "Select Customer for Withdrawals PDF" else "ابحث واختر العميل لتقرير السحبيات",
            items = customers,
            itemKey = { it.id },
            itemTitle = { it.name },
            itemSubtitle = { cust ->
                "${cust.phone.ifBlank { "-" }} • ${if (isEn) "Bal" else "الرصيد"}: ${formatMoney(cust.balance, currency)}"
            },
            itemSearchText = { "${it.name} ${it.phone}" },
            onSelect = { cust ->
                val custTxs = transactions.filter { it.partyId == cust.id }
                val file = OfficialReportsPdfHelper.generateCustomerWithdrawalsPdf(context, cust.name, custTxs)
                previewFile = file to (if (isEn) "Withdrawals: ${cust.name}" else "سحبيات: ${cust.name}")
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text("تأكيد حذف وعكس العملية", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف هذه العملية (وجميع بنود الفاتورة المرتبطة بها) وعكس أثرها على المخزون والدفعات وأرصدة الحسابات والقيود المحاسبية. هل تريد المتابعة؟") },
            dismissButton = { TextButton(onClick = { txToDelete = null }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.reverseAndDeleteTransaction(txToDelete!!)
                        txToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("حذف وعكس") }
            }
        )
    }
}

private data class InventoryMovementTableRow(
    val name: String,
    val qtyIn: Int,
    val qtyOut: Int,
    val stockQty: Int,
    val stockValue: Double
)

@Composable
private fun ReportGeneratorChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) BrandBlue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.2.dp, if (selected) BrandGold else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(54.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BrandGold else BrandBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReportTableHeader(columns: List<Pair<String, Float>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BrandBlue, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEachIndexed { idx, (label, weight) ->
            Text(
                text = label,
                color = if (idx == 0) Color.White else BrandGold,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (idx == 0) TextAlign.Start else TextAlign.End,
                modifier = Modifier
                    .weight(weight)
                    .padding(horizontal = 3.dp)
            )
        }
    }
}

@Composable
private fun ReportTableDataRow(
    cells: List<Triple<String, Float, Color>>,
    isAlternate: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isAlternate) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                else Color.Transparent
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEachIndexed { idx, (text, weight, color) ->
            Text(
                text = text,
                color = color,
                fontSize = 10.5.sp,
                fontWeight = if (idx == 0) FontWeight.Medium else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (idx == 0) TextAlign.Start else TextAlign.End,
                modifier = Modifier
                    .weight(weight)
                    .padding(horizontal = 3.dp)
            )
        }
    }
}

@Composable
private fun ReportTableFooterRow(
    cells: List<Triple<String, Float, Color>>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BrandBlue, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEachIndexed { idx, (text, weight, color) ->
            Text(
                text = text,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (idx == 0) TextAlign.Start else TextAlign.End,
                modifier = Modifier
                    .weight(weight)
                    .padding(horizontal = 3.dp)
            )
        }
    }
}

@Composable
private fun SimpleReportMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyReportTableHint(text: String) {
    Surface(
        shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp)
        )
    }
}

@Composable
private fun OfficialReportButton(
    number: Int,
    title: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "$number",
                        color = BrandGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = null,
                tint = BrandRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = valueColor)
    }
}
