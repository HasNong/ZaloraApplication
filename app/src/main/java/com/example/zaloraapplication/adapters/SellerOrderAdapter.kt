package com.example.zaloraapplication.adapters

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.Order

class SellerOrderAdapter(
    context: Context,
    private val orders: List<Order>,
    private val onShipClicked: (Order) -> Unit
) : ArrayAdapter<Order>(context, 0, orders) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_seller_order, parent, false)
        val order = orders[position]

        val tvId = view.findViewById<TextView>(R.id.tvSellerOrderRowId)
        val tvStatus = view.findViewById<TextView>(R.id.tvSellerOrderRowStatus)
        val tvItemsSummary = view.findViewById<TextView>(R.id.tvSellerOrderRowItemsSummary)
        val tvSpecsSummary = view.findViewById<TextView>(R.id.tvSellerOrderRowSpecsSummary)
        val tvRecipient = view.findViewById<TextView>(R.id.tvSellerOrderRowRecipient)
        val tvAddress = view.findViewById<TextView>(R.id.tvSellerOrderRowAddress)
        val tvDate = view.findViewById<TextView>(R.id.tvSellerOrderRowDate)
        val tvTotal = view.findViewById<TextView>(R.id.tvSellerOrderRowTotal)
        val btnShip = view.findViewById<Button>(R.id.btnSellerShipOrder)

        val shortId = if (order.Order_Id.length > 8) order.Order_Id.substring(0, 8).uppercase() else order.Order_Id.uppercase()
        tvId.text = "ORDER ID: #ZAL-$shortId"

        tvRecipient.text = order.Addrs_RcpntName
        tvAddress.text = "${order.Addrs_Street}, ${order.Addrs_City}, ${order.Addrs_ZipCode}"
        tvDate.text = "Placed on: ${order.Order_PlacedAt}"
        tvTotal.text = String.format("₱%,.2f", order.Order_TotalAmnt)

        // Bind dynamic items summaries
        tvItemsSummary.text = if (order.itemsSummaryText.isNotEmpty()) order.itemsSummaryText.uppercase() else "ZALORA PRODUCT"
        tvSpecsSummary.text = if (order.specsSummaryText.isNotEmpty()) order.specsSummaryText else "Qty: 01  -  Size: OS"

        // Status coloring and button states
        when (order.Order_Status.lowercase()) {
            "pending" -> {
                tvStatus.text = "PENDING"
                tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E67E22"))
                btnShip.text = "SHIP ORDER"
                btnShip.isEnabled = true
                btnShip.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#000000"))
                btnShip.setTextColor(Color.WHITE)
            }
            "shipped" -> {
                tvStatus.text = "SHIPPED"
                tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2980B9"))
                btnShip.text = "PRINT SHIPPING LABEL"
                btnShip.isEnabled = true
                btnShip.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFFFFF"))
                btnShip.setTextColor(Color.BLACK)
            }
            "delivered" -> {
                tvStatus.text = "DELIVERED"
                tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#27AE60"))
                btnShip.text = "ORDER COMPLETED"
                btnShip.isEnabled = false
                btnShip.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F5F5F5"))
                btnShip.setTextColor(Color.parseColor("#CCCCCC"))
            }
            else -> {
                tvStatus.text = order.Order_Status.uppercase()
                tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#7F8C8D"))
                btnShip.text = "CANCELLED"
                btnShip.isEnabled = false
                btnShip.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F5F5F5"))
                btnShip.setTextColor(Color.parseColor("#CCCCCC"))
            }
        }

        btnShip.setOnClickListener {
            if (order.Order_Status.lowercase() == "pending") {
                onShipClicked(order)
            } else if (order.Order_Status.lowercase() == "shipped") {
                Toast.makeText(context, "Shipping label print layout opened for ZAL-$shortId!", Toast.LENGTH_LONG).show()
            }
        }

        return view
    }
}
