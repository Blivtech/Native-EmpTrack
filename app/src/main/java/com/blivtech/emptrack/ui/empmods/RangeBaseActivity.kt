package com.blivtech.emptrack.ui.empmods

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.ui.BaseActivity
import java.text.SimpleDateFormat
import java.util.*

/** Shared header + From/To pickers. Subclasses read empCode/companyCode/btCode and call onRange(). */
abstract class RangeBaseActivity : BaseActivity() {

    protected val apiFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    protected val dispFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

    protected var empCode = ""; protected var empName = ""
    protected var companyCode = ""; protected var btCode = ""
    protected var fromDate = ""; protected var toDate = ""

    protected fun defaultRange() {
        val cal = Calendar.getInstance()
        toDate = apiFmt.format(cal.time)                 // today
        cal.set(Calendar.DAY_OF_MONTH, 1)                // 1st of current month
        fromDate = apiFmt.format(cal.time)
    }

    protected fun readExtras() {
        empCode = intent.getStringExtra("empCode") ?: ""
        empName = intent.getStringExtra("empName") ?: empCode
        companyCode = intent.getStringExtra("companyCode") ?: ""
        btCode = intent.getStringExtra("btCode") ?: ""
    }

    protected fun bindHeader(tvName: TextView?, tvMeta: TextView?, avatar: TextView?, meta: String) {
        tvName?.text = empName
        tvMeta?.text = meta
        avatar?.text = empName.trim().take(1).uppercase().ifBlank { "?" }
    }

    protected fun wireRange(layoutFrom: View, tvFrom: TextView, layoutTo: View, tvTo: TextView, onChange: () -> Unit) {
        fun refresh() { tvFrom.text = dispFmt.format(apiFmt.parse(fromDate)!!); tvTo.text = dispFmt.format(apiFmt.parse(toDate)!!) }
        refresh()
        layoutFrom.setOnClickListener { pick(fromDate) { fromDate = it; refresh(); onChange() } }
        layoutTo.setOnClickListener { pick(toDate) { toDate = it; refresh(); onChange() } }
    }
    private fun pick(base: String, cb: (String) -> Unit) {
        val cal = Calendar.getInstance().apply { time = apiFmt.parse(base) ?: Date() }
        DatePickerDialog(this, { _, y, m, d -> cal.set(y, m, d); cb(apiFmt.format(cal.time)) },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    protected fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}
