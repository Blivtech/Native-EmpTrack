package com.blivtech.emptrack.data.local.entity

import androidx.room.*

@Entity(
    tableName = "product",
    primaryKeys = ["companyCode", "btCode", "localId"]
)
data class ProductEntity(
    val companyCode: String,
    val btCode: String,
    // localId = productCode when synced; a temp uuid while unsaved/offline
    val localId: String,
    val productCode: String,      // "" until the server assigns one
    val productName: String,
    val categoryCode: String,
    val productType: String,
    val description: String,
    val isActive: Boolean,
    val createdBy: String,
    val synced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "product_process",
    primaryKeys = ["companyCode", "btCode", "productLocalId", "localProcessId"]
)
data class ProcessEntity(
    val companyCode: String,
    val btCode: String,
    val productLocalId: String,   // FK -> ProductEntity.localId
    val localProcessId: String,   // temp uuid or processCode
    val processCode: String,      // "" until server assigns
    val processName: String,
    val rate: Double,
    val rateType: String,
    val isActive: Boolean
)

// product + its processes for reads
data class ProductWithProcesses(
    @Embedded val product: ProductEntity,
    @Relation(
        parentColumn = "localId",
        entityColumn = "productLocalId"
    )
    val processes: List<ProcessEntity>
)
