package com.bebshaos.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.bebshaos.app.data.local.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    @Query("SELECT * FROM customers WHERE organizationId = :organizationId AND status != 'ARCHIVED' ORDER BY name ASC")
    fun getCustomersFlow(organizationId: String): Flow<List<CustomerEntity>>

    @Query("""
        SELECT * FROM customers 
        WHERE organizationId = :organizationId 
          AND status != 'ARCHIVED'
          AND (name LIKE '%' || :query || '%' 
               OR customerCode LIKE '%' || :query || '%' 
               OR phone LIKE '%' || :query || '%' 
               OR email LIKE '%' || :query || '%')
        ORDER BY name ASC
    """)
    fun searchCustomersFlow(organizationId: String, query: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id AND organizationId = :organizationId")
    suspend fun getCustomerById(id: String, organizationId: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE organizationId = :organizationId")
    suspend fun getCustomersList(organizationId: String): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: String)

    @Query("""
        DELETE FROM customers 
        WHERE organizationId = :organizationId 
          AND id LIKE 'cust_client_%' 
          AND (
              (phone IS NOT NULL AND phone != '' AND phone IN (SELECT phone FROM customers WHERE organizationId = :organizationId AND id NOT LIKE 'cust_client_%'))
              OR name IN (SELECT name FROM customers WHERE organizationId = :organizationId AND id NOT LIKE 'cust_client_%')
          )
    """)
    suspend fun cleanupDuplicateClientCustomers(organizationId: String)

    @Query("DELETE FROM customers WHERE organizationId = :organizationId")
    suspend fun deleteCustomersByOrg(organizationId: String)

    @Transaction
    suspend fun replaceOrganizationCustomers(organizationId: String, customers: List<CustomerEntity>) {
        deleteCustomersByOrg(organizationId)
        upsertCustomers(customers)
    }
}
