package com.bmsoft.tajerlite.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

data class InvoiceLineInput(
    val product: Product,
    val quantity: Int,
    val unitPrice: Double,
    val newExpiryDate: Long? = null
)

data class InvoiceSubmitResult(
    val invoiceRef: String,
    val type: String,
    val partyId: Long = 0L,
    val partyName: String,
    val paymentMethod: String,
    val date: Long,
    val lines: List<InvoiceLineInput>,
    val subtotal: Double,
    val discount: Double,
    val taxAmount: Double,
    val netTotal: Double,
    val paidNow: Double,
    val paidNowChannel: String,
    val totalWeightTons: Double,
    val belowCostLossTotal: Double = 0.0,
    val note: String,
    val currency: String = ""
)

data class BatchAllocation(
    val batchId: Long,
    val qty: Int,
    val unitCost: Double
)

class TajerRepository(private val db: AppDatabase) {
    private val customerDao = db.customerDao()
    private val supplierDao = db.supplierDao()
    private val productDao = db.productDao()
    private val inventoryBatchDao = db.inventoryBatchDao()
    private val transactionDao = db.transactionDao()
    private val cardItemDao = db.cardItemDao()
    private val cardTransactionDao = db.cardTransactionDao()
    private val dailyEntryDao = db.dailyEntryDao()
    private val journalEntryDao = db.journalEntryDao()

    val allCustomers: Flow<List<Customer>> = customerDao.getAllCustomers()
    val allSuppliers: Flow<List<Supplier>> = supplierDao.getAllSuppliers()
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val allBatches: Flow<List<InventoryBatch>> = inventoryBatchDao.getAllBatches()
    val lowStockProducts: Flow<List<Product>> = productDao.getLowStockProducts()
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val allCards: Flow<List<CardItem>> = cardItemDao.getAllCards()
    val allCardTransactions: Flow<List<CardTransaction>> = cardTransactionDao.getAllCardTransactions()
    val allDailyEntries: Flow<List<DailyEntry>> = dailyEntryDao.getAllEntries()
    val allJournalEntries: Flow<List<JournalEntry>> = journalEntryDao.getAllJournalEntries()

    suspend fun getAllCustomersOnce(): List<Customer> = customerDao.getAllCustomersOnce()
    suspend fun getAllSuppliersOnce(): List<Supplier> = supplierDao.getAllSuppliersOnce()
    suspend fun insertJournalEntry(entry: JournalEntry): Long = journalEntryDao.insertJournalEntry(entry)

    suspend fun findCustomer(name: String, phone: String): Customer? =
        customerDao.findCustomer(name.trim(), phone.trim())

    suspend fun findSupplier(name: String, phone: String): Supplier? =
        supplierDao.findSupplier(name.trim(), phone.trim())

    suspend fun findSupplierByName(name: String): Supplier? =
        supplierDao.findSupplierByName(name.trim())

    suspend fun findProductByName(name: String): Product? =
        productDao.findProductByName(name.trim())

    suspend fun findProductByBarcode(barcode: String): Product? =
        productDao.findProductByBarcode(barcode.trim())

    suspend fun insertCustomer(customer: Customer): Long =
        customerDao.insertCustomer(
            customer.copy(
                name = customer.name.trim(),
                phone = customer.phone.trim(),
                creditLimit = customer.creditLimit.coerceAtLeast(0.0),
                paymentTermDays = customer.paymentTermDays.coerceAtLeast(1)
            )
        )

    suspend fun insertCustomerWithOpeningEntry(
        customer: Customer,
        currency: String = "",
        recordOpeningJournal: Boolean = true
    ): Long = db.withTransaction {
        val id = insertCustomer(customer)
        val openBd = BigDecimal.valueOf(customer.balance).setScale(2, RoundingMode.HALF_UP)
        if (recordOpeningJournal && openBd.abs() > BigDecimal.ZERO) {
            val isDebit = openBd > BigDecimal.ZERO
            val amt = openBd.abs().toDouble()
            journalEntryDao.insertJournalEntry(
                JournalEntry(
                    transactionId = 0L,
                    invoiceRef = "OPEN-CUST-$id",
                    debitAccount = if (isDebit) "ذمم العملاء - ${customer.name}" else "رأس المال (3000)",
                    creditAccount = if (isDebit) "رأس المال (3000)" else "ذمم العملاء - ${customer.name}",
                    amount = amt,
                    date = customer.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    currency = currency,
                    note = "رصيد افتتاحي للعميل (1000): ${customer.name}"
                )
            )
        }
        id
    }

    suspend fun updateCustomer(customer: Customer) =
        customerDao.updateCustomer(
            customer.copy(
                creditLimit = customer.creditLimit.coerceAtLeast(0.0),
                paymentTermDays = customer.paymentTermDays.coerceAtLeast(1)
            )
        )

    suspend fun updateCustomerManualTier(customerId: Long, manualTier: String?) {
        db.withTransaction {
            val c = customerDao.getCustomerById(customerId) ?: return@withTransaction
            customerDao.updateCustomer(c.copy(manualTier = manualTier))
        }
    }

    suspend fun deleteCustomer(customer: Customer) = customerDao.deleteCustomer(customer)

    suspend fun insertSupplier(supplier: Supplier): Long = supplierDao.insertSupplier(supplier)

    suspend fun insertSupplierWithOpeningEntry(
        supplier: Supplier,
        currency: String = "",
        recordOpeningJournal: Boolean = true
    ): Long = db.withTransaction {
        val id = insertSupplier(supplier)
        val openBd = BigDecimal.valueOf(supplier.balance).setScale(2, RoundingMode.HALF_UP)
        if (recordOpeningJournal && openBd.abs() > BigDecimal.ZERO) {
            val isCreditDue = openBd > BigDecimal.ZERO
            val amt = openBd.abs().toDouble()
            journalEntryDao.insertJournalEntry(
                JournalEntry(
                    transactionId = 0L,
                    invoiceRef = "OPEN-SUP-$id",
                    debitAccount = if (isCreditDue) "رأس المال (3000)" else "ذمم الموردين - ${supplier.name}",
                    creditAccount = if (isCreditDue) "ذمم الموردين - ${supplier.name}" else "رأس المال (3000)",
                    amount = amt,
                    date = supplier.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    currency = currency,
                    note = "رصيد افتتاحي للمورد (2000): ${supplier.name}"
                )
            )
        }
        id
    }

    suspend fun updateSupplier(supplier: Supplier) = supplierDao.updateSupplier(supplier)
    suspend fun deleteSupplier(supplier: Supplier) = supplierDao.deleteSupplier(supplier)

    suspend fun insertProduct(product: Product): Long = db.withTransaction {
        val safeProduct = product.copy(
            costPrice = product.costPrice.coerceAtLeast(0.0),
            price = product.price.coerceAtLeast(0.0),
            quantity = product.quantity.coerceAtLeast(0),
            minQuantity = product.minQuantity.coerceAtLeast(0),
            weightPerUnit = product.weightPerUnit.coerceAtLeast(0.0),
            wholesalePrice = product.wholesalePrice.coerceAtLeast(0.0),
            specialPrice = product.specialPrice.coerceAtLeast(0.0)
        )
        val prodId = productDao.insertProduct(safeProduct)
        if (safeProduct.quantity > 0) {
            inventoryBatchDao.insertBatch(
                InventoryBatch(
                    productId = prodId,
                    productName = safeProduct.name,
                    purchaseTxId = 0L,
                    invoiceRef = "OPEN-$prodId",
                    initialQty = safeProduct.quantity,
                    remainingQty = safeProduct.quantity,
                    unitCost = safeProduct.costPrice,
                    expiryDate = safeProduct.expiryDate,
                    receivedDate = System.currentTimeMillis(),
                    supplierId = 0L
                )
            )
        }
        prodId
    }

    suspend fun insertProductWithOpeningEntry(
        product: Product,
        currency: String = "",
        recordOpeningJournal: Boolean = true
    ): Long = db.withTransaction {
        val prodId = insertProduct(product)
        val qtyBd = BigDecimal(product.quantity.coerceAtLeast(0))
        val costBd = BigDecimal.valueOf(product.costPrice.coerceAtLeast(0.0))
        val openingValueBd = qtyBd.multiply(costBd).setScale(2, RoundingMode.HALF_UP)
        if (recordOpeningJournal && openingValueBd > BigDecimal.ZERO) {
            journalEntryDao.insertJournalEntry(
                JournalEntry(
                    transactionId = 0L,
                    invoiceRef = "OPEN-PROD-$prodId",
                    debitAccount = "المخزون",
                    creditAccount = "رأس المال (3000)",
                    amount = openingValueBd.toDouble(),
                    date = System.currentTimeMillis(),
                    currency = currency,
                    note = "مخزون افتتاحي (1100): ${product.name} (×${product.quantity})"
                )
            )
        }
        prodId
    }

    suspend fun updateProduct(product: Product) =
        productDao.updateProduct(
            product.copy(
                costPrice = product.costPrice.coerceAtLeast(0.0),
                price = product.price.coerceAtLeast(0.0),
                quantity = product.quantity.coerceAtLeast(0),
                minQuantity = product.minQuantity.coerceAtLeast(0),
                weightPerUnit = product.weightPerUnit.coerceAtLeast(0.0),
                wholesalePrice = product.wholesalePrice.coerceAtLeast(0.0),
                specialPrice = product.specialPrice.coerceAtLeast(0.0),
                carQuantity = product.carQuantity.coerceAtLeast(0)
            )
        )

    suspend fun deleteProduct(product: Product) = productDao.deleteProduct(product)

    suspend fun transferProductCarStock(productId: Long, qty: Int, toCar: Boolean): Boolean {
        if (qty <= 0) return false
        return db.withTransaction {
            val product = productDao.getProductById(productId) ?: return@withTransaction false
            if (toCar) {
                if (product.quantity < qty) return@withTransaction false
                productDao.updateProduct(
                    product.copy(
                        quantity = product.quantity - qty,
                        carQuantity = product.carQuantity + qty
                    )
                )
            } else {
                if (product.carQuantity < qty) return@withTransaction false
                productDao.updateProduct(
                    product.copy(
                        quantity = product.quantity + qty,
                        carQuantity = product.carQuantity - qty
                    )
                )
            }
            true
        }
    }

    suspend fun clearCustomers() = db.withTransaction { customerDao.deleteAll() }
    suspend fun clearSuppliers() = db.withTransaction { supplierDao.deleteAll() }
    suspend fun clearInventoryAndBatches() = db.withTransaction {
        inventoryBatchDao.deleteAll()
        productDao.deleteAll()
    }
    suspend fun clearTransactionsAndJournals() = db.withTransaction {
        journalEntryDao.deleteAll()
        transactionDao.deleteAll()
    }
    suspend fun clearCardsVault() = db.withTransaction {
        cardTransactionDao.deleteAll()
        cardItemDao.deleteAll()
    }
    suspend fun clearDailyEntries() = db.withTransaction { dailyEntryDao.deleteAll() }
    suspend fun clearAllDatabaseData() = db.withTransaction {
        journalEntryDao.deleteAll()
        dailyEntryDao.deleteAll()
        cardTransactionDao.deleteAll()
        cardItemDao.deleteAll()
        transactionDao.deleteAll()
        inventoryBatchDao.deleteAll()
        productDao.deleteAll()
        supplierDao.deleteAll()
        customerDao.deleteAll()
    }

    suspend fun insertCard(card: CardItem): Long =
        cardItemDao.insertCard(
            card.copy(
                price = card.price.coerceAtLeast(0.0),
                costPrice = card.costPrice.coerceAtLeast(0.0),
                quantity = card.quantity.coerceAtLeast(0),
                minQuantity = card.minQuantity.coerceAtLeast(0)
            )
        )

    suspend fun updateCard(card: CardItem) =
        cardItemDao.updateCard(
            card.copy(
                price = card.price.coerceAtLeast(0.0),
                costPrice = card.costPrice.coerceAtLeast(0.0),
                quantity = card.quantity.coerceAtLeast(0),
                minQuantity = card.minQuantity.coerceAtLeast(0)
            )
        )

    suspend fun deleteCard(card: CardItem) = cardItemDao.deleteCard(card)

    suspend fun processCardOperation(
        type: String,
        cardId: Long,
        quantity: Int,
        unitAmount: Double = 0.0,
        paymentMethod: String = "cash",
        partyId: Long = 0L,
        partyName: String = "",
        note: String = "",
        currency: String = "",
        date: Long = System.currentTimeMillis()
    ): CardTransaction? {
        val safeDate = if (date > 0L) date else System.currentTimeMillis()
        val prefix = when (type) {
            "purchase" -> "CPUR"
            "sale" -> "CSAL"
            else -> "CADJ"
        }
        val stamp = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date(safeDate))
        val uniqueSuffix = (invoiceRefSeq.incrementAndGet() % 10000).toString().padStart(4, '0')
        val invoiceRef = "$prefix-$stamp-$uniqueSuffix"

        return db.withTransaction {
            val card = cardItemDao.getCardById(cardId) ?: return@withTransaction null
            val effectiveUnitCost = if (card.costPrice > 0.0) card.costPrice else card.price
            val cashAcct = channelAccountName(paymentMethod)
            val cleanPartyName = partyName.ifBlank { if (type == "purchase") "مورد نقدي" else "عميل نقدي" }

            val cardTx = when (type) {
                "purchase" -> {
                    val qty = quantity.coerceAtLeast(1)
                    val safeUnitCost = unitAmount.coerceAtLeast(0.0)
                    val total = qty * safeUnitCost
                    val nextQty = card.quantity + qty
                    val newWeightedCost = if (nextQty > 0 && safeUnitCost > 0.0) {
                        ((card.quantity * effectiveUnitCost) + total) / nextQty
                    } else if (safeUnitCost > 0.0) {
                        safeUnitCost
                    } else {
                        card.costPrice
                    }
                    cardItemDao.updateCard(
                        card.copy(
                            quantity = nextQty,
                            costPrice = newWeightedCost.coerceAtLeast(0.0),
                            updatedAt = safeDate
                        )
                    )
                    if (paymentMethod == "credit" && partyId > 0L) {
                        supplierDao.getSupplierById(partyId)?.let { sup ->
                            supplierDao.updateSupplier(sup.copy(balance = sup.balance + total))
                        }
                    }
                    val built = CardTransaction(
                        cardId = card.id,
                        cardName = card.name,
                        category = card.category,
                        type = "purchase",
                        quantity = qty,
                        previousQty = card.quantity,
                        unitCost = safeUnitCost,
                        unitPrice = card.price,
                        totalAmount = total,
                        costTotal = total,
                        profit = 0.0,
                        paymentMethod = paymentMethod,
                        partyId = partyId,
                        partyName = cleanPartyName,
                        invoiceRef = invoiceRef,
                        note = note,
                        currency = currency,
                        date = safeDate
                    )
                    val txId = cardTransactionDao.insertCardTransaction(built)
                    if (total > 0.0) {
                        val creditAcct = if (paymentMethod == "credit" && partyId > 0L) {
                            "ذمم الموردين - $cleanPartyName"
                        } else cashAcct
                        journalEntryDao.insertJournalEntry(
                            JournalEntry(
                                transactionId = txId,
                                invoiceRef = invoiceRef,
                                debitAccount = "مخزون الكروت",
                                creditAccount = creditAcct,
                                amount = total,
                                date = safeDate,
                                currency = currency,
                                note = "${card.name} ($qty)"
                            )
                        )
                    }
                    built.copy(id = txId)
                }
                "sale" -> {
                    val qty = quantity.coerceAtLeast(1)
                    val safeUnitPrice = unitAmount.coerceAtLeast(0.0)
                    val total = qty * safeUnitPrice
                    val costTotal = (qty * effectiveUnitCost).coerceAtLeast(0.0)
                    val profit = total - costTotal
                    val belowCostLoss = (costTotal - total).coerceAtLeast(0.0)
                    val nextQty = (card.quantity - qty).coerceAtLeast(0)
                    cardItemDao.updateCard(card.copy(quantity = nextQty, updatedAt = safeDate))

                    if (paymentMethod == "credit" && partyId > 0L) {
                        customerDao.getCustomerById(partyId)?.let { cust ->
                            customerDao.updateCustomer(cust.copy(balance = cust.balance + total))
                        }
                    }

                    val built = CardTransaction(
                        cardId = card.id,
                        cardName = card.name,
                        category = card.category,
                        type = "sale",
                        quantity = qty,
                        previousQty = card.quantity,
                        unitCost = effectiveUnitCost,
                        unitPrice = safeUnitPrice,
                        totalAmount = total,
                        costTotal = costTotal,
                        profit = profit,
                        paymentMethod = paymentMethod,
                        partyId = partyId,
                        partyName = cleanPartyName,
                        invoiceRef = invoiceRef,
                        note = note,
                        currency = currency,
                        date = safeDate
                    )
                    val txId = cardTransactionDao.insertCardTransaction(built)

                    if (total > 0.0) {
                        val debitAcct = if (paymentMethod == "credit" && partyId > 0L) {
                            "ذمم العملاء - $cleanPartyName"
                        } else cashAcct
                        journalEntryDao.insertJournalEntry(
                            JournalEntry(
                                transactionId = txId,
                                invoiceRef = invoiceRef,
                                debitAccount = debitAcct,
                                creditAccount = "إيرادات مبيعات الكروت",
                                amount = total,
                                date = safeDate,
                                currency = currency,
                                note = "${card.name} ($qty)"
                            )
                        )
                    }
                    if (costTotal > 0.0) {
                        val normalCogs = (costTotal - belowCostLoss).coerceAtLeast(0.0)
                        if (normalCogs > 0.0) {
                            journalEntryDao.insertJournalEntry(
                                JournalEntry(
                                    transactionId = txId,
                                    invoiceRef = invoiceRef,
                                    debitAccount = "تكلفة الكروت المباعة",
                                    creditAccount = "مخزون الكروت",
                                    amount = normalCogs,
                                    date = safeDate,
                                    currency = currency,
                                    note = card.name
                                )
                            )
                        }
                        if (belowCostLoss > 0.0) {
                            journalEntryDao.insertJournalEntry(
                                JournalEntry(
                                    transactionId = txId,
                                    invoiceRef = invoiceRef,
                                    debitAccount = "خسائر بيع كروت بأقل من التكلفة",
                                    creditAccount = "مخزون الكروت",
                                    amount = belowCostLoss,
                                    date = safeDate,
                                    currency = currency,
                                    note = card.name
                                )
                            )
                        }
                    }
                    built.copy(id = txId)
                }
                else -> {
                    val physicalQty = quantity.coerceAtLeast(0)
                    val prevQty = card.quantity
                    val delta = physicalQty - prevQty
                    val adjValue = abs(delta) * effectiveUnitCost
                    cardItemDao.updateCard(card.copy(quantity = physicalQty, updatedAt = safeDate))

                    val built = CardTransaction(
                        cardId = card.id,
                        cardName = card.name,
                        category = card.category,
                        type = "adjustment",
                        quantity = physicalQty,
                        previousQty = prevQty,
                        unitCost = effectiveUnitCost,
                        unitPrice = card.price,
                        totalAmount = adjValue,
                        costTotal = adjValue,
                        profit = if (delta >= 0) adjValue else -adjValue,
                        paymentMethod = "cash",
                        partyId = 0L,
                        partyName = "",
                        invoiceRef = invoiceRef,
                        note = note,
                        currency = currency,
                        date = safeDate
                    )
                    val txId = cardTransactionDao.insertCardTransaction(built)
                    if (delta != 0 && adjValue > 0.0) {
                        val (debitAcct, creditAcct) = if (delta > 0) {
                            "مخزون الكروت" to "تسوية جرد الكروت (فائض)"
                        } else {
                            "تسوية جرد الكروت (عجز)" to "مخزون الكروت"
                        }
                        journalEntryDao.insertJournalEntry(
                            JournalEntry(
                                transactionId = txId,
                                invoiceRef = invoiceRef,
                                debitAccount = debitAcct,
                                creditAccount = creditAcct,
                                amount = adjValue,
                                date = safeDate,
                                currency = currency,
                                note = "${card.name}: $prevQty -> $physicalQty"
                            )
                        )
                    }
                    built.copy(id = txId)
                }
            }
            cardTx
        }
    }

    suspend fun reverseAndDeleteCardTransaction(ctx: CardTransaction) {
        db.withTransaction {
            val card = cardItemDao.getCardById(ctx.cardId)
            if (card != null) {
                val restoredQty = when (ctx.type) {
                    "purchase" -> (card.quantity - ctx.quantity).coerceAtLeast(0)
                    "sale" -> card.quantity + ctx.quantity
                    "adjustment" -> ctx.previousQty.coerceAtLeast(0)
                    else -> card.quantity
                }
                cardItemDao.updateCard(card.copy(quantity = restoredQty, updatedAt = System.currentTimeMillis()))
            }

            if (ctx.paymentMethod == "credit" && ctx.partyId > 0L) {
                when (ctx.type) {
                    "purchase" -> supplierDao.getSupplierById(ctx.partyId)?.let { s ->
                        supplierDao.updateSupplier(s.copy(balance = s.balance - ctx.totalAmount))
                    }
                    "sale" -> customerDao.getCustomerById(ctx.partyId)?.let { c ->
                        customerDao.updateCustomer(c.copy(balance = c.balance - ctx.totalAmount))
                    }
                }
            }

            cardTransactionDao.deleteCardTransaction(ctx)
            if (ctx.invoiceRef.isNotBlank()) {
                journalEntryDao.deleteByInvoiceRef(ctx.invoiceRef)
            }
        }
    }

    suspend fun insertDailyEntry(entry: DailyEntry): Long {
        val safeEntry = entry.copy(
            amount = abs(entry.amount),
            date = if (entry.date > 0L) entry.date else System.currentTimeMillis()
        )
        return db.withTransaction {
            val id = dailyEntryDao.insertEntry(safeEntry)
            if (safeEntry.amount > 0.0) {
                val (debit, credit) = when (safeEntry.category) {
                    "cash_in" -> "الصندوق النقدي" to "إيرادات يومية يدوية"
                    "jaib_in" -> "محفظة جيب" to "إيرادات يومية يدوية"
                    "wallet_in" -> "المحافظ الإلكترونية" to "إيرادات يومية يدوية"
                    "transfer_in" -> "الحوالات والبنك" to "إيرادات يومية يدوية"
                    "expense_out" -> "مصروفات تشغيلية" to "الصندوق النقدي"
                    "purchase_out" -> "مشتريات يومية" to "الصندوق النقدي"
                    else -> "حساب يومي" to "حساب مقابل"
                }
                journalEntryDao.insertJournalEntry(
                    JournalEntry(
                        transactionId = 0L,
                        invoiceRef = "DAILY-$id",
                        debitAccount = debit,
                        creditAccount = credit,
                        amount = safeEntry.amount,
                        date = safeEntry.date,
                        note = safeEntry.note
                    )
                )
            }
            id
        }
    }

    suspend fun deleteDailyEntry(entry: DailyEntry) {
        db.withTransaction {
            dailyEntryDao.deleteEntry(entry)
            journalEntryDao.deleteByInvoiceRef("DAILY-${entry.id}")
        }
    }

    fun getTransactionsByParty(partyId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByParty(partyId)

    fun getCustomerTransactions(customerId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByPartyAndTypes(
            customerId,
            listOf("sale", "sale_return", "payment", "customer_disbursement")
        )

    fun getSupplierTransactions(supplierId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByPartyAndTypes(
            supplierId,
            listOf("purchase", "purchase_return", "supplier_payment")
        )

    suspend fun getTransactionsByInvoiceRef(invoiceRef: String): List<Transaction> =
        transactionDao.getTransactionsByRef(invoiceRef)

    private fun channelAccountName(method: String): String = when (method) {
        "jaib" -> "محفظة جيب"
        "wallet" -> "المحافظ الإلكترونية"
        "transfer" -> "الحوالات والبنك"
        else -> "الصندوق النقدي"
    }

    private fun encodeAllocations(list: List<BatchAllocation>): String {
        if (list.isEmpty()) return ""
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject()
                    .put("b", a.batchId)
                    .put("q", a.qty)
                    .put("c", a.unitCost)
            )
        }
        return arr.toString()
    }

    private fun decodeAllocations(json: String): List<BatchAllocation> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                BatchAllocation(
                    batchId = obj.optLong("b", 0L),
                    qty = obj.optInt("q", 0),
                    unitCost = obj.optDouble("c", 0.0)
                )
            }.filter { it.batchId > 0L && it.qty > 0 }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun syncProductExpiryFromBatches(product: Product): Product {
        val activeBatches = inventoryBatchDao.getActiveBatchesFefo(product.id)
        val earliestExpiry = activeBatches.firstOrNull { it.expiryDate != null }?.expiryDate
        val updated = if (earliestExpiry != null || activeBatches.isNotEmpty() || product.quantity <= 0) {
            product.copy(expiryDate = earliestExpiry)
        } else {
            product
        }
        productDao.updateProduct(updated)
        return updated
    }

    /**
     * Consumes [qty] units from [InventoryBatch] rows according to [valuationMethod] ("WAC", "FIFO", "FEFO").
     * Returns Pair(cogsTotal, allocationsList).
     */
    private suspend fun consumeStockBatches(
        product: Product,
        qty: Int,
        valuationMethod: String,
        latestFirstForReturn: Boolean = false
    ): Pair<Double, List<BatchAllocation>> {
        if (qty <= 0) return 0.0 to emptyList()
        val batches = when {
            latestFirstForReturn -> inventoryBatchDao.getActiveBatchesLatestFirst(product.id)
            valuationMethod == "FEFO" -> inventoryBatchDao.getActiveBatchesFefo(product.id)
            else -> inventoryBatchDao.getActiveBatchesFifo(product.id)
        }

        val allocations = mutableListOf<BatchAllocation>()
        var remainingToConsume = qty
        var batchCostSum = 0.0

        for (batch in batches) {
            if (remainingToConsume <= 0) break
            val take = minOf(remainingToConsume, batch.remainingQty)
            if (take > 0) {
                inventoryBatchDao.updateBatch(batch.copy(remainingQty = batch.remainingQty - take))
                val effectiveUnitCost = if (valuationMethod == "WAC") product.costPrice else batch.unitCost
                allocations.add(BatchAllocation(batch.id, take, effectiveUnitCost))
                batchCostSum += take * effectiveUnitCost
                remainingToConsume -= take
            }
        }

        // Fallback if stock was added manually without batch rows or insufficient stock allowed by user
        if (remainingToConsume > 0) {
            batchCostSum += remainingToConsume * product.costPrice
        }

        val totalCogs = if (valuationMethod == "WAC") {
            qty * product.costPrice
        } else {
            batchCostSum
        }
        return totalCogs.coerceAtLeast(0.0) to allocations
    }

    private suspend fun restoreStockBatches(allocations: List<BatchAllocation>) {
        allocations.forEach { alloc ->
            val batch = inventoryBatchDao.getBatchById(alloc.batchId)
            if (batch != null) {
                inventoryBatchDao.updateBatch(batch.copy(remainingQty = batch.remainingQty + alloc.qty))
            }
        }
    }

    private suspend fun recordDoubleEntryForTransaction(
        txId: Long,
        tx: Transaction,
        costOfGoods: Double = 0.0,
        belowCostLoss: Double = 0.0
    ) {
        val safeAmount = tx.amount.coerceAtLeast(0.0)
        val safeCogs = costOfGoods.coerceAtLeast(0.0)
        val safeLoss = belowCostLoss.coerceAtLeast(0.0)
        if (safeAmount <= 0.0 && safeCogs <= 0.0) return
        val cashAcct = channelAccountName(tx.paymentMethod)

        when (tx.type) {
            "sale" -> {
                val debitAcct = if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                    "ذمم العملاء - ${tx.partyName}"
                } else {
                    cashAcct
                }
                if (safeAmount > 0.0) {
                    journalEntryDao.insertJournalEntry(
                        JournalEntry(
                            transactionId = txId,
                            invoiceRef = tx.invoiceRef,
                            debitAccount = debitAcct,
                            creditAccount = "إيرادات المبيعات",
                            amount = safeAmount,
                            date = tx.date,
                            currency = tx.currency,
                            note = tx.productName ?: tx.note
                        )
                    )
                }
                if (safeCogs > 0.0) {
                    val normalCogs = (safeCogs - safeLoss).coerceAtLeast(0.0)
                    if (normalCogs > 0.0) {
                        journalEntryDao.insertJournalEntry(
                            JournalEntry(
                                transactionId = txId,
                                invoiceRef = tx.invoiceRef,
                                debitAccount = "تكلفة البضاعة المباعة",
                                creditAccount = "المخزون",
                                amount = normalCogs,
                                date = tx.date,
                                currency = tx.currency,
                                note = tx.productName ?: ""
                            )
                        )
                    }
                    if (safeLoss > 0.0) {
                        journalEntryDao.insertJournalEntry(
                            JournalEntry(
                                transactionId = txId,
                                invoiceRef = tx.invoiceRef,
                                debitAccount = "خسائر بيع بأقل من التكلفة",
                                creditAccount = "المخزون",
                                amount = safeLoss,
                                date = tx.date,
                                currency = tx.currency,
                                note = tx.productName ?: "فرق البيع دون التكلفة"
                            )
                        )
                    }
                }
            }
            "sale_return" -> {
                val creditAcct = if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                    "ذمم العملاء - ${tx.partyName}"
                } else {
                    cashAcct
                }
                if (safeAmount > 0.0) {
                    journalEntryDao.insertJournalEntry(
                        JournalEntry(
                            transactionId = txId,
                            invoiceRef = tx.invoiceRef,
                            debitAccount = "مرتجعات المبيعات",
                            creditAccount = creditAcct,
                            amount = safeAmount,
                            date = tx.date,
                            currency = tx.currency,
                            note = tx.productName ?: tx.note
                        )
                    )
                }
                if (safeCogs > 0.0) {
                    journalEntryDao.insertJournalEntry(
                        JournalEntry(
                            transactionId = txId,
                            invoiceRef = tx.invoiceRef,
                            debitAccount = "المخزون",
                            creditAccount = "تكلفة البضاعة المباعة",
                            amount = safeCogs,
                            date = tx.date,
                            currency = tx.currency,
                            note = tx.productName ?: ""
                        )
                    )
                }
            }
            "purchase" -> {
                val creditAcct = if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                    "ذمم الموردين - ${tx.partyName}"
                } else {
                    cashAcct
                }
                if (safeAmount > 0.0) {
                    journalEntryDao.insertJournalEntry(
                        JournalEntry(
                            transactionId = txId,
                            invoiceRef = tx.invoiceRef,
                            debitAccount = "المخزون",
                            creditAccount = creditAcct,
                            amount = safeAmount,
                            date = tx.date,
                            currency = tx.currency,
                            note = tx.productName ?: tx.note
                        )
                    )
                }
            }
            "purchase_return" -> {
                val debitAcct = if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                    "ذمم الموردين - ${tx.partyName}"
                } else {
                    cashAcct
                }
                if (safeAmount > 0.0) {
                    journalEntryDao.insertJournalEntry(
                        JournalEntry(
                            transactionId = txId,
                            invoiceRef = tx.invoiceRef,
                            debitAccount = debitAcct,
                            creditAccount = "المخزون",
                            amount = safeAmount,
                            date = tx.date,
                            currency = tx.currency,
                            note = tx.productName ?: tx.note
                        )
                    )
                }
            }
            "payment" -> {
                val creditAcct = if (tx.partyId > 0L) "ذمم العملاء - ${tx.partyName}" else "مقبوضات متنوعة (${tx.partyName})"
                journalEntryDao.insertJournalEntry(
                    JournalEntry(
                        transactionId = txId,
                        invoiceRef = tx.invoiceRef,
                        debitAccount = cashAcct,
                        creditAccount = creditAcct,
                        amount = safeAmount,
                        date = tx.date,
                        currency = tx.currency,
                        note = tx.note
                    )
                )
            }
            "supplier_payment" -> {
                val debitAcct = if (tx.partyId > 0L) "ذمم الموردين - ${tx.partyName}" else "مصروفات عامة (${tx.partyName})"
                journalEntryDao.insertJournalEntry(
                    JournalEntry(
                        transactionId = txId,
                        invoiceRef = tx.invoiceRef,
                        debitAccount = debitAcct,
                        creditAccount = cashAcct,
                        amount = safeAmount,
                        date = tx.date,
                        currency = tx.currency,
                        note = tx.note
                    )
                )
            }
            "customer_disbursement" -> {
                journalEntryDao.insertJournalEntry(
                    JournalEntry(
                        transactionId = txId,
                        invoiceRef = tx.invoiceRef,
                        debitAccount = "ذمم العملاء - ${tx.partyName}",
                        creditAccount = cashAcct,
                        amount = safeAmount,
                        date = tx.date,
                        currency = tx.currency,
                        note = tx.note
                    )
                )
            }
        }
    }

    suspend fun processTransaction(
        transaction: Transaction,
        newExpiryDate: Long? = null,
        valuationMethod: String = "WAC"
    ) {
        var safeTx = transaction.copy(
            amount = transaction.amount.coerceAtLeast(0.0),
            discount = transaction.discount.coerceAtLeast(0.0),
            taxAmount = transaction.taxAmount.coerceAtLeast(0.0),
            unitPrice = transaction.unitPrice.coerceAtLeast(0.0),
            belowCostLoss = transaction.belowCostLoss.coerceAtLeast(0.0),
            date = if (transaction.date > 0L) transaction.date else System.currentTimeMillis(),
            quantity = transaction.quantity.coerceAtLeast(0)
        )
        db.withTransaction {
            var cogsAmount = 0.0
            var belowCostLoss = 0.0
            var adjustmentDelta = 0
            var adjustmentUnitCost = 0.0
            var allocationsJson = ""

            val prodId = safeTx.productId
            if (prodId != null) {
                val product = productDao.getProductById(prodId)
                if (product != null) {
                    adjustmentUnitCost = product.costPrice
                    val newQuantity = when (safeTx.type) {
                        "sale" -> {
                            val (cogs, allocs) = consumeStockBatches(product, safeTx.quantity, valuationMethod)
                            cogsAmount = cogs
                            belowCostLoss = (cogsAmount - safeTx.amount).coerceAtLeast(0.0)
                            allocationsJson = encodeAllocations(allocs)
                            (product.quantity - safeTx.quantity).coerceAtLeast(0)
                        }
                        "purchase_return" -> {
                            val (cogs, allocs) = consumeStockBatches(product, safeTx.quantity, valuationMethod, latestFirstForReturn = true)
                            cogsAmount = cogs
                            allocationsJson = encodeAllocations(allocs)
                            (product.quantity - safeTx.quantity).coerceAtLeast(0)
                        }
                        "sale_return" -> {
                            cogsAmount = product.costPrice * safeTx.quantity
                            product.quantity + safeTx.quantity
                        }
                        "purchase" -> {
                            val unitCost = if (safeTx.quantity > 0 && safeTx.amount > 0.0) {
                                safeTx.amount / safeTx.quantity
                            } else {
                                product.costPrice
                            }
                            cogsAmount = safeTx.amount
                            val nextQty = product.quantity + safeTx.quantity
                            if (valuationMethod == "WAC" && nextQty > 0 && unitCost > 0.0) {
                                val weightedCost = ((product.quantity * product.costPrice) + (safeTx.quantity * unitCost)) / nextQty
                                productDao.updateProduct(product.copy(costPrice = weightedCost))
                            }
                            nextQty
                        }
                        "adjustment" -> {
                            adjustmentDelta = safeTx.quantity - product.quantity
                            if (!safeTx.note.contains("PREV:")) {
                                val updatedNote = if (safeTx.note.isBlank()) {
                                    "PREV:${product.quantity}"
                                } else {
                                    "${safeTx.note} [PREV:${product.quantity}]"
                                }
                                safeTx = safeTx.copy(note = updatedNote)
                            }
                            safeTx.quantity.coerceAtLeast(0)
                        }
                        else -> product.quantity
                    }

                    val freshProduct = productDao.getProductById(prodId) ?: product
                    val updatedProduct = freshProduct.copy(
                        quantity = newQuantity,
                        expiryDate = if ((safeTx.type == "purchase" || safeTx.type == "sale_return") && newExpiryDate != null) {
                            newExpiryDate
                        } else {
                            freshProduct.expiryDate
                        }
                    )
                    productDao.updateProduct(updatedProduct)
                }
            }

            safeTx = safeTx.copy(
                costAmount = cogsAmount.coerceAtLeast(0.0),
                belowCostLoss = belowCostLoss.coerceAtLeast(0.0),
                batchAllocationsJson = allocationsJson
            )
            val txId = transactionDao.insertTransaction(safeTx)

            if ((safeTx.type == "purchase" || safeTx.type == "sale_return") && prodId != null && safeTx.quantity > 0) {
                val prod = productDao.getProductById(prodId)
                val unitCost = if (safeTx.type == "purchase" && safeTx.quantity > 0 && safeTx.amount > 0.0) {
                    safeTx.amount / safeTx.quantity
                } else {
                    prod?.costPrice ?: 0.0
                }
                inventoryBatchDao.insertBatch(
                    InventoryBatch(
                        productId = prodId,
                        productName = safeTx.productName ?: prod?.name.orEmpty(),
                        purchaseTxId = txId,
                        invoiceRef = safeTx.invoiceRef,
                        initialQty = safeTx.quantity,
                        remainingQty = safeTx.quantity,
                        unitCost = unitCost,
                        expiryDate = newExpiryDate ?: prod?.expiryDate,
                        receivedDate = safeTx.date,
                        supplierId = safeTx.partyId
                    )
                )
                if (prod != null) syncProductExpiryFromBatches(prod)
            } else if ((safeTx.type == "sale" || safeTx.type == "purchase_return") && prodId != null) {
                productDao.getProductById(prodId)?.let { syncProductExpiryFromBatches(it) }
            }

            when (safeTx.type) {
                "sale" -> {
                    if (safeTx.paymentMethod == "credit" && safeTx.partyId > 0L) {
                        customerDao.getCustomerById(safeTx.partyId)?.let { customer ->
                            customerDao.updateCustomer(customer.copy(balance = customer.balance + safeTx.amount))
                        }
                    }
                }
                "sale_return" -> {
                    if (safeTx.paymentMethod == "credit" && safeTx.partyId > 0L) {
                        customerDao.getCustomerById(safeTx.partyId)?.let { customer ->
                            customerDao.updateCustomer(customer.copy(balance = customer.balance - safeTx.amount))
                        }
                    }
                }
                "payment" -> {
                    if (safeTx.partyId > 0L) {
                        customerDao.getCustomerById(safeTx.partyId)?.let { customer ->
                            customerDao.updateCustomer(customer.copy(balance = customer.balance - safeTx.amount))
                        }
                    }
                }
                "customer_disbursement" -> {
                    if (safeTx.partyId > 0L) {
                        customerDao.getCustomerById(safeTx.partyId)?.let { customer ->
                            customerDao.updateCustomer(customer.copy(balance = customer.balance + safeTx.amount))
                        }
                    }
                }
                "purchase" -> {
                    if (safeTx.paymentMethod == "credit" && safeTx.partyId > 0L) {
                        supplierDao.getSupplierById(safeTx.partyId)?.let { supplier ->
                            supplierDao.updateSupplier(supplier.copy(balance = supplier.balance + safeTx.amount))
                        }
                    }
                }
                "purchase_return" -> {
                    if (safeTx.paymentMethod == "credit" && safeTx.partyId > 0L) {
                        supplierDao.getSupplierById(safeTx.partyId)?.let { supplier ->
                            supplierDao.updateSupplier(supplier.copy(balance = supplier.balance - safeTx.amount))
                        }
                    }
                }
                "supplier_payment" -> {
                    if (safeTx.partyId > 0L) {
                        supplierDao.getSupplierById(safeTx.partyId)?.let { supplier ->
                            supplierDao.updateSupplier(supplier.copy(balance = supplier.balance - safeTx.amount))
                        }
                    }
                }
            }

            recordDoubleEntryForTransaction(txId, safeTx, cogsAmount, belowCostLoss)
            if (safeTx.type == "adjustment" && adjustmentDelta != 0 && adjustmentUnitCost > 0.0) {
                val adjValue = abs(adjustmentDelta) * adjustmentUnitCost
                val (debit, credit) = if (adjustmentDelta > 0) {
                    "المخزون" to "تسوية جرد (فائض مخزون)"
                } else {
                    "تسوية جرد (عجز مخزون)" to "المخزون"
                }
                journalEntryDao.insertJournalEntry(
                    JournalEntry(
                        transactionId = txId,
                        invoiceRef = safeTx.invoiceRef,
                        debitAccount = debit,
                        creditAccount = credit,
                        amount = adjValue,
                        date = safeTx.date,
                        currency = safeTx.currency,
                        note = safeTx.productName ?: "تسوية جرد"
                    )
                )
            }
        }
    }

    private suspend fun reverseTransactionGroupLocked(targetRows: List<Transaction>, invoiceRef: String?) {
        targetRows.forEach { tx ->
            if (tx.productId != null) {
                val allocs = decodeAllocations(tx.batchAllocationsJson)
                if ((tx.type == "sale" || tx.type == "purchase_return") && allocs.isNotEmpty()) {
                    restoreStockBatches(allocs)
                }
                val product = productDao.getProductById(tx.productId)
                if (product != null) {
                    val restoredQty = when (tx.type) {
                        "sale", "purchase_return" -> product.quantity + tx.quantity
                        "purchase", "sale_return" -> (product.quantity - tx.quantity).coerceAtLeast(0)
                        "adjustment" -> {
                            val prev = Regex("PREV:(\\d+)").find(tx.note)?.groupValues?.getOrNull(1)?.toIntOrNull()
                            prev ?: product.quantity
                        }
                        else -> product.quantity
                    }
                    productDao.updateProduct(product.copy(quantity = restoredQty))
                }
            }

            when (tx.type) {
                "sale" -> {
                    if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                        customerDao.getCustomerById(tx.partyId)?.let { c ->
                            customerDao.updateCustomer(c.copy(balance = c.balance - tx.amount))
                        }
                    }
                }
                "sale_return" -> {
                    if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                        customerDao.getCustomerById(tx.partyId)?.let { c ->
                            customerDao.updateCustomer(c.copy(balance = c.balance + tx.amount))
                        }
                    }
                }
                "payment" -> {
                    if (tx.partyId > 0L) {
                        customerDao.getCustomerById(tx.partyId)?.let { c ->
                            customerDao.updateCustomer(c.copy(balance = c.balance + tx.amount))
                        }
                    }
                }
                "customer_disbursement" -> {
                    if (tx.partyId > 0L) {
                        customerDao.getCustomerById(tx.partyId)?.let { c ->
                            customerDao.updateCustomer(c.copy(balance = c.balance - tx.amount))
                        }
                    }
                }
                "purchase" -> {
                    if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                        supplierDao.getSupplierById(tx.partyId)?.let { s ->
                            supplierDao.updateSupplier(s.copy(balance = s.balance - tx.amount))
                        }
                    }
                }
                "purchase_return" -> {
                    if (tx.paymentMethod == "credit" && tx.partyId > 0L) {
                        supplierDao.getSupplierById(tx.partyId)?.let { s ->
                            supplierDao.updateSupplier(s.copy(balance = s.balance + tx.amount))
                        }
                    }
                }
                "supplier_payment" -> {
                    if (tx.partyId > 0L) {
                        supplierDao.getSupplierById(tx.partyId)?.let { s ->
                            supplierDao.updateSupplier(s.copy(balance = s.balance + tx.amount))
                        }
                    }
                }
            }
        }

        if (!invoiceRef.isNullOrBlank()) {
            inventoryBatchDao.deleteByInvoiceRef(invoiceRef)
            transactionDao.deleteTransactionsByRef(invoiceRef)
            journalEntryDao.deleteByInvoiceRef(invoiceRef)
        } else {
            targetRows.forEach { tx ->
                inventoryBatchDao.deleteByPurchaseTxId(tx.id)
                transactionDao.deleteTransaction(tx)
                journalEntryDao.deleteByTransactionId(tx.id)
            }
        }

        // Resync product expiry dates after batch restoration/removal
        targetRows.mapNotNull { it.productId }.distinct().forEach { prodId ->
            productDao.getProductById(prodId)?.let { syncProductExpiryFromBatches(it) }
        }
    }

    suspend fun reverseAndDeleteTransaction(transaction: Transaction) {
        db.withTransaction {
            val targetRows = if (transaction.invoiceRef.isNotBlank()) {
                transactionDao.getTransactionsByRef(transaction.invoiceRef).ifEmpty { listOf(transaction) }
            } else {
                listOf(transaction)
            }
            reverseTransactionGroupLocked(
                targetRows = targetRows,
                invoiceRef = transaction.invoiceRef.takeIf { it.isNotBlank() }
            )
        }
    }

    /**
     * Reverses an invoice or transaction by restoring stock, batches, and party balances,
     * removing voided transactions from operational totals, and posting explicit contra
     * JournalEntry rows (swapping Debit <-> Credit) while retaining the audit trail.
     */
    suspend fun reverseInvoiceWithContraEntries(
        invoiceRef: String,
        reason: String = ""
    ): Int {
        if (invoiceRef.isBlank()) return 0
        return db.withTransaction {
            val targetRows = transactionDao.getTransactionsByRef(invoiceRef)
            val origJournals = journalEntryDao.getByInvoiceRef(invoiceRef)
            if (targetRows.isEmpty() && origJournals.isEmpty()) return@withTransaction 0

            // Restore inventory, batches & party balances, and clear voided rows + temp journals
            reverseTransactionGroupLocked(targetRows = targetRows, invoiceRef = invoiceRef)

            // Re-insert original audit trail + explicit reversing contra entries so Dr == Cr and Net == 0
            val now = System.currentTimeMillis()
            val contraNote = reason.ifBlank { "قيد عكسي لإلغاء المرجع $invoiceRef" }
            origJournals.forEach { orig ->
                journalEntryDao.insertJournalEntry(orig)
                journalEntryDao.insertJournalEntry(
                    JournalEntry(
                        transactionId = 0L,
                        invoiceRef = "REV-$invoiceRef",
                        debitAccount = orig.creditAccount,
                        creditAccount = orig.debitAccount,
                        amount = orig.amount,
                        date = now,
                        currency = orig.currency,
                        note = "$contraNote (${orig.note})"
                    )
                )
            }
            origJournals.size
        }
    }

    suspend fun getAllJournalEntriesOnce(): List<JournalEntry> =
        journalEntryDao.getAllJournalEntriesOnce()

    suspend fun processMultiItemInvoice(
        type: String,
        partyId: Long,
        partyName: String,
        lines: List<InvoiceLineInput>,
        discount: Double,
        taxPercent: Double,
        paymentMethod: String,
        paidNow: Double,
        paidNowChannel: String,
        date: Long,
        note: String,
        currency: String = "",
        valuationMethod: String = "WAC",
        defaultPaymentTermDays: Int = 30,
        overrideInvoiceRef: String? = null
    ): InvoiceSubmitResult {
        val safeDate = if (date > 0L) date else System.currentTimeMillis()
        val sanitizedLines = lines.map {
            it.copy(
                quantity = it.quantity.coerceAtLeast(0),
                unitPrice = it.unitPrice.coerceAtLeast(0.0)
            )
        }.filter { it.quantity > 0 }

        val subtotal = sanitizedLines.sumOf { it.quantity * it.unitPrice }
        val discountApplied = discount.coerceAtLeast(0.0).coerceIn(0.0, subtotal)
        val taxable = (subtotal - discountApplied).coerceAtLeast(0.0)
        val taxTotal = taxable * (taxPercent.coerceAtLeast(0.0) / 100.0)
        val netTotal = (taxable + taxTotal).coerceAtLeast(0.0)
        val paidApplied = if (paymentMethod == "credit" && (type == "sale" || type == "purchase") && partyId > 0L) {
            paidNow.coerceAtLeast(0.0).coerceIn(0.0, netTotal)
        } else {
            0.0
        }

        val prefix = when (type) {
            "purchase" -> "PUR"
            "sale_return" -> "SRT"
            "purchase_return" -> "PRT"
            else -> "INV"
        }
        val stamp = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date(safeDate))
        val uniqueSuffix = (invoiceRefSeq.incrementAndGet() % 10000).toString().padStart(4, '0')
        val invoiceRef = overrideInvoiceRef?.takeIf { it.isNotBlank() } ?: "$prefix-$stamp-$uniqueSuffix"
        val totalWeight = sanitizedLines.sumOf { it.product.weightPerUnit * it.quantity }
        var totalBelowCostLoss = 0.0

        db.withTransaction {
            if (!overrideInvoiceRef.isNullOrBlank()) {
                val existing = transactionDao.getTransactionsByRef(overrideInvoiceRef)
                if (existing.isNotEmpty()) {
                    reverseTransactionGroupLocked(existing, overrideInvoiceRef)
                }
            }

            val custDueDate = if (type == "sale" && paymentMethod == "credit" && partyId > 0L) {
                val termDays = customerDao.getCustomerById(partyId)?.paymentTermDays?.takeIf { it > 0 }
                    ?: defaultPaymentTermDays
                safeDate + termDays * 86_400_000L
            } else null

            sanitizedLines.forEach { line ->
                val safeQty = line.quantity
                val safePrice = line.unitPrice
                val rawLineAmount = safeQty * safePrice
                val weightFactor = if (subtotal > 0.0) rawLineAmount / subtotal else (1.0 / sanitizedLines.size.coerceAtLeast(1))
                val lineDiscount = discountApplied * weightFactor
                val lineTax = taxTotal * weightFactor
                val lineNetAmount = (rawLineAmount - lineDiscount + lineTax).coerceAtLeast(0.0)

                val currentProduct = productDao.getProductById(line.product.id)
                var cogs = (currentProduct?.costPrice ?: line.product.costPrice) * safeQty
                var lineLoss = 0.0
                var allocationsJson = ""

                if (currentProduct != null) {
                    when (type) {
                        "sale" -> {
                            val (computedCogs, allocs) = consumeStockBatches(currentProduct, safeQty, valuationMethod)
                            cogs = computedCogs
                            lineLoss = (cogs - lineNetAmount).coerceAtLeast(0.0)
                            allocationsJson = encodeAllocations(allocs)
                            val updatedQty = (currentProduct.quantity - safeQty).coerceAtLeast(0)
                            val updatedProd = currentProduct.copy(quantity = updatedQty)
                            productDao.updateProduct(updatedProd)
                            syncProductExpiryFromBatches(updatedProd)
                        }
                        "purchase_return" -> {
                            val (computedCogs, allocs) = consumeStockBatches(currentProduct, safeQty, valuationMethod, latestFirstForReturn = true)
                            cogs = computedCogs
                            allocationsJson = encodeAllocations(allocs)
                            val updatedQty = (currentProduct.quantity - safeQty).coerceAtLeast(0)
                            val updatedProd = currentProduct.copy(quantity = updatedQty)
                            productDao.updateProduct(updatedProd)
                            syncProductExpiryFromBatches(updatedProd)
                        }
                        "purchase" -> {
                            val unitPurchaseCost = if (safeQty > 0) lineNetAmount / safeQty else safePrice
                            cogs = lineNetAmount
                            val updatedQty = currentProduct.quantity + safeQty
                            val updatedCost = if (valuationMethod == "WAC" && updatedQty > 0 && unitPurchaseCost > 0.0) {
                                ((currentProduct.quantity * currentProduct.costPrice) + (safeQty * unitPurchaseCost)) / updatedQty
                            } else {
                                currentProduct.costPrice
                            }
                            val updatedProd = currentProduct.copy(
                                quantity = updatedQty,
                                costPrice = updatedCost,
                                expiryDate = line.newExpiryDate ?: currentProduct.expiryDate
                            )
                            productDao.updateProduct(updatedProd)
                        }
                        "sale_return" -> {
                            cogs = currentProduct.costPrice * safeQty
                            val updatedQty = currentProduct.quantity + safeQty
                            val updatedProd = currentProduct.copy(quantity = updatedQty)
                            productDao.updateProduct(updatedProd)
                        }
                    }
                }

                totalBelowCostLoss += lineLoss

                val tx = Transaction(
                    type = type,
                    partyId = partyId,
                    partyName = partyName,
                    productId = line.product.id,
                    productName = line.product.name,
                    quantity = safeQty,
                    amount = lineNetAmount,
                    paymentMethod = paymentMethod,
                    date = safeDate,
                    invoiceRef = invoiceRef,
                    discount = lineDiscount,
                    taxAmount = lineTax,
                    note = note,
                    currency = currency,
                    unitPrice = safePrice,
                    costAmount = cogs,
                    belowCostLoss = lineLoss,
                    dueDate = custDueDate,
                    batchAllocationsJson = allocationsJson
                )
                val txId = transactionDao.insertTransaction(tx)

                if ((type == "purchase" || type == "sale_return") && currentProduct != null && safeQty > 0) {
                    val batchUnitCost = if (type == "purchase" && safeQty > 0) lineNetAmount / safeQty else currentProduct.costPrice
                    inventoryBatchDao.insertBatch(
                        InventoryBatch(
                            productId = currentProduct.id,
                            productName = currentProduct.name,
                            purchaseTxId = txId,
                            invoiceRef = invoiceRef,
                            initialQty = safeQty,
                            remainingQty = safeQty,
                            unitCost = batchUnitCost,
                            expiryDate = line.newExpiryDate ?: currentProduct.expiryDate,
                            receivedDate = safeDate,
                            supplierId = partyId
                        )
                    )
                    productDao.getProductById(currentProduct.id)?.let { syncProductExpiryFromBatches(it) }
                }

                recordDoubleEntryForTransaction(txId, tx, cogs, lineLoss)
            }

            if (paymentMethod == "credit" && partyId > 0L) {
                when (type) {
                    "sale" -> {
                        customerDao.getCustomerById(partyId)?.let { customer ->
                            customerDao.updateCustomer(customer.copy(balance = customer.balance + netTotal - paidApplied))
                        }
                        if (paidApplied > 0.0) {
                            val payTx = Transaction(
                                type = "payment",
                                partyId = partyId,
                                partyName = partyName,
                                amount = paidApplied,
                                paymentMethod = paidNowChannel,
                                date = safeDate,
                                invoiceRef = invoiceRef,
                                note = "دفعة مقدمة - $invoiceRef",
                                currency = currency
                            )
                            val payId = transactionDao.insertTransaction(payTx)
                            recordDoubleEntryForTransaction(payId, payTx)
                        }
                    }
                    "sale_return" -> {
                        customerDao.getCustomerById(partyId)?.let { customer ->
                            customerDao.updateCustomer(customer.copy(balance = customer.balance - netTotal))
                        }
                    }
                    "purchase" -> {
                        supplierDao.getSupplierById(partyId)?.let { supplier ->
                            supplierDao.updateSupplier(supplier.copy(balance = supplier.balance + netTotal - paidApplied))
                        }
                        if (paidApplied > 0.0) {
                            val payTx = Transaction(
                                type = "supplier_payment",
                                partyId = partyId,
                                partyName = partyName,
                                amount = paidApplied,
                                paymentMethod = paidNowChannel,
                                date = safeDate,
                                invoiceRef = invoiceRef,
                                note = "دفعة مقدمة - $invoiceRef",
                                currency = currency
                            )
                            val payId = transactionDao.insertTransaction(payTx)
                            recordDoubleEntryForTransaction(payId, payTx)
                        }
                    }
                    "purchase_return" -> {
                        supplierDao.getSupplierById(partyId)?.let { supplier ->
                            supplierDao.updateSupplier(supplier.copy(balance = supplier.balance - netTotal))
                        }
                    }
                }
            }
        }

        return InvoiceSubmitResult(
            invoiceRef = invoiceRef,
            type = type,
            partyId = partyId,
            partyName = partyName,
            paymentMethod = paymentMethod,
            date = safeDate,
            lines = sanitizedLines,
            subtotal = subtotal,
            discount = discountApplied,
            taxAmount = taxTotal,
            netTotal = netTotal,
            paidNow = paidApplied,
            paidNowChannel = paidNowChannel,
            totalWeightTons = totalWeight,
            belowCostLossTotal = totalBelowCostLoss,
            note = note,
            currency = currency
        )
    }

    suspend fun exportFullJsonBackup(): String {
        val customers = customerDao.getAllCustomersOnce()
        val suppliers = supplierDao.getAllSuppliersOnce()
        val products = productDao.getAllProductsOnce()
        val batches = inventoryBatchDao.getAllBatchesOnce()
        val txs = transactionDao.getAllTransactionsOnce()
        val cards = cardItemDao.getAllCardsOnce()
        val cardTxs = cardTransactionDao.getAllCardTransactionsOnce()
        val dailies = dailyEntryDao.getAllEntriesOnce()
        val journals = journalEntryDao.getAllJournalEntriesOnce()

        val root = JSONObject()
        root.put("app", "TajerLite")
        root.put("schemaVersion", 8)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("customers", JSONArray().apply {
            customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("balance", c.balance)
                    put("creditLimit", c.creditLimit)
                    put("manualTier", c.manualTier ?: JSONObject.NULL)
                    put("paymentTermDays", c.paymentTermDays)
                    put("createdAt", c.createdAt)
                })
            }
        })
        root.put("suppliers", JSONArray().apply {
            suppliers.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("phone", s.phone)
                    put("balance", s.balance)
                    put("createdAt", s.createdAt)
                })
            }
        })
        root.put("products", JSONArray().apply {
            products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("barcode", p.barcode)
                    put("costPrice", p.costPrice)
                    put("price", p.price)
                    put("quantity", p.quantity)
                    put("minQuantity", p.minQuantity)
                    put("expiryDate", p.expiryDate ?: JSONObject.NULL)
                    put("weightPerUnit", p.weightPerUnit)
                    put("wholesalePrice", p.wholesalePrice)
                    put("specialPrice", p.specialPrice)
                    put("carQuantity", p.carQuantity)
                })
            }
        })
        root.put("inventoryBatches", JSONArray().apply {
            batches.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("productId", b.productId)
                    put("productName", b.productName)
                    put("purchaseTxId", b.purchaseTxId)
                    put("invoiceRef", b.invoiceRef)
                    put("initialQty", b.initialQty)
                    put("remainingQty", b.remainingQty)
                    put("unitCost", b.unitCost)
                    put("expiryDate", b.expiryDate ?: JSONObject.NULL)
                    put("receivedDate", b.receivedDate)
                    put("supplierId", b.supplierId)
                })
            }
        })
        root.put("transactions", JSONArray().apply {
            txs.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type)
                    put("partyId", t.partyId)
                    put("partyName", t.partyName)
                    put("productId", t.productId ?: JSONObject.NULL)
                    put("productName", t.productName ?: JSONObject.NULL)
                    put("quantity", t.quantity)
                    put("amount", t.amount)
                    put("paymentMethod", t.paymentMethod)
                    put("date", t.date)
                    put("invoiceRef", t.invoiceRef)
                    put("discount", t.discount)
                    put("taxAmount", t.taxAmount)
                    put("note", t.note)
                    put("currency", t.currency)
                    put("unitPrice", t.unitPrice)
                    put("costAmount", t.costAmount)
                    put("belowCostLoss", t.belowCostLoss)
                    put("dueDate", t.dueDate ?: JSONObject.NULL)
                    put("batchAllocationsJson", t.batchAllocationsJson)
                })
            }
        })
        root.put("cardItems", JSONArray().apply {
            cards.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("category", c.category)
                    put("costPrice", c.costPrice)
                    put("price", c.price)
                    put("quantity", c.quantity)
                    put("minQuantity", c.minQuantity)
                    put("updatedAt", c.updatedAt)
                })
            }
        })
        root.put("cardTransactions", JSONArray().apply {
            cardTxs.forEach { ct ->
                put(JSONObject().apply {
                    put("id", ct.id)
                    put("cardId", ct.cardId)
                    put("cardName", ct.cardName)
                    put("category", ct.category)
                    put("type", ct.type)
                    put("quantity", ct.quantity)
                    put("previousQty", ct.previousQty)
                    put("unitCost", ct.unitCost)
                    put("unitPrice", ct.unitPrice)
                    put("totalAmount", ct.totalAmount)
                    put("costTotal", ct.costTotal)
                    put("profit", ct.profit)
                    put("paymentMethod", ct.paymentMethod)
                    put("partyId", ct.partyId)
                    put("partyName", ct.partyName)
                    put("invoiceRef", ct.invoiceRef)
                    put("note", ct.note)
                    put("currency", ct.currency)
                    put("date", ct.date)
                })
            }
        })
        root.put("dailyEntries", JSONArray().apply {
            dailies.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("category", d.category)
                    put("amount", d.amount)
                    put("note", d.note)
                    put("date", d.date)
                })
            }
        })
        root.put("journalEntries", JSONArray().apply {
            journals.forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id)
                    put("transactionId", j.transactionId)
                    put("invoiceRef", j.invoiceRef)
                    put("debitAccount", j.debitAccount)
                    put("creditAccount", j.creditAccount)
                    put("amount", j.amount)
                    put("date", j.date)
                    put("currency", j.currency)
                    put("note", j.note)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun restoreFullJsonBackup(jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)
            if (root.optString("app") != "TajerLite") return false

            fun JSONObject.optLongOrNull(key: String): Long? =
                if (has(key) && !isNull(key)) getLong(key) else null

            fun JSONObject.optStringOrNull(key: String): String? =
                if (has(key) && !isNull(key)) getString(key) else null

            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            val customers = (0 until customersArr.length()).map { i ->
                val o = customersArr.getJSONObject(i)
                Customer(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone", ""),
                    balance = o.optDouble("balance", 0.0),
                    creditLimit = o.optDouble("creditLimit", 0.0).coerceAtLeast(0.0),
                    manualTier = o.optStringOrNull("manualTier"),
                    paymentTermDays = o.optInt("paymentTermDays", 30).coerceAtLeast(1),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val suppliersArr = root.optJSONArray("suppliers") ?: JSONArray()
            val suppliers = (0 until suppliersArr.length()).map { i ->
                val o = suppliersArr.getJSONObject(i)
                Supplier(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone", ""),
                    balance = o.optDouble("balance", 0.0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val productsArr = root.optJSONArray("products") ?: JSONArray()
            val products = (0 until productsArr.length()).map { i ->
                val o = productsArr.getJSONObject(i)
                Product(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    barcode = o.optString("barcode", ""),
                    costPrice = o.optDouble("costPrice", 0.0).coerceAtLeast(0.0),
                    price = o.optDouble("price", 0.0).coerceAtLeast(0.0),
                    quantity = o.optInt("quantity", 0).coerceAtLeast(0),
                    minQuantity = o.optInt("minQuantity", 5).coerceAtLeast(0),
                    expiryDate = o.optLongOrNull("expiryDate"),
                    weightPerUnit = o.optDouble("weightPerUnit", 0.0).coerceAtLeast(0.0),
                    wholesalePrice = o.optDouble("wholesalePrice", 0.0).coerceAtLeast(0.0),
                    specialPrice = o.optDouble("specialPrice", 0.0).coerceAtLeast(0.0),
                    carQuantity = o.optInt("carQuantity", 0).coerceAtLeast(0)
                )
            }

            val batchesArr = root.optJSONArray("inventoryBatches") ?: JSONArray()
            val batches = (0 until batchesArr.length()).map { i ->
                val o = batchesArr.getJSONObject(i)
                InventoryBatch(
                    id = o.getLong("id"),
                    productId = o.getLong("productId"),
                    productName = o.getString("productName"),
                    purchaseTxId = o.optLong("purchaseTxId", 0L),
                    invoiceRef = o.optString("invoiceRef", ""),
                    initialQty = o.optInt("initialQty", 0).coerceAtLeast(0),
                    remainingQty = o.optInt("remainingQty", 0).coerceAtLeast(0),
                    unitCost = o.optDouble("unitCost", 0.0).coerceAtLeast(0.0),
                    expiryDate = o.optLongOrNull("expiryDate"),
                    receivedDate = o.optLong("receivedDate", System.currentTimeMillis()),
                    supplierId = o.optLong("supplierId", 0L)
                )
            }

            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val txs = (0 until txArr.length()).map { i ->
                val o = txArr.getJSONObject(i)
                Transaction(
                    id = o.getLong("id"),
                    type = o.getString("type"),
                    partyId = o.optLong("partyId", 0L),
                    partyName = o.optString("partyName", ""),
                    productId = o.optLongOrNull("productId"),
                    productName = o.optStringOrNull("productName"),
                    quantity = o.optInt("quantity", 1).coerceAtLeast(0),
                    amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                    paymentMethod = o.optString("paymentMethod", "cash"),
                    date = o.optLong("date", System.currentTimeMillis()),
                    invoiceRef = o.optString("invoiceRef", ""),
                    discount = o.optDouble("discount", 0.0).coerceAtLeast(0.0),
                    taxAmount = o.optDouble("taxAmount", 0.0).coerceAtLeast(0.0),
                    note = o.optString("note", ""),
                    currency = o.optString("currency", ""),
                    unitPrice = o.optDouble("unitPrice", 0.0).coerceAtLeast(0.0),
                    costAmount = o.optDouble("costAmount", 0.0).coerceAtLeast(0.0),
                    belowCostLoss = o.optDouble("belowCostLoss", 0.0).coerceAtLeast(0.0),
                    dueDate = o.optLongOrNull("dueDate"),
                    batchAllocationsJson = o.optString("batchAllocationsJson", "")
                )
            }

            val cardsArr = root.optJSONArray("cardItems") ?: JSONArray()
            val cards = (0 until cardsArr.length()).map { i ->
                val o = cardsArr.getJSONObject(i)
                CardItem(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    category = o.optString("category", ""),
                    price = o.optDouble("price", 0.0).coerceAtLeast(0.0),
                    quantity = o.optInt("quantity", 0).coerceAtLeast(0),
                    minQuantity = o.optInt("minQuantity", 5).coerceAtLeast(0),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    costPrice = o.optDouble("costPrice", 0.0).coerceAtLeast(0.0)
                )
            }

            val cardTxsArr = root.optJSONArray("cardTransactions") ?: JSONArray()
            val cardTxs = (0 until cardTxsArr.length()).map { i ->
                val o = cardTxsArr.getJSONObject(i)
                CardTransaction(
                    id = o.getLong("id"),
                    cardId = o.getLong("cardId"),
                    cardName = o.getString("cardName"),
                    category = o.optString("category", ""),
                    type = o.getString("type"),
                    quantity = o.optInt("quantity", 0).coerceAtLeast(0),
                    previousQty = o.optInt("previousQty", 0).coerceAtLeast(0),
                    unitCost = o.optDouble("unitCost", 0.0).coerceAtLeast(0.0),
                    unitPrice = o.optDouble("unitPrice", 0.0).coerceAtLeast(0.0),
                    totalAmount = o.optDouble("totalAmount", 0.0).coerceAtLeast(0.0),
                    costTotal = o.optDouble("costTotal", 0.0).coerceAtLeast(0.0),
                    profit = o.optDouble("profit", 0.0),
                    paymentMethod = o.optString("paymentMethod", "cash"),
                    partyId = o.optLong("partyId", 0L),
                    partyName = o.optString("partyName", ""),
                    invoiceRef = o.optString("invoiceRef", ""),
                    note = o.optString("note", ""),
                    currency = o.optString("currency", ""),
                    date = o.optLong("date", System.currentTimeMillis())
                )
            }

            val dailyArr = root.optJSONArray("dailyEntries") ?: JSONArray()
            val dailies = (0 until dailyArr.length()).map { i ->
                val o = dailyArr.getJSONObject(i)
                DailyEntry(
                    id = o.getLong("id"),
                    category = o.getString("category"),
                    amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                    note = o.optString("note", ""),
                    date = o.optLong("date", System.currentTimeMillis())
                )
            }

            val journalArr = root.optJSONArray("journalEntries") ?: JSONArray()
            val journals = (0 until journalArr.length()).map { i ->
                val o = journalArr.getJSONObject(i)
                JournalEntry(
                    id = o.getLong("id"),
                    transactionId = o.optLong("transactionId", 0L),
                    invoiceRef = o.optString("invoiceRef", ""),
                    debitAccount = o.getString("debitAccount"),
                    creditAccount = o.getString("creditAccount"),
                    amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                    date = o.optLong("date", System.currentTimeMillis()),
                    currency = o.optString("currency", ""),
                    note = o.optString("note", "")
                )
            }

            db.withTransaction {
                journalEntryDao.deleteAll()
                dailyEntryDao.deleteAll()
                cardTransactionDao.deleteAll()
                cardItemDao.deleteAll()
                transactionDao.deleteAll()
                inventoryBatchDao.deleteAll()
                productDao.deleteAll()
                supplierDao.deleteAll()
                customerDao.deleteAll()

                if (customers.isNotEmpty()) customerDao.insertAll(customers)
                if (suppliers.isNotEmpty()) supplierDao.insertAll(suppliers)
                if (products.isNotEmpty()) productDao.insertAll(products)
                if (batches.isNotEmpty()) inventoryBatchDao.insertAll(batches)
                if (txs.isNotEmpty()) transactionDao.insertAll(txs)
                if (cards.isNotEmpty()) cardItemDao.insertAll(cards)
                if (cardTxs.isNotEmpty()) cardTransactionDao.insertAll(cardTxs)
                if (dailies.isNotEmpty()) dailyEntryDao.insertAll(dailies)
                if (journals.isNotEmpty()) journalEntryDao.insertAll(journals)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    companion object {
        private val invoiceRefSeq = AtomicInteger((System.currentTimeMillis() % 1000).toInt())
    }
}
