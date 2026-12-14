package com.example.appstoreclone

import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(private val items: List<Pair<String, String>>) : RecyclerView.Adapter<AppAdapter.VH>() {
    class VH(val root: LinearLayout) : RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val lp = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(24, 12, 24, 12)
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF1C1C1E.toInt())
            setPadding(32, 32, 32, 32)
            layoutParams = lp
        }
        val tv = TextView(ctx).apply {
            setTextColor(Color.WHITE)
            textSize = 18f
            id = android.R.id.text1
        }
        row.addView(tv)
        return VH(row)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val (title, sub) = items[position]
        val tv = holder.root.findViewById<TextView>(android.R.id.text1)
        tv.text = "$title\n$sub"
        tv.gravity = Gravity.START
    }

    override fun getItemCount() = items.size
}
