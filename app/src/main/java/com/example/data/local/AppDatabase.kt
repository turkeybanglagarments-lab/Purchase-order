package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CompanyProfileEntity::class,
        SupplierEntity::class,
        CustomProductEntity::class,
        PurchaseOrderEntity::class,
        PurchaseOrderItemEntity::class,
        StockItemEntity::class,
        StockMovementEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun companyDao(): CompanyDao
    abstract fun supplierDao(): SupplierDao
    abstract fun customProductDao(): CustomProductDao
    abstract fun purchaseOrderDao(): PurchaseOrderDao
    abstract fun stockDao(): StockDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE company_profile ADD COLUMN signaturePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE company_profile ADD COLUMN personStampPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE company_profile ADD COLUMN officeStampPath TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE suppliers ADD COLUMN paymentTerm TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE purchase_orders ADD COLUMN paymentTerm TEXT NOT NULL DEFAULT 'Bank'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE purchase_orders ADD COLUMN stockStatus TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE purchase_orders ADD COLUMN receivedAtMillis INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stock_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `variantKey` TEXT NOT NULL,
                        `productName` TEXT NOT NULL,
                        `skuCode` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `supplierName` TEXT NOT NULL,
                        `colour` TEXT NOT NULL,
                        `size` TEXT NOT NULL,
                        `unit` TEXT NOT NULL,
                        `receivedQty` REAL NOT NULL,
                        `wasteQty` REAL NOT NULL,
                        `unitPrice` REAL NOT NULL,
                        `minStockAlert` REAL NOT NULL,
                        `storageLocation` TEXT NOT NULL,
                        `detailsNotes` TEXT NOT NULL,
                        `lastPoNumber` TEXT NOT NULL,
                        `lastReceivedAtMillis` INTEGER,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_items_variantKey` ON `stock_items` (`variantKey`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stock_movements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `stockItemId` INTEGER NOT NULL,
                        `productName` TEXT NOT NULL,
                        `variantLabel` TEXT NOT NULL,
                        `movementType` TEXT NOT NULL,
                        `quantityDelta` REAL NOT NULL,
                        `unit` TEXT NOT NULL,
                        `referencePoNumber` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_movements_stockItemId` ON `stock_movements` (`stockItemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_movements_createdAt` ON `stock_movements` (`createdAt`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tb_purchase_order_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
