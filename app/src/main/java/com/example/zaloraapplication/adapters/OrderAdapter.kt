package com.example.zaloraapplication.adapters

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.Order

class OrderAdapter(
    context: Context,
    private val orders: List<Order>
) : ArrayAdapter<Order>(context, 0, orders) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_order, parent, false)
        val order = orders[position]

        val tvId = view.findViewById<TextView>(R.id.tvOrderRowId)
        val tvStatus = view.findViewById<TextView>(R.id.tvOrderRowStatus)
        val tvDate = view.findViewById<TextView>(R.id.tvOrderRowDate)
        val tvTotal = view.findViewById<TextView>(R.id.tvOrderRowTotal)

        // Make ID clean and short
        val shortId = if (order.Order_Id.length > 8) order.Order_Id.substring(0, 8).uppercase() else order.Order_Id.uppercase()
        tvId.text = "ORDER ID: #$shortId"
        
        tvStatus.text = order.Order_Status.uppercase()
        tvDate.text = "Placed on: ${order.Order_PlacedAt}"
        tvTotal.text = String.format("₱%.2f", order.Order_TotalAmnt)

        // Color tag based on status
        when (order.Order_Status.lowercase()) {
            "pending" -> {
                tvStatus.setBackgroundColor(Color.parseColor("#E67E22")) // Orange
                tvStatus.setTextColor(Color.WHITE)
            }
            "shipped" -> {
                tvStatus.setBackgroundColor(Color.parseColor("#2980B9")) // Blue
                tvStatus.setTextColor(Color.WHITE)
            }
            "delivered" -> {
                tvStatus.setBackgroundColor(Color.parseColor("#27AE60")) // Green
                tvStatus.setTextColor(Color.WHITE)
            }
            else -> {
                tvStatus.setBackgroundColor(Color.parseColor("#7F8C8D")) // Gray
                tvStatus.setTextColor(Color.WHITE)
            }
        }

        return view
    }
}
