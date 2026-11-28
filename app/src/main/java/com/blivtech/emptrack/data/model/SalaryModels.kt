package com.blivtech.emptrack.data.model

// GET /api/salary/list
data class SalaryList(
    val paidType: Int = 0,
    val fromDate: String = "",
    val toDate: String = "",
    val totalUnpaid: Double = 0.0,
    val totalPaid: Double = 0.0,
    val employeeCount: Int = 0,
    val employees: List<SalaryRow> = emptyList()
)
data class SalaryRow(
    val empCode: String = "",
    val empName: String = "",
    val calculationType: Int? = null,   // 1 Attendance 2 Work
    val salaryType: Int? = null,        // 1 Daily 2 Fixed
    val netAmount: Double = 0.0,        // paid rows: stored settle amount ; unpaid: computed net
    val pendingAmount: Double = 0.0,
    val status: String = "UNPAID",      // UNPAID / PAID / PARTIAL
    val settlementId: String? = null
)

// GET /api/salary/earnings
data class Earnings(
    val empCode: String = "",
    val empName: String = "",
    val calculationType: Int? = null,
    val salaryType: Int? = null,
    val paidType: Int? = null,
    val salaryAmount: Double = 0.0,
    val fromDate: String = "",
    val toDate: String = "",
    val periodDays: Int = 0,
    val earnings: List<EarningLine> = emptyList(),      // fixed/base/piece + LOP etc (always applied)
    val optionalItems: List<OptionalItem> = emptyList(),// Advance only — checkable (OT & Bonus are auto earnings lines)
    val pendingAdded: Double = 0.0,                     // prior pending auto-added to gross
    val earningsAfterAuto: Double = 0.0,
    val otRefIds: List<String> = emptyList(),
    val bonusRefIds: List<String> = emptyList(),
    val settleDays: List<SettleDay> = emptyList()
)
data class EarningLine(
    val key: String = "",
    val label: String = "",
    val sub: String? = null,
    val amount: Double = 0.0,
    val sign: String = "+"        // "+" or "-"
)
// OT / Advance — shown as checkable line items (checked by default)
data class OptionalItem(
    val key: String = "",                // "OT" | "ADVANCE"
    val label: String = "",
    val sub: String? = null,
    val sign: String = "+",              // OT "+", Advance "-"
    val amount: Double = 0.0,            // OT amount ; Advance default recovery (usually = outstanding)
    val outstanding: Double = 0.0,       // Advance only — the full outstanding
    val partial: Boolean = false,        // Advance = true (amount editable up to outstanding)
    val defaultChecked: Boolean = true,
    val refIds: List<String> = emptyList() // OT row ids / advance ids to consume on pay
)
data class SettleDay(
    val date: String = "",
    val amount: Double = 0.0,
    val source: String = ""
)

// POST /api/salary/settle
data class SettleRequest(
    val companyCode: String, val btCode: String, val empCode: String,
    val calculationType: Int?, val salaryType: Int?, val paidType: Int?,
    val periodFrom: String, val periodTo: String,
    val grossEarnings: Double,
    val autoDeductions: List<Ded>,
    val manualDeductions: List<Ded>,
    val totalDeductions: Double,
    val netPay: Double,
    val settleAmount: Double,   // amount to pay now (<= netPay)
    val settleDays: List<SettleDay>,
    val includedOptional: List<IncludedOptional>,  // ticked OT/advance → server consumes these
    val paidBy: String, val payMode: String
) {
    data class Ded(val type: String, val amount: Double, val remarks: String? = null)
    // which optional items were ticked, with the amount applied and the refIds to mark consumed
    data class IncludedOptional(
        val key: String,          // "OT" | "ADVANCE"
        val amount: Double,       // OT amount ; advance amount actually recovered
        val refIds: List<String>  // rows to mark settled/recovered
    )
}

// ---- employee profile salary view ----
data class EmpSalarySummary(
    val empCode: String = "", val empName: String = "",
    val calculationType: Int? = null, val salaryType: Int? = null, val paidType: Int? = null,
    val salaryAmount: Double = 0.0,
    val earningYtd: Double = 0.0,
    val paidYtd: Double = 0.0, val deductedYtd: Double = 0.0, val pendingAmount: Double = 0.0,
    val periodLabel: String = "", val fromDate: String = "", val toDate: String = "",
    val currentPeriod: List<EarningLine> = emptyList(), val currentNet: Double = 0.0
)
data class EmpSalaryHistory(
    val empCode: String = "",
    val history: List<HistoryRow> = emptyList()
)
data class HistoryRow(
    val settlementId: String = "", val periodLabel: String = "",
    val periodFrom: String = "", val periodTo: String = "",
    val netPay: Double = 0.0, val grossEarnings: Double = 0.0, val totalDeductions: Double = 0.0,
    val previousPending: Double = 0.0, val totalPayable: Double = 0.0,
    val settleAmount: Double = 0.0, val pendingAmount: Double = 0.0,
    val payMode: String? = null, val paidOn: String? = null,
    val status: Int = 1   // 1 PAID, 2 PARTIAL, 0 VOID
)

// ---- settlement detail (GET /api/salary/settlement/{id}) ----
data class SettlementView(
    val settlementId: String = "",
    val empCode: String = "",
    val calculationType: Int? = null,
    val salaryType: Int? = null,
    val paidType: Int? = null,
    val status: Int = 1,                 // 1 PAID, 2 PARTIAL, 0 VOID
    val periodFrom: String = "",
    val periodTo: String = "",
    val payMode: String? = null,
    val paidBy: String? = null,
    val paidOn: String? = null,
    val grossEarnings: Double = 0.0,
    val totalDeductions: Double = 0.0,
    val basePay: Double = 0.0,           // attendance / work / fixed salary
    val otAmount: Double = 0.0,
    val bonusAmount: Double = 0.0,
    val netPay: Double = 0.0,            // this period only
    val previousPending: Double = 0.0,   // carried in from earlier
    val totalPayable: Double = 0.0,      // netPay + previousPending
    val paidAmount: Double = 0.0,
    val pendingAmount: Double = 0.0,     // balance carried to next period
    val days: List<SettleViewDay> = emptyList(),
    val deductions: List<SettleViewDed> = emptyList()
)
data class SettleViewDay(val date: String = "", val amount: Double = 0.0, val source: String = "")
data class SettleViewDed(val type: String = "", val amount: Double = 0.0, val remarks: String? = null)