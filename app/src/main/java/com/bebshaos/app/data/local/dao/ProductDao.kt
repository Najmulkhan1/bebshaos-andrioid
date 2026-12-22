package com.bebshaos.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.bebshaos.app.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query("SELECT * FROM products WHERE organizationId = :organizationId AND (status IS NULL OR UPPER(status) != 'DISCONTINUED') ORDER BY name ASC")
    fun getProductsFlow(organizationId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE organizationId = :organizationId AND categoryId = :categoryId AND (status IS NULL OR UPPER(status) != 'DISCONTINUED') ORDER BY name ASC")
    fun getProductsByCategoryFlow(organizationId: String, categoryId: String): Flow<List<ProductEntity>>

    @Query("""
        SELECT * FROM products 
        WHERE organizationId = :organizationId 
          AND (status IS NULL OR UPPER(status) != 'DISCONTINUED')
          AND (name LIKE '%' || :query || '%' 
               OR sku LIKE '%' || :query || '%' 
               OR barcode LIKE '%' || :query || '%' 
               OR brand LIKE '%' || :query || '%'
               OR genericName LIKE '%' || :query || '%'
               OR unitsJson LIKE '%"barcode":"' || :query || '"%')
        ORDER BY name ASC
    """)
    fun searchProductsFlow(organizationId: String, query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id AND organizationId = :organizationId")
    suspend fun getProductById(id: String, organizationId: String): ProductEntity?

    @Query("SELECT * FROM products WHERE organizationId = :organizationId")
    suspend fun getProductsList(organizationId: String): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)

    @Query("DELETE FROM products WHERE id IN (:ids)")
    suspend fun deleteProductsByIds(ids: List<String>)

    @Query("""
        DELETE FROM products 
        WHERE organizationId = :organizationId 
          AND id LIKE 'prod_client_%' 
          AND (
              (sku IS NOT NULL AND sku != '' AND sku IN (SELECT sku FROM products WHERE organizationId = :organizationId AND id NOT LIKE 'prod_client_%'))
              OR (barcode IS NOT NULL AND barcode != '' AND barcode IN (SELECT barcode FROM products WHERE organizationId = :organizationId AND id NOT LIKE 'prod_client_%'))
              OR name IN (SELECT name FROM products WHERE organizationId = :organizationId AND id NOT LIKE 'prod_client_%')
          )
    """)
    suspend fun cleanupDuplicateClientProducts(organizationId: String)

    @Query("DELETE FROM products WHERE organizationId = :organizationId")
    suspend fun deleteProductsByOrg(organizationId: String)

    @Transaction
    suspend fun replaceOrganizationProducts(organizationId: String, products: List<ProductEntity>) {
        deleteProductsByOrg(organizationId)
        upsertProducts(products)
    }
}
