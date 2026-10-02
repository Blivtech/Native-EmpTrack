package com.blivtech.emptrack.data.model

// Matches the /api/product/save request + /getProductDetails response body
data class ProductData(
    var companyCode: String = "",
    var btCode: String = "",
    var productCode: String = "",
    var productName: String = "",
    var categoryCode: String = "",
    var productType: String = "",
    var description: String = "",
    var isActive: Boolean = true,
    var createdBy: String = "",
    var processList: List<ProcessData> = emptyList()
)

data class ProcessData(
    var processCode: String = "",
    var processName: String = "",
    var rate: Double = 0.0,
    var rateType: String = "",
    var isActive: Boolean = true
)
