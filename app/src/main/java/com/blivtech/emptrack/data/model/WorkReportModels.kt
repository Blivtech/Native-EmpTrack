package com.blivtech.emptrack.data.model

data class WorkReport(
    val companyCode: String = "",
    val btCode: String = "",
    val fromDate: String = "",
    val toDate: String = "",
    val totalEmployees: Int = 0,
    val totalDays: Int = 0,
    val totalQuantity: Double = 0.0,
    val totalAmount: Double = 0.0,
    val employees: List<ReportEmployee> = emptyList()
)

data class ReportEmployee(
    val empCode: String = "",
    val empName: String = "",
    val salaryType: Int? = null,       // 1 Daily / 2 Weekly / 3 Monthly
    val daysWorked: Int = 0,
    val totalQuantity: Double = 0.0,
    val totalAmount: Double = 0.0,
    val days: List<ReportDay> = emptyList()
)

data class ReportDay(
    val entryDate: String = "",
    val dayTotal: Double = 0.0,
    val lines: List<ReportLine> = emptyList()
)

data class ReportLine(
    val productCode: String = "",
    val productName: String = "",
    val processCode: String = "",
    val processName: String = "",
    val quantity: Double = 0.0,
    val rate: Double = 0.0,
    val amount: Double = 0.0
)
