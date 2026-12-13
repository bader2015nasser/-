package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.bmsoft.tajerlite.data.Transaction
import com.bmsoft.tajerlite.ui.components.CompactFilterState
import com.bmsoft.tajerlite.ui.components.CompactSearchFilterBar
import com.bmsoft.tajerlite.ui.components.CompactSortBy
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.SUPPORTED_CURRENCIES
import com.bmsoft.tajerlite.ui.components.SearchableEntityPickerDialog
import com.bmsoft.tajerlite.ui.components.SearchablePickerField
import com.bmsoft.tajerlite.ui.components.StatementRowAction
import com.bmsoft.tajerlite.ui.components.StatementTableHeader
import com.bmsoft.tajerlite.ui.components.StatementTableRow
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.components.matchesCompactFilter
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandGreenContainer
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.BrandRedContainer
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.bmsoft.tajerlite.utils.PdfHelper
import com.bmsoft.tajerlite.utils.TabularPdfRow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VouchersScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val defaultCurrency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current

    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var voucherTypeFilter by remember { mutableStateOf("all") } // all, payment, supplier_payment

    var showCreateDialog by remember { mutableStateOf(false) }
    var createIsReceipt by remember { mutableStateOf(true) }
    var voucherToDelete by remember { mutableStateOf<Transaction?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val allVouchers = remember(transactions) {
        transactions.filter { it.type in listOf("payment", "supplier_payment", "customer_disbursement") }
    }

    val filteredVouchers = remember(allVouchers, filterState, voucherTypeFilter, defaultCurrency) {
        allVouchers.filter { tx ->
            val inType = when (voucherTypeFilter) {
                "all" -> true
                "payment" -> tx.type == "payment"
                else -> tx.type == "supplier_payment" || tx.type == "customer_disbursement"
            }
            inType && matchesCompactFilter(
                dateMillis = tx.date,
                searchableTexts = listOf(tx.partyName, tx.note, tx.invoiceRef),
                filter = filterState,
                currency = tx.currency.ifBlank { defaultCurrency }
            )
        }.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
    }

    val totalReceipts = filteredVouchers.filter { it.type == "payment" }.sumOf { it.amount }
    val totalPayments = filteredVouchers.filter { it.type == "supplier_payment" || it.type == "customer_disbursement" }.sumOf { it.amount }
    val shortDateFmt = remember { SimpleDateFormat("MM/dd", Locale.US) }
    val fullDateFmt = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(strings.vouchersTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("vouchers_back_button")) {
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
                    IconButton(onClick = {
                        var running = 0.0
                        val rows = filteredVouchers.map { tx ->
                            val isReceipt = tx.type == "payment"
                            running += if (isReceipt) tx.amount else -tx.amount
                            val curr = tx.currency.ifBlank { defaultCurrency }
                            TabularPdfRow(
                                date = fullDateFmt.format(Date(tx.date)),
                                statement = "${if (isReceipt) "سند قبض" else "سند صرف"}: ${tx.partyName} [${tx.invoiceRef}]",
                                movement = "${if (isReceipt) "+" else "-"}${formatMoney(tx.amount, curr)}",
                                balance = formatMoney(running, defaultCurrency),
                                isPositive = isReceipt
                            )
                        }
                        val file = OfficialReportsPdfHelper.generateTabularStatementPdf(
                            context = context,
                            title = "كشف سندات القبض والصرف",
                            subtitle = "عدد السندات: ${rows.size}",
                            summaryLines = listOf(
                                "إجمالي سندات القبض: ${formatMoney(totalReceipts, defaultCurrency)}",
                                "إجمالي سندات الصرف: ${formatMoney(totalPayments, defaultCurrency)}",
                                "صافي حركة السندات: ${formatMoney(totalReceipts - totalPayments, defaultCurrency)}"
                            ),
                            rows = rows,
                            filePrefix = "vouchers_log"
                        )
                        previewFile = file to "كشف سندات القبض والصرف"
                    }) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    createIsReceipt = true
                    showCreateDialog = true
                },
                containerColor = BrandGold,
                modifier = Modifier.testTag("new_voucher_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "سند جديد", tint = Color(0xFF0A2458))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            CompactSearchFilterBar(
                state = filterState,
                onStateChange = { filterState = it },
                visible = searchVisible,
                showCurrencyFilter = true
            )

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            createIsReceipt = true
                            showCreateDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                    ) {
                        Text("إصدار سند قبض", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            createIsReceipt = false
                            showCreateDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                    ) {
                        Text("إصدار سند صرف", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = BrandGreenContainer
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text("إجمالي القبض", fontSize = 10.5.sp, color = Color(0xFF0C5E39))
                            Text(formatMoney(totalReceipts, defaultCurrency), fontWeight = FontWeight.Bold, color = BrandGreen, fontSize = 13.sp)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = BrandRedContainer
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text("إجمالي الصرف", fontSize = 10.5.sp, color = BrandRed)
                            Text(formatMoney(totalPayments, defaultCurrency), fontWeight = FontWeight.Bold, color = BrandRed, fontSize = 13.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "الكل (${allVouchers.size})",
                        "payment" to "سندات قبض",
                        "supplier_payment" to "سندات صرف"
                    ).forEach { (k, label) ->
                        FilterChip(
                            selected = voucherTypeFilter == k,
                            onClick = { voucherTypeFilter = k },
                            label = { Text(label, fontSize = 11.5.sp) }
                        )
                    }
                }
            }

            StatementTableHeader(
                colDate = strings.colDate,
                colStatement = strings.colStatement,
                colMovement = strings.colMovement,
                colBalance = strings.colBalance
            )

            if (filteredVouchers.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لا توجد سندات مطابقة للبحث", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                var running = 0.0
                val chronoRows = filteredVouchers.map { tx ->
                    val isReceipt = tx.type == "payment"
                    running += if (isReceipt) tx.amount else -tx.amount
                    tx to running
                }
                val rowsWithRunning = when (filterState.sortBy) {
                    CompactSortBy.DATE -> if (filterState.ascending) chronoRows else chronoRows.reversed()
                    CompactSortBy.AMOUNT -> if (filterState.ascending) chronoRows.sortedBy { it.first.amount } else chronoRows.sortedByDescending { it.first.amount }
                    CompactSortBy.NAME -> if (filterState.ascending) chronoRows.sortedBy { it.first.partyName } else chronoRows.sortedByDescending { it.first.partyName }
                }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(rowsWithRunning, key = { _, pair -> pair.first.id }) { idx, (tx, runBal) ->
                        val isReceipt = tx.type == "payment"
                        val txCurr = tx.currency.ifBlank { defaultCurrency }
                        val ref = tx.invoiceRef.ifBlank { "${if (isReceipt) "RV" else "PV"}-${tx.id}" }
                        val typeLabel = when (tx.type) {
                            "payment" -> if (isEn) "Receipt" else "سند قبض"
                            "customer_disbursement" -> if (isEn) "Cust. Disb." else "صرف لعميل"
                            else -> if (isEn) "Payment" else "سند صرف"
                        }

                        StatementTableRow(
                            dateText = shortDateFmt.format(Date(tx.date)),
                            statement = "$typeLabel • ${tx.partyName}",
                            subStatement = listOfNotNull(ref, tx.note.takeIf { it.isNotBlank() }).joinToString(" • "),
                            movementText = "${if (isReceipt) "+" else "-"}${formatMoney(tx.amount, txCurr)}",
                            movementColor = if (isReceipt) BrandGreen else BrandRed,
                            balanceText = formatMoney(runBal, defaultCurrency),
                            balanceColor = if (runBal >= 0) MaterialTheme.colorScheme.primary else BrandRed,
                            isAlternate = idx % 2 == 1,
                            actions = listOf(
                                StatementRowAction(if (isEn) "Preview / Print PDF" else "معاينة / طباعة السند PDF") {
                                    val file = PdfHelper.generateVoucherPdf(context, tx)
                                    previewFile = file to "سند مالي رقم $ref"
                                },
                                StatementRowAction(if (isEn) "Reverse & Delete" else "حذف وعكس السند", isDestructive = true) {
                                    voucherToDelete = tx
                                }
                            )
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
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

    if (showCreateDialog) {
        var isReceipt by remember(createIsReceipt) { mutableStateOf(createIsReceipt) }
        var targetMode by remember(createIsReceipt) { mutableStateOf(if (createIsReceipt) "customer" else "supplier") }
        var selectedPartyId by remember { mutableStateOf<Long?>(null) }
        var customPartyName by remember { mutableStateOf("") }
        var partyExpanded by remember { mutableStateOf(false) }
        var amountStr by remember { mutableStateOf("") }
        var selectedChannel by remember { mutableStateOf("cash") }
        var selectedCurrency by remember { mutableStateOf(defaultCurrency) }
        var note by remember { mutableStateOf("") }
        var voucherDate by remember { mutableStateOf(System.currentTimeMillis()) }
        var showDatePicker by remember { mutableStateOf(false) }

        val dateFmt = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    if (isReceipt) "إصدار سند قبض جديد" else "إصدار سند صرف جديد",
                    fontWeight = FontWeight.Bold,
                    color = if (isReceipt) BrandGreen else BrandRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isReceipt,
                            onClick = { isReceipt = true; targetMode = "customer"; selectedPartyId = null },
                            label = { Text("سند قبض") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !isReceipt,
                            onClick = { isReceipt = false; targetMode = "supplier"; selectedPartyId = null },
                            label = { Text("سند صرف") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isReceipt) {
                            FilterChip(
                                selected = targetMode == "customer",
                                onClick = { targetMode = "customer"; selectedPartyId = null },
                                label = { Text("من عميل", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = targetMode == "general",
                                onClick = { targetMode = "general"; selectedPartyId = null },
                                label = { Text("جهة عامة", fontSize = 11.sp) }
                            )
                        } else {
                            FilterChip(
                                selected = targetMode == "supplier",
                                onClick = { targetMode = "supplier"; selectedPartyId = null },
                                label = { Text("لمورد", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = targetMode == "customer",
                                onClick = { targetMode = "customer"; selectedPartyId = null },
                                label = { Text("لعميل (صرف)", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = targetMode == "general",
                                onClick = { targetMode = "general"; selectedPartyId = null },
                                label = { Text("جهة عامة / مصروف", fontSize = 11.sp) }
                            )
                        }
                    }

                    if (targetMode != "general") {
                        val isCustTarget = targetMode == "customer"
                        val listLabel = if (isCustTarget) {
                            customers.find { it.id == selectedPartyId }?.name ?: ""
                        } else {
                            suppliers.find { it.id == selectedPartyId }?.name ?: ""
                        }
                        SearchablePickerField(
                            value = listLabel,
                            label = if (isCustTarget) {
                                if (isEn) "Select Customer" else "اختر العميل"
                            } else {
                                if (isEn) "Select Supplier" else "اختر المورد"
                            },
                            placeholder = if (isEn) "Tap to search..." else "اضغط للبحث والاختيار...",
                            onClick = { partyExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (partyExpanded) {
                            if (isCustTarget) {
                                SearchableEntityPickerDialog(
                                    title = if (isEn) "Select Customer" else "اختر العميل",
                                    items = customers,
                                    itemKey = { it.id },
                                    itemTitle = { it.name },
                                    itemSubtitle = { "${it.phone.ifBlank { "-" }} • ${formatMoney(it.balance, defaultCurrency)}" },
                                    itemSearchText = { "${it.name} ${it.phone}" },
                                    onSelect = { c ->
                                        selectedPartyId = c.id
                                        customPartyName = c.name
                                    },
                                    onDismiss = { partyExpanded = false }
                                )
                            } else {
                                SearchableEntityPickerDialog(
                                    title = if (isEn) "Select Supplier" else "اختر المورد",
                                    items = suppliers,
                                    itemKey = { it.id },
                                    itemTitle = { it.name },
                                    itemSubtitle = { "${it.phone.ifBlank { "-" }} • ${formatMoney(it.balance, defaultCurrency)}" },
                                    itemSearchText = { "${it.name} ${it.phone}" },
                                    onSelect = { s ->
                                        selectedPartyId = s.id
                                        customPartyName = s.name
                                    },
                                    onDismiss = { partyExpanded = false }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = customPartyName,
                            onValueChange = { customPartyName = it },
                            label = { Text(if (isReceipt) "اسم الدافع / الجهة" else "اسم المستلم / بند الصرف") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("المبلغ ($selectedCurrency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUPPORTED_CURRENCIES.take(5).forEach { curr ->
                            FilterChip(
                                selected = selectedCurrency == curr,
                                onClick = { selectedCurrency = curr },
                                label = { Text(curr, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "cash" to "نقدي",
                            "jaib" to "جيب",
                            "wallet" to "محافظ",
                            "transfer" to "حوالة/شيك"
                        ).forEach { (ch, label) ->
                            FilterChip(
                                selected = selectedChannel == ch,
                                onClick = { selectedChannel = ch },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("البيان / المقابل (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("التاريخ: ${dateFmt.format(Date(voucherDate))}")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        val finalPartyId = if (targetMode == "general") 0L else (selectedPartyId ?: 0L)
                        val finalPartyName = customPartyName.trim()
                        if (amt <= 0 || finalPartyName.isBlank()) {
                            Toast.makeText(context, "يرجى إدخال اسم الجهة والمبلغ الصحيح", Toast.LENGTH_SHORT).show()
                        } else {
                            val stamp = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date())
                            val suffix = (kotlin.math.abs(System.nanoTime()) % 10000L).toString().padStart(4, '0')
                            val ref = "${if (isReceipt) "RV" else "PV"}-$stamp-$suffix"
                            val txType = when {
                                isReceipt -> "payment"
                                targetMode == "customer" -> "customer_disbursement"
                                else -> "supplier_payment"
                            }
                            val tx = Transaction(
                                type = txType,
                                partyId = finalPartyId,
                                partyName = finalPartyName,
                                amount = amt,
                                paymentMethod = selectedChannel,
                                date = voucherDate,
                                invoiceRef = ref,
                                note = note.trim(),
                                currency = selectedCurrency
                            )
                            vm.processTransaction(tx)
                            val pdfFile = PdfHelper.generateVoucherPdf(context, tx)
                            showCreateDialog = false
                            previewFile = pdfFile to "سند مالي رقم $ref"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text(if (isEn) "Save & Preview PDF" else "حفظ ومعاينة PDF") }
            }
        )

        if (showDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = voucherDate)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { voucherDate = it }
                        showDatePicker = false
                    }) { Text("موافق") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
            ) { DatePicker(state = state) }
        }
    }

    if (voucherToDelete != null) {
        AlertDialog(
            onDismissRequest = { voucherToDelete = null },
            title = { Text("تأكيد حذف وعكس السند", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف هذا السند وعكس أثره على رصيد الحساب والقيود المحاسبية. هل تريد المتابعة؟") },
            dismissButton = { TextButton(onClick = { voucherToDelete = null }) { Text("إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.reverseAndDeleteTransaction(voucherToDelete!!)
                        voucherToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("حذف وعكس") }
            }
        )
    }
}
