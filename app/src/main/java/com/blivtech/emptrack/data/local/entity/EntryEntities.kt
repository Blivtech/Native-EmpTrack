package com.blivtech.emptrack.data.local

import androidx.room.*

// Header: one row per employee/day
@Entity(
    tableName = "product_entry",
    primaryKeys = ["companyCode", "btCode", "empCode", "entryDate"]
)
data class ProductEntryEntity(
    val companyCode: String,
    val btCode: String,
    val empCode: String,
    val entryDate: String,
    val entryNo: String,          // "" until server assigns
    val remarks: String,
    val isActive: Boolean,
    val createdBy: String,
    val synced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

// One row per WORK line (product + process). localLineId groups edits.
@Entity(
    tableName = "product_entry_work",
    primaryKeys = ["companyCode", "btCode", "empCode", "entryDate", "localLineId"]
)
data class EntryWorkEntity(
    val companyCode: String,
    val btCode: String,
    val empCode: String,
    val entryDate: String,
    val localLineId: String,      // uuid — the "entry-no" you edit/delete a line by (client side)
    val productCode: String,
    val processCode: String,
    val quantity: Double,
    val rate: Double,
    val amount: Double,
    val isActive: Boolean = true
)

data class EntryWithWorks(
    @Embedded val header: ProductEntryEntity,
    @Relation(
        parentColumn = "empCode",
        entityColumn = "empCode"   // scoped further in the query by date
    )
    val works: List<EntryWorkEntity>
)
