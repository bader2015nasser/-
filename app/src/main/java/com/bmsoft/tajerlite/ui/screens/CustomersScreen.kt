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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.AccountingActionResult
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.Customer
import com.bmsoft.tajerlite.data.CustomerAssessment
import com.bmsoft.tajerlite.data.CustomerTier
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.data.Transaction
import com.bmsoft.tajerlite.ui.components.CompactDatePreset
import com.bmsoft.tajerlite.ui.components.CompactFilterState
import com.bmsoft.tajerlite.ui.components.CompactSearchFilterBar
import com.bmsoft.tajerlite.ui.components.CompactSortBy
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.StatementRowAction
import com.bmsoft.tajerlite.ui.components.StatementTableHeader
import com.bmsoft.tajerlite.ui.components.StatementTableRow
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.components.matchesCompactFilter
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandBlueDark
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.bmsoft.tajerlite.utils.PdfHelper
import com.bmsoft.tajerlite.utils.ShareHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    vm: MainViewModel,
    onOpenVouchers: () -> Unit = {},
    onOpenMessaging: () -> Unit = {}
) {
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val assessments by vm.customerAssessments.collectAsStateWithLifecycle()
    val assessmentById by vm.assessmentByCustomerId.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var tierFilter by remember { mutableStateOf("all") }

    var showAddDialog by remember { mutableStateOf(false) }
    var duplicateCustomerAlert by remember { mutableStateOf<String?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var deleteCustomerTarget by remember { mutableStateOf<Customer?>(null) }
    var deleteSupplierTarget by remember { mutableStateOf<Supplier?>(null) }

    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentIsDisbursement by remember { mutableStateOf(false) }

    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val selectedCustomer = remember(customers, selectedCustomerId) {
        customers.find { it.id == selectedCustomerId }
    }
    val selectedSupplier = remember(suppliers, selectedSupplierId) {
        suppliers.find { it.id == selectedSupplierId }
    }

    val customerTxsByParty = remember(transactions) {
        transactions.filter { it.type in listOf("sale", "sale_return", "payment", "customer_disbursement") }
            .groupBy { it.partyId }
    }
    val supplierTxsByParty = remember(transactions) {
        transactions.filter { it.type in listOf("purchase", "purchase_return", "supplier_payment") }
            .groupBy { it.partyId }
    }

    val filteredCustomers = remember(customers, assessmentById, customerTxsByParty, filterState, tierFilter) {
        val base = customers.filter { c ->
            val assess = assessmentById[c.id]
            val tierOk = when (tierFilter) {
                "all" -> true
                "due_soon" -> assess?.isDueSoon == true
                "dormant" -> assess?.isDormant30Days == true
                else -> assess?.tier?.key == tierFilter
            }
            if (!tierOk) return@filter false

            val textOk = filterState.query.isBlank() ||
                c.name.contains(filterState.query.trim(), ignoreCase = true) ||
                c.phone.contains(filterState.query.trim(), ignoreCase = true)
            if (!textOk) return@filter false

            if (filterState.preset == CompactDatePreset.ALL) {
                true
            } else {
                val partyTxs = customerTxsByParty[c.id].orEmpty()
                partyTxs.any { tx -> tx.date in filterState.fromMillis..filterState.toMillis } ||
                    (c.createdAt in filterState.fromMillis..filterState.toMillis)
            }
        }
        when (filterState.sortBy) {
            CompactSortBy.DATE -> if (filterState.ascending) base.sortedBy { it.createdAt } else base.sortedByDescending { it.createdAt }
            CompactSortBy.AMOUNT -> if (filterState.ascending) base.sortedBy { abs(it.balance) } else base.sortedByDescending { abs(it.balance) }
            CompactSortBy.NAME -> if (filterState.ascending) base.sortedBy { it.name } else base.sortedByDescending { it.name }
        }
    }

    val filteredSuppliers = remember(suppliers, supplierTxsByParty, filterState) {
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

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) strings.customersTitle else strings.suppliersTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                actions = {
                    IconButton(
                        onClick = { searchVisible = !searchVisible },
                        modifier = Modifier.testTag("customers_search_toggle")
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = if (searchVisible) BrandGold else Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedTab == 0) {
                                val visibleAssess = filteredCustomers.mapNotNull { assessmentById[it.id] }
                                val file = OfficialReportsPdfHelper.generateCustomerClassificationPdf(
                                    context = context,
                                    assessments = visibleAssess.ifEmpty { assessments }
                                )
                                previewFile = file to (if (isEn) "Customers & Commitment Report" else "كشف وتصنيف العملاء")
                            } else {
                                val file = OfficialReportsPdfHelper.generateSuppliersPayablesPdf(
                                    context = context,
                                    suppliers = filteredSuppliers,
                                    transactions = transactions
                                )
                                previewFile = file to (if (isEn) "Suppliers Ledger Report" else "كشف حسابات الموردين")
                            }
                        },
                        modifier = Modifier.testTag("customers_print_pdf")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                    IconButton(
                        onClick = onOpenMessaging,
                        modifier = Modifier.testTag("customers_bulk_msg_button")
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = strings.bulkMessagingTitle, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = BrandGold,
                contentColor = BrandBlueDark,
                modifier = Modifier.testTag("add_party_fab")
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = if (selectedTab == 0) (if (isEn) "Add Customer" else "إضافة عميل") else (if (isEn) "Add Supplier" else "إضافة مورد")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${strings.customersTitle} (${customers.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.suppliersTitle} (${suppliers.size})") }
                )
            }

            CompactSearchFilterBar(
                state = filterState,
                onStateChange = { filterState = it },
                visible = searchVisible
            )

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chips = listOf(
                        "all" to (if (isEn) "All" else "الكل"),
                        "due_soon" to (if (isEn) "Due 2-3d" else "استحقاق 2-3ي"),
                        "dormant" to (if (isEn) "Dormant 30d+" else "العملاء الراقدين (30+ يوم)"),
                        CustomerTier.GOLDEN.key to (if (isEn) CustomerTier.GOLDEN.labelEn else "ذهبي"),
                        CustomerTier.REGULAR.key to (if (isEn) CustomerTier.REGULAR.labelEn else "عادي"),
                        CustomerTier.DELAYED.key to (if (isEn) CustomerTier.DELAYED.labelEn else "متأخر"),
                        CustomerTier.INACTIVE.key to (if (isEn) CustomerTier.INACTIVE.labelEn else "متوقف"),
                        CustomerTier.BLOCKED.key to (if (isEn) CustomerTier.BLOCKED.labelEn else "محظور")
                    )
                    chips.forEach { (key, label) ->
                        FilterChip(
                            selected = tierFilter == key,
                            onClick = { tierFilter = key },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.testTag("customer_filter_$key")
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                StatementTableHeader(
                    colDate = if (isEn) "Tier" else "التقييم",
                    colStatement = if (isEn) "Customer & Tier" else "العميل والتصنيف",
                    colMovement = if (isEn) "Sales/Paid" else "سحب/سداد",
                    colBalance = strings.colBalance
                )
                if (filteredCustomers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isEn) "No matching customers" else "لا يوجد عملاء مطابقون",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (customers.isEmpty()) {
                                Button(
                                    onClick = { showAddDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isEn) "Add New Customer" else "إضافة عميل جديد")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(filteredCustomers, key = { _, c -> c.id }) { idx, customer ->
                            val assess = assessmentById[customer.id]
                            val isZeroCommitted = abs(customer.balance) <= 0.01 &&
                                (assess == null || (assess.tier != CustomerTier.DELAYED && assess.tier != CustomerTier.BLOCKED))
                            val pctScore = if (isZeroCommitted) 100 else ((assess?.complianceScore ?: 1.0) * 100.0).toInt().coerceIn(0, 100)
                            val starsCount = if (isZeroCommitted) 5 else (assess?.stars ?: 3).coerceIn(1, 5)
                            val starsText = "${starsCount}★ • ${pctScore}%"
                            val tierLabel = if (isEn) assess?.tier?.labelEn ?: "" else assess?.tier?.labelAr ?: ""
                            val dueInfo = when {
                                assess?.isDormant30Days == true -> if (isEn) "Dormant ${assess.daysSinceLastPurchase}d" else "راكد ${assess.daysSinceLastPurchase}ي"
                                assess?.isDueSoon == true -> if (isEn) "Due soon" else "قريب السداد"
                                assess?.isOverdue == true -> if (isEn) "${assess.overdueDays}d late" else "تأخر ${assess.overdueDays}ي"
                                customer.creditLimit > 0.0 -> if (isEn) "Limit ${formatMoney(customer.creditLimit)}" else "سقف ${formatMoney(customer.creditLimit)}"
                                else -> ""
                            }
                            val sub = listOfNotNull(
                                tierLabel.takeIf { it.isNotBlank() },
                                customer.phone.takeIf { it.isNotBlank() },
                                dueInfo.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")

                            val purch = assess?.totalPurchases ?: 0.0
                            val paid = assess?.totalPayments ?: 0.0
                            val balTag = partyBalanceStatus(customer.balance, isSupplier = false, isEn = isEn)

                            StatementTableRow(
                                dateText = starsText,
                                statement = customer.name,
                                subStatement = sub,
                                movementText = "${formatMoney(purch)} / ${formatMoney(paid)}",
                                movementColor = BrandBlue,
                                balanceText = "${formatMoney(abs(customer.balance))} $balTag",
                                balanceColor = if (customer.balance > 0.005) BrandRed else BrandGreen,
                                isAlternate = idx % 2 == 1,
                                onRowClick = { selectedCustomerId = customer.id },
                                actions = listOf(
                                    StatementRowAction(if (isEn) "Account Statement" else "عرض كشف الحساب") {
                                        selectedCustomerId = customer.id
                                    },
                                    StatementRowAction(if (isEn) "Record Payment" else "تسجيل دفعة / سند قبض") {
                                        selectedCustomerId = customer.id
                                        paymentIsDisbursement = false
                                        showPaymentDialog = true
                                    },
                                    StatementRowAction(if (isEn) "Account Statement PDF" else "كشف حساب (PDF)") {
                                        val txs = customerTxsByParty[customer.id].orEmpty()
                                        val file = PdfHelper.generateStatementPdf(context, customer.name, customer.balance, txs)
                                        previewFile = file to (if (isEn) "Statement: ${customer.name}" else "كشف حساب: ${customer.name}")
                                    },
                                    StatementRowAction(if (isEn) "Item Withdrawals PDF" else "تقرير سحبيات الصنف (PDF)") {
                                        val txs = customerTxsByParty[customer.id].orEmpty()
                                        val file = OfficialReportsPdfHelper.generateCustomerWithdrawalsPdf(context, customer.name, txs)
                                        previewFile = file to (if (isEn) "Withdrawals: ${customer.name}" else "سحبيات: ${customer.name}")
                                    },
                                    StatementRowAction(if (isEn) "Disbursement Voucher" else "سند صرف لعميل") {
                                        selectedCustomerId = customer.id
                                        paymentIsDisbursement = true
                                        showPaymentDialog = true
                                    },
                                    StatementRowAction(if (isEn) "WhatsApp Reminder" else "تذكير واتساب") {
                                        val msg = buildWhatsAppCustomerMessage(customer, assess, currency)
                                        ShareHelper.sendWhatsAppText(context, customer.phone, msg)
                                    },
                                    StatementRowAction(if (isEn) "Edit & Classification" else "تعديل والتصنيف") {
                                        editingCustomer = customer
                                    },
                                    StatementRowAction(if (isEn) "Delete" else "حذف", isDestructive = true) {
                                        deleteCustomerTarget = customer
                                    }
                                )
                            )
                        }
                        item { Spacer(Modifier.height(78.dp)) }
                    }
                }
            } else {
                StatementTableHeader(
                    colDate = if (isEn) "Phone" else "الهاتف",
                    colStatement = strings.colStatement,
                    colMovement = if (isEn) "Purch/Paid" else "شراء/سداد",
                    colBalance = strings.colBalance
                )
                if (filteredSuppliers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isEn) "No matching suppliers" else "لا يوجد موردون مطابقون",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(filteredSuppliers, key = { _, s -> s.id }) { idx, supplier ->
                            val sTxs = supplierTxsByParty[supplier.id].orEmpty()
                            val totalPurch = sTxs.filter { it.type == "purchase" }.sumOf { it.amount }
                            val totalPaid = sTxs.filter { it.type == "supplier_payment" }.sumOf { it.amount }
                            val balTag = partyBalanceStatus(supplier.balance, isSupplier = true, isEn = isEn)

                            StatementTableRow(
                                dateText = supplier.phone.ifBlank { "-" },
                                statement = supplier.name,
                                subStatement = balTag,
                                movementText = "${formatMoney(totalPurch)} / ${formatMoney(totalPaid)}",
                                movementColor = BrandBlue,
                                balanceText = formatMoney(abs(supplier.balance), currency),
                                balanceColor = if (supplier.balance > 0.005) BrandRed else BrandGreen,
                                isAlternate = idx % 2 == 1,
                                onRowClick = { selectedSupplierId = supplier.id },
                                actions = listOf(
                                    StatementRowAction(if (isEn) "Account Statement PDF" else "كشف حساب (PDF)") {
                                        val file = PdfHelper.generateStatementPdf(context, supplier.name, supplier.balance, sTxs)
                                        previewFile = file to (if (isEn) "Statement: ${supplier.name}" else "كشف حساب: ${supplier.name}")
                                    },
                                    StatementRowAction(if (isEn) "Pay Supplier" else "سند صرف للمورد") {
                                        selectedSupplierId = supplier.id
                                        paymentIsDisbursement = false
                                        showPaymentDialog = true
                                    },
                                    StatementRowAction(if (isEn) "WhatsApp" else "واتساب") {
                                        ShareHelper.sendWhatsAppText(
                                            context,
                                            supplier.phone,
                                            "مرحباً ${supplier.name}، الرصيد الحالي هو: ${formatMoney(supplier.balance, currency)}"
                                        )
                                    },
                                    StatementRowAction(if (isEn) "Edit" else "تعديل") {
                                        editingSupplier = supplier
                                    },
                                    StatementRowAction(if (isEn) "Delete" else "حذف", isDestructive = true) {
                                        deleteSupplierTarget = supplier
                                    }
                                )
                            )
                        }
                        item { Spacer(Modifier.height(78.dp)) }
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

    if (showAddDialog) {
        val isCustomer = selectedTab == 0
        PartyFormDialog(
            title = if (isCustomer) (if (isEn) "Add New Customer" else "إضافة عميل جديد")
            else (if (isEn) "Add New Supplier" else "إضافة مورد جديد"),
            initialName = "",
            initialPhone = "",
            initialOpeningBalance = 0.0,
            initialCreditLimit = 0.0,
            initialTermDays = 30,
            initialManualTier = null,
            showCustomerFields = isCustomer,
            isNewRecord = true,
            isEn = isEn,
            currency = currency,
            onSave = { name, phone, openingBalance, creditLimit, termDays, manualTier ->
                if (isCustomer) {
                    scope.launch {
                        val errorMsg = vm.addCustomer(
                            Customer(
                                name = name,
                                phone = phone,
                                balance = openingBalance,
                                creditLimit = creditLimit,
                                paymentTermDays = termDays,
                                manualTier = manualTier
                            )
                        )
                        if (errorMsg != null) {
                            duplicateCustomerAlert = errorMsg
                            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                        } else {
                            showAddDialog = false
                        }
                    }
                } else {
                    vm.addSupplier(
                        Supplier(
                            name = name,
                            phone = phone,
                            balance = openingBalance
                        )
                    )
                    showAddDialog = false
                }
            },
            onDelete = null,
            onDismiss = { showAddDialog = false }
        )
    }

    if (editingCustomer != null) {
        PartyFormDialog(
            title = if (isEn) "Edit Customer & Classification" else "تعديل بيانات وتصنيف العميل",
            initialName = editingCustomer!!.name,
            initialPhone = editingCustomer!!.phone,
            initialOpeningBalance = editingCustomer!!.balance,
            initialCreditLimit = editingCustomer!!.creditLimit,
            initialTermDays = editingCustomer!!.paymentTermDays,
            initialManualTier = editingCustomer!!.manualTier,
            showCustomerFields = true,
            isNewRecord = false,
            isEn = isEn,
            currency = currency,
            onSave = { name, phone, _, creditLimit, termDays, manualTier ->
                vm.updateCustomer(
                    editingCustomer!!.copy(
                        name = name,
                        phone = phone,
                        creditLimit = creditLimit,
                        paymentTermDays = termDays,
                        manualTier = manualTier
                    )
                )
                editingCustomer = null
            },
            onDelete = {
                vm.deleteCustomer(editingCustomer!!)
                editingCustomer = null
                selectedCustomerId = null
            },
            onDismiss = { editingCustomer = null }
        )
    }

    if (editingSupplier != null) {
        PartyFormDialog(
            title = if (isEn) "Edit Supplier" else "تعديل بيانات المورد",
            initialName = editingSupplier!!.name,
            initialPhone = editingSupplier!!.phone,
            initialOpeningBalance = editingSupplier!!.balance,
            initialCreditLimit = 0.0,
            initialTermDays = 30,
            initialManualTier = null,
            showCustomerFields = false,
            isNewRecord = false,
            isEn = isEn,
            currency = currency,
            onSave = { name, phone, _, _, _, _ ->
                vm.updateSupplier(editingSupplier!!.copy(name = name, phone = phone))
                editingSupplier = null
            },
            onDelete = {
                vm.deleteSupplier(editingSupplier!!)
                editingSupplier = null
                selectedSupplierId = null
            },
            onDismiss = { editingSupplier = null }
        )
    }

    if (deleteCustomerTarget != null) {
        val cust = deleteCustomerTarget!!
        val balWarn = if (abs(cust.balance) > 0.005) {
            if (isEn) "\nWarning: Active balance of ${formatMoney(cust.balance, currency)}. Please settle before deleting."
            else "\nتنبيه: يوجد رصيد قائم بقيمة ${formatMoney(cust.balance, currency)}. يُنصح بتصفية الرصيد أولاً."
        } else ""
        AlertDialog(
            onDismissRequest = { deleteCustomerTarget = null },
            title = { Text(if (isEn) "Confirm Delete Customer" else "تأكيد حذف العميل", fontWeight = FontWeight.Bold) },
            text = { Text((if (isEn) "Delete \"${cust.name}\"?" else "هل أنت متأكد من حذف \"${cust.name}\"؟") + balWarn) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteCustomer(cust)
                        deleteCustomerTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Delete" else "حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteCustomerTarget = null }) { Text(strings.cancelLabel) } }
        )
    }

    if (deleteSupplierTarget != null) {
        val sup = deleteSupplierTarget!!
        val balWarn = if (abs(sup.balance) > 0.005) {
            if (isEn) "\nWarning: Active balance of ${formatMoney(sup.balance, currency)}. Please settle before deleting."
            else "\nتنبيه: يوجد رصيد قائم بقيمة ${formatMoney(sup.balance, currency)}. يُنصح بتصفية الرصيد أولاً."
        } else ""
        AlertDialog(
            onDismissRequest = { deleteSupplierTarget = null },
            title = { Text(if (isEn) "Confirm Delete Supplier" else "تأكيد حذف المورد", fontWeight = FontWeight.Bold) },
            text = { Text((if (isEn) "Delete \"${sup.name}\"?" else "هل أنت متأكد من حذف \"${sup.name}\"؟") + balWarn) },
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

    duplicateCustomerAlert?.let { alertMsg ->
        AlertDialog(
            onDismissRequest = { duplicateCustomerAlert = null },
            title = {
                Text(
                    text = if (isEn) "Duplicate Customer" else "تنبيه: عميل مكرر",
                    fontWeight = FontWeight.Bold,
                    color = BrandRed
                )
            },
            text = {
                Text(
                    text = alertMsg,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { duplicateCustomerAlert = null },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold),
                    modifier = Modifier.testTag("duplicate_customer_ok_button")
                ) {
                    Text(if (isEn) "OK" else "حسناً", fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("duplicate_customer_dialog")
        )
    }

    if (selectedCustomer != null && !showPaymentDialog) {
        val txs by vm.getCustomerTransactions(selectedCustomer.id).collectAsStateWithLifecycle(initialValue = emptyList())
        val assess = assessmentById[selectedCustomer.id]
        StatementDialog(
            partyName = selectedCustomer.name,
            phone = selectedCustomer.phone,
            balance = selectedCustomer.balance,
            creditLimit = selectedCustomer.creditLimit,
            isSupplier = false,
            isEn = isEn,
            assessment = assess,
            currency = currency,
            transactions = txs,
            onDismiss = { selectedCustomerId = null },
            onEdit = { editingCustomer = selectedCustomer },
            onWhatsAppText = {
                ShareHelper.sendWhatsAppText(
                    context,
                    selectedCustomer.phone,
                    buildWhatsAppCustomerMessage(selectedCustomer, assess, currency)
                )
            },
            onSharePdf = {
                val file = PdfHelper.generateStatementPdf(context, selectedCustomer.name, selectedCustomer.balance, txs)
                previewFile = file to "كشف حساب: ${selectedCustomer.name}"
            },
            onWithdrawalsPdf = {
                val file = OfficialReportsPdfHelper.generateCustomerWithdrawalsPdf(context, selectedCustomer.name, txs)
                previewFile = file to "سحبيات الأصناف: ${selectedCustomer.name}"
            },
            onRecordPayment = {
                paymentIsDisbursement = false
                showPaymentDialog = true
            },
            onOpenVouchers = {
                selectedCustomerId = null
                onOpenVouchers()
            },
            onDeleteTransaction = { tx -> vm.reverseAndDeleteTransaction(tx) }
        )
    } else if (selectedSupplier != null && !showPaymentDialog) {
        val txs by vm.getSupplierTransactions(selectedSupplier.id).collectAsStateWithLifecycle(initialValue = emptyList())
        StatementDialog(
            partyName = selectedSupplier.name,
            phone = selectedSupplier.phone,
            balance = selectedSupplier.balance,
            creditLimit = 0.0,
            isSupplier = true,
            isEn = isEn,
            assessment = null,
            currency = currency,
            transactions = txs,
            onDismiss = { selectedSupplierId = null },
            onEdit = { editingSupplier = selectedSupplier },
            onWhatsAppText = {
                ShareHelper.sendWhatsAppText(
                    context,
                    selectedSupplier.phone,
                    "مرحباً ${selectedSupplier.name}، الرصيد الحالي هو: ${formatMoney(selectedSupplier.balance, currency)}"
                )
            },
            onSharePdf = {
                val file = PdfHelper.generateStatementPdf(context, selectedSupplier.name, selectedSupplier.balance, txs)
                previewFile = file to "كشف حساب: ${selectedSupplier.name}"
            },
            onWithdrawalsPdf = null,
            onRecordPayment = {
                paymentIsDisbursement = false
                showPaymentDialog = true
            },
            onOpenVouchers = {
                selectedSupplierId = null
                onOpenVouchers()
            },
            onDeleteTransaction = { tx -> vm.reverseAndDeleteTransaction(tx) }
        )
    }

    if (showPaymentDialog && (selectedCustomer != null || selectedSupplier != null)) {
        var amountStr by remember { mutableStateOf("") }
        var channel by remember { mutableStateOf("cash") }
        var note by remember { mutableStateOf("") }
        var paymentDate by remember { mutableStateOf(System.currentTimeMillis()) }
        var showDatePicker by remember { mutableStateOf(false) }
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        val isCustomerTarget = selectedCustomer != null
        val targetId = selectedCustomer?.id ?: selectedSupplier!!.id
        val targetName = selectedCustomer?.name ?: selectedSupplier!!.name

        val voucherTitle = when {
            isCustomerTarget && paymentIsDisbursement -> if (isEn) "Customer Disbursement" else "إصدار سند صرف للعميل"
            isCustomerTarget -> if (isEn) "Record Customer Payment" else "تسجيل دفعة / سند قبض"
            else -> if (isEn) "Record Supplier Payment" else "تسجيل دفعة للمورد"
        }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text(voucherTitle, fontWeight = FontWeight.Bold, color = BrandBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(targetName, fontWeight = FontWeight.SemiBold, color = BrandBlue)
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text(if (isEn) "Paid Amount ($currency)" else "المبلغ المدفوع ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_amount_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (isEn) "Note (Optional)" else "البيان / ملاحظة (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(if (isEn) "Payment Channel:" else "قناة الدفع:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "cash" to (if (isEn) "Cash" else "نقدي"),
                            "jaib" to (if (isEn) "Jaib" else "جيب"),
                            "wallet" to (if (isEn) "Wallets" else "محافظ")
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = channel == key,
                                onClick = { channel = key },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${if (isEn) "Date" else "التاريخ"}: ${dateFormat.format(Date(paymentDate))}")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showPaymentDialog = false }) { Text(if (isEn) "Cancel" else "إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        val amtBd = MainViewModel.bd(amountStr)
                        if (amtBd.toDouble() <= 0.0) {
                            Toast.makeText(
                                context,
                                if (isEn) "Enter a valid amount > 0" else "أدخل مبلغاً صحيحاً أكبر من صفر",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }
                        val stamp = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date())
                        val suffix = (abs(System.nanoTime()) % 10000L).toString().padStart(4, '0')
                        val isDisbursement = isCustomerTarget && paymentIsDisbursement
                        val ref = "${if (!isDisbursement && isCustomerTarget) "RV" else "PV"}-$stamp-$suffix"

                        scope.launch {
                            if (isDisbursement) {
                                val tx = Transaction(
                                    type = "customer_disbursement",
                                    partyId = targetId,
                                    partyName = targetName,
                                    amount = amtBd.toDouble(),
                                    paymentMethod = channel,
                                    date = paymentDate,
                                    invoiceRef = ref,
                                    note = note.trim(),
                                    currency = currency
                                )
                                vm.processTransaction(tx)
                                showPaymentDialog = false
                                val pdf = PdfHelper.generateVoucherPdf(context, tx)
                                previewFile = pdf to "سند رقم $ref"
                            } else {
                                when (val result = vm.recordPayment(
                                    partyId = targetId,
                                    partyName = targetName,
                                    amount = amtBd,
                                    paymentMethod = channel,
                                    invoiceRef = ref,
                                    note = note.trim(),
                                    currency = currency,
                                    date = paymentDate,
                                    isSupplierPayment = !isCustomerTarget
                                )) {
                                    is AccountingActionResult.Success -> {
                                        showPaymentDialog = false
                                        val tx = Transaction(
                                            type = if (isCustomerTarget) "payment" else "supplier_payment",
                                            partyId = targetId,
                                            partyName = targetName,
                                            amount = amtBd.toDouble(),
                                            paymentMethod = channel,
                                            date = paymentDate,
                                            invoiceRef = result.reference,
                                            note = note.trim(),
                                            currency = currency
                                        )
                                        val pdf = PdfHelper.generateVoucherPdf(context, tx)
                                        previewFile = pdf to "سند رقم ${result.reference}"
                                    }
                                    is AccountingActionResult.Error -> {
                                        Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.testTag("confirm_record_payment_button")
                ) { Text(if (isEn) "Save Payment" else "حفظ الدفعة", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        )

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = paymentDate)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        paymentDate = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                        showDatePicker = false
                    }) { Text(if (isEn) "OK" else "موافق") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(if (isEn) "Cancel" else "إلغاء") } }
            ) { DatePicker(state = datePickerState) }
        }
    }
}

private fun buildWhatsAppCustomerMessage(
    customer: Customer,
    assess: CustomerAssessment?,
    currency: String
): String {
    val balLabel = if (customer.balance < 0.0) {
        "${formatMoney(abs(customer.balance), currency)} (رصيد لكم بالمقدم)"
    } else {
        formatMoney(customer.balance, currency)
    }
    return when {
        assess?.isDueSoon == true ->
            "السلام عليكم ${customer.name}، نود تذكيركم بأن موعد استحقاق رصيدكم ($balLabel) خلال ${assess.daysUntilDue} أيام. شاكرين تعاونكم."
        assess?.isOverdue == true ->
            "الأخ ${customer.name} المحترم، يرجى التكرم بسداد الرصيد المتأخر المستحق ($balLabel) في أقرب وقت لتجنب إيقاف الآجل."
        assess?.isDormant30Days == true ->
            "مرحباً ${customer.name}، اشتقنا لتعاملكم معنا! يسعدنا خدمتكم وتوفير طلباتكم الجديدة بأفضل الأسعار."
        else ->
            "مرحباً ${customer.name}، رصيد حسابك الحالي هو: $balLabel"
    }
}

@Composable
private fun PartyFormDialog(
    title: String,
    initialName: String,
    initialPhone: String,
    initialOpeningBalance: Double,
    initialCreditLimit: Double,
    initialTermDays: Int,
    initialManualTier: String?,
    showCustomerFields: Boolean,
    isNewRecord: Boolean,
    isEn: Boolean,
    currency: String,
    onSave: (String, String, Double, Double, Int, String?) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var openingBalanceStr by remember {
        mutableStateOf(if (isNewRecord && initialOpeningBalance != 0.0) initialOpeningBalance.toString() else "")
    }
    var creditLimitStr by remember {
        mutableStateOf(if (initialCreditLimit > 0.0) initialCreditLimit.toString() else "")
    }
    var termDaysStr by remember { mutableStateOf(initialTermDays.toString()) }
    var manualTier by remember { mutableStateOf(initialManualTier) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandBlue)
                if (onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = BrandRed)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEn) "Name *" else "الاسم *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isEn) "Phone" else "الهاتف") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isNewRecord) {
                    OutlinedTextField(
                        value = openingBalanceStr,
                        onValueChange = { openingBalanceStr = it },
                        label = {
                            Text(
                                if (isEn) "Opening Balance ($currency)"
                                else "الرصيد الافتتاحي ($currency)"
                            )
                        },
                        placeholder = { Text("0.0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_opening_balance_input")
                    )
                }
                if (showCustomerFields) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = creditLimitStr,
                            onValueChange = { creditLimitStr = it },
                            label = { Text(if (isEn) "Credit Limit ($currency)" else "السقف التأميني ($currency)") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("customer_credit_limit_input")
                        )
                        OutlinedTextField(
                            value = termDaysStr,
                            onValueChange = { termDaysStr = it },
                            label = { Text(if (isEn) "Term (Days)" else "مهلة السداد") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(if (isEn) "Customer Classification:" else "تصنيف العميل:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = manualTier == null,
                            onClick = { manualTier = null },
                            label = { Text(if (isEn) "Auto" else "تلقائي", fontSize = 11.sp) }
                        )
                        CustomerTier.entries.forEach { tier ->
                            FilterChip(
                                selected = manualTier == tier.key,
                                onClick = { manualTier = tier.key },
                                label = { Text(if (isEn) tier.labelEn else tier.labelAr, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "إلغاء") } },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val openingBal = (openingBalanceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        val limit = (creditLimitStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        val term = (termDaysStr.toIntOrNull() ?: 30).coerceIn(1, 365)
                        onSave(name.trim(), phone.trim(), openingBal, limit, term, manualTier)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("save_party_button")
            ) { Text(if (isEn) "Save" else "حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isEn) "Confirm Delete" else "تأكيد الحذف", fontWeight = FontWeight.Bold) },
            text = { Text(if (isEn) "Delete \"$name\"?" else "هل أنت متأكد من حذف \"$name\"؟ يرجى تصفية الرصيد أولاً.") },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(if (isEn) "Cancel" else "إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Delete" else "تأكيد الحذف") }
            }
        )
    }
}

private fun partyBalanceStatus(balance: Double, isSupplier: Boolean, isEn: Boolean = false): String = when {
    !isSupplier && balance < -0.005 -> if (isEn) "Cr" else "له"
    !isSupplier && balance > 0.005 -> if (isEn) "Dr" else "عليه"
    isSupplier && balance < -0.005 -> if (isEn) "Adv" else "لنا"
    isSupplier && balance > 0.005 -> if (isEn) "Due" else "علينا"
    else -> if (isEn) "0" else "مسدد"
}

private fun txBalanceImpact(tx: Transaction): Double = when (tx.type) {
    "sale" -> if (tx.paymentMethod == "credit") tx.amount else 0.0
    "sale_return" -> if (tx.paymentMethod == "credit") -tx.amount else 0.0
    "payment" -> -tx.amount
    "customer_disbursement" -> tx.amount
    "purchase" -> if (tx.paymentMethod == "credit") tx.amount else 0.0
    "purchase_return" -> if (tx.paymentMethod == "credit") -tx.amount else 0.0
    "supplier_payment" -> -tx.amount
    else -> 0.0
}

@Composable
private fun StatementDialog(
    partyName: String,
    phone: String,
    balance: Double,
    creditLimit: Double,
    isSupplier: Boolean,
    isEn: Boolean,
    assessment: CustomerAssessment?,
    currency: String,
    transactions: List<Transaction>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onWhatsAppText: () -> Unit,
    onSharePdf: () -> Unit,
    onWithdrawalsPdf: (() -> Unit)?,
    onRecordPayment: () -> Unit,
    onOpenVouchers: () -> Unit,
    onDeleteTransaction: (Transaction) -> Unit
) {
    val dateFormat = SimpleDateFormat("MM/dd", Locale.US)
    var txToDelete by remember { mutableStateOf<Transaction?>(null) }

    val txsWithRunning = remember(transactions, balance) {
        val chrono = transactions.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
        val totalDelta = chrono.sumOf { txBalanceImpact(it) }
        var running = balance - totalDelta
        val pairs = chrono.map { tx ->
            running += txBalanceImpact(tx)
            tx to running
        }
        pairs.reversed()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Statement: $partyName" else "كشف حساب: $partyName",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = BrandBlue
                    )
                    if (assessment != null) {
                        val isZeroCommitted = abs(balance) <= 0.01 &&
                            assessment.tier != CustomerTier.DELAYED &&
                            assessment.tier != CustomerTier.BLOCKED
                        val starsDisplay = if (isZeroCommitted) 5 else assessment.stars.coerceIn(1, 5)
                        val pctDisplay = if (isZeroCommitted) 100 else (assessment.complianceScore * 100.0).toInt().coerceIn(0, 100)
                        Text(
                            text = "${starsDisplay}★ • ${pctDisplay}% • ${if (isEn) assessment.tier.labelEn else assessment.tier.labelAr}",
                            fontSize = 11.sp,
                            color = if (isZeroCommitted) BrandGreen else BrandGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = if (isEn) "Edit" else "تعديل", tint = BrandBlue)
                }
            }
        },
        text = {
            Column(Modifier.height(370.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${formatMoney(abs(balance), currency)} (${partyBalanceStatus(balance, isSupplier, isEn)})",
                            fontWeight = FontWeight.Bold,
                            color = if (balance > 0.005) BrandRed else BrandGreen,
                            fontSize = 14.sp
                        )
                        if (!isSupplier && creditLimit > 0.0) {
                            Text(
                                text = if (isEn) "Limit: ${formatMoney(creditLimit, currency)}" else "السقف التأميني: ${formatMoney(creditLimit, currency)}",
                                fontSize = 11.sp,
                                color = if (balance > creditLimit) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        if (onWithdrawalsPdf != null) {
                            TextButton(onClick = onWithdrawalsPdf) {
                                Text(if (isEn) "Items" else "السحبيات", fontSize = 11.sp)
                            }
                        }
                        TextButton(onClick = onOpenVouchers) {
                            Text(if (isEn) "Vouchers" else "السندات", fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onRecordPayment,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(44.dp)
                            .testTag("record_payment_button")
                    ) {
                        Icon(Icons.Filled.Payment, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isEn) "Collect" else "تحصيل دفعة",
                            color = BrandBlueDark,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onWhatsAppText,
                        enabled = phone.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(44.dp)
                            .testTag("statement_whatsapp_reminder_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isEn) "Remind" else "تذكير واتساب",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onSharePdf,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(44.dp)
                            .testTag("statement_export_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "تصدير PDF", tint = BrandBlue, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (isEn) "PDF" else "تصدير PDF",
                            color = BrandBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                StatementTableHeader(
                    colDate = if (isEn) "Date" else "التاريخ",
                    colStatement = if (isEn) "Details" else "البيان",
                    colMovement = if (isEn) "Amount" else "الحركة",
                    colBalance = if (isEn) "Balance" else "الرصيد"
                )
                if (txsWithRunning.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isEn) "No recorded transactions" else "لا توجد حركات مسجلة",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(txsWithRunning, key = { _, p -> p.first.id }) { idx, (tx, runningAfter) ->
                            val impact = txBalanceImpact(tx)
                            val title = when (tx.type) {
                                "sale" -> "${if (isEn) "Sale" else "فاتورة بيع"}: ${tx.productName ?: ""}"
                                "purchase" -> "${if (isEn) "Purchase" else "فاتورة شراء"}: ${tx.productName ?: ""}"
                                "sale_return" -> if (isEn) "Sale Return" else "مرتجع بيع"
                                "purchase_return" -> if (isEn) "Purchase Return" else "مرتجع شراء"
                                "payment" -> if (isEn) "Receipt" else "سند قبض"
                                "supplier_payment" -> if (isEn) "Payment" else "سند صرف"
                                "customer_disbursement" -> if (isEn) "Disbursement" else "صرف للعميل"
                                else -> tx.type
                            }
                            val movePrefix = if (impact > 0.005) "+" else if (impact < -0.005) "-" else ""
                            StatementTableRow(
                                dateText = dateFormat.format(Date(tx.date)),
                                statement = title,
                                subStatement = tx.invoiceRef,
                                movementText = "$movePrefix${formatMoney(tx.amount)}",
                                movementColor = if (impact >= 0) BrandRed else BrandGreen,
                                balanceText = "${formatMoney(abs(runningAfter))} ${partyBalanceStatus(runningAfter, isSupplier, isEn)}",
                                balanceColor = if (runningAfter > 0.005) BrandRed else BrandGreen,
                                isAlternate = idx % 2 == 1,
                                actions = listOf(
                                    StatementRowAction(if (isEn) "Reverse & Delete" else "حذف وعكس العملية", isDestructive = true) {
                                        txToDelete = tx
                                    }
                                )
                            )
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isEn) "Close" else "إغلاق") } },
        confirmButton = {
            Button(
                onClick = onRecordPayment,
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold)
            ) {
                Text(if (isEn) "Collect Payment" else "تحصيل دفعة", fontWeight = FontWeight.Bold)
            }
        }
    )

    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text(if (isEn) "Confirm Reverse & Delete" else "تأكيد حذف وعكس الحركة", fontWeight = FontWeight.Bold) },
            text = { Text(if (isEn) "This reverses stock, balance, and journal entries. Continue?" else "سيتم حذف هذه العملية وعكس أثرها على المخزون ورصيد الحساب والقيود المحاسبية. هل تريد المتابعة؟") },
            dismissButton = { TextButton(onClick = { txToDelete = null }) { Text(if (isEn) "Cancel" else "إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(txToDelete!!)
                        txToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Reverse" else "حذف وعكس") }
            }
        )
    }
}
