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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.bmsoft.tajerlite.data.Product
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
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StocktakingScreen(
    vm: MainViewModel,
    onBack: (() -> Unit)? = null
) {
    val products by vm.products.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val valuationMethod by vm.valuationMethod.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current

    var searchVisible by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(CompactFilterState()) }
    var lowStockOnly by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<Product?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val lowCount = remember(products) { products.count { it.quantity <= it.minQuantity } }
    val totalBookValue = remember(products) { products.sumOf { it.costPrice * it.quantity } }

    val filteredProducts = remember(products, filterState, lowStockOnly) {
        val base = products.filter { p ->
            (!lowStockOnly || p.quantity <= p.minQuantity) &&
                matchesCompactFilter(
                    dateMillis = p.expiryDate,
                    searchableTexts = listOf(p.name, p.barcode),
                    filter = filterState
                )
        }
        val comparator = when (filterState.sortBy) {
            CompactSortBy.DATE -> compareBy<Product> { it.expiryDate ?: Long.MAX_VALUE }
            CompactSortBy.AMOUNT -> compareBy<Product> { it.costPrice * it.quantity }
            CompactSortBy.NAME -> compareBy<Product> { it.name.lowercase() }
        }
        if (filterState.ascending) base.sortedWith(comparator) else base.sortedWith(comparator.reversed())
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(strings.stocktakingTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("stocktaking_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                        }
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
                        val file = OfficialReportsPdfHelper.generateInventoryValuationPdf(
                            context = context,
                            products = filteredProducts,
                            transactions = transactions,
                            valuationMethod = valuationMethod
                        )
                        previewFile = file to (if (isEn) "Stocktaking & Valuation Report" else "تقرير جرد وتقييم المخزون")
                    }) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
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
                visible = searchVisible
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isEn) "Items: ${products.size} • Value: ${formatMoney(totalBookValue, currency)}"
                            else "الأصناف: ${products.size} • الدفترية: ${formatMoney(totalBookValue, currency)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isEn) "Policy: $valuationMethod" else "سياسة التقييم: $valuationMethod",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = {
                            Text(
                                text = if (isEn) "Low ($lowCount)" else "منخفض ($lowCount)",
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }

            StatementTableHeader(
                colDate = if (isEn) "Book Qty" else "الدفتر",
                colStatement = strings.colStatement,
                colMovement = if (isEn) "Cost" else "التكلفة",
                colBalance = if (isEn) "Value" else "القيمة"
            )

            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (products.isEmpty()) {
                            if (isEn) "No items available for stocktaking" else "لا توجد أصناف للجرد حالياً"
                        } else {
                            if (isEn) "No matching items found" else "لا توجد أصناف مطابقة للبحث"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(filteredProducts, key = { _, p -> p.id }) { idx, product ->
                        val isLow = product.quantity <= product.minQuantity
                        val carNote = if (product.carQuantity > 0) {
                            if (isEn) "Van: ${product.carQuantity}" else "السيارة: ${product.carQuantity}"
                        } else ""
                        val baseSub = product.barcode.ifBlank {
                            if (isEn) "Min: ${product.minQuantity}" else "الحد الأدنى: ${product.minQuantity}"
                        }
                        val sub = listOfNotNull(baseSub, carNote.takeIf { it.isNotBlank() }).joinToString(" • ")
                        StatementTableRow(
                            dateText = "${product.quantity}",
                            statement = product.name,
                            subStatement = sub,
                            movementText = formatMoney(product.costPrice),
                            movementColor = MaterialTheme.colorScheme.primary,
                            balanceText = formatMoney(product.quantity * product.costPrice, currency),
                            balanceColor = if (isLow) BrandRed else BrandGreen,
                            isAlternate = idx % 2 == 1,
                            onRowClick = { adjustTarget = product },
                            actions = listOf(
                                StatementRowAction(if (isEn) "Enter Physical Count" else "إدخال الجرد الفعلي") {
                                    adjustTarget = product
                                },
                                StatementRowAction(if (isEn) "Preview Stock PDF" else "معاينة تقرير الجرد PDF") {
                                    val file = OfficialReportsPdfHelper.generateInventoryValuationPdf(
                                        context = context,
                                        products = filteredProducts,
                                        transactions = transactions,
                                        valuationMethod = valuationMethod
                                    )
                                    previewFile = file to (if (isEn) "Stocktaking & Valuation Report" else "تقرير جرد وتقييم المخزون")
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

    if (adjustTarget != null) {
        val product = adjustTarget!!
        var actualQtyStr by remember(product.id) { mutableStateOf(product.quantity.toString()) }
        val parsed = actualQtyStr.toIntOrNull()
        val diff = if (parsed != null) parsed - product.quantity else 0

        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text(if (isEn) "Physical Count: ${product.name}" else "جرد فعلي: ${product.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isEn) "Current Book Qty: ${product.quantity}" else "الكمية الدفترية الحالية: ${product.quantity}")
                    OutlinedTextField(
                        value = actualQtyStr,
                        onValueChange = { actualQtyStr = it },
                        label = { Text(if (isEn) "Actual Shelf Qty" else "الكمية الفعلية على الرف") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (diff != 0) {
                        val diffVal = diff * product.costPrice
                        Text(
                            text = if (diff > 0) {
                                if (isEn) "Surplus: +$diff units (+${formatMoney(diffVal, currency)})" else "فائض جرد: +$diff وحدة (+${formatMoney(diffVal, currency)})"
                            } else {
                                if (isEn) "Shortage: $diff units (${formatMoney(diffVal, currency)})" else "عجز جرد: $diff وحدة (${formatMoney(diffVal, currency)})"
                            },
                            fontWeight = FontWeight.Bold,
                            color = if (diff > 0) BrandGreen else BrandRed,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newQty = actualQtyStr.toIntOrNull()
                        if (newQty == null || newQty < 0) {
                            Toast.makeText(context, "أدخل رقماً صحيحاً", Toast.LENGTH_SHORT).show()
                        } else if (newQty != product.quantity) {
                            vm.processTransaction(
                                Transaction(
                                    type = "adjustment",
                                    partyId = 0,
                                    partyName = "تسوية جرد",
                                    productId = product.id,
                                    productName = product.name,
                                    quantity = newQty,
                                    amount = 0.0,
                                    currency = currency
                                )
                            )
                            Toast.makeText(context, "تم تحديث جرد ${product.name} بقيد متوازن", Toast.LENGTH_SHORT).show()
                            adjustTarget = null
                        } else {
                            adjustTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("stock_update_${product.id}")
                ) { Text(if (isEn) "Confirm Adjustment" else "اعتماد التسوية") }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text(strings.cancelLabel) } }
        )
    }
}
