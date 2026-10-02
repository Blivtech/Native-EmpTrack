package com.blivtech.emptrack.ui.salary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.SalaryRow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SalaryRowAdapter(
    private val onPay: (SalaryRow) -> Unit,
    private val onView: (SalaryRow) -> Unit = {}
) : RecyclerView.Adapter<SalaryRowAdapter.VH>() {

    private var items = listOf<SalaryRow>()
    private var toDate : String=""

    private val apiFmt =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
            isLenient = false
        }

    fun submit(l: List<SalaryRow>,toDates:String) {
        items = l
        toDate = toDates
        notifyDataSetChanged()
    }

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): VH {
        return VH(
            LayoutInflater.from(parent.context)
                .inflate(R.layout.item_salary_row, parent, false)
        )
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(
        holder: VH,
        position: Int
    ) {

        val row = items[position]

        // Already settled
        val done =
            row.status == "PAID" ||
                    row.status == "PARTIAL"

        // Period has reached its last day
        val periodEnded = isPeriodEnded(row)

        val tvInitials =
            holder.v.findViewById<TextView>(R.id.tvInitials)

        val tvName =
            holder.v.findViewById<TextView>(R.id.tvName)

        val tvCode =
            holder.v.findViewById<TextView>(R.id.tvCode)

        val tvCalc =
            holder.v.findViewById<TextView>(R.id.tvCalc)

        val tvType =
            holder.v.findViewById<TextView>(R.id.tvType)

        val tvNet =
            holder.v.findViewById<TextView>(R.id.tvNet)

        val payBtn =
            holder.v.findViewById<TextView>(R.id.tvPay)

        val paidTag =
            holder.v.findViewById<TextView>(R.id.tvPaid)

        val pendingTag =
            holder.v.findViewById<TextView>(R.id.tvPending)

        val viewBtn =
            holder.v.findViewById<TextView>(R.id.tvView)


        // ---------------------------------------------------------
        // Employee information
        // ---------------------------------------------------------

        tvInitials.text =
            row.empName
                .trim()
                .take(1)
                .uppercase()
                .ifBlank { "?" }

        tvName.text = row.empName

        tvCode.text = row.empCode

        tvCalc.text = calc(row.calculationType)

        tvType.text = type(row.salaryType)

        tvNet.text = "₹${trim(row.netAmount)}"


        // ---------------------------------------------------------
        // PAY BUTTON
        //
        // Unpaid + period reached last day = show Pay
        //
        // Example:
        // Weekly : Monday -> Sunday
        //          Sunday itself = Pay enabled
        //
        // Monthly: 1st -> last day
        //          Last day itself = Pay enabled
        // ---------------------------------------------------------

        payBtn.visibility =
            if (!done && periodEnded) {
                View.VISIBLE
            } else {
                View.GONE
            }


        // ---------------------------------------------------------
        // PAID / PARTIAL TAG
        // ---------------------------------------------------------

        paidTag.visibility =
            if (done) {
                View.VISIBLE
            } else {
                View.GONE
            }

        viewBtn.visibility =
            if (done) {
                View.VISIBLE
            } else {
                View.GONE
            }


        // ---------------------------------------------------------
        // PARTIAL PAYMENT
        // ---------------------------------------------------------

        if (row.status == "PARTIAL") {

            if (row.pendingAmount > 0) {

                pendingTag.visibility = View.VISIBLE

                pendingTag.text =
                    "₹${trim(row.pendingAmount)} pending"

            } else {

                pendingTag.visibility = View.GONE
            }

            paidTag.text = "Partial"

        } else {

            pendingTag.visibility = View.GONE

            if (done) {
                paidTag.text = "Paid ✓"
            }
        }


        // ---------------------------------------------------------
        // CARD BACKGROUND
        // ---------------------------------------------------------

        holder.v.setBackgroundResource(
            if (done) {
                R.drawable.bg_card_paid
            } else {
                R.drawable.bg_card
            }
        )


        // ---------------------------------------------------------
        // PAY CLICK
        // ---------------------------------------------------------

        payBtn.setOnClickListener {

            // Double safety check
            if (!done && isPeriodEnded(row)) {
                onPay(row)
            }
        }


        // ---------------------------------------------------------
        // CARD CLICK
        //
        // PAID / PARTIAL -> Detail
        // Period ended   -> Payment
        // Current period -> Nothing
        // ---------------------------------------------------------

        holder.v.setOnClickListener {

            when {

                done -> {
                    onView(row)
                }

                isPeriodEnded(row) -> {
                    onPay(row)
                }

                else -> {
                    // Current period.
                    // Do nothing.
                }
            }
        }
    }


    // -------------------------------------------------------------
    // CHECK SALARY PERIOD
    //
    // true  = today is the last day OR after the last day
    // false = period is still running
    // -------------------------------------------------------------

    private fun isPeriodEnded(row: SalaryRow): Boolean {

        return try {

            val endDate =
                apiFmt.parse(toDate)
                    ?: return false

            val today = Calendar.getInstance().apply {

                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val end = Calendar.getInstance().apply {

                time = endDate

                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            /*
             * Enable payment ON the last day itself.
             *
             * today == end     -> true
             * today > end      -> true
             * today < end      -> false
             */
            !today.before(end)

        } catch (e: Exception) {

            false
        }
    }


    // -------------------------------------------------------------
    // CALCULATION TYPE
    // -------------------------------------------------------------

    private fun calc(t: Int?): String {
        return if (t == 2) {
            "Work"
        } else {
            "Attendance"
        }
    }


    // -------------------------------------------------------------
    // SALARY TYPE
    // -------------------------------------------------------------

    private fun type(t: Int?): String {
        return if (t == 2) {
            "Fixed"
        } else {
            "Daily"
        }
    }


    // -------------------------------------------------------------
    // NUMBER FORMAT
    // 10.0 -> 10
    // 1.5  -> 1.5
    // 10.50 -> 10.5
    // -------------------------------------------------------------

    private fun trim(d: Double): String {
        return if (d % 1.0 == 0.0) {
            d.toInt().toString()
        } else {
            d.toString()
        }
    }
}