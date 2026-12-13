package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.bmsoft.tajerlite.data.Customer
import com.bmsoft.tajerlite.data.CustomerTier
import com.bmsoft.tajerlite.data.InvoiceLineInput
import com.bmsoft.tajerlite.data.InvoiceSubmitResult
import com.bmsoft.tajerlite.data.Product
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.components.SUPPORTED_CURRENCIES
import com.bmsoft.tajerlite.ui.components.SearchableEntityPickerDialog
import com.bmsoft.tajerlite.ui.components.SearchablePickerField
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandBlueDark
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.PdfHelper
import com.bmsoft.tajerlite.utils.ShareHelper
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    vm: MainViewModel,
    initialType: String = "sale",
    editInvoiceRef: String? = null,
    onBack: (() -> Unit)? = null
) {
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val taxEnabled by vm.taxEnabled.collectAsStateWithLifecycle()
    val defaultTaxRate by vm.defaultTaxRate.collectAsStateWithLifecycle()
    val alertBelowCost by vm.alertBelowCost.collectAsStateWithLifecycle()
    val alertInsufficientStock by vm.alertInsufficientStock.collectAsStateWithLifecycle()
    val enforceSystemPrice by vm.enforceSystemPrice.collectAsStateWithLifecycle()
    val enforceMinProfitMargin by vm.enforceMinProfitMargin.collectAsStateWithLifecycle()
    val minProfitMarginPercent by vm.minProfitMarginPercent.collectAsStateWithLifecycle()
    val assessmentById by vm.assessmentByCustomerId.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var invoiceType by remember(initialType) {
        mutableStateOf(
            if (initialType in listOf("sale", "purchase", "sale_return", "purchase_return")) initialType else "sale"
        )
    }
    var paymentMethod by remember { mutableStateOf("cash") } // cash, jaib, wallet, credit
    var invoiceCurrency by remember(currency) { mutableStateOf(currency) }
    var paidNowStr by remember { mutableStateOf("") }
    var paidNowChannel by remember { mutableStateOf("cash") }

    var isWalkInCash by remember { mutableStateOf(true) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var selectedSupplier by remember { mutableStateOf<Supplier?>(null) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var productSearchText by remember { mutableStateOf("") }
    var showInlineSuggestions by remember { mutableStateOf(false) }

    var priceTier by remember { mutableStateOf("retail") }
    var quantityStr by remember { mutableStateOf("1") }
    var unitPriceStr by remember { mutableStateOf("") }
    var discountStr by remember { mutableStateOf("") }
    var taxPercentStr by remember(editInvoiceRef, taxEnabled, defaultTaxRate) {
        mutableStateOf(
            if (editInvoiceRef.isNullOrBlank() && taxEnabled && defaultTaxRate > 0.0) formatCleanNum(defaultTaxRate) else ""
        )
    }
    var invoiceNote by remember { mutableStateOf("") }

    val cartLines = remember { mutableStateListOf<InvoiceLineInput>() }

    var partyMenuExpanded by remember { mutableStateOf(false) }
    var productMenuExpanded by remember { mutableStateOf(false) }
    var showAdvancedSheet by remember { mutableStateOf(false) }

    var invoiceDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var newExpiryDate by remember { mutableStateOf<Long?>(null) }
    var showExpiryPicker by remember { mutableStateOf(false) }

    var savedResult by remember { mutableStateOf<InvoiceSubmitResult?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }
    var pendingWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var showWarningsDialog by remember { mutableStateOf(false) }
    var creditBlockMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editInvoiceRef, products, customers, suppliers) {
        if (!editInvoiceRef.isNullOrBlank()) {
            val txs = vm.getTransactionsByInvoiceRef(editInvoiceRef)
            val mainLines = txs.filter { it.type in listOf("sale", "purchase", "sale_return", "purchase_return") }
            if (mainLines.isNotEmpty() && cartLines.isEmpty()) {
                val first = mainLines.first()
                invoiceType = first.type
                paymentMethod = first.paymentMethod
                invoiceCurrency = first.currency.ifBlank { currency }
                invoiceDate = first.date
                invoiceNote = first.note
                val totalDisc = mainLines.sumOf { it.discount }
                discountStr = if (totalDisc > 0.0) formatCleanNum(totalDisc) else ""
                val totalTax = mainLines.sumOf { it.taxAmount }
                val rawSub = mainLines.sumOf { tx ->
                    val u = if (tx.unitPrice > 0.0) tx.unitPrice else tx.amount / tx.quantity.coerceAtLeast(1)
                    tx.quantity * u
                }
                val taxableSum = (rawSub - totalDisc).coerceAtLeast(0.0)
                taxPercentStr = if (totalTax > 0.005 && taxableSum > 0.0) formatCleanNum((totalTax / taxableSum) * 100.0) else ""
                val adv = txs.firstOrNull { it.type == "payment" || it.type == "supplier_payment" }
                paidNowStr = adv?.let { formatCleanNum(it.amount) } ?: ""
                paidNowChannel = adv?.paymentMethod ?: "cash"
                if (first.partyId == 0L) {
                    isWalkInCash = true
                    selectedCustomer = null
                    selectedSupplier = null
                } else {
                    isWalkInCash = false
                    if (first.type == "sale" || first.type == "sale_return") {
                        selectedCustomer = customers.find { it.id == first.partyId }
                    } else {
                        selectedSupplier = suppliers.find { it.id == first.partyId }
                    }
                }
                val prodMap = products.associateBy { it.id }
                mainLines.forEach { tx ->
                    val prod = tx.productId?.let { prodMap[it] } ?: Product(
                        id = tx.productId ?: 0L,
                        name = tx.productName ?: "-",
                        price = if (tx.unitPrice > 0.0) tx.unitPrice else tx.amount / tx.quantity.coerceAtLeast(1),
                        costPrice = if (tx.costAmount > 0.0) tx.costAmount / tx.quantity.coerceAtLeast(1) else 0.0,
                        quantity = tx.quantity
                    )
                    val pUnit = if (tx.unitPrice > 0.0) tx.unitPrice else tx.amount / tx.quantity.coerceAtLeast(1)
                    cartLines.add(InvoiceLineInput(prod, tx.quantity, pUnit, prod.expiryDate))
                }
            }
        }
    }

    val isCustomerMode = invoiceType == "sale" || invoiceType == "sale_return"
    val isSalePricing = invoiceType == "sale" || invoiceType == "sale_return"
    val isPriceLocked = enforceSystemPrice && isSalePricing
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    fun priceForTier(product: Product, tier: String, salePricing: Boolean): Double {
        if (!salePricing) {
            return if (product.costPrice > 0.0) product.costPrice else product.price
        }
        return when (tier) {
            "wholesale" -> if (product.wholesalePrice > 0.0) product.wholesalePrice else product.price
            "special" -> if (product.specialPrice > 0.0) product.specialPrice else product.price
            else -> product.price
        }
    }

    fun syncDefaultUnitPrice(product: Product?, salePricing: Boolean, tier: String = priceTier) {
        unitPriceStr = when {
            product == null -> ""
            else -> formatCleanNum(priceForTier(product, tier, salePricing))
        }
    }

    val autoCompleteMatches = remember(products, productSearchText) {
        val q = productSearchText.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) emptyList()
        else products.filter {
            it.name.lowercase(Locale.ROOT).contains(q) ||
                it.barcode.lowercase(Locale.ROOT).contains(q)
        }.take(6)
    }

    val qty = (quantityStr.toIntOrNull() ?: 0).coerceAtLeast(0)
    val rawUnitPrice = (unitPriceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val effectiveUnitPrice = if (isPriceLocked && selectedProduct != null) {
        priceForTier(selectedProduct!!, priceTier, isSalePricing)
    } else {
        rawUnitPrice
    }

    val previewLines = if (cartLines.isNotEmpty()) {
        cartLines.toList()
    } else if (selectedProduct != null && qty > 0) {
        listOf(InvoiceLineInput(selectedProduct!!, qty, effectiveUnitPrice, newExpiryDate))
    } else {
        emptyList()
    }

    val subtotalBd = previewLines.fold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)) { acc, line ->
        acc.add(MainViewModel.bdQty(line.quantity).multiply(MainViewModel.bd(line.unitPrice))).setScale(2, RoundingMode.HALF_UP)
    }
    val discountBd = MainViewModel.bd(discountStr).max(BigDecimal.ZERO).min(subtotalBd)
    val taxableBd = subtotalBd.subtract(discountBd).max(BigDecimal.ZERO)
    val taxPercentVal = (taxPercentStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
    val taxBd = taxableBd.multiply(BigDecimal.valueOf(taxPercentVal))
        .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val netTotalBd = taxableBd.add(taxBd).setScale(2, RoundingMode.HALF_UP)

    val subtotal = subtotalBd.toDouble()
    val discount = discountBd.toDouble()
    val taxPercent = taxPercentVal
    val taxAmount = taxBd.toDouble()
    val netTotal = netTotalBd.toDouble()

    val paidNowBd = MainViewModel.bd(paidNowStr).max(BigDecimal.ZERO).min(netTotalBd)
    val paidNowVal = paidNowBd.toDouble()

    val walkInActive = isWalkInCash && paymentMethod != "credit"
    val creditViolationMessage: String? = remember(
        invoiceType,
        paymentMethod,
        walkInActive,
        selectedCustomer,
        netTotalBd,
        paidNowBd,
        assessmentById,
        invoiceCurrency,
        currency,
        isEn
    ) {
        if (invoiceType == "sale" && paymentMethod == "credit" && !walkInActive && selectedCustomer != null) {
            val c = selectedCustomer!!
            val assess = assessmentById[c.id]
            val creditAddedBd = netTotalBd.subtract(paidNowBd).max(BigDecimal.ZERO)
            val projectedBd = MainViewModel.bd(c.balance).add(creditAddedBd)
            val limitBd = MainViewModel.bd(c.creditLimit)

            when {
                c.manualTier == "blocked" || assess?.tier == CustomerTier.BLOCKED -> {
                    if (isEn) {
                        "Credit sale blocked: Customer '${c.name}' is credit-blocked. Saving is prevented."
                    } else {
                        "لا يمكن الحفظ: العميل (${c.name}) محظور من البيع الآجل."
                    }
                }
                limitBd > BigDecimal.ZERO && projectedBd > limitBd -> {
                    if (isEn) {
                        "Credit limit exceeded for '${c.name}' (${formatMoney(projectedBd.toDouble(), invoiceCurrency)} > ${formatMoney(c.creditLimit, currency)})."
                    } else {
                        "تجاوز الحد المسموح للعميل (${c.name}): المتوقع ${formatMoney(projectedBd.toDouble(), invoiceCurrency)} يتجاوز الحد ${formatMoney(c.creditLimit, currency)}."
                    }
                }
                else -> null
            }
        } else {
            null
        }
    }

    fun launchBarcodeScanner() {
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .enableAutoZoom()
                .build()
            GmsBarcodeScanning.getClient(context, options)
                .startScan()
                .addOnSuccessListener { barcode ->
                    val scannedCode = barcode.rawValue?.trim()
                    if (scannedCode.isNullOrBlank()) {
                        Toast.makeText(
                            context,
                            if (isEn) "Empty barcode" else "لم يتم قراءة رمز باركود صالح",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@addOnSuccessListener
                    }
                    val matched = products.firstOrNull {
                        it.barcode.trim().equals(scannedCode, ignoreCase = true)
                    }
                    if (matched != null) {
                        val unitP = priceForTier(matched, priceTier, isSalePricing)
                        val existingIdx = cartLines.indexOfFirst {
                            it.product.id == matched.id && abs(it.unitPrice - unitP) < 0.005
                        }
                        if (existingIdx >= 0) {
                            val current = cartLines[existingIdx]
                            cartLines[existingIdx] = current.copy(quantity = current.quantity + 1)
                        } else {
                            cartLines.add(InvoiceLineInput(matched, 1, unitP, newExpiryDate))
                        }
                        selectedProduct = matched
                        productSearchText = matched.name
                        showInlineSuggestions = false
                        syncDefaultUnitPrice(matched, isSalePricing, priceTier)
                        Toast.makeText(
                            context,
                            if (isEn) "Added ${matched.name} to cart" else "تمت إضافة (${matched.name}) إلى السلة",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            if (isEn) "No item matches barcode: $scannedCode" else "لا يوجد صنف مطابق للباركود: $scannedCode",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                .addOnFailureListener { err ->
                    Toast.makeText(
                        context,
                        if (isEn) "Barcode scanner unavailable: ${err.localizedMessage ?: ""}"
                        else "تعذر تشغيل ماسح الباركود: ${err.localizedMessage ?: "تأكد من خدمات جوجل"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                if (isEn) "Scanner error: ${e.localizedMessage ?: ""}" else "خطأ في الماسح: ${e.localizedMessage ?: ""}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun addProductToCart(product: Product, addQty: Int, price: Double) {
        val existingIdx = cartLines.indexOfFirst {
            it.product.id == product.id && abs(it.unitPrice - price) < 0.005 && it.newExpiryDate == newExpiryDate
        }
        if (existingIdx >= 0) {
            val existing = cartLines[existingIdx]
            cartLines[existingIdx] = existing.copy(quantity = existing.quantity + addQty)
        } else {
            cartLines.add(InvoiceLineInput(product, addQty, price, newExpiryDate))
        }
    }

    fun executeInvoiceSubmit() {
        val linesToSave = previewLines
        if (linesToSave.isEmpty()) return

        val walkIn = isWalkInCash && paymentMethod != "credit"
        val partyId: Long
        val partyName: String
        if (walkIn) {
            partyId = 0L
            partyName = if (isCustomerMode) "عميل نقدي مباشر" else "مورد نقدي مباشر"
        } else if (isCustomerMode) {
            val c = selectedCustomer ?: return
            partyId = c.id
            partyName = c.name
        } else {
            val s = selectedSupplier ?: return
            partyId = s.id
            partyName = s.name
        }

        scope.launch {
            if (!editInvoiceRef.isNullOrBlank()) {
                val res = vm.editMultiItemInvoice(
                    existingInvoiceRef = editInvoiceRef,
                    type = invoiceType,
                    partyId = partyId,
                    partyName = partyName,
                    lines = linesToSave,
                    discount = discount,
                    taxPercent = taxPercent,
                    paymentMethod = paymentMethod,
                    paidNow = paidNowVal,
                    paidNowChannel = paidNowChannel,
                    date = invoiceDate,
                    note = invoiceNote.trim(),
                    currency = invoiceCurrency
                )
                savedResult = res
            } else {
                when (val actionResult = vm.createInvoice(
                    type = invoiceType,
                    partyId = partyId,
                    partyName = partyName,
                    lines = linesToSave,
                    discount = discountBd,
                    taxPercent = BigDecimal.valueOf(taxPercent),
                    paymentMethod = paymentMethod,
                    paidNow = paidNowBd,
                    paidNowChannel = paidNowChannel,
                    date = invoiceDate,
                    note = invoiceNote.trim(),
                    currency = invoiceCurrency
                )) {
                    is AccountingActionResult.Success -> {
                        savedResult = actionResult.invoiceResult ?: InvoiceSubmitResult(
                            invoiceRef = actionResult.reference,
                            type = invoiceType,
                            partyId = partyId,
                            partyName = partyName,
                            paymentMethod = paymentMethod,
                            date = invoiceDate,
                            lines = linesToSave,
                            subtotal = subtotal,
                            discount = discount,
                            taxAmount = taxAmount,
                            netTotal = actionResult.netTotal.toDouble(),
                            paidNow = paidNowVal,
                            paidNowChannel = paidNowChannel,
                            totalWeightTons = linesToSave.sumOf { (it.product.weightPerUnit * it.quantity) / 1000.0 },
                            note = invoiceNote.trim(),
                            currency = invoiceCurrency
                        )
                    }
                    is AccountingActionResult.Error -> {
                        creditBlockMessage = actionResult.message
                    }
                }
            }
        }
    }

    fun triggerSaveFlow() {
        val linesToSave = previewLines
        if (linesToSave.isEmpty()) {
            Toast.makeText(
                context,
                if (isEn) "Select an item and valid quantity" else "يرجى إضافة صنف واحد على الأقل للفاتورة",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val walkIn = isWalkInCash && paymentMethod != "credit"
        if (!walkIn && isCustomerMode && selectedCustomer == null) {
            Toast.makeText(
                context,
                if (isEn) "Select a customer or choose Walk-in Cash" else "يرجى اختيار العميل أو تفعيل عميل نقدي مباشر",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (!walkIn && !isCustomerMode && selectedSupplier == null) {
            Toast.makeText(
                context,
                if (isEn) "Select a supplier or choose Walk-in Cash" else "يرجى اختيار المورد أو تفعيل مورد نقدي مباشر",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (creditViolationMessage != null) {
            creditBlockMessage = creditViolationMessage
            return
        }

        if (enforceMinProfitMargin && invoiceType == "sale") {
            val violating = linesToSave.firstOrNull { line ->
                line.product.costPrice > 0.0 &&
                    line.unitPrice < line.product.costPrice * (1.0 + minProfitMarginPercent / 100.0) - 0.001
            }
            if (violating != null) {
                val minReq = violating.product.costPrice * (1.0 + minProfitMarginPercent / 100.0)
                Toast.makeText(
                    context,
                    "لا يمكن الحفظ: (${violating.product.name}) أقل من هامش الربح المحدد (${formatMoney(minReq, invoiceCurrency)})",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val warnings = buildList {
            if (alertBelowCost && invoiceType == "sale") {
                linesToSave.forEach { line ->
                    if (line.product.costPrice > 0.0 && line.unitPrice < line.product.costPrice) {
                        add("• بيع أقل من التكلفة للصنف (${line.product.name}): ${formatMoney(line.unitPrice, invoiceCurrency)} أقل من ${formatMoney(line.product.costPrice, invoiceCurrency)}")
                    }
                }
            }
            if (alertInsufficientStock && (invoiceType == "sale" || invoiceType == "purchase_return")) {
                linesToSave.groupBy { it.product.id }.forEach { (_, grouped) ->
                    val prod = grouped.first().product
                    val reqQty = grouped.sumOf { it.quantity }
                    if (prod.quantity <= 0) {
                        add("• الصنف (${prod.name}) نفد من المخزون (المتوفر: ${prod.quantity})")
                    } else if (reqQty > prod.quantity) {
                        add("• المخزون لا يكفي للصنف (${prod.name}): المطلوب ($reqQty) أكبر من المتوفر (${prod.quantity})")
                    }
                }
            }
        }

        if (warnings.isNotEmpty()) {
            pendingWarnings = warnings
            showWarningsDialog = true
        } else {
            executeInvoiceSubmit()
        }
    }

    val advancedCount = (if (discount > 0.0) 1 else 0) +
        (if (taxPercent > 0.0) 1 else 0) +
        (if (paidNowVal > 0.0) 1 else 0) +
        (if (invoiceNote.isNotBlank()) 1 else 0)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (!editInvoiceRef.isNullOrBlank()) "تعديل فاتورة ($editInvoiceRef)" else strings.posTitle,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = dateFormat.format(Date(invoiceDate)) + " • " + invoiceCurrency,
                            color = BrandGold,
                            fontSize = 10.5.sp
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = Color.White)
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAdvancedSheet = true },
                        modifier = Modifier.testTag("pos_advanced_options_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = if (isEn) "Advanced Options" else "خيارات متقدمة", tint = BrandGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
            )
        },
        bottomBar = {
            Surface(
                shadowElevation = 10.dp,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (creditViolationMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, BrandRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("credit_limit_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Block, contentDescription = null, tint = BrandRed, modifier = Modifier.size(20.dp))
                                Text(
                                    text = creditViolationMessage,
                                    color = BrandRed,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Total (${previewLines.sumOf { it.quantity }} pcs)"
                                else "الإجمالي (${previewLines.sumOf { it.quantity }} قطعة)",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(netTotal, invoiceCurrency),
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = BrandBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (discount > 0.0 || taxAmount > 0.0) {
                                Text(
                                    text = listOfNotNull(
                                        if (discount > 0.0) (if (isEn) "Disc: -${formatMoney(discount)}" else "خصم: -${formatMoney(discount)}") else null,
                                        if (taxAmount > 0.0) (if (isEn) "Tax: +${formatMoney(taxAmount)}" else "ضريبة: +${formatMoney(taxAmount)}") else null
                                    ).joinToString(" • "),
                                    fontSize = 10.5.sp,
                                    color = BrandGreen
                                )
                            }
                        }

                        Button(
                            onClick = { triggerSaveFlow() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (creditViolationMessage != null) BrandRed else BrandBlue
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("save_invoice_button")
                        ) {
                            Icon(if (creditViolationMessage != null) Icons.Filled.Block else Icons.Filled.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    creditViolationMessage != null -> if (isEn) "Blocked" else "ممنوع"
                                    !editInvoiceRef.isNullOrBlank() -> if (isEn) "Update" else "حفظ التعديل"
                                    else -> if (isEn) "Save" else "حفظ الفاتورة"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Invoice Type Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("sale", if (isEn) "Sale" else "بيع", BrandGreen),
                        Triple("purchase", if (isEn) "Purchase" else "شراء", BrandGold),
                        Triple("sale_return", if (isEn) "Sale Return" else "مرتجع بيع", BrandRed),
                        Triple("purchase_return", if (isEn) "Purch. Return" else "مرتجع شراء", BrandBlue)
                    ).forEach { (typeKey, label, activeColor) ->
                        val selected = invoiceType == typeKey
                        val tag = when (typeKey) {
                            "sale" -> "sale_tab_button"
                            "purchase" -> "purchase_tab_button"
                            else -> "mode_$typeKey"
                        }
                        Button(
                            onClick = {
                                invoiceType = typeKey
                                if (typeKey == "sale" || typeKey == "sale_return") {
                                    selectedSupplier = null
                                    newExpiryDate = null
                                } else {
                                    selectedCustomer = null
                                }
                                if (typeKey == "sale_return" || typeKey == "purchase_return") {
                                    paymentMethod = "credit"
                                    isWalkInCash = false
                                }
                                syncDefaultUnitPrice(selectedProduct, typeKey == "sale" || typeKey == "sale_return", priceTier)
                            },
                            modifier = Modifier
                                .height(42.dp)
                                .testTag(tag),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text(
                                label,
                                color = if (selected) {
                                    if (activeColor == BrandGold) BrandBlueDark else Color.White
                                } else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }

            // 2. Payment Method Chips + Advanced Options Pill
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "cash" to (if (isEn) "Cash" else "نقدي"),
                        "jaib" to (if (isEn) "Jaib" else "جيب"),
                        "wallet" to (if (isEn) "Wallets" else "محافظ"),
                        "credit" to (if (isEn) "Credit" else "آجل")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = paymentMethod == key,
                            onClick = {
                                paymentMethod = key
                                if (key == "credit") isWalkInCash = false
                            },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                    OutlinedButton(
                        onClick = { showAdvancedSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (advancedCount > 0) {
                                if (isEn) "Options ($advancedCount)" else "خيارات ($advancedCount)"
                            } else {
                                if (isEn) "Discount & Date" else "خصم وتاريخ"
                            },
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            // 3. Party Mode Toggle + Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (paymentMethod != "credit") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = isWalkInCash,
                                onClick = {
                                    isWalkInCash = true
                                    selectedCustomer = null
                                    selectedSupplier = null
                                },
                                label = {
                                    Text(
                                        if (isCustomerMode) (if (isEn) "Walk-in Customer" else "عميل نقدي مباشر")
                                        else (if (isEn) "Walk-in Supplier" else "مورد نقدي مباشر"),
                                        fontSize = 11.5.sp
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = !isWalkInCash,
                                onClick = { isWalkInCash = false },
                                label = {
                                    Text(
                                        if (isCustomerMode) (if (isEn) "Select Customer" else "اختيار عميل مسجل")
                                        else (if (isEn) "Select Supplier" else "اختيار مورد مسجل"),
                                        fontSize = 11.5.sp
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (!isWalkInCash || paymentMethod == "credit") {
                        SearchablePickerField(
                            value = if (isCustomerMode) selectedCustomer?.name ?: "" else selectedSupplier?.name ?: "",
                            label = if (isCustomerMode) (if (isEn) "Customer" else "العميل") else (if (isEn) "Supplier" else "المورد"),
                            placeholder = if (isCustomerMode) {
                                if (customers.isEmpty()) (if (isEn) "No customers found" else "لا يوجد عملاء - أضف عميلاً أولاً")
                                else (if (isEn) "Tap to search customer" else "اضغط للبحث واختيار عميل")
                            } else {
                                if (suppliers.isEmpty()) (if (isEn) "No suppliers found" else "لا يوجد موردون")
                                else (if (isEn) "Tap to search supplier" else "اضغط للبحث واختيار مورد")
                            },
                            onClick = { partyMenuExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_party_field")
                        )
                    }

                    if (isCustomerMode && selectedCustomer != null && !isWalkInCash) {
                        val c = selectedCustomer!!
                        val assess = assessmentById[c.id]
                        val balText = when {
                            c.balance < -0.01 -> if (isEn) "Credit Balance: ${formatMoney(abs(c.balance), currency)}" else "له رصيد: ${formatMoney(abs(c.balance), currency)}"
                            c.balance > 0.01 -> if (isEn) "Due Balance: ${formatMoney(c.balance, currency)}" else "عليه رصيد: ${formatMoney(c.balance, currency)}"
                            else -> if (isEn) "Settled (0)" else "مسدد (0)"
                        }
                        val tierLabel = assess?.let { if (isEn) it.tier.labelEn else it.tier.labelAr } ?: ""
                        val limitNote = if (c.creditLimit > 0.0) {
                            if (isEn) " • Limit: ${formatMoney(c.creditLimit, currency)}" else " • الحد: ${formatMoney(c.creditLimit, currency)}"
                        } else ""
                        val isRisk = creditViolationMessage != null || assess?.tier == CustomerTier.BLOCKED || assess?.isOverdue == true
                        Text(
                            text = listOfNotNull(balText, tierLabel.takeIf { it.isNotBlank() }).joinToString(" • ") + limitNote,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRisk) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Smart AutoComplete Product Search + Barcode Scan
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = productSearchText,
                            onValueChange = { text ->
                                productSearchText = text
                                showInlineSuggestions = text.isNotBlank()
                                if (selectedProduct != null && text != selectedProduct?.name) {
                                    selectedProduct = null
                                }
                            },
                            label = { Text(if (isEn) "Search Item / Barcode" else "ابحث بالاسم أو الباركود") },
                            placeholder = {
                                Text(
                                    if (products.isEmpty()) (if (isEn) "No items in stock" else "لا توجد أصناف")
                                    else (if (isEn) "Type name or barcode..." else "اكتب اسم الصنف...")
                                )
                            },
                            singleLine = true,
                            trailingIcon = {
                                Row {
                                    if (productSearchText.isNotEmpty()) {
                                        IconButton(onClick = {
                                            productSearchText = ""
                                            selectedProduct = null
                                            showInlineSuggestions = false
                                        }) {
                                            Icon(Icons.Filled.Clear, contentDescription = if (isEn) "Clear" else "مسح")
                                        }
                                    }
                                    IconButton(onClick = { productMenuExpanded = true }) {
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = if (isEn) "Browse Items" else "تصفح الأصناف")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_product_field")
                        )

                        Button(
                            onClick = { launchBarcodeScanner() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandGold,
                                contentColor = BrandBlueDark
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("scan_barcode_button")
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = if (isEn) "Scan Barcode" else "مسح الباركود", modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "Scan" else "مسح", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    AnimatedVisibility(visible = showInlineSuggestions && autoCompleteMatches.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.25f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.heightIn(max = 220.dp)) {
                                autoCompleteMatches.forEachIndexed { idx, prod ->
                                    val tierPrice = priceForTier(prod, priceTier, isSalePricing)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedProduct = prod
                                                productSearchText = prod.name
                                                showInlineSuggestions = false
                                                syncDefaultUnitPrice(prod, isSalePricing, priceTier)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = if (isEn) "Stock: ${prod.quantity} • ${formatMoney(tierPrice, invoiceCurrency)}"
                                                else "متوفر: ${prod.quantity} • ${formatMoney(tierPrice, invoiceCurrency)}",
                                                fontSize = 11.sp,
                                                color = if (prod.quantity <= prod.minQuantity) BrandRed else BrandGreen
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                addProductToCart(prod, 1, tierPrice)
                                                productSearchText = ""
                                                showInlineSuggestions = false
                                                Toast.makeText(
                                                    context,
                                                    if (isEn) "Added ${prod.name}" else "تمت إضافة ${prod.name}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text(if (isEn) "Add" else "سلة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (idx < autoCompleteMatches.lastIndex) HorizontalDivider()
                                }
                            }
                        }
                    }

                    if (isSalePricing && selectedProduct != null && (selectedProduct!!.wholesalePrice > 0.0 || selectedProduct!!.specialPrice > 0.0)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isEn) "Price Tier:" else "فئة السعر:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            FilterChip(
                                selected = priceTier == "retail",
                                onClick = {
                                    priceTier = "retail"
                                    syncDefaultUnitPrice(selectedProduct, isSalePricing, "retail")
                                },
                                label = { Text(if (isEn) "Retail" else "تجزئة", fontSize = 11.sp) }
                            )
                            if (selectedProduct!!.wholesalePrice > 0.0) {
                                FilterChip(
                                    selected = priceTier == "wholesale",
                                    onClick = {
                                        priceTier = "wholesale"
                                        syncDefaultUnitPrice(selectedProduct, isSalePricing, "wholesale")
                                    },
                                    label = { Text(if (isEn) "Wholesale" else "جملة", fontSize = 11.sp) }
                                )
                            }
                            if (selectedProduct!!.specialPrice > 0.0) {
                                FilterChip(
                                    selected = priceTier == "special",
                                    onClick = {
                                        priceTier = "special"
                                        syncDefaultUnitPrice(selectedProduct, isSalePricing, "special")
                                    },
                                    label = { Text(if (isEn) "Special" else "خاص", fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quantityStr,
                            onValueChange = { quantityStr = it },
                            label = { Text(if (isEn) "Quantity" else "الكمية") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_quantity_input")
                        )
                        OutlinedTextField(
                            value = if (isPriceLocked && selectedProduct != null) formatCleanNum(effectiveUnitPrice) else unitPriceStr,
                            onValueChange = { if (!isPriceLocked) unitPriceStr = it },
                            readOnly = isPriceLocked,
                            label = { Text(if (isPriceLocked) (if (isEn) "System Price" else "سعر ثابت") else (if (isEn) "Unit Price" else "سعر الوحدة")) },
                            leadingIcon = if (isPriceLocked) {
                                { Icon(Icons.Filled.Lock, contentDescription = null) }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (enforceMinProfitMargin && invoiceType == "sale" && selectedProduct != null && selectedProduct!!.costPrice > 0.0) {
                        val minReq = selectedProduct!!.costPrice * (1.0 + minProfitMarginPercent / 100.0)
                        Text(
                            text = "الحد الأدنى للربح ($minProfitMarginPercent%): ${formatMoney(minReq, invoiceCurrency)}",
                            fontSize = 11.sp,
                            color = if (effectiveUnitPrice < minReq - 0.001) BrandRed else BrandGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (invoiceType == "purchase") {
                        OutlinedButton(
                            onClick = { showExpiryPicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                newExpiryDate?.let { "صلاحية الدفعة الجديدة: ${dateFormat.format(Date(it))}" }
                                    ?: "تاريخ صلاحية الدفعة (اختياري)"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val product = selectedProduct
                            if (product == null || qty <= 0) {
                                Toast.makeText(
                                    context,
                                    if (isEn) "Select an item and enter valid quantity" else "اختر صنفاً وأدخل كمية صحيحة لإضافته للسلة",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else if (enforceMinProfitMargin && invoiceType == "sale" && product.costPrice > 0.0) {
                                val minReq = product.costPrice * (1.0 + minProfitMarginPercent / 100.0)
                                if (effectiveUnitPrice < minReq - 0.001) {
                                    Toast.makeText(
                                        context,
                                        "لا يمكن البيع بأقل من هامش الربح المحدد (${formatMoney(minReq, invoiceCurrency)})",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@OutlinedButton
                                }
                                addProductToCart(product, qty, effectiveUnitPrice)
                                selectedProduct = null
                                productSearchText = ""
                                quantityStr = "1"
                                unitPriceStr = ""
                                newExpiryDate = null
                            } else {
                                addProductToCart(product, qty, effectiveUnitPrice)
                                selectedProduct = null
                                productSearchText = ""
                                quantityStr = "1"
                                unitPriceStr = ""
                                newExpiryDate = null
                            }
                        },
                        border = BorderStroke(1.dp, BrandBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_to_cart_button")
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, tint = BrandBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Add to Cart (${cartLines.size})" else "إضافة للسلة (${cartLines.size})",
                            color = BrandBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 5. Shopping Cart Header & Swipe-to-Delete Items
            if (cartLines.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Cart Items (${cartLines.size})" else "أصناف الفاتورة (${cartLines.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BrandBlue
                        )
                        Text(
                            text = if (isEn) "Swipe item to remove" else "اسحب الصنف للحذف",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                itemsIndexed(
                    items = cartLines,
                    key = { idx, line -> "${line.product.id}_${line.unitPrice}_$idx" }
                ) { idx, line ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                if (idx in cartLines.indices) {
                                    cartLines.removeAt(idx)
                                }
                                true
                            } else false
                        }
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(BrandRed.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = if (isEn) "Remove" else "حذف", tint = BrandRed)
                            }
                        }
                    ) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.35f)),
                            elevation = CardDefaults.cardElevation(1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(line.product.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${line.quantity} × ${formatMoney(line.unitPrice, invoiceCurrency)} = ${formatMoney(line.quantity * line.unitPrice, invoiceCurrency)}",
                                        fontSize = 12.sp,
                                        color = BrandGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (line.quantity > 1) {
                                                cartLines[idx] = line.copy(quantity = line.quantity - 1)
                                            } else {
                                                cartLines.removeAt(idx)
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "-", modifier = Modifier.size(16.dp))
                                    }
                                    Text("${line.quantity}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                    IconButton(
                                        onClick = { cartLines[idx] = line.copy(quantity = line.quantity + 1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "+", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { cartLines.removeAt(idx) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف من السلة", tint = BrandRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    // ModalBottomSheet for Advanced Options (Discount, Tax, Past Date, Note, Partial Pay, Currency)
    if (showAdvancedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAdvancedSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isEn) "Advanced Invoice Options" else "خيارات الفاتورة المتقدمة",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = BrandBlue
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text(if (isEn) "Discount ($invoiceCurrency)" else "الخصم ($invoiceCurrency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invoice_discount_input")
                    )
                    OutlinedTextField(
                        value = taxPercentStr,
                        onValueChange = { taxPercentStr = it },
                        label = { Text(if (isEn) "Tax %" else "الضريبة %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (paymentMethod == "credit" && (invoiceType == "sale" || invoiceType == "purchase")) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isEn) "Partial Advance Payment" else "دفعة مقدمة الآن (اختياري)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BrandBlue)
                            OutlinedTextField(
                                value = paidNowStr,
                                onValueChange = { paidNowStr = it },
                                label = { Text(if (isEn) "Paid Now ($invoiceCurrency)" else "المدفوع الآن ($invoiceCurrency)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("cash" to (if (isEn) "Cash" else "نقدي"), "jaib" to (if (isEn) "Jaib" else "جيب"), "wallet" to (if (isEn) "Wallets" else "محافظ")).forEach { (ch, label) ->
                                    FilterChip(
                                        selected = paidNowChannel == ch,
                                        onClick = { paidNowChannel = ch },
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Currency:" else "العملة:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    SUPPORTED_CURRENCIES.take(5).forEach { curr ->
                        FilterChip(
                            selected = invoiceCurrency == curr,
                            onClick = { invoiceCurrency = curr },
                            label = { Text(curr, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Invoice Date: ${dateFormat.format(Date(invoiceDate))}" else "تاريخ الفاتورة: ${dateFormat.format(Date(invoiceDate))}")
                }

                OutlinedTextField(
                    value = invoiceNote,
                    onValueChange = { invoiceNote = it },
                    label = { Text(if (isEn) "Note (Optional)" else "ملاحظة على الفاتورة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { showAdvancedSheet = false },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEn) "Apply Options" else "تطبيق الخيارات", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (partyMenuExpanded) {
        if (isCustomerMode) {
            SearchableEntityPickerDialog(
                title = if (isEn) "Select Customer" else "بحث واختيار العميل",
                items = customers,
                itemKey = { it.id },
                itemTitle = { it.name },
                itemSubtitle = { c ->
                    "${c.phone.ifBlank { "-" }} • ${if (isEn) "Bal" else "الرصيد"}: ${formatMoney(c.balance, currency)}"
                },
                itemSearchText = { "${it.name} ${it.phone}" },
                optionalActionLabel = if (paymentMethod != "credit") {
                    if (isEn) "Direct Cash Customer (Walk-in)" else "عميل نقدي مباشر (بدون حساب)"
                } else null,
                onOptionalAction = {
                    isWalkInCash = true
                    selectedCustomer = null
                    selectedSupplier = null
                },
                onSelect = { c ->
                    isWalkInCash = false
                    selectedCustomer = c
                },
                onDismiss = { partyMenuExpanded = false }
            )
        } else {
            SearchableEntityPickerDialog(
                title = if (isEn) "Select Supplier" else "بحث واختيار المورد",
                items = suppliers,
                itemKey = { it.id },
                itemTitle = { it.name },
                itemSubtitle = { s ->
                    "${s.phone.ifBlank { "-" }} • ${if (isEn) "Bal" else "الرصيد"}: ${formatMoney(s.balance, currency)}"
                },
                itemSearchText = { "${it.name} ${it.phone}" },
                optionalActionLabel = if (paymentMethod != "credit") {
                    if (isEn) "Direct Cash Supplier" else "مورد نقدي مباشر"
                } else null,
                onOptionalAction = {
                    isWalkInCash = true
                    selectedCustomer = null
                    selectedSupplier = null
                },
                onSelect = { s ->
                    isWalkInCash = false
                    selectedSupplier = s
                },
                onDismiss = { partyMenuExpanded = false }
            )
        }
    }

    if (productMenuExpanded) {
        SearchableEntityPickerDialog(
            title = if (isEn) "Select Product" else "بحث واختيار الصنف",
            items = products,
            itemKey = { it.id },
            itemTitle = { it.name },
            itemSubtitle = { p ->
                if (isEn) "Qty: ${p.quantity} • Price: ${formatMoney(p.price, currency)}"
                else "متوفر: ${p.quantity} • السعر: ${formatMoney(p.price, currency)}"
            },
            itemSearchText = { "${it.name} ${it.barcode}" },
            onSelect = { p ->
                selectedProduct = p
                productSearchText = p.name
                showInlineSuggestions = false
                syncDefaultUnitPrice(p, isSalePricing, priceTier)
            },
            onDismiss = { productMenuExpanded = false }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = invoiceDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { invoiceDate = it }
                    showDatePicker = false
                }) { Text(if (isEn) "OK" else "موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(if (isEn) "Cancel" else "إلغاء") } }
        ) { DatePicker(state = datePickerState) }
    }

    if (showExpiryPicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = newExpiryDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    newExpiryDate = datePickerState.selectedDateMillis
                    showExpiryPicker = false
                }) { Text(if (isEn) "OK" else "موافق") }
            },
            dismissButton = { TextButton(onClick = { showExpiryPicker = false }) { Text(if (isEn) "Cancel" else "إلغاء") } }
        ) { DatePicker(state = datePickerState) }
    }

    if (creditBlockMessage != null) {
        AlertDialog(
            onDismissRequest = { creditBlockMessage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = BrandRed)
                    Text(
                        text = if (isEn) "Cannot Save Invoice" else "تم منع حفظ الفاتورة",
                        fontWeight = FontWeight.Bold,
                        color = BrandRed
                    )
                }
            },
            text = {
                Text(text = creditBlockMessage!!, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurface)
            },
            confirmButton = {
                Button(
                    onClick = { creditBlockMessage = null },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                    modifier = Modifier.testTag("credit_limit_blocked_ok_button")
                ) { Text(if (isEn) "Understood" else "فهمت") }
            },
            modifier = Modifier.testTag("credit_limit_blocked_dialog")
        )
    }

    if (savedResult != null) {
        val res = savedResult!!
        val resetForm = {
            savedResult = null
            cartLines.clear()
            productSearchText = ""
            selectedProduct = null
            quantityStr = "1"
            discountStr = ""
            paidNowStr = ""
            invoiceNote = ""
            newExpiryDate = null
        }
        AlertDialog(
            onDismissRequest = { resetForm() },
            title = { Text(if (isEn) "Invoice Saved (${res.invoiceRef})" else "تم حفظ الفاتورة (${res.invoiceRef})", fontWeight = FontWeight.Bold) },
            text = {
                val resCurr = res.currency.ifBlank { invoiceCurrency }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isEn) "Total: ${formatMoney(res.netTotal, resCurr)}. Choose a print copy or share via WhatsApp:"
                        else "الإجمالي: ${formatMoney(res.netTotal, resCurr)}. اختر نسخة الطباعة أو المشاركة:"
                    )
                    Button(
                        onClick = {
                            val file = PdfHelper.generateMultiInvoicePdf(context, res, isManagementCopy = false)
                            previewFile = file to (if (isEn) "Customer Copy ${res.invoiceRef}" else "نسخة العميل ${res.invoiceRef}")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Customer Copy (PDF)" else "نسخة العميل (PDF)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val file = PdfHelper.generateMultiInvoicePdf(context, res, isManagementCopy = true)
                            previewFile = file to (if (isEn) "Management Copy ${res.invoiceRef}" else "نسخة الإدارة ${res.invoiceRef}")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = BrandBlue)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Management Copy (Cost & Profit)" else "نسخة الإدارة (التكلفة والأرباح)", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val file = PdfHelper.generateMultiInvoicePdf(context, res, isManagementCopy = false)
                            ShareHelper.sharePdfToWhatsApp(context, file, "فاتورة رقم ${res.invoiceRef}")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEn) "Share via WhatsApp" else "إرسال للعميل عبر واتساب", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    resetForm()
                    if (!editInvoiceRef.isNullOrBlank()) onBack?.invoke()
                }) { Text(if (isEn) "Done" else "إغلاق") }
            }
        )
    }

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(
            file = file,
            title = title,
            onDismiss = { previewFile = null }
        )
    }

    if (showWarningsDialog) {
        AlertDialog(
            onDismissRequest = { showWarningsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = BrandGold)
                    Text(if (isEn) "Important Warnings" else "تنبيهات قبل الحفظ", fontWeight = FontWeight.Bold, color = BrandRed)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pendingWarnings.forEach { warning ->
                        Text(warning, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isEn) "Proceed or cancel to edit." else "يمكنك المتابعة أو التراجع للتعديل.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWarningsDialog = false },
                    modifier = Modifier.testTag("cancel_warnings_button")
                ) { Text(if (isEn) "Cancel & Edit" else "تراجع وتعديل") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWarningsDialog = false
                        executeInvoiceSubmit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                    modifier = Modifier.testTag("confirm_warnings_proceed_button")
                ) { Text(if (isEn) "Proceed Anyway" else "متابعة الحفظ") }
            }
        )
    }
}

private fun formatCleanNum(v: Double): String =
    if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
