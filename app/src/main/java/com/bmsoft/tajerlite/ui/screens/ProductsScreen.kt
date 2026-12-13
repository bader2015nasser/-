package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.AccountingActionResult
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.Product
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandBlueDark
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    vm: MainViewModel,
    onOpenStocktaking: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val products by vm.products.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val valuationMethod by vm.valuationMethod.collectAsStateWithLifecycle()
    val expiryAlertDays by vm.expiryAlertDays.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var transferTarget by remember { mutableStateOf<Product?>(null) }
    var deleteProductTarget by remember { mutableStateOf<Product?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val filteredProducts = remember(products, searchQuery, lowStockOnly) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        products.filter { p ->
            val matchesQuery = q.isBlank() ||
                p.name.lowercase(Locale.ROOT).contains(q) ||
                p.barcode.lowercase(Locale.ROOT).contains(q)
            val matchesLow = !lowStockOnly || p.quantity <= p.minQuantity
            matchesQuery && matchesLow
        }.sortedBy { pNameKey(it.name) }
    }

    val now = System.currentTimeMillis()
    val expiryDateFmt = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
    val lowCount = remember(products) { products.count { it.quantity <= it.minQuantity } }
    val totalUnits = remember(products) { products.sumOf { it.quantity } }
    val totalCarUnits = remember(products) { products.sumOf { it.carQuantity } }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEn) "Products (${products.size})" else "الأصناف (${products.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val file = OfficialReportsPdfHelper.generateInventoryValuationPdf(
                            context = context,
                            products = filteredProducts,
                            transactions = transactions,
                            valuationMethod = valuationMethod
                        )
                        previewFile = file to (if (isEn) "Inventory Valuation ($valuationMethod)" else "تقرير تقييم وحركة المخزون ($valuationMethod)")
                    }) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.previewPdf, tint = Color.White)
                    }
                    IconButton(onClick = onOpenStocktaking, modifier = Modifier.testTag("products_stocktaking_button")) {
                        Icon(Icons.Filled.FactCheck, contentDescription = strings.stocktakingTitle, tint = BrandGold)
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
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (isEn) "Add Product" else "إضافة صنف")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Persistent always-visible Search Bar + Low Stock chip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(if (isEn) "Search item name or barcode..." else "ابحث باسم الصنف أو الباركود...")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = if (isEn) "Clear" else "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("products_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) {
                            "Warehouse: $totalUnits" + if (totalCarUnits > 0) " • Van: $totalCarUnits" else ""
                        } else {
                            "المستودع: $totalUnits" + if (totalCarUnits > 0) " • السيارة: $totalCarUnits" else ""
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandBlue
                    )
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = {
                            Text(
                                text = if (isEn) "Low Stock ($lowCount)" else "نقص المخزون ($lowCount)",
                                fontSize = 11.sp,
                                color = if (lowCount > 0) BrandRed else BrandGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                }
            }

            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (products.isEmpty()) {
                                if (isEn) "No products yet. Add your first item!" else "لا توجد أصناف بعد. أضف أول صنف!"
                            } else {
                                if (isEn) "No matching items" else "لا توجد نتائج مطابقة"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (products.isEmpty()) {
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEn) "Add New Item" else "إضافة صنف جديد")
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 165.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        val isLow = product.quantity <= product.minQuantity
                        val stockBg = if (isLow) BrandRed.copy(alpha = 0.13f) else BrandGreen.copy(alpha = 0.13f)
                        val stockFg = if (isLow) BrandRed else BrandGreen
                        val expText = product.expiryDate?.let { exp ->
                            val daysLeft = ((exp - now) / 86_400_000L).toInt()
                            val dStr = expiryDateFmt.format(Date(exp))
                            when {
                                daysLeft < 0 -> if (isEn) "Expired ($dStr)" else "منتهي ($dStr)"
                                daysLeft <= expiryAlertDays -> if (isEn) "Exp ${daysLeft}d" else "ينتهي خلال ${daysLeft}ي"
                                else -> dStr
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isLow) BrandRed.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingProduct = product }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = product.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (product.barcode.isNotBlank()) {
                                            Text(
                                                text = "#${product.barcode}",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { deleteProductTarget = product },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = if (isEn) "Delete" else "حذف", tint = BrandRed, modifier = Modifier.size(16.dp))
                                    }
                                }

                                // Color-Coded Stock Pill (Warehouse + Van)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = stockBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) "Stock: ${product.quantity}" else "المستودع: ${product.quantity}",
                                            color = stockFg,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        )
                                        if (product.carQuantity > 0) {
                                            Text(
                                                text = if (isEn) "Van: ${product.carQuantity}" else "السيارة: ${product.carQuantity}",
                                                color = BrandBlue,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatMoney(product.price, currency),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = BrandBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (expText != null) {
                                        Text(
                                            text = expText,
                                            fontSize = 10.sp,
                                            color = Color(0xFFB45309),
                                            maxLines = 1
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                OutlinedButton(
                                    onClick = { transferTarget = product },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .testTag("transfer_car_${product.id}")
                                ) {
                                    Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(15.dp), tint = BrandBlue)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isEn) "Van Transfer" else "نقل للسيارة",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandBlue
                                    )
                                }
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

    if (transferTarget != null) {
        val prod = transferTarget!!
        var toCar by remember(prod.id) { mutableStateOf(true) }
        var qtyStr by remember(prod.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { transferTarget = null },
            title = {
                Text(
                    text = if (isEn) "Stock Transfer: ${prod.name}" else "نقل مخزون: ${prod.name}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEn) "Warehouse: ${prod.quantity} • Van: ${prod.carQuantity}"
                        else "المستودع: ${prod.quantity} • السيارة: ${prod.carQuantity}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = toCar,
                            onClick = { toCar = true },
                            label = { Text(if (isEn) "To Van" else "للسيارة", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = !toCar,
                            onClick = { toCar = false },
                            label = { Text(if (isEn) "To Warehouse" else "إرجاع للمستودع", fontSize = 12.sp) }
                        )
                    }
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text(if (isEn) "Quantity to Transfer" else "الكمية المطلوب نقلها") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qtyVal = qtyStr.toIntOrNull() ?: 0
                        scope.launch {
                            when (val res = vm.transferStockToCar(prod.id, qtyVal, toCar)) {
                                is AccountingActionResult.Success -> {
                                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                    transferTarget = null
                                }
                                is AccountingActionResult.Error -> {
                                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    Text(if (isEn) "Confirm" else "تأكيد النقل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { transferTarget = null }) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showAddDialog) {
        ProductFormDialog(
            initialProduct = null,
            currency = currency,
            isEn = isEn,
            onSave = { vm.addProduct(it) },
            onDelete = null,
            onDismiss = { showAddDialog = false }
        )
    }

    if (editingProduct != null) {
        ProductFormDialog(
            initialProduct = editingProduct,
            currency = currency,
            isEn = isEn,
            onSave = { vm.updateProduct(it) },
            onDelete = {
                vm.deleteProduct(editingProduct!!)
                editingProduct = null
            },
            onDismiss = { editingProduct = null }
        )
    }

    if (deleteProductTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteProductTarget = null },
            title = { Text(if (isEn) "Confirm Delete Item" else "تأكيد حذف الصنف", fontWeight = FontWeight.Bold) },
            text = { Text(if (isEn) "Delete \"${deleteProductTarget!!.name}\"?" else "هل أنت متأكد من حذف الصنف \"${deleteProductTarget!!.name}\"؟") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteProduct(deleteProductTarget!!)
                        deleteProductTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Delete" else "حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteProductTarget = null }) { Text(strings.cancelLabel) } }
        )
    }
}

private fun pNameKey(name: String): String = name.lowercase(Locale.ROOT)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormDialog(
    initialProduct: Product?,
    currency: String = "",
    isEn: Boolean = false,
    onSave: (Product) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember(initialProduct) { mutableStateOf(initialProduct?.name ?: "") }
    var barcode by remember(initialProduct) { mutableStateOf(initialProduct?.barcode ?: "") }
    var cost by remember(initialProduct) { mutableStateOf(initialProduct?.costPrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var retailPrice by remember(initialProduct) { mutableStateOf(initialProduct?.price?.takeIf { it > 0.0 }?.toString() ?: "") }
    var wholesalePrice by remember(initialProduct) { mutableStateOf(initialProduct?.wholesalePrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var specialPrice by remember(initialProduct) { mutableStateOf(initialProduct?.specialPrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var qty by remember(initialProduct) { mutableStateOf(initialProduct?.quantity?.toString() ?: "") }
    var minQty by remember(initialProduct) { mutableStateOf(initialProduct?.minQuantity?.toString() ?: "5") }
    var weight by remember(initialProduct) { mutableStateOf(initialProduct?.weightPerUnit?.takeIf { it > 0.0 }?.toString() ?: "") }
    var expiryDate by remember(initialProduct) { mutableStateOf(initialProduct?.expiryDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val startBarcodeScan: () -> Unit = {
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .enableAutoZoom()
                .build()
            GmsBarcodeScanning.getClient(context, options)
                .startScan()
                .addOnSuccessListener { scanned ->
                    val raw = scanned.rawValue?.trim()
                    if (!raw.isNullOrBlank()) {
                        barcode = raw
                        Toast.makeText(
                            context,
                            if (isEn) "Barcode scanned: $raw" else "تم مسح الباركود: $raw",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .addOnFailureListener { err ->
                    Toast.makeText(
                        context,
                        if (isEn) "Scanner unavailable: ${err.localizedMessage ?: ""}" else "تعذر تشغيل الماسح: ${err.localizedMessage ?: "تأكد من خدمات جوجل"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                if (isEn) "Scanner error: ${e.localizedMessage ?: ""}" else "تعذر تشغيل الماسح: ${e.localizedMessage ?: ""}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialProduct == null) (if (isEn) "Add New Item" else "إضافة صنف جديد")
                    else (if (isEn) "Edit Item" else "تعديل الصنف"),
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue
                )
                if (onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = if (isEn) "Delete" else "حذف الصنف", tint = BrandRed)
                    }
                }
            }
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isEn) "Item Name *" else "اسم الصنف *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text(if (isEn) "Barcode (Optional)" else "الباركود (اختياري)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = startBarcodeScan,
                                modifier = Modifier.testTag("scan_product_barcode_button")
                            ) {
                                Icon(
                                    Icons.Filled.QrCodeScanner,
                                    contentDescription = if (isEn) "Scan Barcode" else "مسح الباركود",
                                    tint = BrandBlue
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_barcode_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cost,
                            onValueChange = { cost = it },
                            label = { Text(if (isEn) "Cost ($currency)" else "التكلفة ($currency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_cost_input")
                        )
                        OutlinedTextField(
                            value = retailPrice,
                            onValueChange = { retailPrice = it },
                            label = { Text(if (isEn) "Retail Price" else "سعر التجزئة") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_retail_price_input")
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wholesalePrice,
                            onValueChange = { wholesalePrice = it },
                            label = { Text(if (isEn) "Wholesale Price" else "سعر الجملة") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_wholesale_price_input")
                        )
                        OutlinedTextField(
                            value = specialPrice,
                            onValueChange = { specialPrice = it },
                            label = { Text(if (isEn) "Special Price" else "السعر الخاص") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_special_price_input")
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { qty = it },
                            label = { Text(if (isEn) "Quantity" else "الكمية") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_qty_input")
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
                item {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text(if (isEn) "Weight / Unit (Tons)" else "الوزن بالطن (اختياري)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("product_expiry_button")
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = BrandBlue)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                expiryDate?.let {
                                    (if (isEn) "Expiry: " else "الصلاحية: ") + SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(it))
                                } ?: (if (isEn) "Set Expiry Date" else "تحديد تاريخ الصلاحية"),
                                fontSize = 12.sp
                            )
                        }
                        if (expiryDate != null) {
                            IconButton(onClick = { expiryDate = null }) {
                                Icon(Icons.Filled.Clear, contentDescription = if (isEn) "Clear date" else "مسح التاريخ", tint = BrandRed)
                            }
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
                        onSave(
                            Product(
                                id = initialProduct?.id ?: 0,
                                name = name.trim(),
                                barcode = barcode.trim(),
                                costPrice = (cost.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                price = (retailPrice.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                wholesalePrice = (wholesalePrice.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                specialPrice = (specialPrice.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                quantity = (qty.toIntOrNull() ?: 0).coerceAtLeast(0),
                                minQuantity = (minQty.toIntOrNull() ?: 5).coerceAtLeast(0),
                                weightPerUnit = (weight.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                expiryDate = expiryDate,
                                carQuantity = initialProduct?.carQuantity ?: 0
                            )
                        )
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("save_product_button")
            ) { Text(if (isEn) "Save" else "حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isEn) "Confirm Delete Item" else "تأكيد حذف الصنف", fontWeight = FontWeight.Bold) },
            text = { Text(if (isEn) "Delete \"$name\"?" else "هل أنت متأكد من حذف الصنف \"$name\"؟") },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(if (isEn) "Cancel" else "إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text(if (isEn) "Delete" else "حذف") }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = expiryDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    expiryDate = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text(if (isEn) "OK" else "موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(if (isEn) "Cancel" else "إلغاء") } }
        ) { DatePicker(state = datePickerState) }
    }
}
