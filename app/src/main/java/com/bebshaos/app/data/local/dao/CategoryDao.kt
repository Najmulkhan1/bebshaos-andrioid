package com.bebshaos.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.bebshaos.app.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories WHERE organizationId = :organizationId AND status != 'ARCHIVED' ORDER BY name ASC")
    fun getCategoriesFlow(organizationId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE organizationId = :organizationId AND (name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%') AND status != 'ARCHIVED' ORDER BY name ASC")
    fun searchCategoriesFlow(organizationId: String, query: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE organizationId = :organizationId")
    suspend fun getCategoriesList(organizationId: String): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id AND organizationId = :organizationId")
    suspend fun getCategoryById(id: String, organizationId: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("""
        DELETE FROM categories 
        WHERE organizationId = :organizationId 
          AND id LIKE 'cat_client_%' 
          AND (
              slug IN (SELECT slug FROM categories WHERE organizationId = :organizationId AND id NOT LIKE 'cat_client_%')
              OR name IN (SELECT name FROM categories WHERE organizationId = :organizationId AND id NOT LIKE 'cat_client_%')
          )
    """)
    suspend fun cleanupDuplicateClientCategories(organizationId: String)

    @Query("DELETE FROM categories WHERE organizationId = :organizationId")
    suspend fun deleteCategoriesByOrg(organizationId: String)

    @Transaction
    suspend fun replaceOrganizationCategories(organizationId: String, categories: List<CategoryEntity>) {
        deleteCategoriesByOrg(organizationId)
        upsertCategories(categories)
    }
}
