package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bmsoft.tajerlite.AccountingActionResult
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.data.AccountingAnalytics
import com.bmsoft.tajerlite.data.AppDatabase
import com.bmsoft.tajerlite.data.CardItem
import com.bmsoft.tajerlite.data.ClassificationConfig
import com.bmsoft.tajerlite.data.Customer
import com.bmsoft.tajerlite.data.CustomerTier
import com.bmsoft.tajerlite.data.DailyEntry
import com.bmsoft.tajerlite.data.InvoiceLineInput
import com.bmsoft.tajerlite.data.InvoiceSubmitResult
import com.bmsoft.tajerlite.data.JournalEntry
import com.bmsoft.tajerlite.data.Product
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.data.TajerRepository
import com.bmsoft.tajerlite.data.Transaction
import android.net.Uri
import com.bmsoft.tajerlite.utils.AppPermissionKey
import com.bmsoft.tajerlite.utils.AppPrefs
import com.bmsoft.tajerlite.utils.AppUserAccount
import com.bmsoft.tajerlite.utils.AppUserPermissions
import com.bmsoft.tajerlite.utils.BackupWorker
import com.bmsoft.tajerlite.utils.ExcelHelper
import com.bmsoft.tajerlite.utils.JwtLicenseKeyVerifyingReader
import com.bmsoft.tajerlite.utils.LicenseManager
import com.bmsoft.tajerlite.utils.LicenseVerificationResult
import com.bmsoft.tajerlite.utils.PdfHelper
import com.bmsoft.tajerlite.utils.SecurityManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.File
import java.math.BigDecimal
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: TajerRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TajerRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("تاجر لايت", appName)
    }

    @Test
    fun `multi item credit invoice with discount tax and partial payment updates stock and balance`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "محمد", phone = "770000000", balance = 0.0))
        val p1Id = repo.insertProduct(Product(name = "أرز", costPrice = 80.0, price = 100.0, quantity = 10))
        val p2Id = repo.insertProduct(Product(name = "سكر", costPrice = 40.0, price = 50.0, quantity = 20))

        val p1 = db.productDao().getProductById(p1Id)!!
        val p2 = db.productDao().getProductById(p2Id)!!

        val result = repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "محمد",
            lines = listOf(
                InvoiceLineInput(p1, quantity = 2, unitPrice = 100.0),
                InvoiceLineInput(p2, quantity = 4, unitPrice = 50.0)
            ),
            discount = 40.0,
            taxPercent = 10.0,
            paymentMethod = "credit",
            paidNow = 96.0,
            paidNowChannel = "jaib",
            date = System.currentTimeMillis(),
            note = "فاتورة تجربة"
        )

        assertEquals(396.0, result.netTotal, 0.01)
        assertEquals(96.0, result.paidNow, 0.01)

        val updatedCustomer = db.customerDao().getCustomerById(custId)!!
        assertEquals(300.0, updatedCustomer.balance, 0.01)
        assertEquals(8, db.productDao().getProductById(p1Id)!!.quantity)
        assertEquals(16, db.productDao().getProductById(p2Id)!!.quantity)

        val allTx = repo.allTransactions.first()
        assertEquals(3, allTx.size)
    }

    @Test
    fun `sale return restores stock and reduces credit customer balance`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "علي", balance = 500.0))
        val prodId = repo.insertProduct(Product(name = "زيت", costPrice = 40.0, price = 50.0, quantity = 5))
        val prod = db.productDao().getProductById(prodId)!!

        repo.processMultiItemInvoice(
            type = "sale_return",
            partyId = custId,
            partyName = "علي",
            lines = listOf(InvoiceLineInput(prod, quantity = 2, unitPrice = 50.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = System.currentTimeMillis(),
            note = "مرتجع"
        )

        assertEquals(400.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(7, db.productDao().getProductById(prodId)!!.quantity)
    }

    @Test
    fun `standalone and party receipt vouchers preserve currency and update balance`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "سالم", balance = 500.0))

        repo.processTransaction(
            Transaction(
                type = "payment",
                partyId = custId,
                partyName = "سالم",
                amount = 200.0,
                paymentMethod = "jaib",
                invoiceRef = "RV-001",
                note = "دفعة من الحساب",
                currency = "ريال سعودي"
            )
        )
        repo.processTransaction(
            Transaction(
                type = "supplier_payment",
                partyId = 0L,
                partyName = "إيجار المحل",
                amount = 150.0,
                paymentMethod = "cash",
                invoiceRef = "PV-001",
                note = "إيجار شهر يناير",
                currency = "دولار أمريكي"
            )
        )

        assertEquals(300.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        val allTx = repo.allTransactions.first()
        assertEquals(2, allTx.size)
        assertEquals("دولار أمريكي", allTx.first { it.invoiceRef == "PV-001" }.currency)
        assertEquals("ريال سعودي", allTx.first { it.invoiceRef == "RV-001" }.currency)
    }

    @Test
    fun `double entry journal entries balance and customer overpayment yields negative credit balance`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "أحمد", balance = 100.0, creditLimit = 500.0))

        repo.processTransaction(
            Transaction(
                type = "payment",
                partyId = custId,
                partyName = "أحمد",
                amount = 250.0,
                paymentMethod = "cash",
                invoiceRef = "RV-OVER"
            )
        )
        assertEquals(-150.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)

        repo.processTransaction(
            Transaction(
                type = "customer_disbursement",
                partyId = custId,
                partyName = "أحمد",
                amount = 50.0,
                paymentMethod = "cash",
                invoiceRef = "PV-CUST"
            )
        )
        assertEquals(-100.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)

        val journals = repo.allJournalEntries.first()
        assertEquals(2, journals.size)
        assertEquals("الصندوق النقدي", journals.first { it.invoiceRef == "RV-OVER" }.debitAccount)
        assertEquals("ذمم العملاء - أحمد", journals.first { it.invoiceRef == "RV-OVER" }.creditAccount)
        assertEquals("ذمم العملاء - أحمد", journals.first { it.invoiceRef == "PV-CUST" }.debitAccount)
        assertEquals("الصندوق النقدي", journals.first { it.invoiceRef == "PV-CUST" }.creditAccount)
    }

    @Test
    fun `reverseAndDeleteTransaction restores stock, customer balance, and clears journal entries`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "خالد", balance = 0.0, creditLimit = 1000.0))
        val prodId = repo.insertProduct(Product(name = "دقيق", costPrice = 60.0, price = 90.0, quantity = 10))
        val prod = db.productDao().getProductById(prodId)!!

        repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "خالد",
            lines = listOf(InvoiceLineInput(prod, quantity = 3, unitPrice = 90.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 70.0,
            paidNowChannel = "cash",
            date = System.currentTimeMillis(),
            note = "بيع آجل مع دفعة"
        )

        assertEquals(200.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(7, db.productDao().getProductById(prodId)!!.quantity)
        assertEquals(3, repo.allJournalEntries.first().size)

        val savedTx = repo.allTransactions.first().first()
        repo.reverseAndDeleteTransaction(savedTx)

        assertEquals(0.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(10, db.productDao().getProductById(prodId)!!.quantity)
        assertEquals(0, repo.allTransactions.first().size)
        assertEquals(0, repo.allJournalEntries.first().size)
    }

    @Test
    fun `daily entries create and delete balanced journal entries`() = runBlocking {
        val inId = repo.insertDailyEntry(
            com.bmsoft.tajerlite.data.DailyEntry(
                category = "cash_in",
                amount = 1200.0,
                note = "مبيعات نقدية يومية"
            )
        )
        val outId = repo.insertDailyEntry(
            com.bmsoft.tajerlite.data.DailyEntry(
                category = "expense_out",
                amount = 300.0,
                note = "فاتورة كهرباء"
            )
        )

        val journals = repo.allJournalEntries.first()
        assertEquals(2, journals.size)
        val inJournal = journals.first { it.invoiceRef == "DAILY-$inId" }
        val outJournal = journals.first { it.invoiceRef == "DAILY-$outId" }
        assertEquals("الصندوق النقدي", inJournal.debitAccount)
        assertEquals("إيرادات يومية يدوية", inJournal.creditAccount)
        assertEquals(1200.0, inJournal.amount, 0.01)
        assertEquals("مصروفات تشغيلية", outJournal.debitAccount)
        assertEquals("الصندوق النقدي", outJournal.creditAccount)
        assertEquals(300.0, outJournal.amount, 0.01)

        val savedEntries = repo.allDailyEntries.first()
        repo.deleteDailyEntry(savedEntries.first { it.id == inId })
        val remainingJournals = repo.allJournalEntries.first()
        assertEquals(1, remainingJournals.size)
        assertEquals("DAILY-$outId", remainingJournals.first().invoiceRef)
    }

    @Test
    fun `stocktaking adjustment records balanced journal entry and reverses cleanly`() = runBlocking {
        val prodId = repo.insertProduct(Product(name = "شاي", costPrice = 25.0, price = 35.0, quantity = 10))

        repo.processTransaction(
            Transaction(
                type = "adjustment",
                partyId = 0L,
                partyName = "جرد المخزن",
                productId = prodId,
                productName = "شاي",
                quantity = 7,
                amount = 0.0,
                invoiceRef = "ADJ-001",
                note = "جرد دوري"
            )
        )

        assertEquals(7, db.productDao().getProductById(prodId)!!.quantity)
        val journals = repo.allJournalEntries.first()
        assertEquals(1, journals.size)
        assertEquals("تسوية جرد (عجز مخزون)", journals.first().debitAccount)
        assertEquals("المخزون", journals.first().creditAccount)
        assertEquals(75.0, journals.first().amount, 0.01)

        val adjTx = repo.allTransactions.first().first()
        repo.reverseAndDeleteTransaction(adjTx)

        assertEquals(10, db.productDao().getProductById(prodId)!!.quantity)
        assertEquals(0, repo.allTransactions.first().size)
        assertEquals(0, repo.allJournalEntries.first().size)
    }

    @Test
    fun `backdated invoices on identical timestamp have distinct invoiceRefs and delete independently`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "عمر", balance = 0.0, creditLimit = 5000.0))
        val prodId = repo.insertProduct(Product(name = "بن", costPrice = 50.0, price = 80.0, quantity = 20))
        val prod = db.productDao().getProductById(prodId)!!
        val exactSameMidnight = 1767225600000L

        val res1 = repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "عمر",
            lines = listOf(InvoiceLineInput(prod, quantity = 2, unitPrice = 80.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = exactSameMidnight,
            note = "فاتورة 1"
        )
        val res2 = repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "عمر",
            lines = listOf(InvoiceLineInput(prod, quantity = 3, unitPrice = 80.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = exactSameMidnight,
            note = "فاتورة 2"
        )

        assertNotEquals(res1.invoiceRef, res2.invoiceRef)
        assertEquals(400.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(15, db.productDao().getProductById(prodId)!!.quantity)

        val tx1 = repo.allTransactions.first().first { it.invoiceRef == res1.invoiceRef }
        repo.reverseAndDeleteTransaction(tx1)

        assertEquals(240.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(17, db.productDao().getProductById(prodId)!!.quantity)
        assertEquals(1, repo.allTransactions.first().size)
        assertEquals(res2.invoiceRef, repo.allTransactions.first().first().invoiceRef)
    }

    @Test
    fun `FEFO and FIFO batch consumption calculates exact COGS and reverses cleanly`() = runBlocking {
        val now = 1_767_225_600_000L
        val prodId = repo.insertProduct(Product(name = "حليب", costPrice = 10.0, price = 15.0, quantity = 0))
        val prod = db.productDao().getProductById(prodId)!!

        // Purchase Batch 1: cost 10, expires later (+60 days)
        repo.processMultiItemInvoice(
            type = "purchase",
            partyId = 0L,
            partyName = "مورد 1",
            lines = listOf(InvoiceLineInput(prod, quantity = 5, unitPrice = 10.0, newExpiryDate = now + 60 * 86_400_000L)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "cash",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = now,
            note = "دفعة 1",
            valuationMethod = "FEFO"
        )

        // Purchase Batch 2: cost 20, expires earlier (+10 days)
        repo.processMultiItemInvoice(
            type = "purchase",
            partyId = 0L,
            partyName = "مورد 2",
            lines = listOf(InvoiceLineInput(db.productDao().getProductById(prodId)!!, quantity = 5, unitPrice = 20.0, newExpiryDate = now + 10 * 86_400_000L)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "cash",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = now + 1000L,
            note = "دفعة 2",
            valuationMethod = "FEFO"
        )

        // Sell 6 units under FEFO -> should take 5 @ 20 (100) + 1 @ 10 (10) = 110 COGS
        val saleRes = repo.processMultiItemInvoice(
            type = "sale",
            partyId = 0L,
            partyName = "زبون نقدي",
            lines = listOf(InvoiceLineInput(db.productDao().getProductById(prodId)!!, quantity = 6, unitPrice = 25.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "cash",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = now + 2000L,
            note = "بيع FEFO",
            valuationMethod = "FEFO"
        )

        val saleTx = repo.getTransactionsByInvoiceRef(saleRes.invoiceRef).first()
        assertEquals(110.0, saleTx.costAmount, 0.01)
        assertEquals(4, db.productDao().getProductById(prodId)!!.quantity)

        // Reverse sale -> batch remaining quantities restored back to 5 + 5 = 10
        repo.reverseAndDeleteTransaction(saleTx)
        assertEquals(10, db.productDao().getProductById(prodId)!!.quantity)
        val batchesAfter = repo.allBatches.first().filter { it.productId == prodId }
        assertEquals(10, batchesAfter.sumOf { it.remainingQty })
    }

    @Test
    fun `below cost sale records independent loss and balanced journal entries`() = runBlocking {
        val prodId = repo.insertProduct(Product(name = "كمبيوتر", costPrice = 100.0, price = 130.0, quantity = 5))
        val prod = db.productDao().getProductById(prodId)!!

        // Sell 2 units at 70 (revenue = 140, COGS = 200, belowCostLoss = 60)
        val saleRes = repo.processMultiItemInvoice(
            type = "sale",
            partyId = 0L,
            partyName = "عميل نقدي مباشر",
            lines = listOf(InvoiceLineInput(prod, quantity = 2, unitPrice = 70.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "cash",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = System.currentTimeMillis(),
            note = "تصفية",
            valuationMethod = "FIFO"
        )

        assertEquals(60.0, saleRes.belowCostLossTotal, 0.01)
        val saleTx = repo.getTransactionsByInvoiceRef(saleRes.invoiceRef).first()
        assertEquals(60.0, saleTx.belowCostLoss, 0.01)
        assertEquals(200.0, saleTx.costAmount, 0.01)

        val journals = repo.allJournalEntries.first()
        val trial = AccountingAnalytics.computeTrialBalance(journals)
        assertTrue(trial.isBalanced)
        assertEquals(340.0, trial.totalDebits, 0.01) // 140 Cash + 140 COGS + 60 BelowCostLoss
        assertEquals(340.0, trial.totalCredits, 0.01) // 140 Sales Revenue + 200 Inventory
    }

    @Test
    fun `deferred invoice edit replaces lines without duplication and preserves balanced trial balance`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "ياسر", balance = 0.0, creditLimit = 5000.0))
        val prodId = repo.insertProduct(Product(name = "عسل", costPrice = 40.0, price = 60.0, quantity = 10))
        val prod = db.productDao().getProductById(prodId)!!

        val first = repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "ياسر",
            lines = listOf(InvoiceLineInput(prod, quantity = 2, unitPrice = 60.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 20.0,
            paidNowChannel = "cash",
            date = System.currentTimeMillis(),
            note = "قبل التعديل"
        )
        assertEquals(100.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(8, db.productDao().getProductById(prodId)!!.quantity)

        // Edit same invoiceRef to 5 units @ 60 = 300, paid 50 -> balance 250, qty 5
        repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "ياسر",
            lines = listOf(InvoiceLineInput(db.productDao().getProductById(prodId)!!, quantity = 5, unitPrice = 60.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 50.0,
            paidNowChannel = "cash",
            date = first.date,
            note = "بعد التعديل",
            overrideInvoiceRef = first.invoiceRef
        )

        assertEquals(250.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(5, db.productDao().getProductById(prodId)!!.quantity)
        assertEquals(2, repo.getTransactionsByInvoiceRef(first.invoiceRef).size) // 1 sale line + 1 payment
        val trial = AccountingAnalytics.computeTrialBalance(repo.allJournalEntries.first())
        assertTrue(trial.isBalanced)
    }

    @Test
    fun `json backup and restore round trip preserves batches journals and balances`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "ناصر", balance = 0.0))
        val prodId = repo.insertProduct(Product(name = "تمر", costPrice = 15.0, price = 25.0, quantity = 10))
        val prod = db.productDao().getProductById(prodId)!!

        repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "ناصر",
            lines = listOf(InvoiceLineInput(prod, quantity = 4, unitPrice = 25.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "credit",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = System.currentTimeMillis(),
            note = "نسخة"
        )

        val json = repo.exportFullJsonBackup()
        db.clearAllTables()
        assertEquals(0, repo.allCustomers.first().size)

        val ok = repo.restoreFullJsonBackup(json)
        assertTrue(ok)
        assertEquals(1, repo.allCustomers.first().size)
        assertEquals(100.0, repo.allCustomers.first().first().balance, 0.01)
        assertEquals(6, repo.allProducts.first().first().quantity)
        assertEquals(2, repo.allJournalEntries.first().size)
    }

    @Test
    fun `customer assessment detects due soon 2 days and golden vs delayed tiers`() {
        val day = 86_400_000L
        val now = 1_767_500_000_000L
        val goldenCustomer = Customer(id = 1L, name = "ذهبي", balance = 100.0, paymentTermDays = 10, createdAt = now - 20 * day)
        val txSoon = Transaction(
            id = 1L,
            type = "sale",
            partyId = 1L,
            partyName = "ذهبي",
            amount = 6000.0,
            paymentMethod = "credit",
            date = now - 8 * day,
            dueDate = now + 2 * day
        )
        val payMost = Transaction(
            id = 2L,
            type = "payment",
            partyId = 1L,
            partyName = "ذهبي",
            amount = 5900.0,
            paymentMethod = "cash",
            date = now - 3 * day
        )

        val assessment = AccountingAnalytics.assessCustomer(
            customer = goldenCustomer,
            allTransactions = listOf(txSoon, payMost),
            config = ClassificationConfig(goldenMinPurchases = 5000.0, overdueGraceDays = 7),
            nowMillis = now
        )

        assertTrue(assessment.isDueSoon)
        assertEquals(CustomerTier.GOLDEN, assessment.tier)
        assertEquals(5, assessment.stars)
    }

    @Test
    fun `multi item invoice stores per-line discount and tax totals accurately for edit restore`() = runBlocking {
        val custId = repo.insertCustomer(Customer(name = "فهد", balance = 0.0, creditLimit = 5000.0))
        val p1Id = repo.insertProduct(Product(name = "قهوة", costPrice = 40.0, price = 100.0, quantity = 10))
        val p2Id = repo.insertProduct(Product(name = "هيل", costPrice = 80.0, price = 200.0, quantity = 10))
        val p1 = db.productDao().getProductById(p1Id)!!
        val p2 = db.productDao().getProductById(p2Id)!!

        // Gross: (1*100) + (1*200) = 300; discount = 30 -> netAfterDiscount = 270; tax 10% = 27 -> netTotal = 297; paidNow = 97
        val result = repo.processMultiItemInvoice(
            type = "sale",
            partyId = custId,
            partyName = "فهد",
            lines = listOf(
                InvoiceLineInput(p1, quantity = 1, unitPrice = 100.0),
                InvoiceLineInput(p2, quantity = 1, unitPrice = 200.0)
            ),
            discount = 30.0,
            taxPercent = 10.0,
            paymentMethod = "credit",
            paidNow = 97.0,
            paidNowChannel = "jaib",
            date = System.currentTimeMillis(),
            note = "فاتورة بضريبة وخصم"
        )

        val rows = repo.getTransactionsByInvoiceRef(result.invoiceRef)
        val itemLines = rows.filter { it.type == "sale" }
        val advanceLine = rows.firstOrNull { it.type == "payment" }

        assertEquals(2, itemLines.size)
        assertEquals(30.0, itemLines.sumOf { it.discount }, 0.01)
        assertEquals(27.0, itemLines.sumOf { it.taxAmount }, 0.01)
        assertEquals(297.0, itemLines.sumOf { it.amount }, 0.01)
        assertEquals(97.0, advanceLine?.amount ?: 0.0, 0.01)
        assertEquals("jaib", advanceLine?.paymentMethod)
        assertEquals(200.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)

        val trial = AccountingAnalytics.computeTrialBalance(repo.allJournalEntries.first())
        assertTrue(trial.isBalanced)
    }

    @Test
    fun `syncProductExpiryFromBatches clears stale expiry when expiring batch is fully sold`() = runBlocking {
        val now = 1_767_225_600_000L
        val prodId = repo.insertProduct(Product(name = "عصير", costPrice = 5.0, price = 10.0, quantity = 0))
        val prod = db.productDao().getProductById(prodId)!!
        val expDate = now + 15 * 86_400_000L

        repo.processMultiItemInvoice(
            type = "purchase",
            partyId = 0L,
            partyName = "مورد عصير",
            lines = listOf(InvoiceLineInput(prod, quantity = 3, unitPrice = 5.0, newExpiryDate = expDate)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "cash",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = now,
            note = "توريد",
            valuationMethod = "FEFO"
        )
        assertEquals(expDate, db.productDao().getProductById(prodId)!!.expiryDate)

        // Consume all 3 units
        repo.processMultiItemInvoice(
            type = "sale",
            partyId = 0L,
            partyName = "زبون",
            lines = listOf(InvoiceLineInput(db.productDao().getProductById(prodId)!!, quantity = 3, unitPrice = 10.0)),
            discount = 0.0,
            taxPercent = 0.0,
            paymentMethod = "cash",
            paidNow = 0.0,
            paidNowChannel = "cash",
            date = now + 1000L,
            note = "نفاد الدفعة",
            valuationMethod = "FEFO"
        )

        assertEquals(0, db.productDao().getProductById(prodId)!!.quantity)
        assertNull(db.productDao().getProductById(prodId)!!.expiryDate)
    }

    @Test
    fun `blocked customer tier and transfer_in daily entry maintain balanced GL`() = runBlocking {
        val day = 86_400_000L
        val now = 1_767_500_000_000L
        val blockedCust = Customer(
            id = 10L,
            name = "متجاوز",
            balance = 2500.0,
            creditLimit = 1000.0,
            paymentTermDays = 7,
            createdAt = now - 30 * day
        )
        val oldCreditSale = Transaction(
            id = 99L,
            type = "sale",
            partyId = 10L,
            partyName = "متجاوز",
            amount = 2500.0,
            paymentMethod = "credit",
            date = now - 25 * day,
            dueDate = now - 18 * day
        )
        val assessment = AccountingAnalytics.assessCustomer(
            customer = blockedCust,
            allTransactions = listOf(oldCreditSale),
            config = ClassificationConfig(overdueGraceDays = 7),
            nowMillis = now
        )
        assertTrue(assessment.isOverdue)
        assertEquals(CustomerTier.BLOCKED, assessment.tier)

        val transferId = repo.insertDailyEntry(
            DailyEntry(
                category = "transfer_in",
                amount = 850.0,
                note = "حوالة بنكية مسائية"
            )
        )
        val journals = repo.allJournalEntries.first()
        val je = journals.first { it.invoiceRef == "DAILY-$transferId" }
        assertEquals("الحوالات والبنك", je.debitAccount)
        assertEquals("إيرادات يومية يدوية", je.creditAccount)
        assertEquals(850.0, je.amount, 0.01)

        val trial = AccountingAnalytics.computeTrialBalance(journals)
        assertTrue(trial.isBalanced)
    }

    @Test
    fun `backup AES-GCM encryption roundtrip preserves Arabic JSON and rejects malformed data`() {
        val sampleJson = """{"store":"تاجر لايت","balance":1250.5,"items":["أرز","سكر"]}"""
        val encrypted = BackupWorker.encryptString(sampleJson)
        assertTrue(encrypted.startsWith("TAJER_ENC_V1:"))
        assertEquals(sampleJson, BackupWorker.decryptString(encrypted))
        assertNull(BackupWorker.decryptString("INVALID_PAYLOAD"))
        assertNull(BackupWorker.decryptString("TAJER_ENC_V1:not_base64!@#"))
    }

    @Test
    fun `drive token auth service builder and SAF URI JSON backup write work cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppPrefs.setConnectedDriveEmail(context, "bader2015nasser@gmail.com")
        assertEquals("bader2015nasser@gmail.com", BackupWorker.getConnectedDriveEmail(context))

        BackupWorker.cacheDriveAccessToken("ya29.test_access_token")
        assertTrue(BackupWorker.hasDrivePermission(context))
        assertNotNull(BackupWorker.buildDriveService(context))

        val outFile = File(context.cacheDir, "saf_drive_backup_test.json")
        if (outFile.exists()) outFile.delete()
        val ok = BackupWorker.writeJsonBackupToUri(context, android.net.Uri.fromFile(outFile))
        assertTrue(ok)
        assertTrue(outFile.exists())
        val content = outFile.readText(Charsets.UTF_8)
        assertTrue(content.contains("customers"))
        outFile.delete()

        BackupWorker.cacheDriveAccessToken(null)
        AppPrefs.setConnectedDriveEmail(context, null)
        assertFalse(BackupWorker.hasDrivePermission(context))
        assertNull(BackupWorker.getConnectedDriveEmail(context))
    }

    @Test
    fun `password hashing uses random per-password salt and rejects invalid credentials`() {
        val hash1 = SecurityManager.hashPassword("Secret#2026")
        val hash2 = SecurityManager.hashPassword("Secret#2026")
        assertTrue(hash1.startsWith("PBKDF2_V1:"))
        assertNotEquals(hash1, hash2)
        assertTrue(SecurityManager.verifyPassword("Secret#2026", hash1))
        assertTrue(SecurityManager.verifyPassword("Secret#2026", hash2))
        assertFalse(SecurityManager.verifyPassword("WrongPass", hash1))
        assertFalse(SecurityManager.verifyPassword("", hash1))
        assertFalse(SecurityManager.verifyPassword("Secret#2026", null))
    }

    @Test
    fun `multi-user persistence supports Admin and multiple limited users with granular permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SecurityManager.updateAdminProfile(
            context = context,
            name = "بدر المدير",
            newPassword = "AdminPass!99",
            biometricAllowed = true
        )
        val cashier = AppUserAccount(
            id = "cashier_1",
            name = "كاشير الصباح",
            isAdmin = false,
            passwordHash = SecurityManager.hashPassword("1234"),
            biometricAllowed = false,
            permissions = AppUserPermissions(
                sales = true,
                purchases = false,
                inventory = true,
                customers = true,
                vouchersAndCash = false,
                reports = false,
                backup = false,
                canDelete = false
            )
        )
        val storekeeper = AppUserAccount(
            id = "store_2",
            name = "أمين المخزن",
            isAdmin = false,
            passwordHash = null,
            biometricAllowed = false,
            permissions = AppUserPermissions(
                sales = false,
                purchases = true,
                inventory = true,
                customers = false,
                vouchersAndCash = false,
                reports = true,
                backup = false,
                canDelete = false
            )
        )
        SecurityManager.saveStaffUsers(context, listOf(cashier, storekeeper))

        val admin = SecurityManager.getAdminAccount(context)
        assertTrue(admin.isAdmin)
        assertTrue(admin.hasPassword)
        assertTrue(admin.grants(AppPermissionKey.ADMIN_SETTINGS))
        assertTrue(admin.grants(AppPermissionKey.CAN_DELETE))

        val loadedStaff = SecurityManager.getStaffUsers(context)
        assertEquals(2, loadedStaff.size)
        val loadedCashier = loadedStaff.first { it.id == "cashier_1" }
        assertTrue(loadedCashier.hasPassword)
        assertTrue(loadedCashier.grants(AppPermissionKey.SALES))
        assertFalse(loadedCashier.grants(AppPermissionKey.PURCHASES))
        assertFalse(loadedCashier.grants(AppPermissionKey.CAN_DELETE))
        assertFalse(loadedCashier.grants(AppPermissionKey.ADMIN_SETTINGS))

        val loadedKeeper = loadedStaff.first { it.id == "store_2" }
        assertFalse(loadedKeeper.hasPassword)
        assertTrue(loadedKeeper.grants(AppPermissionKey.PURCHASES))
        assertTrue(loadedKeeper.grants(AppPermissionKey.REPORTS))
        assertFalse(loadedKeeper.grants(AppPermissionKey.SALES))
    }

    @Test
    fun `MainViewModel enforces lock cooldown, switches accounts safely, and guards delete actions`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SecurityManager.setAppLockEnabled(app, true)
        SecurityManager.updateAdminProfile(app, name = "المدير", newPassword = "9988")
        val cashier = AppUserAccount(
            id = "cashier_test",
            name = "كاشير",
            isAdmin = false,
            passwordHash = null,
            permissions = AppUserPermissions(sales = true, canDelete = false)
        )
        SecurityManager.saveStaffUsers(app, listOf(cashier))

        val vm = MainViewModel(app)
        assertTrue(vm.isAppLocked.value)

        // Failed Admin password attempts trigger 15s cooldown after 5 tries
        repeat(5) {
            assertFalse(vm.unlockAccountWithPassword(AppUserAccount.ADMIN_ID, "0000"))
        }
        assertEquals(5, vm.failedUnlockAttempts.value)
        assertTrue(vm.unlockCooldownUntilMillis.value > System.currentTimeMillis())

        // Reset cooldown for test by simulating fresh VM or checking passwordless limited user switch
        SecurityManager.setAppLockEnabled(app, false)
        val vm2 = MainViewModel(app)
        assertTrue(vm2.unlockAccountWithPassword("cashier_test", ""))
        assertFalse(vm2.isAppLocked.value)
        assertEquals("cashier_test", vm2.activeUser.value.id)
        assertFalse(vm2.hasPermission(AppPermissionKey.CAN_DELETE))
        assertFalse(vm2.hasPermission(AppPermissionKey.ADMIN_SETTINGS))

        // Switching to password-locked Admin re-locks the app and pre-selects Admin
        vm2.switchToAccount(AppUserAccount.ADMIN_ID)
        assertTrue(vm2.isAppLocked.value)
        assertEquals(AppUserAccount.ADMIN_ID, vm2.pendingLockAccountId.value)
        assertEquals("cashier_test", vm2.activeUser.value.id)

        // Unlocking Admin restores full privileges
        assertTrue(vm2.unlockAccountWithPassword(AppUserAccount.ADMIN_ID, "9988"))
        assertFalse(vm2.isAppLocked.value)
        assertTrue(vm2.activeUser.value.isAdmin)
        assertTrue(vm2.hasPermission(AppPermissionKey.CAN_DELETE))
        assertTrue(vm2.hasPermission(AppPermissionKey.ADMIN_SETTINGS))
    }

    @Test
    fun `cards vault WAC purchase, sale profit and below-cost loss, stocktake, and lossless reversal balance GL`() = runBlocking {
        val supId = repo.insertSupplier(Supplier(name = "شركة الاتصالات", balance = 0.0))
        val custId = repo.insertCustomer(Customer(name = "نقطة بيع الأمل", balance = 0.0, creditLimit = 20000.0))
        val cardId = repo.insertCard(
            CardItem(
                name = "كرت 1000 يمن موبايل",
                category = "يمن موبايل",
                costPrice = 900.0,
                price = 1000.0,
                quantity = 10
            )
        )

        // Purchase 10 @ 950 credit -> qty = 20, WAC = (9000 + 9500) / 20 = 925.0, sup balance = 9500
        val purTx = repo.processCardOperation(
            type = "purchase",
            cardId = cardId,
            quantity = 10,
            unitAmount = 950.0,
            paymentMethod = "credit",
            partyId = supId,
            partyName = "شركة الاتصالات",
            currency = "YER"
        )!!
        assertEquals(20, db.cardItemDao().getCardById(cardId)!!.quantity)
        assertEquals(925.0, db.cardItemDao().getCardById(cardId)!!.costPrice, 0.01)
        assertEquals(9500.0, db.supplierDao().getSupplierById(supId)!!.balance, 0.01)
        assertEquals(9500.0, purTx.totalAmount, 0.01)

        // Credit sale 5 @ 1000 -> total 5000, COGS 4625, profit 375, qty = 15, cust balance = 5000
        val saleTx = repo.processCardOperation(
            type = "sale",
            cardId = cardId,
            quantity = 5,
            unitAmount = 1000.0,
            paymentMethod = "credit",
            partyId = custId,
            partyName = "نقطة بيع الأمل",
            currency = "YER"
        )!!
        assertEquals(15, db.cardItemDao().getCardById(cardId)!!.quantity)
        assertEquals(5000.0, saleTx.totalAmount, 0.01)
        assertEquals(4625.0, saleTx.costTotal, 0.01)
        assertEquals(375.0, saleTx.profit, 0.01)
        assertEquals(5000.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)

        // Below-cost cash sale 2 @ 800 -> total 1600, COGS 1850, loss 250, qty = 13
        val lossSaleTx = repo.processCardOperation(
            type = "sale",
            cardId = cardId,
            quantity = 2,
            unitAmount = 800.0,
            paymentMethod = "cash",
            currency = "YER"
        )!!
        assertEquals(-250.0, lossSaleTx.profit, 0.01)
        assertEquals(13, db.cardItemDao().getCardById(cardId)!!.quantity)

        // Physical stocktake down to 10 (shortage 3 * 925 = 2775)
        val adjTx = repo.processCardOperation(
            type = "adjustment",
            cardId = cardId,
            quantity = 10,
            currency = "YER",
            note = "جرد يومي"
        )!!
        assertEquals(13, adjTx.previousQty)
        assertEquals(10, adjTx.quantity)
        assertEquals(2775.0, adjTx.totalAmount, 0.01)
        assertEquals(10, db.cardItemDao().getCardById(cardId)!!.quantity)

        // Trial Balance across all card operations must be 100% balanced
        val journals = repo.allJournalEntries.first()
        assertTrue(journals.any { it.debitAccount == "خسائر بيع كروت بأقل من التكلفة" && kotlin.math.abs(it.amount - 250.0) < 0.01 })
        assertTrue(AccountingAnalytics.computeTrialBalance(journals).isBalanced)

        // Lossless reversal of stocktake restores exact 13 pcs
        repo.reverseAndDeleteCardTransaction(adjTx)
        assertEquals(13, db.cardItemDao().getCardById(cardId)!!.quantity)

        // Lossless reversal of credit sale restores 18 pcs & customer balance 0
        repo.reverseAndDeleteCardTransaction(saleTx)
        assertEquals(18, db.cardItemDao().getCardById(cardId)!!.quantity)
        assertEquals(0.0, db.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertTrue(AccountingAnalytics.computeTrialBalance(repo.allJournalEntries.first()).isBalanced)
    }

    @Test
    fun `json backup v7 preserves card costPrice and cardTransactions and imports legacy v6 cleanly`() = runBlocking {
        val cardId = repo.insertCard(
            CardItem(
                name = "باقة نت 500",
                category = "سبأفون",
                costPrice = 440.0,
                price = 500.0,
                quantity = 20
            )
        )
        repo.processCardOperation(
            type = "sale",
            cardId = cardId,
            quantity = 4,
            unitAmount = 500.0,
            paymentMethod = "cash",
            currency = "YER"
        )

        val jsonV8 = repo.exportFullJsonBackup()
        assertTrue(jsonV8.contains("\"schemaVersion\": 8"))
        assertTrue(jsonV8.contains("\"cardTransactions\""))
        assertTrue(jsonV8.contains("\"costPrice\": 440"))

        db.clearAllTables()
        assertEquals(0, repo.allCards.first().size)
        assertEquals(0, repo.allCardTransactions.first().size)

        assertTrue(repo.restoreFullJsonBackup(jsonV8))
        val restoredCard = repo.allCards.first().single()
        assertEquals(16, restoredCard.quantity)
        assertEquals(440.0, restoredCard.costPrice, 0.01)
        assertEquals(1, repo.allCardTransactions.first().size)

        // Legacy v6 payload without cardTransactions / costPrice
        val legacyV6Json = """
            {
              "app": "TajerLite",
              "schemaVersion": 6,
              "customers": [],
              "suppliers": [],
              "products": [],
              "inventoryBatches": [],
              "transactions": [],
              "cardItems": [
                {"id": 9, "name": "كرت قديم", "category": "MTN", "price": 250.0, "quantity": 7, "minQuantity": 2, "updatedAt": 1700000000000}
              ],
              "dailyEntries": [],
              "journalEntries": []
            }
        """.trimIndent()
        assertTrue(repo.restoreFullJsonBackup(legacyV6Json))
        val v6Card = repo.allCards.first().single()
        assertEquals("كرت قديم", v6Card.name)
        assertEquals(0.0, v6Card.costPrice, 0.01)
        assertEquals(0, repo.allCardTransactions.first().size)
    }

    @Test
    fun `MainViewModel lets admin clear limited user password while keeping account and permissions`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SecurityManager.setAppLockEnabled(app, false)
        SecurityManager.updateAdminProfile(app, name = "المدير العام", newPassword = "MasterPass!1")
        val limitedUser = AppUserAccount(
            id = "staff_clear",
            name = "بائع المساء",
            isAdmin = false,
            passwordHash = null,
            permissions = AppUserPermissions(
                sales = true,
                inventory = true,
                purchases = false,
                customers = true,
                vouchersAndCash = false,
                reports = false,
                backup = false,
                canDelete = false
            )
        )
        val vm = MainViewModel(app)
        vm.upsertStaffUser(limitedUser, newPassword = "StaffSecret99")

        val savedLocked = vm.staffUsers.value.first { it.id == "staff_clear" }
        assertTrue(savedLocked.hasPassword)
        assertTrue(savedLocked.grants(AppPermissionKey.SALES))
        assertFalse(savedLocked.grants(AppPermissionKey.CAN_DELETE))

        // Admin deletes staff user's password
        vm.upsertStaffUser(savedLocked, clearPassword = true)
        val cleared = vm.staffUsers.value.first { it.id == "staff_clear" }
        assertFalse(cleared.hasPassword)
        assertEquals("بائع المساء", cleared.name)
        assertTrue(cleared.grants(AppPermissionKey.SALES))
        assertTrue(cleared.grants(AppPermissionKey.INVENTORY))
        assertFalse(cleared.grants(AppPermissionKey.CAN_DELETE))
        assertFalse(cleared.grants(AppPermissionKey.ADMIN_SETTINGS))

        // Passwordless account can be selected safely with empty password
        assertTrue(vm.unlockAccountWithPassword("staff_clear", ""))
        assertEquals("staff_clear", vm.activeUser.value.id)
        assertFalse(vm.hasPermission(AppPermissionKey.CAN_DELETE))
    }

    @Test
    fun `bilingual themed PDF helpers resolve 6 themes and build Arabic and English report tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val card = CardItem(id = 1L, name = "فئة 500", category = "يمن موبايل", costPrice = 450.0, price = 500.0, quantity = 12)
        val cardTx = com.bmsoft.tajerlite.data.CardTransaction(
            id = 1L,
            cardId = 1L,
            cardName = "فئة 500",
            category = "يمن موبايل",
            type = "sale",
            quantity = 4,
            previousQty = 16,
            unitCost = 450.0,
            unitPrice = 500.0,
            totalAmount = 2000.0,
            costTotal = 1800.0,
            profit = 200.0,
            paymentMethod = "cash",
            partyName = "عميل نقدي",
            invoiceRef = "CSAL-TEST-001",
            currency = "YER"
        )
        val journal = listOf(
            JournalEntry(id = 1L, invoiceRef = "INV-TEST-001", debitAccount = "ذمم العملاء - شركة النور", creditAccount = "إيرادات المبيعات", amount = 154.0, currency = "YER")
        )

        val expectedThemeKeys = listOf("royal", "emerald", "slate", "burgundy", "teal", "classic_bw")
        assertEquals(6, com.bmsoft.tajerlite.utils.PDF_COLOR_THEMES.size)
        expectedThemeKeys.forEach { key ->
            AppPrefs.setPdfColorTheme(context, key)
            assertEquals(key, com.bmsoft.tajerlite.utils.PdfThemeHelper.resolvePalette(context).key)
        }

        // Arabic RTL
        AppPrefs.setLanguage(context, "ar")
        AppPrefs.setPdfStyle(context, "modern")
        assertFalse(com.bmsoft.tajerlite.utils.PdfThemeHelper.isEnglish(context))
        val (arSummary, arCardRows) = PdfHelper.buildCardsVaultReportData(listOf(card), listOf(cardTx), "YER", isEn = false)
        assertEquals(3, arSummary.size)
        assertTrue(arSummary[0].contains("5,400.00 YER")) // 12 * 450 cost capital
        assertTrue(arSummary[2].contains("200.00 YER")) // net profit
        assertEquals(2, arCardRows.size)
        assertTrue(arCardRows[0].statement.contains("[رصيد]"))
        assertTrue(arCardRows[1].statement.contains("بيع ×4"))

        val (arJournalSummary, arJournalRows) = PdfHelper.buildJournalReportData(journal, "YER", isEn = false)
        assertTrue(arJournalSummary[0].contains("154.00 YER"))
        assertEquals("مدين = دائن", arJournalRows[0].movement)

        // English LTR
        AppPrefs.setLanguage(context, "en")
        assertTrue(com.bmsoft.tajerlite.utils.PdfThemeHelper.isEnglish(context))
        val (enSummary, enCardRows) = PdfHelper.buildCardsVaultReportData(listOf(card), listOf(cardTx), "YER", isEn = true)
        assertTrue(enSummary[0].contains("Stock On Hand: 12 pcs"))
        assertTrue(enSummary[2].contains("Net Cards Profit: 200.00 YER"))
        assertTrue(enCardRows[0].statement.contains("[STOCK]"))
        assertTrue(enCardRows[1].statement.contains("Sale ×4"))

        val (enJournalSummary, enJournalRows) = PdfHelper.buildJournalReportData(journal, "YER", isEn = true)
        assertTrue(enJournalSummary[0].contains("Journal Entries: 1"))
        assertEquals("Dr = Cr", enJournalRows[0].movement)

        AppPrefs.setLanguage(context, "ar")
    }

    @Test
    fun `MainViewModel BigDecimal CPA engine posts opening journals, blocks over-limit credit, computes FIFO COGS, reverses via contra, and balances trial`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()

        val vm = MainViewModel(app)

        // 1. Opening balances for Customer (500), Supplier (300), and Product (10 x 40 = 400)
        val custId = vm.addCustomerAndGetId(
            Customer(name = "مؤسسة الفجر", phone = "771111111", balance = 500.0, creditLimit = 1000.0)
        )
        val supId = vm.addSupplierAndGetId(
            Supplier(name = "شركة المورد", phone = "772222222", balance = 300.0)
        )
        val prodId = vm.addProductAndGetId(
            Product(name = "دقيق فاخر", costPrice = 40.0, price = 60.0, quantity = 10)
        )
        val blockedCustId = vm.addCustomerAndGetId(
            Customer(name = "عميل محظور", balance = 0.0, creditLimit = 5000.0, manualTier = "blocked")
        )
        assertTrue(supId > 0L)

        val openTrial = vm.getTrialBalance()
        assertTrue(openTrial.isBalanced)
        // Customer open 500 + Supplier open 300 + Product open 400 = 1200 Dr == 1200 Cr
        assertEquals(BigDecimal("1200.00"), openTrial.totalDebits)
        assertEquals(BigDecimal("1200.00"), openTrial.totalCredits)

        val prod = appDb.productDao().getProductById(prodId)!!

        // 2. Credit limit enforcement: Customer has 500 balance + 1000 limit; selling 600 credit should be blocked!
        val overLimitRes = vm.createInvoice(
            type = "sale",
            partyId = custId,
            partyName = "مؤسسة الفجر",
            lines = listOf(InvoiceLineInput(prod, quantity = 10, unitPrice = 60.0)),
            paymentMethod = "credit",
            valuationMethod = "FIFO"
        )
        assertTrue(overLimitRes is AccountingActionResult.Error)
        assertNotNull(vm.lastAccountingError.value)

        // Blocked customer tier enforcement
        val blockedRes = vm.createInvoice(
            type = "sale",
            partyId = blockedCustId,
            partyName = "عميل محظور",
            lines = listOf(InvoiceLineInput(prod, quantity = 1, unitPrice = 60.0)),
            paymentMethod = "credit",
            valuationMethod = "FIFO"
        )
        assertTrue(blockedRes is AccountingActionResult.Error)

        // 3. Valid credit sale within limit: 5 x 60 = 300 (projected balance = 800 <= 1000), FIFO COGS = 5 x 40 = 200
        val saleRes = vm.createInvoice(
            type = "sale",
            partyId = custId,
            partyName = "مؤسسة الفجر",
            lines = listOf(InvoiceLineInput(prod, quantity = 5, unitPrice = 60.0)),
            paymentMethod = "credit",
            valuationMethod = "FIFO"
        )
        assertTrue(saleRes is AccountingActionResult.Success)
        val successSale = saleRes as AccountingActionResult.Success
        assertEquals(BigDecimal("300.00"), successSale.netTotal)
        assertEquals(BigDecimal("200.00"), successSale.cogsTotal)
        assertEquals(800.0, appDb.customerDao().getCustomerById(custId)!!.balance, 0.01)
        assertEquals(5, appDb.productDao().getProductById(prodId)!!.quantity)

        // 4. Record receipt payment & expense using BigDecimal
        val payRes = vm.recordPayment(
            partyId = custId,
            partyName = "مؤسسة الفجر",
            amount = BigDecimal("250.00"),
            paymentMethod = "cash"
        )
        assertTrue(payRes is AccountingActionResult.Success)
        assertEquals(550.0, appDb.customerDao().getCustomerById(custId)!!.balance, 0.01)

        val expRes = vm.recordExpense(
            expenseTitle = "إيجار شهري",
            amount = BigDecimal("100.00"),
            paymentMethod = "cash"
        )
        assertTrue(expRes is AccountingActionResult.Success)

        // 5. Contra Reversal of the sale invoice keeps audit trail + restores stock & customer balance!
        val revRes = vm.reverseEntry(successSale.reference, reason = "إلغاء تجربة")
        assertTrue(revRes is AccountingActionResult.Success)
        assertEquals(10, appDb.productDao().getProductById(prodId)!!.quantity)
        assertEquals(250.0, appDb.customerDao().getCustomerById(custId)!!.balance, 0.01) // 500 open - 250 payment = 250

        val allJournals = appDb.journalEntryDao().getAllJournalEntriesOnce()
        assertTrue(allJournals.any { it.invoiceRef == "REV-${successSale.reference}" })

        val finalTrial = vm.getTrialBalance()
        assertTrue(finalTrial.isBalanced)
        assertEquals(BigDecimal.ZERO.setScale(2), finalTrial.difference)

        appDb.clearAllTables()
    }

    @Test
    fun `findCustomer blocks duplicate addCustomer and importCustomers skips duplicates`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()

        val vm = MainViewModel(app)

        // 1. Add first "محمد" with phone "770123456" -> succeeds (null error)
        val firstErr = vm.addCustomer(Customer(name = "محمد", phone = "770123456", balance = 100.0))
        assertNull(firstErr)

        // 2. findCustomer finds the saved customer
        val found = appDb.customerDao().findCustomer("محمد", "770123456")
        assertNotNull(found)
        assertNull(appDb.customerDao().findCustomer("محمد", "779999999"))

        // 3. Adding duplicate "محمد" with same phone -> blocked and returns warning message
        val dupErr = vm.addCustomer(Customer(name = "محمد", phone = "770123456", balance = 250.0))
        assertNotNull(dupErr)
        assertEquals(1, appDb.customerDao().getAllCustomersOnce().size)

        // 4. Adding "محمد" with a DIFFERENT phone -> allowed
        val diffPhoneErr = vm.addCustomer(Customer(name = "محمد", phone = "779999999", balance = 50.0))
        assertNull(diffPhoneErr)
        assertEquals(2, appDb.customerDao().getAllCustomersOnce().size)

        // 5. importCustomers skips existing & intra-batch duplicates, adds only new records
        val importRes = vm.importCustomers(
            listOf(
                Customer(name = "محمد", phone = "770123456"), // duplicate in DB
                Customer(name = "أحمد", phone = "771112233"), // new
                Customer(name = "أحمد", phone = "771112233"), // duplicate within same batch
                Customer(name = "خالد", phone = "775554433")  // new
            )
        )
        assertEquals(2, importRes.addedCount)
        assertEquals(2, importRes.skippedCount)
        assertEquals(4, appDb.customerDao().getAllCustomersOnce().size)

        appDb.clearAllTables()
    }

    @Test
    fun `repairOldBalances creates missing opening journal entries for legacy customers and suppliers and importCustomers posts opening entries`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()

        val vm = MainViewModel(app)

        // 1. Simulate legacy direct DB inserts with balance > 0 and NO journal entries
        val legacyCustId = appDb.customerDao().insertCustomer(
            Customer(name = "عميل قديم", phone = "770001111", balance = 450.0)
        )
        val legacySupId = appDb.supplierDao().insertSupplier(
            Supplier(name = "مورد قديم", phone = "770002222", balance = 300.0)
        )
        assertTrue(appDb.journalEntryDao().getAllJournalEntriesOnce().isEmpty())

        // 2. Run repairOldBalances -> creates double-entry opening journals (1000/3000 & 3000/2000)
        val repairRes = vm.repairOldBalances()
        assertEquals(1, repairRes.repairedCustomers)
        assertEquals(1, repairRes.repairedSuppliers)
        assertEquals(BigDecimal("750.00"), repairRes.totalAmountRepaired)

        val custJournals = appDb.journalEntryDao().getByInvoiceRef("OPEN-CUST-$legacyCustId")
        val supJournals = appDb.journalEntryDao().getByInvoiceRef("OPEN-SUP-$legacySupId")
        assertEquals(1, custJournals.size)
        assertEquals("ذمم العملاء - عميل قديم", custJournals[0].debitAccount)
        assertEquals("رأس المال (3000)", custJournals[0].creditAccount)
        assertEquals(450.0, custJournals[0].amount, 0.01)

        assertEquals(1, supJournals.size)
        assertEquals("رأس المال (3000)", supJournals[0].debitAccount)
        assertEquals("ذمم الموردين - مورد قديم", supJournals[0].creditAccount)
        assertEquals(300.0, supJournals[0].amount, 0.01)

        // 3. Running repairOldBalances again is idempotent (0 repairs)
        val secondRepair = vm.repairOldBalances()
        assertEquals(0, secondRepair.repairedCustomers)
        assertEquals(0, secondRepair.repairedSuppliers)

        // 4. importCustomers goes through addCustomer and posts opening journal entries automatically
        val importRes = vm.importCustomers(
            listOf(Customer(name = "عميل مستورد", phone = "771234567", balance = 200.0))
        )
        assertEquals(1, importRes.addedCount)

        val trial = vm.getTrialBalance()
        assertTrue(trial.isBalanced)
        assertEquals(BigDecimal("950.00"), trial.totalDebits)
        assertEquals(BigDecimal("950.00"), trial.totalCredits)

        appDb.clearAllTables()
    }

    @Test
    fun `ExcelHelper importSuppliers and MainViewModel importSuppliers skip duplicates and post opening journals`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()
        val vm = MainViewModel(app)

        val wb = org.apache.poi.hssf.usermodel.HSSFWorkbook()
        val sheet = wb.createSheet("الموردين")
        val header = sheet.createRow(0)
        header.createCell(0).setCellValue("الاسم")
        header.createCell(1).setCellValue("الهاتف")
        header.createCell(2).setCellValue("الرصيد")
        val r1 = sheet.createRow(1)
        r1.createCell(0).setCellValue("مورد الشرق")
        r1.createCell(1).setCellValue("770001122")
        r1.createCell(2).setCellValue(400.0)
        val r2 = sheet.createRow(2)
        r2.createCell(0).setCellValue("مورد الشمال")
        r2.createCell(1).setCellValue("770003344")
        r2.createCell(2).setCellValue(250.0)
        val excelFile = File(app.cacheDir, "suppliers_test.xls")
        excelFile.outputStream().use { wb.write(it) }
        wb.close()
        assertTrue(excelFile.exists())

        val parsed = ExcelHelper.importSuppliers(app, Uri.fromFile(excelFile))
        assertEquals(2, parsed.size)

        val firstRes = vm.importSuppliers(parsed)
        assertEquals(2, firstRes.addedCount)
        assertEquals(0, firstRes.skippedCount)

        // Importing same batch again skips duplicates cleanly
        val dupRes = vm.importSuppliers(parsed + Supplier(name = "مورد جديد", phone = "770009999", balance = 100.0))
        assertEquals(1, dupRes.addedCount)
        assertEquals(2, dupRes.skippedCount)
        assertEquals(3, appDb.supplierDao().getAllSuppliersOnce().size)

        val trial = vm.getTrialBalance()
        assertTrue(trial.isBalanced)
        assertEquals(BigDecimal("750.00"), trial.totalDebits)
        assertEquals(BigDecimal("750.00"), trial.totalCredits)

        excelFile.delete()
        appDb.clearAllTables()
    }

    @Test
    fun `MainViewModel importProducts skips duplicates and posts opening inventory journals`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()
        val vm = MainViewModel(app)

        val batch = listOf(
            Product(name = "سكر أبيض", barcode = "6280001", costPrice = 20.0, price = 25.0, quantity = 10, carQuantity = 2),
            Product(name = "سكر أبيض", barcode = "6280001", costPrice = 20.0, price = 25.0, quantity = 5), // duplicate barcode
            Product(name = "شاي ممتاز", barcode = "6280002", costPrice = 15.0, price = 20.0, quantity = 4)
        )
        val res = vm.importProducts(batch)
        assertEquals(2, res.addedCount)
        assertEquals(1, res.skippedCount)

        val savedProducts = appDb.productDao().getAllProductsOnce()
        assertEquals(2, savedProducts.size)
        assertEquals(2, savedProducts.first { it.name == "سكر أبيض" }.carQuantity)

        val trial = vm.getTrialBalance()
        assertTrue(trial.isBalanced)
        // 10 * 20 + 4 * 15 = 260.00
        assertEquals(BigDecimal("260.00"), trial.totalDebits)
        appDb.clearAllTables()
    }

    @Test
    fun `MainViewModel transferStockToCar moves stock accurately and guards insufficient quantity`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()
        val vm = MainViewModel(app)

        val prodId = vm.addProductAndGetId(
            Product(name = "مياه معدنية", costPrice = 5.0, price = 8.0, quantity = 20, carQuantity = 0)
        )

        // Move 7 units to car -> warehouse 13, car 7
        val toCarOk = vm.transferStockToCar(prodId, qty = 7, toCar = true)
        assertTrue(toCarOk is AccountingActionResult.Success)
        var p = appDb.productDao().getProductById(prodId)!!
        assertEquals(13, p.quantity)
        assertEquals(7, p.carQuantity)

        // Trying to move 50 units to car fails cleanly without changing stock
        val toCarFail = vm.transferStockToCar(prodId, qty = 50, toCar = true)
        assertTrue(toCarFail is AccountingActionResult.Error)
        p = appDb.productDao().getProductById(prodId)!!
        assertEquals(13, p.quantity)
        assertEquals(7, p.carQuantity)

        // Return 3 units from car -> warehouse 16, car 4
        val fromCarOk = vm.transferStockToCar(prodId, qty = 3, toCar = false)
        assertTrue(fromCarOk is AccountingActionResult.Success)
        p = appDb.productDao().getProductById(prodId)!!
        assertEquals(16, p.quantity)
        assertEquals(4, p.carQuantity)

        appDb.clearAllTables()
    }

    @Test
    fun `AccountingAnalytics gives zero-balance committed customers 5 stars and 100pct and flags 30d dormant`() {
        val day = 86_400_000L
        val now = 1_767_500_000_000L
        val zeroBalCustomer = Customer(
            id = 55L,
            name = "عميل ملتزم",
            balance = 0.0,
            createdAt = now - 40 * day
        )
        val oldSale = Transaction(
            id = 201L,
            type = "sale",
            partyId = 55L,
            partyName = "عميل ملتزم",
            amount = 1500.0,
            paymentMethod = "cash",
            date = now - 35 * day
        )

        val assessment = AccountingAnalytics.assessCustomer(
            customer = zeroBalCustomer,
            allTransactions = listOf(oldSale),
            config = ClassificationConfig(goldenMinPurchases = 5000.0, inactiveDaysThreshold = 45),
            nowMillis = now
        )
        assertEquals(CustomerTier.REGULAR, assessment.tier)
        assertEquals(5, assessment.stars)
        assertEquals(1.0, assessment.complianceScore, 0.001)
        assertTrue(assessment.isDormant30Days)
        assertTrue(assessment.daysSinceLastPurchase >= 30)
    }

    @Test
    fun `MainViewModel resetSettingsOnly keeps DB data and clearSection deletes only chosen section`() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appDb = AppDatabase.getDatabase(app)
        appDb.clearAllTables()
        val vm = MainViewModel(app)

        vm.setLanguage("en")
        vm.setThemeMode("dark")
        vm.setTaxEnabled(true)
        vm.addCustomerAndGetId(Customer(name = "عميل باق", phone = "771110000", balance = 120.0))
        vm.addSupplierAndGetId(Supplier(name = "مورد سيحذف", phone = "772220000", balance = 80.0))

        // Reset settings only -> prefs reset to defaults while DB rows remain
        vm.resetSettingsOnly()
        assertEquals("ar", vm.language.value)
        assertEquals("light", vm.themeMode.value)
        assertFalse(vm.taxEnabled.value)
        assertEquals(1, appDb.customerDao().getAllCustomersOnce().size)
        assertEquals(1, appDb.supplierDao().getAllSuppliersOnce().size)

        // Clear only suppliers section -> customers remain untouched
        assertTrue(vm.clearSection("suppliers"))
        assertEquals(0, appDb.supplierDao().getAllSuppliersOnce().size)
        assertEquals(1, appDb.customerDao().getAllCustomersOnce().size)

        appDb.clearAllTables()
    }

    @Test
    fun `PdfHelper generates both customer copy and management copy PDFs cleanly`() {
        val prod = Product(id = 1L, name = "أرز بسمتي", costPrice = 35.0, price = 50.0, quantity = 10)
        val result = InvoiceSubmitResult(
            invoiceRef = "INV-PDF-TEST-1",
            type = "sale",
            partyId = 1L,
            partyName = "عميل اختبار",
            paymentMethod = "cash",
            date = System.currentTimeMillis(),
            lines = listOf(InvoiceLineInput(product = prod, quantity = 2, unitPrice = 50.0)),
            subtotal = 100.0,
            discount = 0.0,
            taxAmount = 0.0,
            netTotal = 100.0,
            paidNow = 100.0,
            paidNowChannel = "cash",
            totalWeightTons = 0.0,
            belowCostLossTotal = 0.0,
            note = "اختبار",
            currency = "YER"
        )
        val custTitleAr = PdfHelper.buildMultiInvoiceHeaderTitle(result.type, result.invoiceRef, isEn = false, isManagementCopy = false)
        val mgmtTitleAr = PdfHelper.buildMultiInvoiceHeaderTitle(result.type, result.invoiceRef, isEn = false, isManagementCopy = true)
        assertTrue(custTitleAr.contains("نسخة العميل"))
        assertTrue(mgmtTitleAr.contains("نسخة الإدارة الداخلية"))

        val custSummary = PdfHelper.buildMultiInvoiceSummaryLines(result, "YER", isEn = false, isManagementCopy = false)
        val mgmtSummary = PdfHelper.buildMultiInvoiceSummaryLines(result, "YER", isEn = false, isManagementCopy = true)
        assertTrue(custSummary.any { it.text.contains("شكراً لتعاملكم") })
        assertFalse(custSummary.any { it.text.contains("التكلفة") || it.text.contains("الربح") })
        assertTrue(mgmtSummary.any { it.text.contains("70.00 YER") }) // COGS = 2 * 35
        assertTrue(mgmtSummary.any { it.text.contains("30.00 YER") && it.style == "profit" }) // Profit = 100 - 70
        assertFalse(mgmtSummary.any { it.text.contains("شكراً لتعاملكم") })

        val mgmtTitleEn = PdfHelper.buildMultiInvoiceHeaderTitle(result.type, result.invoiceRef, isEn = true, isManagementCopy = true)
        val mgmtSummaryEn = PdfHelper.buildMultiInvoiceSummaryLines(result, "YER", isEn = true, isManagementCopy = true)
        assertTrue(mgmtTitleEn.contains("INTERNAL MANAGEMENT COPY"))
        assertTrue(mgmtSummaryEn.any { it.text.contains("Est. Cost (COGS): 70.00 YER") })
        assertTrue(mgmtSummaryEn.any { it.text.contains("Est. Net Profit: 30.00 YER") })
    }

    @Test
    fun `JwtLicenseKeyVerifyingReader loads embedded RSA public key and verifies RS256 license tokens`() {
        val reader = JwtLicenseKeyVerifyingReader()
        val parsedKey = reader.loadPublicKey()
        assertEquals("RSA", parsedKey.algorithm)
        assertTrue(LicenseManager.PUBLIC_KEY_PEM.contains("MIIBITANBgkqhkiG9w0BAQEFAAOCAQ4AMIIBCQKCAQBUkIelwMuCQ7M2ohjg76cv"))

        // Rejects unsigned ("none") or malformed tokens against the embedded key
        val algNoneToken = android.util.Base64.encodeToString("""{"alg":"none","typ":"JWT"}""".toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING) +
            "." + android.util.Base64.encodeToString("""{"sub":"tajer","plan":"pro"}""".toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING) +
            ".sig"
        assertTrue(LicenseManager.verifyToken(algNoneToken) is LicenseVerificationResult.Invalid)

        // Generate test RSA keypair to verify full RS256 signing, expiry, and tamper rejection flow
        val kpg = java.security.KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val kp = kpg.generateKeyPair()
        val pemBody = android.util.Base64.encodeToString(kp.public.encoded, android.util.Base64.NO_WRAP)
        val testReader = JwtLicenseKeyVerifyingReader("-----BEGIN PUBLIC KEY-----\n$pemBody\n-----END PUBLIC KEY-----")

        val headerB64 = android.util.Base64.encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        val payloadB64 = android.util.Base64.encodeToString("""{"sub":"store1","jti":"LIC-100","plan":"pro","exp":2000000000}""".toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        val signer = java.security.Signature.getInstance("SHA256withRSA").apply {
            initSign(kp.private)
            update("$headerB64.$payloadB64".toByteArray(Charsets.US_ASCII))
        }
        val sigB64 = android.util.Base64.encodeToString(signer.sign(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        val validJwt = "$headerB64.$payloadB64.$sigB64"

        val validRes = testReader.verifyAndRead(validJwt, nowSeconds = 1700000000L)
        assertTrue(validRes is LicenseVerificationResult.Valid)
        assertEquals("LIC-100", (validRes as LicenseVerificationResult.Valid).claims.licenseId)

        // Expired token rejected
        assertTrue(testReader.verifyAndRead(validJwt, nowSeconds = 2100000000L) is LicenseVerificationResult.Invalid)

        // Token signed with test key is rejected by production embedded public key
        assertTrue(reader.verifyAndRead(validJwt, nowSeconds = 1700000000L) is LicenseVerificationResult.Invalid)
    }

    @Test
    fun `LicenseManager getDeviceId and ShareHelper WhatsApp subscription renewal URL include app name and device ID`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deviceId1 = LicenseManager.getDeviceId(context)
        val deviceId2 = LicenseManager.getDeviceId(context)
        assertTrue(deviceId1.isNotBlank())
        assertEquals(deviceId1, deviceId2)

        val appName = context.getString(R.string.app_name)
        val url = com.bmsoft.tajerlite.utils.ShareHelper.buildWhatsAppSubscriptionRenewalUrl(appName, deviceId1)
        assertTrue(url.startsWith("https://wa.me/967717806060?text="))
        val decoded = Uri.decode(url.substringAfter("?text="))
        assertEquals("مرحباً، أريد تجديد اشتراك تطبيق $appName. معرف جهازي هو: $deviceId1", decoded)
    }

    @Test
    fun `LicenseManager starts 14-day trial on first run, tracks remaining days locally, and verifyCode upgrades to subscribed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("tajer_lite_license_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val dayMs = 24L * 60L * 60L * 1000L
        val t0 = 1_750_000_000_000L // ~2025-06-15

        // 1. First launch initializes 14-day trial automatically
        val (startDate, endDate) = LicenseManager.ensureTrialInitialized(context, nowMillis = t0)
        assertEquals(t0, startDate)
        assertEquals(t0 + 14L * dayMs, endDate)
        assertTrue(LicenseManager.isTrialActive(context, nowMillis = t0))
        assertFalse(LicenseManager.isReadOnly(context, nowMillis = t0))
        assertEquals(14L, LicenseManager.getRemainingDays(context, nowMillis = t0))
        assertTrue(LicenseManager.getExpiryDate(context, nowMillis = t0).matches(Regex("\\d{4}/\\d{2}/\\d{2}")))

        // After 5 days -> 9 days remaining
        assertTrue(LicenseManager.isTrialActive(context, nowMillis = t0 + 5L * dayMs))
        assertFalse(LicenseManager.isReadOnly(context, nowMillis = t0 + 5L * dayMs))
        assertEquals(9L, LicenseManager.getRemainingDays(context, nowMillis = t0 + 5L * dayMs))

        // After 14 days -> trial expired -> READ_ONLY
        assertFalse(LicenseManager.isTrialActive(context, nowMillis = t0 + 14L * dayMs))
        assertTrue(LicenseManager.isReadOnly(context, nowMillis = t0 + 14L * dayMs))
        assertEquals(0L, LicenseManager.getRemainingDays(context, nowMillis = t0 + 14L * dayMs))
        assertEquals(
            com.bmsoft.tajerlite.utils.SubscriptionMode.READ_ONLY,
            LicenseManager.getSubscriptionState(context, nowMillis = t0 + 14L * dayMs).mode
        )

        // 2. Paid subscription code via verifyCode updates trial_end_date and sets status to SUBSCRIBED
        val kpg = java.security.KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val kp = kpg.generateKeyPair()
        val pemBody = android.util.Base64.encodeToString(kp.public.encoded, android.util.Base64.NO_WRAP)
        val customReader = JwtLicenseKeyVerifyingReader("-----BEGIN PUBLIC KEY-----\n$pemBody\n-----END PUBLIC KEY-----")

        val upgradeNow = t0 + 15L * dayMs
        val newExpSeconds = (upgradeNow + 90L * dayMs) / 1000L
        val headerB64 = android.util.Base64.encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        val payloadB64 = android.util.Base64.encodeToString("""{"sub":"tajer","plan":"annual","exp":$newExpSeconds}""".toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        val signer = java.security.Signature.getInstance("SHA256withRSA").apply {
            initSign(kp.private)
            update("$headerB64.$payloadB64".toByteArray(Charsets.US_ASCII))
        }
        val sigB64 = android.util.Base64.encodeToString(signer.sign(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        val paidJwt = "$headerB64.$payloadB64.$sigB64"

        val verifyRes = LicenseManager.verifyCode(context, paidJwt, nowMillis = upgradeNow, customReader = customReader)
        assertTrue(verifyRes is LicenseVerificationResult.Valid)
        assertFalse(LicenseManager.isTrialActive(context, nowMillis = upgradeNow))
        assertFalse(LicenseManager.isReadOnly(context, nowMillis = upgradeNow))
        assertTrue(LicenseManager.isSubscribed(context, nowMillis = upgradeNow))
        assertEquals(90L, LicenseManager.getRemainingDays(context, nowMillis = upgradeNow))
        assertEquals(newExpSeconds * 1000L, LicenseManager.getTrialEndDate(context, nowMillis = upgradeNow))
        val expectedFmt = java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.US).format(java.util.Date(newExpSeconds * 1000L))
        assertEquals(expectedFmt, LicenseManager.getExpiryDate(context, nowMillis = upgradeNow))
        assertEquals(
            com.bmsoft.tajerlite.utils.SubscriptionMode.SUBSCRIBED,
            LicenseManager.getSubscriptionState(context, nowMillis = upgradeNow).mode
        )
    }
}
