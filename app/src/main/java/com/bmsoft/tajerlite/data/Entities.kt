package com.bmsoft.tajerlite.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val manualTier: String? = null, // null = auto, or "golden", "regular", "delayed", "inactive", "blocked"
    val paymentTermDays: Int = 30,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "suppliers")
data class Supplier(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val balance: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String = "",
    val costPrice: Double = 0.0,
    val price: Double = 0.0,
    val quantity: Int = 0,
    val minQuantity: Int = 5,
    val expiryDate: Long? = null,
    val weightPerUnit: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val specialPrice: Double = 0.0,
    val carQuantity: Int = 0
)

@Entity(tableName = "inventory_batches")
data class InventoryBatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val purchaseTxId: Long = 0L,
    val invoiceRef: String = "",
    val initialQty: Int,
    val remainingQty: Int,
    val unitCost: Double,
    val expiryDate: Long? = null,
    val receivedDate: Long = System.currentTimeMillis(),
    val supplierId: Long = 0L
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "sale", "purchase", "sale_return", "purchase_return", "payment", "supplier_payment", "customer_disbursement", "adjustment"
    val partyId: Long,
    val partyName: String,
    val productId: Long? = null,
    val productName: String? = null,
    val quantity: Int = 1,
    val amount: Double,
    val paymentMethod: String = "cash", // "cash", "jaib", "wallet", "credit", "transfer"
    val date: Long = System.currentTimeMillis(),
    val invoiceRef: String = "",
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val note: String = "",
    val currency: String = "",
    val unitPrice: Double = 0.0,
    val costAmount: Double = 0.0,
    val belowCostLoss: Double = 0.0,
    val dueDate: Long? = null,
    val batchAllocationsJson: String = ""
)

@Entity(tableName = "card_items")
data class CardItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "",
    val price: Double = 0.0,
    val quantity: Int = 0,
    val minQuantity: Int = 5,
    val updatedAt: Long = System.currentTimeMillis(),
    val costPrice: Double = 0.0
)

@Entity(tableName = "card_transactions")
data class CardTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val cardName: String,
    val category: String = "",
    val type: String, // "purchase", "sale", "adjustment"
    val quantity: Int, // For "adjustment", stores the new physical stock count
    val previousQty: Int = 0, // Lossless reversal for stocktaking adjustments
    val unitCost: Double = 0.0,
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val costTotal: Double = 0.0,
    val profit: Double = 0.0,
    val paymentMethod: String = "cash", // "cash", "jaib", "wallet", "transfer", "credit"
    val partyId: Long = 0L,
    val partyName: String = "",
    val invoiceRef: String = "",
    val note: String = "",
    val currency: String = "",
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_entries")
data class DailyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "cash_in", "jaib_in", "wallet_in", "expense_out", "purchase_out"
    val amount: Double,
    val note: String = "",
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long = 0,
    val invoiceRef: String = "",
    val debitAccount: String,
    val creditAccount: String,
    val amount: Double,
    val date: Long = System.currentTimeMillis(),
    val currency: String = "",
    val note: String = ""
)
