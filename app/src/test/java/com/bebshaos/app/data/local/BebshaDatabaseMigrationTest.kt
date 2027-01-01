package com.bebshaos.app.data.local

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Builds a version-2 database from the exported Room schema, then opens it with the current
 * database and its migrations. Room checks the migrated tables against the current version on open.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BebshaDatabaseMigrationTest {

    private val dbName = "migration-test.db"

    private fun schemaFile(version: Int): File {
        val relative = "schemas/com.bebshaos.app.data.local.BebshaDatabase/$version.json"
        return listOf(File(relative), File("app/$relative")).first { it.exists() }
    }

    private fun createVersion2() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(dbName)
        val database = Json.parseToJsonElement(schemaFile(2).readText()).jsonObject["database"]!!.jsonObject
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        database["entities"]!!.jsonArray.forEach { entity ->
                            val e = entity.jsonObject
                            val table = e["tableName"]!!.jsonPrimitive.content
                            db.execSQL(e["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                            e["indices"]?.jsonArray?.forEach { index ->
                                db.execSQL(index.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                            }
                        }
                        database["setupQueries"]!!.jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
                    }

                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.execSQL(
            """INSERT INTO products (id, organizationId, categoryId, categoryName, name, sku, barcode, brand, unit,
               purchasePrice, sellingPrice, taxRate, minStock, status, createdAt, updatedAt, syncedAt)
               VALUES ('p1', 'org-1', NULL, NULL, 'Napa', NULL, NULL, NULL, 'pcs', 2.0, 2.5, 0.0, 0, 'ACTIVE', NULL, NULL, 0)"""
        )
        helper.close()
    }

    @Test
    fun `migrates products from version 2 to the current one and keeps existing rows`() = runBlocking {
        createVersion2()
        val db = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BebshaDatabase::class.java,
            dbName
        ).addMigrations(BebshaDatabase.MIGRATION_1_2, BebshaDatabase.MIGRATION_2_3, BebshaDatabase.MIGRATION_3_4, BebshaDatabase.MIGRATION_4_5, BebshaDatabase.MIGRATION_5_6, BebshaDatabase.MIGRATION_6_7)
            .allowMainThreadQueries()
            .build()

        val product = db.productDao().getProductById("p1", "org-1")!!
        assertEquals("Napa", product.name)
        assertFalse(product.trackBatch)
        assertFalse(product.requiresPrescription)
        assertNull(product.genericName)
        assertNull(product.unitsJson)
        assertNull(product.metalType)
        assertNull(product.weightGrams)
        assertTrue(product.trackStock)
        assertFalse(product.trackSerial)
        assertNull(product.warrantyMonths)
        assertNull(product.variantGroup)
        assertNull(product.wholesalePrice)
        db.close()
    }
}
