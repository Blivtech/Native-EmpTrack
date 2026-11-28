package com.blivtech.emptrack.data.model

// ---- Attendance ----
data class EmpAttendance(
    val empCode: String = "", val empName: String = "", val month: String = "",
    val present: Double = 0.0, val leave: Double =0.0, val holiday: Int = 0, val weekOff: Int = 0,
    val attendancePercent: Int = 0,
    val days: List<AttDay> = emptyList()
)

data class AttDay(val date: String = "", val shifts: List<AttShift> = emptyList())
data class AttShift(
    val shiftCode: String = "", val shiftName: String = "",
    val startTime: String = "", val endTime: String = "",
    val status: Int = 0, val workType: Int = 0, val label: String = ""
)

// ---- Work ----
data class EmpWork(
    val empCode: String = "", val empName: String = "", val month: String = "",
    val days: Int = 0, val totalQuantity: Double = 0.0, val totalAmount: Double = 0.0,
    val entries: List<EmpWorkDay> = emptyList()
)

data class EmpWorkDay(
    val entryDate: String = "",
    val dayTotal: Double = 0.0,
    val lines: List<EmpWorkLine> = emptyList()
)

data class EmpWorkLine(
    val productName: String = "", val processName: String = "",
    val quantity: Double = 0.0, val rate: Double = 0.0, val amount: Double = 0.0
)

// ---- Advance / Overtime / Bonus (list style) ----
data class EmpAdvance(
    val empCode: String = "", val totalAmount: Double = 0.0, val count: Int = 0,
    val entries: List<AdvanceItem> = emptyList()
)

data class AdvanceItem(
    val entryNo: String = "",
    val date: String = "",
    val amount: Double = 0.0,
    val recovered: Double = 0.0,
    val remarks: String = ""
)

data class EmpOvertime(
    val empCode: String = "",
    val totalAmount: Double = 0.0,
    val totalHours: Double = 0.0,
    val count: Int = 0,
    val entries: List<OvertimeItem> = emptyList()
)

data class OvertimeItem(
    val entryNo: String = "",
    val date: String = "",
    val hours: Double = 0.0,
    val rate: Double = 0.0,
    val amount: Double = 0.0,
    val settled: Int = 1,
    val remarks: String = ""
)

data class EmpBonus(
    val empCode: String = "", val totalAmount: Double = 0.0, val count: Int = 0,
    val entries: List<BonusItem> = emptyList()
)

data class BonusItem(
    val entryNo: String = "",
    val date: String = "",
    val bonusType: String = "",
    val amount: Double = 0.0,
    val settled: Int = 1,
    val remarks: String = ""
)
