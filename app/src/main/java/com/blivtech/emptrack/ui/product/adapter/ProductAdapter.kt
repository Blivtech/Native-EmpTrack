package com.blivtech.emptrack.ui.product.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.google.android.flexbox.FlexboxLayout

class ProductAdapter(
    private val onEdit: (ProductWithProcesses) -> Unit,
    private val onDelete: (ProductWithProcesses) -> Unit
) : RecyclerView.Adapter<ProductAdapter.VH>() {

    private var items = listOf<ProductWithProcesses>()
    fun submit(list: List<ProductWithProcesses>) { items = list; notifyDataSetChanged() }

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val pw = items[position]; val p = pw.product; val ctx = h.v.context
        h.v.findViewById<TextView>(R.id.tvMonogram).text =
            p.productName.trim().take(1).uppercase().ifBlank { "P" }
        h.v.findViewById<TextView>(R.id.tvName).text = p.productName
        h.v.findViewById<TextView>(R.id.tvMeta).text =
            listOf(p.categoryCode, p.productType).filter { it.isNotBlank() }.joinToString(" · ")

        val chips = h.v.findViewById<FlexboxLayout>(R.id.layoutProcesses)
        chips.removeAllViews()
        pw.processes.forEach { pr ->
            val chip = LayoutInflater.from(ctx).inflate(R.layout.item_process_chip, chips, false) as TextView
            val unit = if (pr.rateType.isNotBlank()) " · ${pr.rateType}" else ""
            chip.text = "${pr.processName}  ₹${trimZeros(pr.rate)}$unit"
            chips.addView(chip)
        }

        h.v.findViewById<View>(R.id.ivEdit).setOnClickListener { onEdit(pw) }
        h.v.findViewById<View>(R.id.ivDelete).setOnClickListener { onDelete(pw) }
        h.v.setOnClickListener { onEdit(pw) }
    }

    private fun trimZeros(d: Double) =
        if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}
