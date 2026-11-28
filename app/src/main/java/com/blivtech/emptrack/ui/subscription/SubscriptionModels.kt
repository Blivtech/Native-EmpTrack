package com.blivtech.emptrack.data.model

data class PlansResponse(val plans: List<PlanPrice> = emptyList())
data class PlanPrice(
    val plan: String, val billingCycle: String,
    val basePrice: Double = 0.0, val discountPercent: Double = 0.0,
    val finalPrice: Double = 0.0, val cycleMonths: Int = 0
)

data class SubStatus(
    val btCode: String = "",
    val plan: String = "NONE",
    val billingCycle: String? = null,
    val startDate: String? = null,
    val expiryDate: String? = null,
    val status: String = "EXPIRED",      // TRIAL / ACTIVE / PENDING / EXPIRED
    val daysLeft: Int = 0,
    val expired: Boolean = true,
    val trialUsed: Boolean = false,
    val maxCompanies: Int = 0,
    val maxEmployees: Int = 0,
    val workBasedAllowed: Boolean = false
)

data class SubscribeRequest(
    val btCode: String, val plan: String, val billingCycle: String, val paymentRef: String? = null
)

data class SubHistoryResponse(val btCode: String = "", val history: List<SubHistoryRow> = emptyList())
data class SubHistoryRow(
    val plan: String?, val billingCycle: String?, val amount: Double?,
    val startDate: String?, val expiryDate: String?, val action: String?,
    val paymentRef: String?, val createdAt: String?
)
