package com.blivtech.emptrack.data.repo

import com.blivtech.emptrack.data.local.*
import com.blivtech.emptrack.data.local.entity.ProcessEntity
import com.blivtech.emptrack.data.local.entity.ProductEntity
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.blivtech.emptrack.data.model.*
import java.util.UUID

// ---- network -> room (after a fetch/sync) ----
fun ProductData.toEntities(): Pair<ProductEntity, List<ProcessEntity>> {
    val localId = if (productCode.isNotBlank()) productCode else "tmp_" + UUID.randomUUID()
    val p = ProductEntity(
        companyCode = companyCode, btCode = btCode, localId = localId,
        productCode = productCode, productName = productName,
        categoryCode = categoryCode, productType = productType,
        description = description, isActive = isActive, createdBy = createdBy,
        synced = productCode.isNotBlank()
    )
    val procs = processList.map {
        ProcessEntity(
            companyCode = companyCode, btCode = btCode, productLocalId = localId,
            localProcessId = if (it.processCode.isNotBlank()) it.processCode else "tmp_" + UUID.randomUUID(),
            processCode = it.processCode, processName = it.processName,
            rate = it.rate, rateType = it.rateType, isActive = it.isActive
        )
    }
    return p to procs
}

// ---- room -> network (to POST /save) ----
fun ProductWithProcesses.toRequest(): ProductData = ProductData(
    companyCode = product.companyCode,
    btCode = product.btCode,
    productCode = product.productCode,          // "" for new
    productName = product.productName,
    categoryCode = product.categoryCode,
    productType = product.productType,
    description = product.description,
    isActive = product.isActive,
    createdBy = product.createdBy,
    processList = processes.map {
        ProcessData(
            processCode = it.processCode,        // "" for new
            processName = it.processName,
            rate = it.rate,
            rateType = it.rateType,
            isActive = it.isActive
        )
    }
)
