package com.blivtech.emptrack.data.network

import com.blivtech.emptrack.data.model.AdvanceEmployeeDetailDto
import com.blivtech.emptrack.data.model.AdvanceEntryDto
import com.blivtech.emptrack.data.model.AdvanceEntryRequest
import com.blivtech.emptrack.data.model.AdvanceMonthlyDto
import com.blivtech.emptrack.data.model.AdvanceReportDto
import com.blivtech.emptrack.data.model.AdvanceRequest
import com.blivtech.emptrack.data.model.AdvanceResponse
import com.blivtech.emptrack.data.model.ApiResponse
import com.blivtech.emptrack.data.model.AttendanceEmployeeDto
import com.blivtech.emptrack.data.model.AttendanceRequest
import com.blivtech.emptrack.data.model.AttendanceResponse
import com.blivtech.emptrack.data.model.BonusEntryDto
import com.blivtech.emptrack.data.model.BonusEntryRequest
import com.blivtech.emptrack.data.model.BonusMonthlyDto
import com.blivtech.emptrack.data.model.BonusRequest
import com.blivtech.emptrack.data.model.BonusResponse
import com.blivtech.emptrack.data.model.BulkSaveWorkEntryRequestDto
import com.blivtech.emptrack.data.model.LoginRequest
import com.blivtech.emptrack.data.model.LoginResponse
import com.blivtech.emptrack.data.model.RegisterRequest
import com.blivtech.emptrack.data.model.CompanyRequest
import com.blivtech.emptrack.data.model.CompanyData
import com.blivtech.emptrack.data.model.ContractEntryRequest
import com.blivtech.emptrack.data.model.ContractProductRequest
import com.blivtech.emptrack.data.model.DailyReportSummaryDto
import com.blivtech.emptrack.data.model.DateEntrySummary
import com.blivtech.emptrack.data.model.DayTotalDto
import com.blivtech.emptrack.data.model.DepartmentRequest
import com.blivtech.emptrack.data.model.DepartmentResponse
import com.blivtech.emptrack.data.model.DesignationRequest
import com.blivtech.emptrack.data.model.DesignationResponse
import com.blivtech.emptrack.data.model.Earnings
import com.blivtech.emptrack.data.model.EmpAdvance
import com.blivtech.emptrack.data.model.EmpAttendance
import com.blivtech.emptrack.data.model.EmpBonus
import com.blivtech.emptrack.data.model.EmpOvertime
import com.blivtech.emptrack.data.model.EmpSalaryHistory
import com.blivtech.emptrack.data.model.EmpWork
import com.blivtech.emptrack.data.model.EmployeeRequest
import com.blivtech.emptrack.data.model.EmployeeResponse
import com.blivtech.emptrack.data.model.EmployeeWeeklyDetailDto
import com.blivtech.emptrack.data.model.FirebaseLoginRequest
import com.blivtech.emptrack.data.model.MasterResponse
import com.blivtech.emptrack.data.model.MissedData
import com.blivtech.emptrack.data.model.MonthlyEmployeeDetailDto
import com.blivtech.emptrack.data.model.MonthlyReportDto
import com.blivtech.emptrack.data.model.MonthlyShiftReportDto
import com.blivtech.emptrack.data.model.OverallEmployeeDetail
import com.blivtech.emptrack.data.model.OvertimeEntryDto
import com.blivtech.emptrack.data.model.OvertimeEntryRequest
import com.blivtech.emptrack.data.model.OvertimeMonthlyDto
import com.blivtech.emptrack.data.model.OvertimeRequest
import com.blivtech.emptrack.data.model.OvertimeResponse
import com.blivtech.emptrack.data.model.PlansResponse
import com.blivtech.emptrack.data.model.ProductData
import com.blivtech.emptrack.data.model.ProductDto
import com.blivtech.emptrack.data.model.ProductEntryData
import com.blivtech.emptrack.data.model.ProductRequestDto
import com.blivtech.emptrack.data.model.ResetPasswordRequest
import com.blivtech.emptrack.data.model.SalaryList
import com.blivtech.emptrack.data.model.SettleRequest
import com.blivtech.emptrack.data.model.ShiftStatusResponse
import com.blivtech.emptrack.data.model.SubHistoryResponse
import com.blivtech.emptrack.data.model.SubStatus
import com.blivtech.emptrack.data.model.SubscribeRequest
import com.blivtech.emptrack.data.model.WeeklyOverallDetail
import com.blivtech.emptrack.data.model.WeeklyOverallReportDto
import com.blivtech.emptrack.data.model.WeeklyShiftReportDto
import com.blivtech.emptrack.data.model.WorkEntryDto
import com.blivtech.emptrack.data.model.WorkEntryResponse
import com.blivtech.emptrack.data.model.WorkReport
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.PUT
import retrofit2.http.DELETE
import retrofit2.http.Path

interface ApiService {

    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<ApiResponse<Any>>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<LoginResponse>>

    @GET("api/master")
    suspend fun getMasterData(
        @Query("btCode") btCode: String
    ): Response<MasterResponse>

    @POST("api/companies/save")
    suspend fun createCompany(
        @Body request: CompanyRequest
    ): Response<ApiResponse<CompanyData>>

    @PUT("api/companies/update/{companyCode}")
    suspend fun updateCompany(
        @Path("companyCode") companyCode: String,
        @Body request: CompanyRequest
    ): Response<ApiResponse<CompanyData>>

    @DELETE("api/company/{id}")
    suspend fun deleteCompany(
        @Path("id") id: Long
    ): Response<ApiResponse<Any>>

    @GET("api/employee")
    suspend fun getEmployees(
        @Query("btCode") btCode: String,
        @Query("companyId") companyId: Long
    ): Response<ApiResponse<List<EmployeeRequest>>>

    @POST("api/employees/save")
    suspend fun createEmployee(
        @Body request: EmployeeRequest
    ): Response<ApiResponse<EmployeeResponse>>


    @PUT("api/employees/{empCode}/{companyCode}")
    suspend fun updateEmployee(
        @Path("empCode") empCode: String,
        @Path("companyCode") companyCode: String,
        @Body request: EmployeeRequest
    ): Response<ApiResponse<EmployeeResponse>>


    @DELETE("api/employees/{empCode}")
    suspend fun deleteEmployee(
        @Path("empCode") empCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<Any>>


    @POST("api/attendance/mark")
    suspend fun markAttendance(
        @Body request: AttendanceRequest
    ): Response<ApiResponse<AttendanceResponse>>

    @PUT("api/attendance/update/{attendanceId}")
    suspend fun updateAttendance(
        @Path("attendanceId") attendanceId: String,
        @Body request: AttendanceRequest
    ): Response<ApiResponse<AttendanceResponse>>

    @GET("api/attendance/{attendanceId}")
    suspend fun getAttendanceById(
        @Path("attendanceId") attendanceId: String
    ): Response<ApiResponse<AttendanceResponse>>


    @GET("api/attendance/check")
    suspend fun checkAttendance(
        @Query("btCode") btCode: String,
        @Query("companyId") companyId: String,
        @Query("shiftId") shiftId: String,
        @Query("date") date: String
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("api/attendance/today")
    suspend fun getTodayStatus(
        @Query("btCode") btCode: String,
        @Query("companyId") companyId: String,
        @Query("date") date: String
    ): Response<ApiResponse<List<ShiftStatusResponse>>>


    @POST("api/overtime/add")
    suspend fun addOvertime(
        @Body request: OvertimeRequest
    ): Response<ApiResponse<String>>

    @POST("api/advance/add")
    suspend fun addAdvance(
        @Body request: AdvanceRequest
    ): Response<ApiResponse<String>>

    @POST("api/bonus/add")
    suspend fun addBonus(
        @Body request: BonusRequest
    ): Response<ApiResponse<String>>


    @GET("api/reports/attendance/monthly/employee/overall")
    suspend fun overall(
        @Query("companyCode") companyCode: String,
        @Query("btCode") btCode: String,
        @Query("empCode") empCode: String,
        @Query("month") month: String
    ): Response<ApiResponse<OverallEmployeeDetail>>

    @GET("api/reports/attendance/weekly/employee/overall")
    suspend fun overalll(
        @Query("companyCode") companyCode: String,
        @Query("btCode") btCode: String,
        @Query("empCode") empCode: String,
        @Query("weekStart") weekStart: String
    ): Response<ApiResponse<WeeklyOverallDetail>>

    // ─── Products ───────────────────────────────


// ─── Work Entries ────────────────────────────
//
//    @POST("api/work/add")
//    suspend fun addWorkEntry(
//        @Body request: WorkEntryRequest
//    ): Response<ApiResponse<String>>

    @GET("api/work")
    suspend fun getWorkEntries(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("date") date: String? = null,
        @Query("month") month: String? = null
    ): Response<ApiResponse<List<WorkEntryResponse>>>

    // ✅ Contract Wage APIs
    @POST("api/contract-products/add")
    suspend fun addContractProduct(
        @Body request: ContractProductRequest
    ): Response<ApiResponse<Any>>

    @POST("api/contract-entries/add")
    suspend fun addContractEntries(
        @Body request: ContractEntryRequest
    ): Response<ApiResponse<Any>>

    @GET("api/contract-entries")
    suspend fun getContractEntries(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String
    ): Response<ApiResponse<List<Any>>>

    // ✅ Daily report APIs
    @GET("api/reports/attendance/daily")
    suspend fun getDailyReport(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("date") date: String
    ): Response<ApiResponse<DailyReportSummaryDto>>

    @GET("api/reports/attendance/daily/employees")
    suspend fun getShiftEmployees(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("date") date: String,
        @Query("shiftCode") shiftCode: String,
        @Query("type") type: String   // PRESENT or LEAVE
    ): Response<ApiResponse<List<AttendanceEmployeeDto>>>


    // ✅ Weekly overall report
    @GET("api/reports/attendance/weekly/overall")
    suspend fun getWeeklyOverallReport(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("weekStart") weekStart: String,
        @Query("weekEnd") weekEnd: String
    ): Response<ApiResponse<WeeklyOverallReportDto>>

    // ✅ Weekly shift report
    @GET("api/reports/attendance/weekly/shift")
    suspend fun getWeeklyShiftReport(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("weekStart") weekStart: String,
        @Query("weekEnd") weekEnd: String,
        @Query("shiftCode") shiftCode: String
    ): Response<ApiResponse<WeeklyShiftReportDto>>

    @GET("api/reports/attendance/weekly/employee-detail")
    suspend fun getEmployeeWeeklyDetail(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("weekStart") weekStart: String,
        @Query("weekEnd") weekEnd: String,
        @Query("shiftCode") shiftCode: String,
        @Query("empCode") empCode: String
    ): Response<ApiResponse<EmployeeWeeklyDetailDto>>

    // ✅ Monthly overall report
    @GET("api/reports/attendance/monthly")
    suspend fun getMonthlyReport(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String   // "2026-06"
    ): Response<ApiResponse<MonthlyReportDto>>

    // ✅ Monthly shift wise report
    @GET("api/reports/attendance/monthly/shift")
    suspend fun getMonthlyShiftReport(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String,
        @Query("shiftCode") shiftCode: String
    ): Response<ApiResponse<MonthlyShiftReportDto>>

    // ✅ Monthly employee detail
    @GET("api/reports/attendance/monthly/employee-detail")
    suspend fun getMonthlyEmployeeDetail(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String,
        @Query("shiftCode") shiftCode: String,
        @Query("empCode") empCode: String
    ): Response<ApiResponse<MonthlyEmployeeDetailDto>>


    // ✅ Advance report — month wise
    @GET("api/reports/advance")
    suspend fun getAdvanceReport(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String
    ): Response<ApiResponse<AdvanceReportDto>>

    // ✅ Employee advance detail
    @GET("api/reports/advance/employee-detail")
    suspend fun getAdvanceEmployeeDetail(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String,
        @Query("empCode") empCode: String
    ): Response<ApiResponse<AdvanceEmployeeDetailDto>>


    // ─── Advance ───────────────────────────
    @GET("api/reports/advance")
    suspend fun getAdvanceList(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String
    ): Response<ApiResponse<AdvanceMonthlyDto>>

    @PUT("api/reports/advance/{advanceId}")
    suspend fun updateAdvance(
        @Path("advanceId") advanceId: String,
        @Body request: AdvanceEntryRequest
    ): Response<ApiResponse<AdvanceEntryDto>>

    @DELETE("api/reports/advance/{advanceId}")
    suspend fun deleteAdvance(
        @Path("advanceId") advanceId: String,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<Unit>>

    // ─── Bonus ─────────────────────────────
    @GET("api/reports/bonus")
    suspend fun getBonusList(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String
    ): Response<ApiResponse<BonusMonthlyDto>>

    @PUT("api/reports/bonus/{bonusId}")
    suspend fun updateBonus(
        @Path("bonusId") bonusId: String,
        @Body request: BonusEntryRequest
    ): Response<ApiResponse<BonusEntryDto>>

    @DELETE("api/reports/bonus/{bonusId}")
    suspend fun deleteBonus(
        @Path("bonusId") bonusId: String,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<Unit>>

    // ─── Overtime ──────────────────────────
    @GET("api/reports/overtime")
    suspend fun getOvertimeList(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("month") month: String
    ): Response<ApiResponse<OvertimeMonthlyDto>>

    @PUT("api/reports/overtime/{otId}")
    suspend fun updateOvertime(
        @Path("otId") otId: String,
        @Body request: OvertimeEntryRequest
    ): Response<ApiResponse<OvertimeEntryDto>>

    @DELETE("api/reports/overtime/{otId}")
    suspend fun deleteOvertime(
        @Path("otId") otId: String,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<Unit>>

    @POST("api/designations/save")
    suspend fun saveDesignation(
        @Body body: DesignationRequest
    ): Response<ApiResponse<DesignationResponse>>

    @POST("api/departments/save")
    suspend fun saveDepartment(
        @Body body: DepartmentRequest
    ): Response<ApiResponse<DepartmentResponse>>

    // ① Which employees already have an entry on this date (indicator source)
    @GET("api/v1/work-entries/summary")
    suspend fun getDateEntrySummary(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Query("entryDate") entryDate: String
    ): Response<ApiResponse<List<DateEntrySummary>>>

    // ② Full entry for EDIT prefill
    @GET("api/v1/work-entries/{entryId}")
    suspend fun getWorkEntry(
        @Path("entryId") entryId: String,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<WorkEntryResponse>>

//    // ③ Update existing entry
//    @PUT("api/v1/work-entries/{entryId}")
//    suspend fun updateWorkEntry(
//        @Path("entryId") entryId: String,
//        @Body request: WorkEntryRequest
//    ): Response<ApiResponse<String>>

    // ④ Delete (soft delete -> status = 0 server side)
    @DELETE("api/v1/work-entries/{entryId}")
    suspend fun deleteWorkEntry(
        @Path("entryId") entryId: String,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<String>>

    @POST("api/v1/products")
    suspend fun createProduct(
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Body body: ProductRequestDto
    ): Response<ApiResponse<ProductDto>>

    @PUT("api/v1/products/{id}")
    suspend fun updateProduct(
        @Path("id") id: Long,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String,
        @Body body: ProductRequestDto
    ): Response<ApiResponse<ProductDto>>

    @DELETE("api/v1/products/{id}")
    suspend fun deleteProduct(
        @Path("id") id: Long,
        @Query("btCode") btCode: String,
        @Query("companyCode") companyCode: String
    ): Response<ApiResponse<Any>>


    @GET("api/work-entries/{companyCode}")
    suspend fun getEntries(
        @Path("companyCode") companyCode: String,
        @Query("employeeId") employeeId: Long,
        @Query("date") date: String
    ): Response<ApiResponse<List<WorkEntryDto>>>

    @POST("api/work-entries/{companyCode}/bulk")
    suspend fun saveEntries(
        @Path("companyCode") companyCode: String,
        @Query("btCode") btCode: String,
        @Body body: BulkSaveWorkEntryRequestDto
    ): Response<ApiResponse<List<WorkEntryDto>>>

    @GET("api/work-entries/{companyCode}/day-totals")
    suspend fun getDayTotals(
        @Path("companyCode") companyCode: String,
        @Query("date") date: String
    ): Response<ApiResponse<List<DayTotalDto>>>


    @POST("api/product/save")
    suspend fun save(@Body data: ProductData): Response<ProductData>

    @GET("api/product/getProductDetails")
    suspend fun getProductDetails(
        @Query("companyCode") companyCode: String,
        @Query("btCode") btCode: String
    ): Response<List<ProductData>>

    @DELETE("api/product/delete/{productCode}")
    suspend fun delete(
        @Path("productCode") productCode: String,
        @Query("companyCode") companyCode: String,
        @Query("btCode") btCode: String
    ): Response<String>

    @POST("api/product-entry/save")
    suspend fun save(@Body data: ProductEntryData): Response<ApiResponse<String>>   // data is "" or entryNo

    // GET by date — wrapped: { code, message, data:[ ... ] }
    @GET("api/product-entry/by-date")
    suspend fun getByDate(
        @Query("companyCode") companyCode: String,
        @Query("btCode") btCode: String,
        @Query("entryDate") entryDate: String
    ): Response<ApiResponse<List<ProductEntryData>>>

    @GET("api/product-entry/report/range")
    suspend fun rangeReport(
        @Query("companyCode") companyCode: String,
        @Query("btCode") btCode: String,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String
    ): Response<ApiResponse<WorkReport>>


    @GET("api/attendance/view/{empCode}/attendance")
    suspend fun attendance(
        @Path("empCode") e: String,
        @Query("companyCode") c: String,
        @Query("btCode") b: String,
        @Query("fromDate") from: String,
        @Query("toDate") to: String
    ): Response<ApiResponse<EmpAttendance>>


    @GET("api/product-entry/view/{empCode}/work")
    suspend fun work(
        @Path("empCode") e: String,
        @Query("companyCode") c: String,
        @Query("btCode") b: String,
        @Query("fromDate") from: String,
        @Query("toDate") to: String
    ): Response<ApiResponse<EmpWork>>

    @GET("api/advance/view/{empCode}/advance")
    suspend fun advance(
        @Path("empCode") e: String,
        @Query("companyCode") c: String,
        @Query("btCode") b: String,
        @Query("fromDate") from: String,
        @Query("toDate") to: String
    ): Response<ApiResponse<EmpAdvance>>

    @GET("api/overtime/view/{empCode}/overtime")
    suspend fun overtime(
        @Path("empCode") e: String,
        @Query("companyCode") c: String,
        @Query("btCode") b: String,
        @Query("fromDate") from: String,
        @Query("toDate") to: String
    ): Response<ApiResponse<EmpOvertime>>

    @GET("api/bonus/view/{empCode}/bonus")
    suspend fun bonus(
        @Path("empCode") e: String,
        @Query("companyCode") c: String,
        @Query("btCode") b: String,
        @Query("fromDate") from: String,
        @Query("toDate") to: String
    ): Response<ApiResponse<EmpBonus>>

    @GET("api/salary/list")
    suspend fun list(
        @Query("companyCode") c: String, @Query("btCode") b: String,
        @Query("paidType") paidType: Int, @Query("fromDate") from: String, @Query("toDate") to: String
    ): Response<ApiResponse<SalaryList>>

    @GET("api/salary/earnings")
    suspend fun earnings(
        @Query("companyCode") c: String, @Query("btCode") b: String,
        @Query("empCode") emp: String, @Query("fromDate") from: String, @Query("toDate") to: String
    ): Response<ApiResponse<Earnings>>

    @POST("api/salary/settle")
    suspend fun settle(@Body req: SettleRequest): Response<ApiResponse<String>>

    @POST("api/salary/void/{settlementId}")
    suspend fun voidSettlement(@Path("settlementId") id: String, @Query("reason") reason: String?): Response<ApiResponse<String>>

    @retrofit2.http.GET("api/salary/employee-summary")
    suspend fun employeeSummary(
        @retrofit2.http.Query("companyCode") c: String, @retrofit2.http.Query("btCode") b: String,
        @retrofit2.http.Query("empCode") emp: String, @retrofit2.http.Query("year") year: Int?
    ): retrofit2.Response<ApiResponse<com.blivtech.emptrack.data.model.EmpSalarySummary>>

    @retrofit2.http.GET("api/salary/employee-history")
    suspend fun employeeHistory(
        @retrofit2.http.Query("companyCode") c: String, @retrofit2.http.Query("btCode") b: String,
        @retrofit2.http.Query("empCode") emp: String
    ): retrofit2.Response<ApiResponse<com.blivtech.emptrack.data.model.EmpSalaryHistory>>

    @retrofit2.http.GET("api/salary/settlement/{settlementId}")
    suspend fun settlement(@retrofit2.http.Path("settlementId") id: String):
            retrofit2.Response<ApiResponse<com.blivtech.emptrack.data.model.SettlementView>>


    @GET("api/missed")
    suspend fun missed(
        @Query("companyCode") c: String,
        @Query("btCode") b: String,
        @Query("month") month: String   // yyyy-MM
    ): Response<ApiResponse<MissedData>>

    @POST("api/auth/login/firebase")
    suspend fun loginFirebase(
        @Body request: FirebaseLoginRequest
    ): Response<ApiResponse<LoginResponse>>

    @POST("api/auth/forgot/reset")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequest
    ): Response<ApiResponse<String>>


    @GET("api/subscription/plans")
    suspend fun getPlans(): Response<ApiResponse<PlansResponse>>

    @GET("api/subscription/status")
    suspend fun getStatus(@Query("btCode") btCode: String): Response<ApiResponse<SubStatus>>

    @POST("api/subscription/subscribe")
    suspend fun subscribe(@Body req: SubscribeRequest): Response<ApiResponse<SubStatus>>

    @POST("api/subscription/mark-paid")
    suspend fun markPaid(@Body req: SubscribeRequest): Response<ApiResponse<SubStatus>>

    @GET("api/subscription/history")
    suspend fun getHistory(@Query("btCode") btCode: String): Response<ApiResponse<SubHistoryResponse>>

}







