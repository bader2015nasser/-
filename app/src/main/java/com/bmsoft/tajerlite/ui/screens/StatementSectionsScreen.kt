package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.data.Transaction
import com.bmsoft.tajerlite.ui.components.CompactFilterState
import com.bmsoft.tajerlite.ui.components.CompactSearchFilterBar
import com.bmsoft.tajerlite.ui.components.CompactSortBy
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.StatementRowAction
import com.bmsoft.tajerlite.ui.components.StatementTableHeader
import com.bmsoft.tajerlite.ui.components.StatementTableRow
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.components.matchesCompactFilter
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.bmsoft.tajerlite.utils.PdfHelper
import com.bmsoft.tajerlite.utils.ShareHelper
import com.bmsoft.tajerlite.utils.TabularPdfRow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementSectionScreen(
    sectionType: String, // "operations", "payments", "credit_purchases", "suppliers", "batches"
    vm: MainViewModel,
    onBack: () -> Unit,
    onEditInvoice: (String) -> Unit,
    onOpenPurchaseReturn: () -> Unit,
    onOpenStocktaking: () -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val batches by vm.inventoryBatches.collectAsStateWithLifecycle()
    val expiryAlertDays by vm.expiryAlertDays.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current

    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    var txToDelete by remember { mutableStateOf<Transaction?>(null) }
    var deleteSupplierTarget by remember { mutableStateOf<Supplier?>(null) }
    var showSupplierDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var paySupplierTarget by remember { mutableStateOf<Supplier?>(null) }

    val dateFmt = remember { SimpleDateFormat("MM/dd", Locale.US) }
    val fullDateFmt = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    val title = when (sectionType) {
        "payments" -> if (isEn) "Payments & Receipts Log" else "سجل التسديدات والسندات"
        "credit_purchases" -> if (isEn) "Credit Purchases Log" else "سجل المشتريات الآجلة"
        "suppliers" -> strings.suppliersTitle
        "batches" -> if (isEn) "Batch Expiry Tracker" else "دفعات الصلاحية والمخزون"
        else -> if (isEn) "Operations Log" else "سجل العمليات العام"
    }

    val filteredTransactions = remember(transactions, sectionType, filterState, currency) {
        val typed = when (sectionType) {
            "payments" -> transactions.filter {
                it.type in listOf("payment", "supplier_payment", "customer_disbursement")
            }
            "credit_purchases" -> transactions.filter {
                (it.type == "purchase" || it.type == "purchase_return") && it.paymentMethod == "credit" ||
                    it.type == "supplier_payment"
            }
            else -> transactions
        }
        typed.filter { tx ->
            matchesCompactFilter(
                dateMillis = tx.date,
                searchableTexts = listOf(tx.partyName, tx.productName.orEmpty(), tx.invoiceRef, tx.note),
                filter = filterState,
                currency = tx.currency.ifBlank { currency }
            )
        }.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
    }

    val filteredSuppliers = remember(suppliers, filterState) {
        val base = suppliers.filter { s ->
            matchesCompactFilter(
                dateMillis = s.createdAt,
                searchableTexts = listOf(s.name, s.phone),
                filter = filterState
            )
        }
        when (filterState.sortBy) {
            CompactSortBy.DATE -> if (filterState.ascending) base.sortedBy { it.createdAt } else base.sortedByDescending { it.createdAt }
            CompactSortBy.AMOUNT -> if (filterState.ascending) base.sortedBy { abs(it.balance) } else base.sortedByDescending { abs(it.balance) }
            CompactSortBy.NAME -> if (filterState.ascending) base.sortedBy { it.name } else base.sortedByDescending { it.name }
        }
    }

    val filteredBatches = remember(batches, filterState) {
        val base = batches.filter { it.remainingQty > 0 }.filter { b ->
            matchesCompactFilter(
                dateMillis = b.expiryDate ?: b.receivedDate,
                searchableTexts = listOf(b.productName, b.invoiceRef),
                filter = filterState
            )
        }
        when (filterState.sortBy) {
            CompactSortBy.DATE -> if (filterState.ascending) base.sortedBy { it.expiryDate ?: Long.MAX_VALUE } else base.sortedByDescending { it.expiryDate ?: 0L }
            CompactSortBy.AMOUNT -> if (filterState.ascending) base.sortedBy { it.remainingQty * it.unitCost } else base.sortedByDescending { it.remainingQty * it.unitCost }
            CompactSortBy.NAME -> if (filterState.ascending) base.sortedBy { it.productName } else base.sortedByDescending { it.productName }
        }
    }

    fun openSectionPdf() {
        val file = when (sectionType) {
            "suppliers" -> OfficialReportsPdfHelper.generateSuppliersPayablesPdf(context, filteredSuppliers, transactions)
            "batches" -> OfficialReportsPdfHelper.generateBatchExpiryPdf(context, filteredBatches, expiryAlertDays)
            else -> {
                var running = 0.0
                val pdfRows = filteredTransactions.map { tx ->
                    val signed = txSignedImpact(tx)
                    running += signed
                    TabularPdfRow(
                        date = fullDateFmt.format(Date(tx.date)),
                        statement = "${txShortTitle(tx, isEn)}${tx.invoiceRef.takeIf { it.isNotBlank() }?.let { " [$it]" } ?: ""}",
                        movement = "${if (signed >= 0) "+" else "-"}${formatMoney(abs(tx.amount), tx.currency.ifBlank { currency })}",
                        balance = formatMoney(running, currency),
                        isPositive = signed >= 0
                    )
                }
                OfficialReportsPdfHelper.generateTabularStatementPdf(
                    context = context,
                    title = title,
                    subtitle = if (isEn) "Records: ${pdfRows.size}" else "عدد السجلات: ${pdfRows.size}",
                    summaryLines = listOf(
                        if (isEn) "Net Movement: ${formatMoney(running, currency)}" else "صافي الحركة: ${formatMoney(running, currency)}"
                    ),
                    rows = pdfRows,
                    filePrefix = sectionType
                )
            }
        }
        previewFile = file to title
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("section_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { searchVisible = !searchVisible }, modifier = Modifier.testTag("section_search_toggle")) {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = if (searchVisible) BrandGold else Color.White)
                    }
                    IconButton(onClick = { openSectionPdf() }, modifier = Modifier.testTag("section_pdf_button")) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            if (sectionType == "suppliers") {
                FloatingActionButton(
                    onClick = {
                        editingSupplier = null
                        showSupplierDialog = true
                    },
                    containerColor = BrandGold,
                    modifier = Modifier.testTag("add_supplier_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "إضافة مورد", tint = Color(0xFF0A2458))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .testTag("section_$sectionType")
        ) {
            CompactSearchFilterBar(
                state = filterState,
                onStateChange = { filterState = it },
                visible = searchVisible,
                showCurrencyFilter = (sectionType != "suppliers" && sectionType != "batches")
            )

            when (sectionType) {
                "suppliers" -> {
                    StatementTableHeader(
                        colDate = if (isEn) "Phone" else "الهاتف",
                        colStatement = strings.colStatement,
                        colMovement = if (isEn) "Purch/Paid" else "شراء/سداد",
                        colBalance = strings.colBalance
                    )
                    if (filteredSuppliers.isEmpty()) {
                        EmptyLedgerPlaceholder(if (isEn) "No suppliers found" else "لا يوجد موردون مطابقون")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(filteredSuppliers, key = { _, s -> s.id }) { idx, s ->
                                val sTxs = transactions.filter { it.partyId == s.id }
                                val totalPurch = sTxs.filter { it.type == "purchase" }.sumOf { it.amount }
                                val totalPaid = sTxs.filter { it.type == "supplier_payment" }.sumOf { it.amount }
                                StatementTableRow(
                                    dateText = s.phone.ifBlank { "-" },
                                    statement = s.name,
                                    subStatement = if (s.balance > 0) (if (isEn) "Payable" else "علينا للمورد") else (if (isEn) "Settled" else "مسدد"),
                                    movementText = "${formatMoney(totalPurch)} / ${formatMoney(totalPaid)}",
                                    movementColor = MaterialTheme.colorScheme.primary,
                                    balanceText = formatMoney(s.balance, currency),
                                    balanceColor = if (s.balance > 0.005) BrandRed else BrandGreen,
                                    isAlternate = idx % 2 == 1,
                                    actions = listOf(
                                        StatementRowAction(if (isEn) "Account Statement PDF" else "كشف حساب PDF") {
                                            val file = PdfHelper.generateStatementPdf(context, s.name, s.balance, sTxs)
                                            previewFile = file to (if (isEn) "Statement: ${s.name}" else "كشف حساب: ${s.name}")
                                        },
                                        StatementRowAction(if (isEn) "Pay Supplier" else "تسديد للمورد") {
                                            paySupplierTarget = s
                                        },
                                        StatementRowAction(if (isEn) "WhatsApp" else "واتساب") {
                                            val msg = "الأخ ${s.name} المحترم، رصيد حسابكم لدينا: ${formatMoney(s.balance, currency)}"
                                            ShareHelper.sendWhatsAppText(context, s.phone, msg)
                                        },
                                        StatementRowAction(if (isEn) "Edit" else "تعديل") {
                                            editingSupplier = s
                                            showSupplierDialog = true
                                        },
                                        StatementRowAction(if (isEn) "Delete" else "حذف", isDestructive = true) {
                                            deleteSupplierTarget = s
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
                "batches" -> {
                    val now = System.currentTimeMillis()
                    StatementTableHeader(
                        colDate = if (isEn) "Expiry" else "الانتهاء",
                        colStatement = strings.colStatement,
                        colMovement = if (isEn) "Qty × Cost" else "الكمية × التكلفة",
                        colBalance = if (isEn) "Status" else "الحالة"
                    )
                    if (filteredBatches.isEmpty()) {
                        EmptyLedgerPlaceholder(if (isEn) "No active batches" else "لا توجد دفعات مخزون نشطة")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(filteredBatches, key = { _, b -> b.id }) { idx, b ->
                                val exp = b.expiryDate
                                val daysLeft = exp?.let { ((it - now) / 86_400_000L).toInt() }
                                val (statusText, statusColor) = when {
                                    daysLeft == null -> (if (isEn) "No Exp." else "بدون تاريخ") to MaterialTheme.colorScheme.onSurfaceVariant
                                    daysLeft <= 0 -> (if (isEn) "Expired" else "منتهي") to BrandRed
                                    daysLeft <= expiryAlertDays -> (if (isEn) "$daysLeft d left" else "متبقي $daysLeft يوم") to Color(0xFFD97706)
                                    else -> (if (isEn) "$daysLeft d" else "$daysLeft يوم") to BrandGreen
                                }
                                StatementTableRow(
                                    dateText = exp?.let { dateFmt.format(Date(it)) } ?: "-",
                                    statement = b.productName,
                                    subStatement = b.invoiceRef.ifBlank { "OPEN" },
                                    movementText = "${b.remainingQty} × ${formatMoney(b.unitCost)}",
                                    movementColor = MaterialTheme.colorScheme.primary,
                                    balanceText = statusText,
                                    balanceColor = statusColor,
                                    isAlternate = idx % 2 == 1,
                                    actions = listOf(
                                        StatementRowAction(if (isEn) "Batch Expiry PDF" else "معاينة تقرير الصلاحية PDF") {
                                            openSectionPdf()
                                        },
                                        StatementRowAction(if (isEn) "Stocktaking" else "فتح الجرد الفعلي") {
                                            onOpenStocktaking()
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
                else -> {
                    var running = 0.0
                    val chronoRows = filteredTransactions.map { tx ->
                        val impact = txSignedImpact(tx)
                        running += impact
                        tx to running
                    }
                    val rowsWithRunning = when (filterState.sortBy) {
                        CompactSortBy.DATE -> if (filterState.ascending) chronoRows else chronoRows.reversed()
                        CompactSortBy.AMOUNT -> if (filterState.ascending) chronoRows.sortedBy { it.first.amount } else chronoRows.sortedByDescending { it.first.amount }
                        CompactSortBy.NAME -> if (filterState.ascending) chronoRows.sortedBy { it.first.partyName } else chronoRows.sortedByDescending { it.first.partyName }
                    }

                    StatementTableHeader(
                        colDate = strings.colDate,
                        colStatement = strings.colStatement,
                        colMovement = strings.colMovement,
                        colBalance = strings.colBalance
                    )
                    if (rowsWithRunning.isEmpty()) {
                        EmptyLedgerPlaceholder(if (isEn) "No matching entries" else "لا توجد حركات مطابقة")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(rowsWithRunning, key = { _, pair -> pair.first.id }) { idx, (tx, runBal) ->
                                val impact = txSignedImpact(tx)
                                val txCurr = tx.currency.ifBlank { currency }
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
                                        previewFile = file to (tx.invoiceRef.ifBlank { txShortTitle(tx, isEn) })
                                    })
                                    if (sectionType == "credit_purchases") {
                                        add(StatementRowAction(if (isEn) "Purchase Return" else "إصدار مرتجع شراء") {
                                            onOpenPurchaseReturn()
                                        })
                                    }
                                    add(StatementRowAction(if (isEn) "Reverse & Delete" else "عكس القيد وحذف", isDestructive = true) {
                                        txToDelete = tx
                                    })
                                }

                                StatementTableRow(
                                    dateText = dateFmt.format(Date(tx.date)),
                                    statement = txShortTitle(tx, isEn),
                                    subStatement = listOfNotNull(
                                        tx.partyName.takeIf { it.isNotBlank() },
                                        tx.invoiceRef.takeIf { it.isNotBlank() }
                                    ).joinToString(" • "),
                                    movementText = "${if (impact >= 0) "+" else "-"}${formatMoney(tx.amount, txCurr)}",
                                    movementColor = if (impact >= 0) BrandGreen else BrandRed,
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

    previewFile?.let { (file, titleText) ->
        PdfPreviewDialog(
            file = file,
            title = titleText,
            onDismiss = { previewFile = null }
        )
    }

    if (txToDelete != null) {
        val tx = txToDelete!!
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text(if (isEn) "Reverse & Delete" else "عكس القيد وحذف الحركة") },
            text = {
                Text(
                    if (isEn) {
                        "This will reverse stock batches, party balances, and double-entry journal rows for (${tx.invoiceRef.ifBlank { tx.partyName }})."
                    } else {
                        "سيتم عكس الكميات والدفعات ورصيد الطرف وقيود اليومية المزدوجة بالكامل لحركة (${tx.invoiceRef.ifBlank { tx.partyName }})."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.reverseAndDeleteTransaction(tx)
                        txToDelete = null
                        Toast.makeText(context, if (isEn) "Reversed & deleted" else "تم عكس القيد وحذف الحركة", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Reverse & Delete" else "تأكيد العكس والحذف") }
            },
            dismissButton = { TextButton(onClick = { txToDelete = null }) { Text(strings.cancelLabel) } }
        )
    }

    if (deleteSupplierTarget != null) {
        val sup = deleteSupplierTarget!!
        val balanceWarning = if (abs(sup.balance) > 0.005) {
            if (isEn) "\nWarning: Outstanding balance of ${formatMoney(sup.balance, currency)}. Settle balance before deleting."
            else "\nتنبيه: يوجد رصيد قائم بقيمة ${formatMoney(sup.balance, currency)}. يُنصح بتصفية الرصيد أولاً."
        } else ""
        AlertDialog(
            onDismissRequest = { deleteSupplierTarget = null },
            title = { Text(if (isEn) "Confirm Delete Supplier" else "تأكيد حذف المورد", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    (if (isEn) "Delete supplier \"${sup.name}\"?" else "هل أنت متأكد من حذف المورد \"${sup.name}\"؟") + balanceWarning
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteSupplier(sup)
                        deleteSupplierTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Delete" else "حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteSupplierTarget = null }) { Text(strings.cancelLabel) } }
        )
    }

    if (showSupplierDialog) {
        var name by remember(editingSupplier) { mutableStateOf(editingSupplier?.name ?: "") }
        var phone by remember(editingSupplier) { mutableStateOf(editingSupplier?.phone ?: "") }
        var balanceStr by remember(editingSupplier) { mutableStateOf(editingSupplier?.balance?.toString() ?: "0") }

        AlertDialog(
            onDismissRequest = { showSupplierDialog = false },
            title = { Text(if (editingSupplier == null) "إضافة مورد جديد" else "تعديل بيانات المورد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المورد") }, singleLine = true)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الهاتف") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    OutlinedTextField(
                        value = balanceStr,
                        onValueChange = { balanceStr = it },
                        label = { Text("الرصيد ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val bal = balanceStr.toDoubleOrNull() ?: 0.0
                        if (editingSupplier == null) {
                            vm.addSupplier(Supplier(name = name.trim(), phone = phone.trim(), balance = bal))
                        } else {
                            vm.updateSupplier(editingSupplier!!.copy(name = name.trim(), phone = phone.trim(), balance = bal))
                        }
                        showSupplierDialog = false
                    }
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { showSupplierDialog = false }) { Text(strings.cancelLabel) } }
        )
    }

    if (paySupplierTarget != null) {
        val sup = paySupplierTarget!!
        var amountStr by remember { mutableStateOf(if (sup.balance > 0) sup.balance.toString() else "") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { paySupplierTarget = null },
            title = { Text("سند صرف للمورد: ${sup.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("المبلغ ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("البيان / الملاحظة") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        vm.processTransaction(
                            Transaction(
                                type = "supplier_payment",
                                partyId = sup.id,
                                partyName = sup.name,
                                amount = amt,
                                paymentMethod = "cash",
                                invoiceRef = "SP-${System.currentTimeMillis() % 100000}",
                                note = note.trim(),
                                currency = currency
                            )
                        )
                        paySupplierTarget = null
                    }
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { paySupplierTarget = null }) { Text(strings.cancelLabel) } }
        )
    }
}

@Composable
private fun EmptyLedgerPlaceholder(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
}

private fun txSignedImpact(tx: Transaction): Double = when (tx.type) {
    "sale", "payment", "purchase_return" -> tx.amount
    "purchase", "supplier_payment", "customer_disbursement", "sale_return" -> -tx.amount
    else -> 0.0
}

private fun txShortTitle(tx: Transaction, isEn: Boolean): String = when (tx.type) {
    "sale" -> if (isEn) "Sale: ${tx.productName ?: "-"} (x${tx.quantity})" else "بيع: ${tx.productName ?: "-"} (×${tx.quantity})"
    "purchase" -> if (isEn) "Purchase: ${tx.productName ?: "-"} (x${tx.quantity})" else "شراء: ${tx.productName ?: "-"} (×${tx.quantity})"
    "sale_return" -> if (isEn) "Sale Return: ${tx.productName ?: "-"}" else "مرتجع بيع: ${tx.productName ?: "-"}"
    "purchase_return" -> if (isEn) "Purch Return: ${tx.productName ?: "-"}" else "مرتجع شراء: ${tx.productName ?: "-"}"
    "payment" -> if (isEn) "Receipt Voucher" else "سند قبض"
    "supplier_payment" -> if (isEn) "Supplier Payment" else "سند صرف لمورد"
    "customer_disbursement" -> if (isEn) "Customer Disb." else "سند صرف لعميل"
    "adjustment" -> if (isEn) "Stock Adj: ${tx.productName ?: "-"}" else "تسوية جرد: ${tx.productName ?: "-"}"
    else -> tx.type
}
