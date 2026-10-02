package com.blivtech.emptrack.data.repo

import com.blivtech.emptrack.data.local.*
import com.blivtech.emptrack.data.model.*
import java.util.UUID

// network -> room (flatten products→works into work rows)
fun ProductEntryData.toEntities(): Pair<ProductEntryEntity, List<EntryWorkEntity>> {
    val header = ProductEntryEntity(
        companyCode = companyCode, btCode = btCode, empCode = empCode, entryDate = entryDate,
        entryNo = entryNo, remarks = remarks, isActive = isActive, createdBy = createdBy,
        synced = entryNo.isNotBlank()
    )
    val works = products.flatMap { p ->
        p.works.map { w ->
            EntryWorkEntity(
                companyCode = companyCode, btCode = btCode, empCode = empCode, entryDate = entryDate,
                localLineId = UUID.randomUUID().toString(),
                productCode = p.productCode, processCode = w.processCode,
                quantity = w.quantity, rate = w.rate, amount = w.amount, isActive = w.isActive
            )
        }
    }
    return header to works
}

// room -> network (regroup work rows by productCode into products→works)
fun buildRequest(header: ProductEntryEntity, works: List<EntryWorkEntity>): ProductEntryData {
    val products = works
        .filter { it.isActive }
        .groupBy { it.productCode }
        .map { (productCode, rows) ->
            EntryProduct(
                productCode = productCode,
                works = rows.map { r ->
                    EntryWork(
                        processCode = r.processCode, quantity = r.quantity,
                        rate = r.rate, amount = r.amount, isActive = r.isActive
                    )
                }
            )
        }
    return ProductEntryData(
        companyCode = header.companyCode, btCode = header.btCode,
        entryNo = header.entryNo,                 // "" => create, value => update
        empCode = header.empCode, entryDate = header.entryDate,
        remarks = header.remarks, isActive = header.isActive, createdBy = header.createdBy,
        products = products
    )
}
