package com.bmsoft.tajerlite.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.DailyEntry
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
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.example.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyCashReportScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val dailyEntries by vm.dailyEntries.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current

    var selectedDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEntryDialog by remember { mutableStateOf(false) }
    var defaultEntryCategory by remember { mutableStateOf("cash_in") }
    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val dayFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.US) }

    val (dayStart, dayEnd) = remember(selectedDateMillis) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        start to cal.timeInMillis
    }

    val dayTransactions = remember(transactions, dayStart, dayEnd, filterState, currency) {
        transactions.filter { tx ->
            val inPeriod = if (filterState.preset == CompactDatePreset.ALL) {
                tx.date in dayStart until dayEnd
            } else true
            inPeriod && matchesCompactFilter(
                dateMillis = tx.date,
                searchableTexts = listOf(tx.partyName, tx.note, tx.invoiceRef, tx.paymentMethod),
                filter = filterState,
                currency = tx.currency.ifBlank { currency }
            )
        }
    }
    val dayEntries = remember(dailyEntries, dayStart, dayEnd, filterState) {
        dailyEntries.filter { e ->
            val inPeriod = if (filterState.preset == CompactDatePreset.ALL) {
                e.date in dayStart until dayEnd
            } else true
            inPeriod && matchesCompactFilter(
                dateMillis = e.date,
                searchableTexts = listOf(e.category, e.note),
                filter = filterState
            )
        }
    }

    val cashIn = dayTransactions.filter {
        (it.type == "sale" && it.paymentMethod == "cash") ||
            (it.type == "payment" && it.paymentMethod == "cash") ||
            (it.type == "purchase_return" && it.paymentMethod == "cash")
    }.sumOf { it.amount } + dayEntries.filter { it.category == "cash_in" }.sumOf { it.amount }

    val jaibIn = dayTransactions.filter {
        (it.type == "sale" && it.paymentMethod == "jaib") ||
            (it.type == "payment" && it.paymentMethod == "jaib") ||
            (it.type == "purchase_return" && it.paymentMethod == "jaib")
    }.sumOf { it.amount } + dayEntries.filter { it.category == "jaib_in" }.sumOf { it.amount }

    val walletIn = dayTransactions.filter {
        (it.type == "sale" && it.paymentMethod == "wallet") ||
            (it.type == "payment" && it.paymentMethod == "wallet") ||
            (it.type == "purchase_return" && it.paymentMethod == "wallet")
    }.sumOf { it.amount } + dayEntries.filter { it.category == "wallet_in" }.sumOf { it.amount }

    val transferIn = dayTransactions.filter {
        (it.type == "sale" && it.paymentMethod == "transfer") ||
            (it.type == "payment" && it.paymentMethod == "transfer") ||
            (it.type == "purchase_return" && it.paymentMethod == "transfer")
    }.sumOf { it.amount } + dayEntries.filter { it.category == "transfer_in" }.sumOf { it.amount }

    val totalIncome = cashIn + jaibIn + walletIn + transferIn

    val expensesOut = dayEntries.filter { it.category == "expense_out" }.sumOf { it.amount } +
        dayTransactions.filter { it.type == "supplier_payment" && it.partyId == 0L && it.paymentMethod != "credit" }.sumOf { it.amount }
    val purchasesOut = dayTransactions.filter {
        (it.type == "purchase" && it.paymentMethod != "credit") ||
            (it.type == "supplier_payment" && it.partyId != 0L && it.paymentMethod != "credit") ||
            (it.type == "customer_disbursement" && it.paymentMethod != "credit") ||
            (it.type == "sale_return" && it.paymentMethod != "credit")
    }.sumOf { it.amount } + dayEntries.filter { it.category == "purchase_out" }.sumOf { it.amount }

    val totalOutcome = expensesOut + purchasesOut
    val netDay = totalIncome - totalOutcome
    val dateLabel = when (filterState.preset) {
        CompactDatePreset.ALL -> dayFormat.format(Date(selectedDateMillis))
        CompactDatePreset.TODAY -> strings.periodToday
        CompactDatePreset.WEEK -> strings.periodWeek
        CompactDatePreset.MONTH -> strings.periodMonth
        CompactDatePreset.YEAR -> strings.periodYear
        CompactDatePreset.SPECIFIC_DATE -> dayFormat.format(Date(filterState.fromMillis.takeIf { it > 0L } ?: selectedDateMillis))
        CompactDatePreset.RANGE -> "${dayFormat.format(Date(filterState.fromMillis.takeIf { it > 0L } ?: selectedDateMillis))} - ${dayFormat.format(Date(filterState.toMillis))}"
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(strings.dailyCashTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("daily_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { searchVisible = !searchVisible }) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = if (searchVisible) BrandGold else Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            val cashTxs = dayTransactions.filter { it.paymentMethod != "credit" }
                            val file = OfficialReportsPdfHelper.generateCashExpensesPdf(
                                context = context,
                                dateLabel = dateLabel,
                                cashIn = cashIn,
                                jaibIn = jaibIn,
                                walletIn = walletIn,
                                expensesOut = expensesOut,
                                purchasesOut = purchasesOut,
                                entries = dayEntries,
                                cashTransactions = cashTxs,
                                transferIn = transferIn
                            )
                            previewFile = file to (if (isEn) "Income & Expenses ($dateLabel)" else "تقرير الدخل والمصروفات ($dateLabel)")
                        },
                        modifier = Modifier.testTag("daily_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .testTag("daily_cash_report_screen"),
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

            item {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = if (isEn) "Pick Date" else "اختر التاريخ")
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Report Period: $dateLabel" else "تاريخ التقرير: $dateLabel", fontWeight = FontWeight.Bold)
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(if (isEn) "1. Income (Cash + Jaib + Wallets + Transfers)" else "أولاً: الدخل (النقد + جيب + المحافظ + الحوالات)", R.drawable.ic_pro_profit)
                        DailyLineRow(if (isEn) "Cash (Box)" else "النقد (الصندوق)", cashIn, currency, BrandGreen)
                        DailyLineRow(if (isEn) "Jaib Wallet" else "عمليات محفظة جيب", jaibIn, currency, MaterialTheme.colorScheme.primary)
                        DailyLineRow(if (isEn) "Other Wallets" else "المحافظ الأخرى", walletIn, currency, BrandGold)
                        if (transferIn > 0.0) {
                            DailyLineRow(if (isEn) "Transfers / Bank" else "الحوالات والبنك", transferIn, currency, MaterialTheme.colorScheme.secondary)
                        }
                        HorizontalDivider()
                        DailyLineRow(if (isEn) "Total Income" else "إجمالي الدخل", totalIncome, currency, BrandGreen, bold = true)
                    }
                }
            }

            item {
                ChannelBreakdownChart(
                    title = if (isEn) "Income Channels ($dateLabel)" else "توزيع قنوات الدخل ($dateLabel)",
                    slices = listOfNotNull(
                        ChannelSlice(if (isEn) "Cash" else "النقد", cashIn, ChannelCashColor),
                        ChannelSlice(if (isEn) "Jaib" else "محفظة جيب", jaibIn, ChannelJaibColor),
                        ChannelSlice(if (isEn) "Wallets" else "المحافظ الأخرى", walletIn, ChannelWalletColor),
                        if (transferIn > 0.0) ChannelSlice(if (isEn) "Transfers" else "الحوالات", transferIn, ChannelCreditColor) else null
                    ),
                    currency = currency
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isEn) "2. Outcome (Expenses + Purchases)" else "ثانياً: الخرج (المصاريف + المشتريات والصرف)", fontWeight = FontWeight.Bold, color = BrandRed, fontSize = 15.sp)
                        DailyLineRow(if (isEn) "Expenses" else "المصاريف", expensesOut, currency, BrandRed)
                        DailyLineRow(if (isEn) "Purchases & Vouchers" else "المشتريات وسندات الصرف", purchasesOut, currency, BrandRed)
                        HorizontalDivider()
                        DailyLineRow(if (isEn) "Total Outcome" else "إجمالي الخرج", totalOutcome, currency, BrandRed, bold = true)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "Final Net Day" else "صافي اليوم النهائي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 16.sp)
                        Text(
                            text = formatMoney(netDay, currency),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = if (netDay >= 0) BrandGreen else BrandRed
                        )
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            defaultEntryCategory = "cash_in"
                            showEntryDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_daily_income_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Add Income" else "إضافة دخل يدوي", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            defaultEntryCategory = "expense_out"
                            showEntryDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_daily_outcome_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Add Expense" else "إضافة مصروف/شراء", fontSize = 12.sp)
                    }
                }
            }

            item {
                Text(
                    text = if (isEn) "Manual Journal Entries (${dayEntries.size})" else "كشف القيود اليدوية (${dayEntries.size})",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp
                )
            }

            item {
                StatementTableHeader(
                    colDate = strings.colDate,
                    colStatement = strings.colStatement,
                    colMovement = strings.colMovement,
                    colBalance = if (isEn) "Balance" else "الرصيد"
                )
            }

            if (dayEntries.isEmpty()) {
                item {
                    Text(
                        text = if (isEn) "No manual entries recorded in this period." else "لا توجد قيود يدوية مسجلة في هذه الفترة.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                var running = 0.0
                val chronoPairs = dayEntries.sortedBy { it.date }.map { e ->
                    val isIn = e.category in listOf("cash_in", "jaib_in", "wallet_in", "transfer_in")
                    running += if (isIn) e.amount else -e.amount
                    e to running
                }
                val sortedPairs = when (filterState.sortBy) {
                    CompactSortBy.DATE -> if (filterState.ascending) chronoPairs else chronoPairs.reversed()
                    CompactSortBy.AMOUNT -> if (filterState.ascending) chronoPairs.sortedBy { it.first.amount } else chronoPairs.sortedByDescending { it.first.amount }
                    CompactSortBy.NAME -> if (filterState.ascending) chronoPairs.sortedBy { it.first.note.ifBlank { it.first.category } } else chronoPairs.sortedByDescending { it.first.note.ifBlank { it.first.category } }
                }

                itemsIndexed(sortedPairs, key = { _, p -> p.first.id }) { idx, (entry, runBal) ->
                    val isIn = entry.category in listOf("cash_in", "jaib_in", "wallet_in", "transfer_in")
                    val catTitle = when (entry.category) {
                        "cash_in" -> if (isEn) "Cash In" else "دخل نقدي"
                        "jaib_in" -> if (isEn) "Jaib Wallet" else "محفظة جيب"
                        "wallet_in" -> if (isEn) "Other Wallets" else "محافظ أخرى"
                        "transfer_in" -> if (isEn) "Transfer / Bank" else "حوالات وبنك"
                        "expense_out" -> if (isEn) "Expense" else "مصروف"
                        "purchase_out" -> if (isEn) "Purchases" else "مشتريات"
                        else -> entry.category
                    }
                    StatementTableRow(
                        dateText = timeFormat.format(Date(entry.date)),
                        statement = entry.note.ifBlank { catTitle },
                        subStatement = catTitle,
                        movementText = "${if (isIn) "+" else "-"}${formatMoney(entry.amount, currency)}",
                        movementColor = if (isIn) BrandGreen else BrandRed,
                        balanceText = formatMoney(runBal, currency),
                        balanceColor = if (runBal >= 0) MaterialTheme.colorScheme.primary else BrandRed,
                        isAlternate = idx % 2 == 1,
                        actions = listOf(
                            StatementRowAction(if (isEn) "Preview PDF Report" else "معاينة التقرير PDF") {
                                val cashTxs = dayTransactions.filter { it.paymentMethod != "credit" }
                                val file = OfficialReportsPdfHelper.generateCashExpensesPdf(
                                    context = context,
                                    dateLabel = dateLabel,
                                    cashIn = cashIn,
                                    jaibIn = jaibIn,
                                    walletIn = walletIn,
                                    expensesOut = expensesOut,
                                    purchasesOut = purchasesOut,
                                    entries = dayEntries,
                                    cashTransactions = cashTxs,
                                    transferIn = transferIn
                                )
                                previewFile = file to (if (isEn) "Income & Expenses ($dateLabel)" else "تقرير الدخل والمصروفات ($dateLabel)")
                            },
                            StatementRowAction(if (isEn) "Delete Entry" else "حذف القيد", isDestructive = true) {
                                vm.deleteDailyEntry(entry)
                            }
                        )
                    )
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

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = datePickerState) }
    }

    if (showEntryDialog) {
        var category by remember(defaultEntryCategory) { mutableStateOf(defaultEntryCategory) }
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        val categories = listOf(
            "cash_in" to (if (isEn) "Cash (In)" else "نقد (دخل)"),
            "jaib_in" to (if (isEn) "Jaib (In)" else "محفظة جيب (دخل)"),
            "wallet_in" to (if (isEn) "Wallets (In)" else "محافظ أخرى (دخل)"),
            "transfer_in" to (if (isEn) "Transfer (In)" else "حوالات (دخل)"),
            "expense_out" to (if (isEn) "Expenses (Out)" else "مصروفات (خرج)"),
            "purchase_out" to (if (isEn) "Purchases (Out)" else "مشتريات (خرج)")
        )

        AlertDialog(
            onDismissRequest = { showEntryDialog = false },
            title = { Text(if (isEn) "Daily Income / Expense Entry" else "تسجيل قيد دخل / خرج يومي", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isEn) "Category:" else "اختر البند:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { (key, label) ->
                                    FilterChip(
                                        selected = category == key,
                                        onClick = { category = key },
                                        label = { Text(label, fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text(if (isEn) "Amount ($currency)" else "المبلغ ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (isEn) "Note / Statement (Optional)" else "ملاحظة / البيان (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showEntryDialog = false }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            vm.addDailyEntry(
                                DailyEntry(
                                    category = category,
                                    amount = amt,
                                    note = note.trim(),
                                    date = selectedDateMillis
                                )
                            )
                            showEntryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text(strings.saveLabel) }
            }
        )
    }
}

@Composable
private fun DailyLineRow(label: String, value: Double, currency: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = if (bold) 15.sp else 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = formatMoney(value, currency),
            fontSize = if (bold) 16.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
