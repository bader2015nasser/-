package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.CardItem
import com.bmsoft.tajerlite.data.CardTransaction
import com.bmsoft.tajerlite.data.Customer
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.ui.components.CompactFilterState
import com.bmsoft.tajerlite.ui.components.CompactSearchFilterBar
import com.bmsoft.tajerlite.ui.components.CompactSortBy
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.SearchableEntityPickerDialog
import com.bmsoft.tajerlite.ui.components.SearchablePickerField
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
import com.bmsoft.tajerlite.utils.PdfHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsInventoryScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val cards by vm.cardItems.collectAsStateWithLifecycle()
    val cardTransactions by vm.cardTransactions.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Categories, 1 = Operations Ledger
    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var opTypeFilter by remember { mutableStateOf("all") }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardItem?>(null) }
    var deleteCardConfirm by remember { mutableStateOf<CardItem?>(null) }
    var deleteTxConfirm by remember { mutableStateOf<CardTransaction?>(null) }
    var operationMode by remember { mutableStateOf<Pair<String, CardItem?>?>(null) } // mode to preselected card
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val filteredCards = remember(cards, filterState) {
        val base = cards.filter { c ->
            matchesCompactFilter(
                dateMillis = c.updatedAt,
                searchableTexts = listOf(c.name, c.category),
                filter = filterState
            )
        }
        val comparator = when (filterState.sortBy) {
            CompactSortBy.DATE -> compareBy<CardItem> { it.updatedAt }
            CompactSortBy.AMOUNT -> compareBy<CardItem> { (if (it.costPrice > 0.0) it.costPrice else it.price) * it.quantity }
            CompactSortBy.NAME -> compareBy<CardItem> { it.name.lowercase() }
        }
        if (filterState.ascending) base.sortedWith(comparator) else base.sortedWith(comparator.reversed())
    }

    val filteredCardTxs = remember(cardTransactions, filterState, opTypeFilter, currency) {
        val base = cardTransactions.filter { tx ->
            (opTypeFilter == "all" || tx.type == opTypeFilter) &&
                matchesCompactFilter(
                    dateMillis = tx.date,
                    searchableTexts = listOf(tx.cardName, tx.category, tx.partyName, tx.invoiceRef, tx.note),
                    filter = filterState,
                    currency = tx.currency.ifBlank { currency }
                )
        }
        when (filterState.sortBy) {
            CompactSortBy.DATE -> if (filterState.ascending) base.sortedBy { it.date } else base.sortedByDescending { it.date }
            CompactSortBy.AMOUNT -> if (filterState.ascending) base.sortedBy { it.totalAmount } else base.sortedByDescending { it.totalAmount }
            CompactSortBy.NAME -> if (filterState.ascending) base.sortedBy { it.cardName.lowercase() } else base.sortedByDescending { it.cardName.lowercase() }
        }
    }

    val totalCount = filteredCards.sumOf { it.quantity }
    val totalCostValue = filteredCards.sumOf { (if (it.costPrice > 0.0) it.costPrice else it.price) * it.quantity }
    val totalSaleValue = filteredCards.sumOf { it.price * it.quantity }
    val periodSales = filteredCardTxs.filter { it.type == "sale" }.sumOf { it.totalAmount }
    val periodPurchases = filteredCardTxs.filter { it.type == "purchase" }.sumOf { it.totalAmount }
    val periodProfit = filteredCardTxs.filter { it.type == "sale" }.sumOf { it.profit }
    val dateFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.US) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(strings.cardsVaultTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("cards_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { searchVisible = !searchVisible }) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = if (isEn) "Search" else "بحث",
                            tint = if (searchVisible) BrandGold else Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            val file = PdfHelper.generateCardsVaultFullPdf(context, filteredCards, filteredCardTxs)
                            previewFile = file to (if (isEn) "Cards Vault Comprehensive Report" else "تقرير صندوق وجرد وأرباح الكروت")
                        },
                        modifier = Modifier.testTag("cards_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = BrandGold,
                modifier = Modifier.testTag("add_card_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (isEn) "Add Card Type" else "إضافة فئة كرت", tint = Color(0xFF0A2458))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .testTag("cards_inventory_screen")
        ) {
            CompactSearchFilterBar(
                state = filterState,
                onStateChange = { filterState = it },
                visible = searchVisible,
                showCurrencyFilter = true
            )

            // KPI Summary Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(BrandBlueDark, BrandBlue)))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                text = if (isEn) "Cards Vault ($totalCount pcs)" else "صندوق الكروت ($totalCount كرت)",
                                color = BrandGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = if (isEn) "Cost: ${formatMoney(totalCostValue, currency)}" else "التكلفة: ${formatMoney(totalCostValue, currency)}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isEn) "Sale Val: ${formatMoney(totalSaleValue, currency)}" else "القيمة البيعية: ${formatMoney(totalSaleValue, currency)}",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = if (isEn) "Net Profit: ${formatMoney(periodProfit, currency)}" else "صافي الربح: ${formatMoney(periodProfit, currency)}",
                                color = if (periodProfit >= 0.0) Color(0xFF5CF2B0) else Color(0xFFFF8A80),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (isEn) "Sales: ${formatMoney(periodSales, currency)}" else "المبيعات: ${formatMoney(periodSales, currency)}",
                            fontSize = 11.sp,
                            color = Color(0xFFA7F3D0)
                        )
                        Text(
                            text = if (isEn) "Purchases: ${formatMoney(periodPurchases, currency)}" else "المشتريات: ${formatMoney(periodPurchases, currency)}",
                            fontSize = 11.sp,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
            }

            // Primary Action Bar (Buy / Sell / Stocktake)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        if (cards.isEmpty()) showAddDialog = true else operationMode = "sale" to null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cards_sell_button")
                ) {
                    Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEn) "Sell" else "بيع كروت", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (cards.isEmpty()) showAddDialog = true else operationMode = "purchase" to null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold, contentColor = Color(0xFF0A2458)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cards_buy_button")
                ) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEn) "Buy" else "شراء كروت", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        if (cards.isEmpty()) showAddDialog = true else operationMode = "adjustment" to null
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cards_stocktake_button")
                ) {
                    Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEn) "Count" else "جرد فوري", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = if (isEn) "Cards (${filteredCards.size})" else "فئات الكروت (${filteredCards.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = if (isEn) "Operations (${filteredCardTxs.size})" else "سجل العمليات (${filteredCardTxs.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                StatementTableHeader(
                    colDate = if (isEn) "Updated" else "آخر تحديث",
                    colStatement = strings.colStatement,
                    colMovement = if (isEn) "Qty / Cost / Price" else "العدد / تكلفة / بيع",
                    colBalance = strings.colBalance
                )

                if (filteredCards.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (cards.isEmpty()) {
                                if (isEn) "No card denominations added yet" else "لا توجد فئات كروت مضافة بعد"
                            } else {
                                if (isEn) "No matching cards found" else "لا توجد فئات مطابقة للبحث"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(filteredCards, key = { _, c -> c.id }) { idx, card ->
                            val isLow = card.quantity <= card.minQuantity
                            val effCost = if (card.costPrice > 0.0) card.costPrice else card.price
                            val lineValue = effCost * card.quantity

                            StatementTableRow(
                                dateText = dateFormat.format(Date(card.updatedAt)),
                                statement = card.name,
                                subStatement = listOfNotNull(
                                    card.category.takeIf { it.isNotBlank() },
                                    if (isEn) "Qty: ${card.quantity}" else "متوفر: ${card.quantity}"
                                ).joinToString(" • "),
                                movementText = "${formatMoney(effCost)} / ${formatMoney(card.price)}",
                                movementColor = if (isLow) BrandRed else MaterialTheme.colorScheme.primary,
                                balanceText = formatMoney(lineValue, currency),
                                balanceColor = if (isLow) BrandRed else BrandGreen,
                                isAlternate = idx % 2 == 1,
                                onRowClick = { operationMode = "sale" to card },
                                actions = listOf(
                                    StatementRowAction(if (isEn) "Sell Card" else "بيع هذه الفئة") {
                                        operationMode = "sale" to card
                                    },
                                    StatementRowAction(if (isEn) "Purchase Stock" else "شراء كمية لهذه الفئة") {
                                        operationMode = "purchase" to card
                                    },
                                    StatementRowAction(if (isEn) "Physical Count" else "جرد فعلي للفئة") {
                                        operationMode = "adjustment" to card
                                    },
                                    StatementRowAction(if (isEn) "Edit Card Details" else "تعديل بيانات الفئة") {
                                        editingCard = card
                                    },
                                    StatementRowAction(if (isEn) "Cards Vault PDF" else "معاينة تقرير الكروت PDF") {
                                        val file = PdfHelper.generateCardsVaultFullPdf(context, filteredCards, filteredCardTxs)
                                        previewFile = file to (if (isEn) "Cards Vault Report" else "تقرير صندوق الكروت الشامل")
                                    },
                                    StatementRowAction(if (isEn) "Delete Card" else "حذف الفئة", isDestructive = true) {
                                        deleteCardConfirm = card
                                    }
                                )
                            )
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to strings.periodAll,
                        "sale" to if (isEn) "Sales" else "مبيعات",
                        "purchase" to if (isEn) "Purchases" else "مشتريات",
                        "adjustment" to if (isEn) "Counts" else "تسويات جرد"
                    ).forEach { (k, label) ->
                        FilterChip(
                            selected = opTypeFilter == k,
                            onClick = { opTypeFilter = k },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                StatementTableHeader(
                    colDate = strings.colDate,
                    colStatement = strings.colStatement,
                    colMovement = strings.colMovement,
                    colBalance = if (isEn) "Profit / Var" else "الربح / الفارق"
                )

                if (filteredCardTxs.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isEn) "No card operations recorded yet" else "لا توجد عمليات بيع أو شراء أو جرد مسجلة بعد",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(filteredCardTxs, key = { _, tx -> tx.id }) { idx, tx ->
                            val curr = tx.currency.ifBlank { currency }
                            val typeTitle = when (tx.type) {
                                "sale" -> if (isEn) "Sale: ${tx.cardName} (×${tx.quantity})" else "بيع: ${tx.cardName} (×${tx.quantity})"
                                "purchase" -> if (isEn) "Buy: ${tx.cardName} (×${tx.quantity})" else "شراء: ${tx.cardName} (×${tx.quantity})"
                                else -> if (isEn) "Count: ${tx.cardName} (${tx.previousQty}→${tx.quantity})" else "جرد: ${tx.cardName} (${tx.previousQty}→${tx.quantity})"
                            }
                            val payLabel = when (tx.paymentMethod) {
                                "credit" -> if (isEn) "Credit" else "آجل"
                                "jaib" -> if (isEn) "Jaib" else "جيب"
                                "wallet" -> if (isEn) "Wallet" else "محفظة"
                                "transfer" -> if (isEn) "Transfer" else "حوالة"
                                else -> if (isEn) "Cash" else "نقدي"
                            }
                            val sub = listOfNotNull(
                                tx.invoiceRef.takeIf { it.isNotBlank() },
                                tx.partyName.takeIf { it.isNotBlank() },
                                if (tx.type != "adjustment") payLabel else null
                            ).joinToString(" • ")

                            val movText = when (tx.type) {
                                "sale" -> "+${formatMoney(tx.totalAmount, curr)}"
                                "purchase" -> "-${formatMoney(tx.totalAmount, curr)}"
                                else -> "${if (tx.quantity - tx.previousQty >= 0) "+" else ""}${tx.quantity - tx.previousQty}"
                            }
                            val movColor = when (tx.type) {
                                "sale" -> BrandGreen
                                "purchase" -> BrandRed
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val profitText = when (tx.type) {
                                "sale" -> formatMoney(tx.profit, curr)
                                "purchase" -> "${if (isEn) "Cost" else "تكلفة"} ${formatMoney(tx.unitCost)}"
                                else -> formatMoney(tx.profit, curr)
                            }
                            val profitColor = if (tx.profit >= 0.0) BrandGreen else BrandRed

                            StatementTableRow(
                                dateText = dateFormat.format(Date(tx.date)),
                                statement = typeTitle,
                                subStatement = sub,
                                movementText = movText,
                                movementColor = movColor,
                                balanceText = profitText,
                                balanceColor = profitColor,
                                isAlternate = idx % 2 == 1,
                                actions = listOf(
                                    StatementRowAction(if (isEn) "Preview Invoice / Voucher PDF" else "معاينة فاتورة/سند الكرت PDF") {
                                        val file = PdfHelper.generateCardOperationInvoicePdf(context, tx)
                                        previewFile = file to tx.invoiceRef.ifBlank { typeTitle }
                                    },
                                    StatementRowAction(if (isEn) "Reverse & Delete" else "حذف وعكس القيد", isDestructive = true) {
                                        deleteTxConfirm = tx
                                    }
                                )
                            )
                        }
                        item { Spacer(Modifier.height(72.dp)) }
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

    operationMode?.let { (mode, preselectedCard) ->
        CardOperationDialog(
            mode = mode,
            initialCard = preselectedCard ?: cards.firstOrNull(),
            cards = cards,
            customers = customers,
            suppliers = suppliers,
            currency = currency,
            isEn = isEn,
            onDismiss = { operationMode = null },
            onSubmit = { cardId, qty, unitAmt, payMethod, partyId, partyName, note ->
                scope.launch {
                    val saved = vm.submitCardOperation(
                        type = mode,
                        cardId = cardId,
                        quantity = qty,
                        unitAmount = unitAmt,
                        paymentMethod = payMethod,
                        partyId = partyId,
                        partyName = partyName,
                        note = note,
                        currency = currency
                    )
                    operationMode = null
                    if (saved != null) {
                        Toast.makeText(
                            context,
                            if (isEn) "Card operation recorded" else "تم تسجيل العملية وترحيل القيد بنجاح",
                            Toast.LENGTH_SHORT
                        ).show()
                        val file = PdfHelper.generateCardOperationInvoicePdf(context, saved)
                        previewFile = file to saved.invoiceRef
                    }
                }
            }
        )
    }

    if (showAddDialog) {
        CardFormDialog(
            initial = null,
            isEn = isEn,
            onSave = { vm.addCardItem(it); showAddDialog = false },
            onDelete = null,
            onDismiss = { showAddDialog = false }
        )
    }

    if (editingCard != null) {
        CardFormDialog(
            initial = editingCard,
            isEn = isEn,
            onSave = { vm.updateCardItem(it); editingCard = null },
            onDelete = { deleteCardConfirm = editingCard; editingCard = null },
            onDismiss = { editingCard = null }
        )
    }

    deleteCardConfirm?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCardConfirm = null },
            title = { Text(if (isEn) "Confirm Delete Card" else "تأكيد حذف فئة الكرت", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isEn) "Delete card category \"${target.name}\"?"
                    else "هل أنت متأكد من حذف فئة الكرت \"${target.name}\"؟"
                )
            },
            dismissButton = { TextButton(onClick = { deleteCardConfirm = null }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteCardItem(target)
                        deleteCardConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Delete" else "حذف") }
            }
        )
    }

    deleteTxConfirm?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTxConfirm = null },
            title = { Text(if (isEn) "Reverse & Delete Card Entry" else "عكس وحذف عملية الكروت", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isEn) {
                        "This will restore card stock, reverse customer/supplier balance (if credit), and remove the double-entry journal."
                    } else {
                        "سيتم استرجاع كمية الكروت وعكس أثر الرصيد والقيود المحاسبية لهذه العملية. هل تريد المتابعة؟"
                    }
                )
            },
            dismissButton = { TextButton(onClick = { deleteTxConfirm = null }) { Text(strings.cancelLabel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.reverseAndDeleteCardTransaction(target)
                        deleteTxConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Reverse & Delete" else "حذف وعكس") }
            }
        )
    }
}

@Composable
private fun CardOperationDialog(
    mode: String,
    initialCard: CardItem?,
    cards: List<CardItem>,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    currency: String,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        cardId: Long,
        quantity: Int,
        unitAmount: Double,
        paymentMethod: String,
        partyId: Long,
        partyName: String,
        note: String
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedCard by remember(initialCard) { mutableStateOf(initialCard) }
    var showCardPicker by remember { mutableStateOf(false) }

    var qtyStr by remember(mode, initialCard?.id) {
        mutableStateOf(if (mode == "adjustment") (initialCard?.quantity ?: 0).toString() else "1")
    }
    var unitAmtStr by remember(mode, initialCard?.id) {
        val initVal = when (mode) {
            "purchase" -> initialCard?.let { if (it.costPrice > 0.0) it.costPrice else it.price }
            "sale" -> initialCard?.price
            else -> 0.0
        }
        mutableStateOf(initVal?.takeIf { it > 0.0 }?.toString() ?: "")
    }
    var paymentMethod by remember { mutableStateOf("cash") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var selectedSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showPartyPicker by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val qty = qtyStr.toIntOrNull() ?: 0
    val unitAmt = unitAmtStr.toDoubleOrNull() ?: 0.0
    val effCost = selectedCard?.let { if (it.costPrice > 0.0) it.costPrice else it.price } ?: 0.0
    val lineTotal = qty.coerceAtLeast(0) * unitAmt.coerceAtLeast(0.0)
    val estProfit = if (mode == "sale") lineTotal - (qty.coerceAtLeast(0) * effCost) else 0.0

    val title = when (mode) {
        "purchase" -> if (isEn) "Purchase Cards (Stock In)" else "شراء كروت (توريد للمخزون)"
        "sale" -> if (isEn) "Sell Cards" else "بيع كروت"
        else -> if (isEn) "Card Physical Stocktake" else "جرد فعلي لصندوق الكروت"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchablePickerField(
                    value = selectedCard?.let { "${it.name} (${if (isEn) "Stock" else "متوفر"}: ${it.quantity})" } ?: "",
                    label = if (isEn) "Select Card Type" else "اختر فئة الكرت",
                    placeholder = if (isEn) "Tap to search card..." else "اضغط لاختيار فئة الكرت...",
                    onClick = { showCardPicker = true },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = it },
                    label = {
                        Text(
                            if (mode == "adjustment") {
                                if (isEn) "Actual Physical Count" else "العدد الفعلي على الرف"
                            } else {
                                if (isEn) "Quantity" else "الكمية"
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (mode != "adjustment") {
                    OutlinedTextField(
                        value = unitAmtStr,
                        onValueChange = { unitAmtStr = it },
                        label = {
                            Text(
                                if (mode == "purchase") {
                                    if (isEn) "Unit Purchase Cost ($currency)" else "تكلفة الشراء للكرت ($currency)"
                                } else {
                                    if (isEn) "Unit Sale Price ($currency)" else "سعر البيع للكرت ($currency)"
                                }
                            )
                        },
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
                        listOf(
                            "cash" to if (isEn) "Cash" else "نقدي",
                            "jaib" to if (isEn) "Jaib" else "جيب",
                            "wallet" to if (isEn) "Wallet" else "محافظ",
                            "transfer" to if (isEn) "Transfer" else "حوالة",
                            "credit" to if (isEn) "Credit" else "آجل"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = paymentMethod == key,
                                onClick = { paymentMethod = key },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (paymentMethod == "credit") {
                        SearchablePickerField(
                            value = if (mode == "purchase") selectedSupplier?.name ?: "" else selectedCustomer?.name ?: "",
                            label = if (mode == "purchase") {
                                if (isEn) "Select Supplier (Credit)" else "اختر المورد (آجل)"
                            } else {
                                if (isEn) "Select Customer (Credit)" else "اختر العميل (آجل)"
                            },
                            placeholder = if (isEn) "Tap to select party..." else "اضغط لاختيار الحساب...",
                            onClick = { showPartyPicker = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isEn) "Total" else "الإجمالي", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(formatMoney(lineTotal, currency), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    if (mode == "sale" && effCost > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isEn) "Expected Net Profit" else "صافي الربح المتوقع", fontSize = 12.5.sp)
                            Text(
                                formatMoney(estProfit, currency),
                                fontWeight = FontWeight.Bold,
                                color = if (estProfit >= 0.0) BrandGreen else BrandRed
                            )
                        }
                    }
                } else if (selectedCard != null) {
                    val diff = qty - selectedCard!!.quantity
                    val diffVal = diff * effCost
                    Text(
                        text = if (diff >= 0) {
                            if (isEn) "Surplus: +$diff (+${formatMoney(diffVal, currency)})" else "فائض جرد: +$diff (+${formatMoney(diffVal, currency)})"
                        } else {
                            if (isEn) "Shortage: $diff (${formatMoney(diffVal, currency)})" else "عجز جرد: $diff (${formatMoney(diffVal, currency)})"
                        },
                        fontWeight = FontWeight.Bold,
                        color = if (diff >= 0) BrandGreen else BrandRed,
                        fontSize = 12.5.sp
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isEn) "Note (Optional)" else "ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "إلغاء") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val card = selectedCard
                    if (card == null) {
                        Toast.makeText(context, if (isEn) "Select a card type" else "اختر فئة الكرت أولاً", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (mode != "adjustment" && qty <= 0) {
                        Toast.makeText(context, if (isEn) "Enter valid quantity" else "أدخل كمية صحيحة", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (mode == "adjustment" && qty < 0) {
                        Toast.makeText(context, if (isEn) "Invalid count" else "أدخل عدداً صحيحاً", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (mode == "sale" && qty > card.quantity) {
                        Toast.makeText(context, if (isEn) "Insufficient card stock" else "الكمية المطلوبة أكبر من المتوفر (${card.quantity})", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val partyId = when {
                        paymentMethod != "credit" -> 0L
                        mode == "purchase" -> selectedSupplier?.id ?: 0L
                        else -> selectedCustomer?.id ?: 0L
                    }
                    val partyName = when {
                        paymentMethod != "credit" -> ""
                        mode == "purchase" -> selectedSupplier?.name ?: ""
                        else -> selectedCustomer?.name ?: ""
                    }
                    if (mode != "adjustment" && paymentMethod == "credit" && partyId == 0L) {
                        Toast.makeText(context, if (isEn) "Select party for credit" else "اختر الحساب للعملية الآجلة", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSubmit(card.id, qty, unitAmt, paymentMethod, partyId, partyName, note.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(if (isEn) "Confirm & Preview PDF" else "اعتماد ومعاينة PDF")
            }
        }
    )

    if (showCardPicker) {
        SearchableEntityPickerDialog(
            title = if (isEn) "Select Card Category" else "بحث واختيار فئة الكرت",
            items = cards,
            itemKey = { it.id },
            itemTitle = { it.name },
            itemSubtitle = { c ->
                val cost = if (c.costPrice > 0.0) c.costPrice else c.price
                "${c.category.ifBlank { "-" }} • ${if (isEn) "Qty" else "متوفر"}: ${c.quantity} • ${formatMoney(cost)} / ${formatMoney(c.price)}"
            },
            itemSearchText = { "${it.name} ${it.category}" },
            onSelect = { c ->
                selectedCard = c
                if (mode == "adjustment") {
                    qtyStr = c.quantity.toString()
                } else {
                    unitAmtStr = (if (mode == "purchase" && c.costPrice > 0.0) c.costPrice else c.price).toString()
                }
            },
            onDismiss = { showCardPicker = false }
        )
    }

    if (showPartyPicker) {
        if (mode == "purchase") {
            SearchableEntityPickerDialog(
                title = if (isEn) "Select Supplier" else "اختر المورد",
                items = suppliers,
                itemKey = { it.id },
                itemTitle = { it.name },
                itemSubtitle = { "${it.phone.ifBlank { "-" }} • ${formatMoney(it.balance, currency)}" },
                onSelect = { selectedSupplier = it },
                onDismiss = { showPartyPicker = false }
            )
        } else {
            SearchableEntityPickerDialog(
                title = if (isEn) "Select Customer" else "اختر العميل",
                items = customers,
                itemKey = { it.id },
                itemTitle = { it.name },
                itemSubtitle = { "${it.phone.ifBlank { "-" }} • ${formatMoney(it.balance, currency)}" },
                onSelect = { selectedCustomer = it },
                onDismiss = { showPartyPicker = false }
            )
        }
    }
}

@Composable
private fun CardFormDialog(
    initial: CardItem?,
    isEn: Boolean,
    onSave: (CardItem) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "") }
    var costPrice by remember(initial) { mutableStateOf(initial?.costPrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var price by remember(initial) { mutableStateOf(initial?.price?.toString() ?: "") }
    var qty by remember(initial) { mutableStateOf(initial?.quantity?.toString() ?: "") }
    var minQty by remember(initial) { mutableStateOf(initial?.minQuantity?.toString() ?: "5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (initial == null) (if (isEn) "Add Card Category" else "إضافة فئة كرت")
                    else (if (isEn) "Edit Card Category" else "تعديل فئة الكرت"),
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = if (isEn) "Delete" else "حذف الكرت", tint = BrandRed)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEn) "Card Name (e.g. 100 Card)" else "اسم الفئة (مثال: كرت 100)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (isEn) "Network / Category (Optional)" else "الشبكة / التصنيف (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costPrice,
                        onValueChange = { costPrice = it },
                        label = { Text(if (isEn) "Unit Cost" else "سعر التكلفة") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text(if (isEn) "Sale Price" else "سعر البيع") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text(if (isEn) "Opening Qty" else "الكمية") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minQty,
                        onValueChange = { minQty = it },
                        label = { Text(if (isEn) "Min Alert" else "الحد الأدنى") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "إلغاء") } },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            CardItem(
                                id = initial?.id ?: 0,
                                name = name.trim(),
                                category = category.trim(),
                                costPrice = (costPrice.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                price = (price.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                quantity = (qty.toIntOrNull() ?: 0).coerceAtLeast(0),
                                minQuantity = (minQty.toIntOrNull() ?: 5).coerceAtLeast(0),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text(if (isEn) "Save" else "حفظ") }
        }
    )
}
