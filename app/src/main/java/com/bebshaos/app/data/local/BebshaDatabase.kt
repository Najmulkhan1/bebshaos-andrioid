package com.bebshaos.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bebshaos.app.data.local.dao.CategoryDao
import com.bebshaos.app.data.local.dao.CustomerDao
import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.local.dao.SyncQueueDao
import com.bebshaos.app.data.local.entity.CategoryEntity
import com.bebshaos.app.data.local.entity.CustomerEntity
import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.local.entity.SyncMetadataEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntity

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        SyncQueueEntity::class,
        SyncMetadataEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class BebshaDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        private const val DATABASE_NAME = "bebshaos.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_queue` (
                        `operationId` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `clientId` TEXT,
                        `serverId` TEXT,
                        `idempotencyKey` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`operationId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_organizationId_status` ON `sync_queue` (`organizationId`, `status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_organizationId_createdAt` ON `sync_queue` (`organizationId`, `createdAt`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_queue_idempotencyKey` ON `sync_queue` (`idempotencyKey`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_metadata` (
                        `organizationId` TEXT NOT NULL,
                        `lastDownloadCursor` TEXT,
                        `lastSyncTimestamp` INTEGER NOT NULL,
                        `lastSyncError` TEXT,
                        PRIMARY KEY(`organizationId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_metadata_organizationId` ON `sync_metadata` (`organizationId`)")
            }
        }

        /** Pharmacy fields on products: batch flag, medicine info, shelf location and packs. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `trackBatch` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `genericName` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `strength` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `dosageForm` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `requiresPrescription` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `rack` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `shelfRow` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `unitsJson` TEXT")
            }
        }

        /** Gold and silver items: metal, purity, weight, making charge and stone price. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `metalType` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `metalPurity` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `weightGrams` REAL")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `makingChargeType` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `makingCharge` REAL")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `stonePrice` REAL")
            }
        }

        /** Products sold without counting stock, such as cooked food. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `trackStock` INTEGER NOT NULL DEFAULT 1")
            }
        }

        /** Wholesale shops: a separate price for trade buyers. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `wholesalePrice` REAL")
            }
        }

        /** IMEI/serial and warranty settings, and the size, color and design of clothes. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `trackSerial` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `warrantyMonths` INTEGER")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `size` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `color` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `variantGroup` TEXT")
            }
        }

        @Volatile
        private var INSTANCE: BebshaDatabase? = null

        fun getInstance(context: Context): BebshaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BebshaDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
