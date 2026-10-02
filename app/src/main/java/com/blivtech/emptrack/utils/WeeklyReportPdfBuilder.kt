package com.blivtech.emptrack.utils

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.WeeklyEmployeeSummaryDto
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

/**
 * Weekly version of MonthlyReportPdfBuilder — renders the SAME designed layout
 * (pdf_report_page.xml) to a multi-page A4 PDF. Company name + address are STATIC
 * inside pdf_report_page.xml. Takes primitives + the DTO list so it does NOT depend
 * on your weekly report container class.
 *
 * NOTE: assumes WeeklyEmployeeSummaryDto has presentDays / absentDays / holidayDays /
 * weekOffDays / totalDays / empName / empCode / deptName / shiftName. If your field
 * names differ, tell me and I'll adjust the 5 lines in addSection().
 */
object WeeklyReportPdfBuilder {

    private const val PAGE_W = 1080
    private val PAGE_H = (PAGE_W * 842f / 595f).toInt()  // A4 ratio ≈ 1528

    data class WeeklyShiftReport(
        val shiftName: String,
        val present: Double, val absent: Double, val holiday: Int, val weekOff: Int,
        val employees: List<WeeklyEmployeeSummaryDto>
    )

    // ── OVERALL ──────────────────────────────────────────────
    fun buildOverallPdf(
        context: Context,
        companyName: String,
        weekLabel: String,
        weekSubLabel: String,
        totalPresent: Double, totalAbsent: Double, totalHoliday: Int, totalWeekOff: Int,
        employees: List<WeeklyEmployeeSummaryDto>
    ): File {
        val page = inflatePage(context)

        page.findViewById<TextView>(R.id.tvReportTitle).text = "Overall Weekly Report"
        page.findViewById<TextView>(R.id.tvReportMeta).text = buildString {
            append("Week · $weekLabel\n")
            if (weekSubLabel.isNotBlank()) append("$weekSubLabel\n")
            append("Generated · ${today()}")
        }
        page.findViewById<TextView>(R.id.tvReportSubtitle).text =
            "Overall Report · ${employees.size} employees"

        val container = page.findViewById<LinearLayout>(R.id.sectionsContainer)
        addSection(context, container, heading = null, employees = employees)

        bindSummary(page, totalPresent, totalAbsent, totalHoliday, totalWeekOff)
        return render(context, page, "weekly_overall_${safe(weekLabel)}.pdf")
    }

    // ── SHIFT-WISE ───────────────────────────────────────────
    fun buildShiftWisePdf(
        context: Context,
        companyName: String,
        weekLabel: String,
        weekSubLabel: String,
        shiftReports: List<WeeklyShiftReport>
    ): File {
        val page = inflatePage(context)

        page.findViewById<TextView>(R.id.tvReportTitle).text = "Shift-Wise Weekly Report"
        val totalEmp = shiftReports.sumOf { it.employees.size }
        page.findViewById<TextView>(R.id.tvReportMeta).text = buildString {
            append("Week · $weekLabel\n")
            if (weekSubLabel.isNotBlank()) append("$weekSubLabel\n")
            append("Generated · ${today()}")
        }
        page.findViewById<TextView>(R.id.tvReportSubtitle).text =
            "Shift-Wise Report · ${shiftReports.size} shifts · $totalEmp employees"

        val container = page.findViewById<LinearLayout>(R.id.sectionsContainer)
        shiftReports.forEach { addSection(context, container, it.shiftName, it.employees) }

        bindSummary(
            page,
            shiftReports.sumOf { it.present },
            shiftReports.sumOf { it.absent },
            shiftReports.sumOf { it.holiday },
            shiftReports.sumOf { it.weekOff }
        )
        return render(context, page, "weekly_shiftwise_${safe(weekLabel)}.pdf")
    }

    // ── section ──────────────────────────────────────────────
    private fun addSection(
        context: Context,
        container: LinearLayout,
        heading: String?,
        employees: List<WeeklyEmployeeSummaryDto>
    ) {
        val inflater = LayoutInflater.from(context)
        val section = inflater.inflate(R.layout.pdf_report_section, container, false)

        val head = section.findViewById<TextView>(R.id.tvShiftHeading)
        if (heading != null) { head.visibility = View.VISIBLE; head.text = heading }
        else head.visibility = View.GONE

        val rows = section.findViewById<LinearLayout>(R.id.rowsContainer)
        employees.forEach { emp ->
            val row = inflater.inflate(R.layout.item_overall_report_row, rows, false)
            row.findViewById<TextView>(R.id.tvName).text = emp.empName
            row.findViewById<TextView>(R.id.tvSub).text =
                listOf(emp.empCode, emp.deptName, emp.shiftName).filter { it.isNotBlank() }.joinToString(" · ")
            row.findViewById<TextView>(R.id.tvP).text     = emp.presentDays.toString()
            row.findViewById<TextView>(R.id.tvL).text     = emp.absentDays.toString()
            row.findViewById<TextView>(R.id.tvH).text     = emp.holidayDays.toString()
            row.findViewById<TextView>(R.id.tvWO).text    = emp.weekOffDays.toString()
            row.findViewById<TextView>(R.id.tvTotal).text = emp.totalDays.toString()
            rows.addView(row)
        }

        section.findViewById<TextView>(R.id.tvSubP).text     = employees.sumOf { it.presentDays }.toString()
        section.findViewById<TextView>(R.id.tvSubL).text     = employees.sumOf { it.absentDays }.toString()
        section.findViewById<TextView>(R.id.tvSubH).text     = employees.sumOf { it.holidayDays }.toString()
        section.findViewById<TextView>(R.id.tvSubWO).text    = employees.sumOf { it.weekOffDays }.toString()
        section.findViewById<TextView>(R.id.tvSubTotal).text = employees.sumOf { it.totalDays }.toString()

        container.addView(section)
    }

    private fun bindSummary(page: View, p: Double, a: Double, h: Int, w: Int) {
        page.findViewById<TextView>(R.id.tvSumPresent).text = p.toString()
        page.findViewById<TextView>(R.id.tvSumAbsent).text  = a.toString()
        page.findViewById<TextView>(R.id.tvSumHoliday).text = h.toString()
        page.findViewById<TextView>(R.id.tvSumWeekOff).text = w.toString()
    }

    private fun inflatePage(context: Context): View =
        LayoutInflater.from(context).inflate(R.layout.pdf_report_page, null, false)

    private fun render(context: Context, page: View, fileName: String): File {
        page.measure(
            View.MeasureSpec.makeMeasureSpec(PAGE_W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        page.layout(0, 0, page.measuredWidth, page.measuredHeight)

        val totalH = page.measuredHeight
        val pageH  = PAGE_H
        val pageCount = ceil(totalH.toDouble() / pageH).toInt().coerceAtLeast(1)

        val pdf = PdfDocument()
        for (i in 0 until pageCount) {
            val info = PdfDocument.PageInfo.Builder(PAGE_W, pageH, i + 1).create()
            val pdfPage = pdf.startPage(info)
            val canvas = pdfPage.canvas
            canvas.save()
            canvas.translate(0f, (-i * pageH).toFloat())
            page.draw(canvas)
            canvas.restore()
            pdf.finishPage(pdfPage)
        }

        val dir  = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    private fun today(): String =
        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
            .format(java.util.Date())

    private fun safe(s: String) = s.replace("[^A-Za-z0-9]".toRegex(), "_")
}
