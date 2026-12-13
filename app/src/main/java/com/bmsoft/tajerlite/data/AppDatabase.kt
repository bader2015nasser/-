package com.bmsoft.tajerlite.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Customer::class,
        Supplier::class,
        Product::class,
        InventoryBatch::class,
        Transaction::class,
        CardItem::class,
        CardTransaction::class,
        DailyEntry::class,
        JournalEntry::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun productDao(): ProductDao
    abstract fun inventoryBatchDao(): InventoryBatchDao
    abstract fun transactionDao(): TransactionDao
    abstract fun cardItemDao(): CardItemDao
    abstract fun cardTransactionDao(): CardTransactionDao
    abstract fun dailyEntryDao(): DailyEntryDao
    abstract fun journalEntryDao(): JournalEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `card_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `price` REAL NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `minQuantity` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        `date` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `invoiceRef` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `discount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `taxAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `note` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `currency` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `creditLimit` REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `transactionId` INTEGER NOT NULL,
                        `invoiceRef` TEXT NOT NULL,
                        `debitAccount` TEXT NOT NULL,
                        `creditAccount` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `date` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `manualTier` TEXT")
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `paymentTermDays` INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `suppliers` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `unitPrice` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `costAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `belowCostLoss` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `dueDate` INTEGER")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `batchAllocationsJson` TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `inventory_batches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `productId` INTEGER NOT NULL,
                        `productName` TEXT NOT NULL,
                        `purchaseTxId` INTEGER NOT NULL,
                        `invoiceRef` TEXT NOT NULL,
                        `initialQty` INTEGER NOT NULL,
                        `remainingQty` INTEGER NOT NULL,
                        `unitCost` REAL NOT NULL,
                        `expiryDate` INTEGER,
                        `receivedDate` INTEGER NOT NULL,
                        `supplierId` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `card_items` ADD COLUMN `costPrice` REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `card_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cardId` INTEGER NOT NULL,
                        `cardName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `previousQty` INTEGER NOT NULL,
                        `unitCost` REAL NOT NULL,
                        `unitPrice` REAL NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `costTotal` REAL NOT NULL,
                        `profit` REAL NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `partyId` INTEGER NOT NULL,
                        `partyName` TEXT NOT NULL,
                        `invoiceRef` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `currency` TEXT NOT NULL,
                        `date` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `wholesalePrice` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `specialPrice` REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `carQuantity` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tajer_lite_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun checkpointDatabase(context: Context) {
            val db = getDatabase(context)
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        }

        fun closeInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
