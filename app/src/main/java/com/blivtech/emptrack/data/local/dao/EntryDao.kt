package com.blivtech.emptrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.blivtech.emptrack.data.local.EntryWorkEntity
import com.blivtech.emptrack.data.local.ProductEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    // header per employee/day
    @Query("SELECT * FROM product_entry WHERE companyCode=:c AND btCode=:b AND empCode=:emp AND entryDate=:d LIMIT 1")
    suspend fun getHeader(c: String, b: String, emp: String, d: String): ProductEntryEntity?

    @Query("SELECT * FROM product_entry WHERE companyCode=:c AND btCode=:b AND entryDate=:d")
    fun observeHeadersByDate(c: String, b: String, d: String): Flow<List<ProductEntryEntity>>

    @Query("SELECT * FROM product_entry_work WHERE companyCode=:c AND btCode=:b AND empCode=:emp AND entryDate=:d")
    suspend fun getWorks(c: String, b: String, emp: String, d: String): List<EntryWorkEntity>

    @Query("SELECT * FROM product_entry_work WHERE companyCode=:c AND btCode=:b AND entryDate=:d")
    fun observeWorksByDate(c: String, b: String, d: String): Flow<List<EntryWorkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertHeader(h: ProductEntryEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertWorks(w: List<EntryWorkEntity>)

    @Query("DELETE FROM product_entry_work WHERE companyCode=:c AND btCode=:b AND empCode=:emp AND entryDate=:d")
    suspend fun clearWorks(c: String, b: String, emp: String, d: String)

    @Transaction
    suspend fun saveEntry(h: ProductEntryEntity, works: List<EntryWorkEntity>) {
        upsertHeader(h)
        clearWorks(h.companyCode, h.btCode, h.empCode, h.entryDate)
        upsertWorks(works)
    }

    // replace whole day after a server sync
    @Query("DELETE FROM product_entry WHERE companyCode=:c AND btCode=:b AND entryDate=:d")
    suspend fun deleteHeadersByDate(c: String, b: String, d: String)
    @Query("DELETE FROM product_entry_work WHERE companyCode=:c AND btCode=:b AND entryDate=:d")
    suspend fun deleteWorksByDate(c: String, b: String, d: String)
}