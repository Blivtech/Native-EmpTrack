package com.blivtech.emptrack.data.model

data class WeeklyOverallDetail(
    val empCode: String = "",
    val empName: String = "",
    val deptName: String = "",
    val weekLabel: String = "",          // "Week 2 · September 2026"
    val present: Double = 0.0,
    val leave: Double = 0.0,
    val holiday: Int = 0,
    val weekOff: Int = 0,
    val attendancePercent: Int = 0,
    val days: List<WeekDay> = emptyList(),      // exactly the 7 day headers, in order
    val shifts: List<WeekShiftRow> = emptyList() // one row per shift (dynamic count)
)

data class WeekDay(
    val weekday: String = "",   // "Mon"
    val dayNum: String = "",    // "7"
    val highlight: Boolean = false
)

data class WeekShiftRow(
    val shiftName: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val present: Double = 0.0,
    val leave: Double = 0.0,
    val holiday: Int = 0,
    val total: Double = 0.0,
    // cells aligned 1:1 with days[]  (status: 1 Present/Working, 2 WeekOff, 3 Leave, 4 Holiday, 0 none)
    val cells: List<Int> = emptyList()
)
