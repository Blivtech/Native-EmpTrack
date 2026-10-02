package com.blivtech.emptrack.data.model

// GET (list by date) + SAVE body — one entry per employee/day with nested products→works.
// FRESH: entryNo = "" (insert). EXISTING: entryNo present (update).
data class ProductEntryData(
    var companyCode: String = "",
    var btCode: String = "",
    var entryNo: String = "",            // "" => create, value => update
    var empCode: String = "",
    var entryDate: String = "",          // yyyy-MM-dd
    var remarks: String = "",
    var isActive: Boolean = true,
    var createdBy: String = "",
    var products: List<EntryProduct> = emptyList()
)

data class EntryProduct(
    var productCode: String = "",
    var works: List<EntryWork> = emptyList()
)

data class EntryWork(
    var processCode: String = "",
    var quantity: Double = 0.0,
    var rate: Double = 0.0,
    var amount: Double = 0.0,
    var isActive: Boolean = true
)
