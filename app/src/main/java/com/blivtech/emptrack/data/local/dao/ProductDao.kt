package com.blivtech.emptrack.data.local.dao

import androidx.room.*
import com.blivtech.emptrack.data.local.entity.ProcessEntity
import com.blivtech.emptrack.data.local.entity.ProductEntity
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Transaction
    @Query("SELECT * FROM product WHERE companyCode=:company AND btCode=:bt ORDER BY updatedAt DESC")
    fun observeProducts(company: String, bt: String): Flow<List<ProductWithProcesses>>

    @Transaction
    @Query("SELECT * FROM product WHERE companyCode=:company AND btCode=:bt AND localId=:localId LIMIT 1")
    suspend fun getProduct(company: String, bt: String, localId: String): ProductWithProcesses?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(p: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProcesses(list: List<ProcessEntity>)

    @Query("DELETE FROM product_process WHERE companyCode=:company AND btCode=:bt AND productLocalId=:localId")
    suspend fun clearProcesses(company: String, bt: String, localId: String)

    @Query("DELETE FROM product WHERE companyCode=:company AND btCode=:bt AND localId=:localId")
    suspend fun deleteProduct(company: String, bt: String, localId: String)

    @Transaction
    suspend fun saveProductWithProcesses(p: ProductEntity, procs: List<ProcessEntity>) {
        upsertProduct(p)
        clearProcesses(p.companyCode, p.btCode, p.localId)
        upsertProcesses(procs)
    }

    // replace the whole local set after a server sync
    @Query("DELETE FROM product WHERE companyCode=:company AND btCode=:bt")
    suspend fun deleteAllProducts(company: String, bt: String)
    @Query("DELETE FROM product_process WHERE companyCode=:company AND btCode=:bt")
    suspend fun deleteAllProcesses(company: String, bt: String)
    @Query("DELETE FROM product WHERE  btCode=:bt")
    suspend fun deleteAllProducts( bt: String)
    @Query("DELETE FROM product_process WHERE  btCode=:bt")
    suspend fun deleteAllProcesses(bt: String)
    @Query("SELECT * FROM product WHERE companyCode=:company AND btCode=:bt AND isActive=1 ORDER BY productName")
   suspend fun getActiveProducts(company: String, bt: String): List<ProductWithProcesses>
}
