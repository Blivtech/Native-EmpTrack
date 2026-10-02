package com.blivtech.emptrack.data.model

data class MissedData(
    val month: String = "",
    val fromDate: String = "",
    val toDate: String = "",
    val attendanceCount: Int = 0,
    val workEntryCount: Int = 0,
    val attendance: List<MissedDay> = emptyList(),
    val workEntry: List<MissedDay> = emptyList()
)
data class MissedDay(
    val date: String = "",      // yyyy-MM-dd
    val weekday: String = ""    // MON..SUN
)
