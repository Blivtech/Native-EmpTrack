package com.blivtech.emptrack.data.model

data class OverallEmployeeDetail(
    val empCode: String = "",
    val empName: String = "",
    val deptName: String = "",
    val month: String = "",              // "September 2026" (label) or "2026-09"
    val present: Double = 0.0,
    val leave: Double = 0.0,
    val holiday: Int = 0,
    val weekOff: Int = 0,
    val attendancePercent: Int = 0,
    val shifts: List<ShiftBreak> = emptyList(),        // per-shift split (Overall-only)
    val presentDates: List<DateItem> = emptyList(),    // shift-tagged
    val absentDates: List<DateItem> = emptyList(),
    val holidayWeekOffDates: List<DateItem> = emptyList()
)

data class ShiftBreak(
    val shiftName: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val present: Double = 0.0,
    val leave: Double = 0.0,
    val holiday: Int = 0,
    val total: Double = 0.0
)

data class DateItem(
    val date: String = "",       // "9 Sep" (label) or "2026-09-09"
    val weekday: String = "",    // "Wed"
    val shiftName: String = "",   // "Day Shift" / "Night Shift" (blank for holiday/weekoff)
    val halfDay: Boolean = false   // "Day Shift" / "Night Shift" (blank for holiday/weekoff)
)
