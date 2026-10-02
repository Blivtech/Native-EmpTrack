package com.blivtech.emptrack.ui.subscription

import kotlin.math.roundToInt

// Base monthly price per plan + GST + per-cycle discount. Edit here to change pricing.
enum class Plan(val title: String, val monthlyBase: Int) {
    STANDARD("Standard", 500),
    PREMIUM("Premium", 1000)
}

enum class Cycle(val label: String, val months: Int, val discountPct: Int) {
    MONTHLY("Monthly", 1, 0),
    QUARTERLY("Quarterly", 3, 5),
    HALF_YEARLY("Half-yearly", 6, 10),
    YEARLY("Yearly", 12, 20)
}

object Pricing {
    const val GST_PCT = 18

    // net (pre-GST) after discount, for the whole cycle
    fun net(plan: Plan, cycle: Cycle): Int {
        val gross = plan.monthlyBase * cycle.months
        return (gross * (100 - cycle.discountPct) / 100.0).roundToInt()
    }
    fun gst(plan: Plan, cycle: Cycle): Int = (net(plan, cycle) * GST_PCT / 100.0).roundToInt()
    fun total(plan: Plan, cycle: Cycle): Int = net(plan, cycle) + gst(plan, cycle)
    fun perMonth(plan: Plan, cycle: Cycle): Int = (net(plan, cycle).toDouble() / cycle.months).roundToInt()
}
