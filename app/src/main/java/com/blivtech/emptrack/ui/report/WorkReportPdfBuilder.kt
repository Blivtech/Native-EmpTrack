package com.blivtech.emptrack.ui.report

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.WorkReport
import okhttp3.Address
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

/** Renders the range report to a multi-page A4 PDF:
 *  detail (per-employee, date-wise) then a final SALARY SUMMARY page.
 *  Company name/address are STATIC in pdf_work_report_page.xml. */
object WorkReportPdfBuilder {

    private const val PAGE_W = 1080
    private val PAGE_H = (PAGE_W * 842f / 595f).toInt()

    fun build(context: Context, report: WorkReport,companyName:String,address: String): File {
        val page = LayoutInflater.from(context).inflate(R.layout.pdf_work_report_page, null, false)
            page.findViewById<TextView>(R.id.tv_company_name).text = companyName
            page.findViewById<TextView>(R.id.tv_address).text = address
           page.findViewById<TextView>(R.id.tvReportMeta).text = buildString {
            append("Period · ${report.fromDate} – ${report.toDate}\n")
            append("Employees · ${report.totalEmployees}\n")
            append("Generated · ${today()}")
        }
        val container = page.findViewById<LinearLayout>(R.id.sectionsContainer)
        val inf = LayoutInflater.from(context)

        // ---- detail: one block per employee, date-wise ----
        report.employees.forEach { e ->
            val block = inf.inflate(R.layout.pdf_work_emp_block, container, false)
            block.findViewById<TextView>(R.id.tvEmpName).text = e.empName
            block.findViewById<TextView>(R.id.tvEmpMeta).text =
                "${e.empCode} · ${salaryType(e.salaryType)} · ${e.daysWorked} days"
            block.findViewById<TextView>(R.id.tvEmpTotal).text = "₹${trim(e.totalAmount)}"
            val rows = block.findViewById<LinearLayout>(R.id.layoutRows)
            e.days.forEach { d ->
                d.lines.forEach { ln ->
                    val r = inf.inflate(R.layout.pdf_work_line, rows, false)
                    r.findViewById<TextView>(R.id.tvDate).text = d.entryDate
                    r.findViewById<TextView>(R.id.tvPP).text = "${ln.productName} · ${ln.processName}"
                    r.findViewById<TextView>(R.id.tvQty).text = trim(ln.quantity)
                    r.findViewById<TextView>(R.id.tvRate).text = "₹${trim(ln.rate)}"
                    r.findViewById<TextView>(R.id.tvAmt).text = "₹${trim(ln.amount)}"
                    rows.addView(r)
                }
            }
            container.addView(block)
        }

        // ---- final: salary summary ----
        val summary = inf.inflate(R.layout.pdf_work_summary, container, false)
        val srows = summary.findViewById<LinearLayout>(R.id.layoutSummaryRows)
        report.employees.forEach { e ->
            val r = inf.inflate(R.layout.pdf_work_summary_row, srows, false)
            r.findViewById<TextView>(R.id.tvName).text = e.empName
            r.findViewById<TextView>(R.id.tvCode).text = e.empCode
            r.findViewById<TextView>(R.id.tvType).text = salaryType(e.salaryType)
            r.findViewById<TextView>(R.id.tvDays).text = e.daysWorked.toString()
            r.findViewById<TextView>(R.id.tvQty).text = trim(e.totalQuantity)
            r.findViewById<TextView>(R.id.tvEarn).text = "₹${trim(e.totalAmount)}"
            srows.addView(r)
        }
        summary.findViewById<TextView>(R.id.tvGrand).text = "₹${trim(report.totalAmount)}"
        container.addView(summary)

        return render(context, page, "work_report_${report.fromDate}_${report.toDate}.pdf")
    }

    private fun render(context: Context, page: View, name: String): File {
        page.measure(
            View.MeasureSpec.makeMeasureSpec(PAGE_W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        page.layout(0, 0, page.measuredWidth, page.measuredHeight)
        val total = page.measuredHeight
        val pages = ceil(total.toDouble() / PAGE_H).toInt().coerceAtLeast(1)
        val pdf = PdfDocument()
        for (i in 0 until pages) {
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, i + 1).create()
            val pg = pdf.startPage(info)
            pg.canvas.save(); pg.canvas.translate(0f, (-i * PAGE_H).toFloat())
            page.draw(pg.canvas); pg.canvas.restore()
            pdf.finishPage(pg)
        }
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val f = File(dir, name)
        FileOutputStream(f).use { pdf.writeTo(it) }; pdf.close()
        return f
    }

    private fun salaryType(t: Int?) = when (t) { 1 -> "Daily"; 2 -> "Weekly"; 3 -> "Monthly"; else -> "—" }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
    private fun today() = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
}
