package com.bmsoft.tajerlite.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersOnce(): List<Customer>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): Customer?

    @Query("SELECT * FROM customers WHERE name = :name AND phone = :phone LIMIT 1")
    suspend fun findCustomer(name: String, phone: String): Customer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<Customer>)

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun getAllSuppliers(): Flow<List<Supplier>>

    @Query("SELECT * FROM suppliers ORDER BY id ASC")
    suspend fun getAllSuppliersOnce(): List<Supplier>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: Long): Supplier?

    @Query("SELECT * FROM suppliers WHERE name = :name AND phone = :phone LIMIT 1")
    suspend fun findSupplier(name: String, phone: String): Supplier?

    @Query("SELECT * FROM suppliers WHERE name = :name LIMIT 1")
    suspend fun findSupplierByName(name: String): Supplier?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: Supplier): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(suppliers: List<Supplier>)

    @Update
    suspend fun updateSupplier(supplier: Supplier)

    @Delete
    suspend fun deleteSupplier(supplier: Supplier)

    @Query("DELETE FROM suppliers")
    suspend fun deleteAll()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsOnce(): List<Product>

    @Query("SELECT * FROM products WHERE quantity <= minQuantity ORDER BY quantity ASC")
    fun getLowStockProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): Product?

    @Query("SELECT * FROM products WHERE name = :name LIMIT 1")
    suspend fun findProductByName(name: String): Product?

    @Query("SELECT * FROM products WHERE barcode = :barcode AND barcode != '' LIMIT 1")
    suspend fun findProductByBarcode(barcode: String): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface InventoryBatchDao {
    @Query("SELECT * FROM inventory_batches ORDER BY receivedDate ASC, id ASC")
    fun getAllBatches(): Flow<List<InventoryBatch>>

    @Query("SELECT * FROM inventory_batches ORDER BY id ASC")
    suspend fun getAllBatchesOnce(): List<InventoryBatch>

    @Query("SELECT * FROM inventory_batches WHERE productId = :productId AND remainingQty > 0 ORDER BY receivedDate ASC, id ASC")
    suspend fun getActiveBatchesFifo(productId: Long): List<InventoryBatch>

    @Query("SELECT * FROM inventory_batches WHERE productId = :productId AND remainingQty > 0 ORDER BY CASE WHEN expiryDate IS NULL THEN 1 ELSE 0 END ASC, expiryDate ASC, receivedDate ASC, id ASC")
    suspend fun getActiveBatchesFefo(productId: Long): List<InventoryBatch>

    @Query("SELECT * FROM inventory_batches WHERE productId = :productId AND remainingQty > 0 ORDER BY receivedDate DESC, id DESC")
    suspend fun getActiveBatchesLatestFirst(productId: Long): List<InventoryBatch>

    @Query("SELECT * FROM inventory_batches WHERE id = :id LIMIT 1")
    suspend fun getBatchById(id: Long): InventoryBatch?

    @Query("SELECT * FROM inventory_batches WHERE invoiceRef = :invoiceRef")
    suspend fun getBatchesByInvoiceRef(invoiceRef: String): List<InventoryBatch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: InventoryBatch): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(batches: List<InventoryBatch>)

    @Update
    suspend fun updateBatch(batch: InventoryBatch)

    @Query("DELETE FROM inventory_batches WHERE invoiceRef = :invoiceRef")
    suspend fun deleteByInvoiceRef(invoiceRef: String)

    @Query("DELETE FROM inventory_batches WHERE purchaseTxId = :txId")
    suspend fun deleteByPurchaseTxId(txId: Long)

    @Query("DELETE FROM inventory_batches")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsOnce(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE partyId = :partyId ORDER BY date DESC")
    fun getTransactionsByParty(partyId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE partyId = :partyId AND type IN (:types) ORDER BY date DESC")
    fun getTransactionsByPartyAndTypes(partyId: Long, types: List<String>): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE invoiceRef = :invoiceRef")
    suspend fun getTransactionsByRef(invoiceRef: String): List<Transaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<Transaction>)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE invoiceRef = :invoiceRef")
    suspend fun deleteTransactionsByRef(invoiceRef: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface JournalEntryDao {
    @Query("SELECT * FROM journal_entries ORDER BY date DESC, id DESC")
    fun getAllJournalEntries(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries ORDER BY id ASC")
    suspend fun getAllJournalEntriesOnce(): List<JournalEntry>

    @Query("SELECT * FROM journal_entries WHERE invoiceRef = :invoiceRef ORDER BY id ASC")
    suspend fun getByInvoiceRef(invoiceRef: String): List<JournalEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<JournalEntry>)

    @Query("DELETE FROM journal_entries WHERE transactionId = :txId")
    suspend fun deleteByTransactionId(txId: Long)

    @Query("DELETE FROM journal_entries WHERE invoiceRef = :invoiceRef")
    suspend fun deleteByInvoiceRef(invoiceRef: String)

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAll()
}

@Dao
interface CardItemDao {
    @Query("SELECT * FROM card_items ORDER BY name ASC")
    fun getAllCards(): Flow<List<CardItem>>

    @Query("SELECT * FROM card_items ORDER BY id ASC")
    suspend fun getAllCardsOnce(): List<CardItem>

    @Query("SELECT * FROM card_items WHERE id = :id LIMIT 1")
    suspend fun getCardById(id: Long): CardItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CardItem>)

    @Update
    suspend fun updateCard(card: CardItem)

    @Delete
    suspend fun deleteCard(card: CardItem)

    @Query("DELETE FROM card_items")
    suspend fun deleteAll()
}

@Dao
interface CardTransactionDao {
    @Query("SELECT * FROM card_transactions ORDER BY date DESC, id DESC")
    fun getAllCardTransactions(): Flow<List<CardTransaction>>

    @Query("SELECT * FROM card_transactions ORDER BY id ASC")
    suspend fun getAllCardTransactionsOnce(): List<CardTransaction>

    @Query("SELECT * FROM card_transactions WHERE cardId = :cardId ORDER BY date DESC, id DESC")
    fun getByCardId(cardId: Long): Flow<List<CardTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardTransaction(tx: CardTransaction): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<CardTransaction>)

    @Delete
    suspend fun deleteCardTransaction(tx: CardTransaction)

    @Query("DELETE FROM card_transactions WHERE invoiceRef = :invoiceRef")
    suspend fun deleteByInvoiceRef(invoiceRef: String)

    @Query("DELETE FROM card_transactions")
    suspend fun deleteAll()
}

@Dao
interface DailyEntryDao {
    @Query("SELECT * FROM daily_entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<DailyEntry>>

    @Query("SELECT * FROM daily_entries ORDER BY id ASC")
    suspend fun getAllEntriesOnce(): List<DailyEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DailyEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DailyEntry>)

    @Delete
    suspend fun deleteEntry(entry: DailyEntry)

    @Query("DELETE FROM daily_entries")
    suspend fun deleteAll()
}
