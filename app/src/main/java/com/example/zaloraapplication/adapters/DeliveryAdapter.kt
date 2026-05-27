package com.example.zaloraapplication.adapters

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.example.zaloraapplication.R
import java.util.Random

data class ResolvedDeliveryItem(
    val shipId: String,
    val orderId: String,
    val recipientName: String,
    val address: String,
    val status: String
)

class DeliveryAdapter(
    context: Context,
    private val items: List<ResolvedDeliveryItem>
) : ArrayAdapter<ResolvedDeliveryItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_delivery, parent, false)
        val item = items[position]

        val tvTime = view.findViewById<TextView>(R.id.tvDeliveryRowTimeSlot)
        val tvRecipient = view.findViewById<TextView>(R.id.tvDeliveryRowRecipient)
        val tvAddress = view.findViewById<TextView>(R.id.tvDeliveryRowAddress)
        val tvQtyBadge = view.findViewById<TextView>(R.id.tvDeliveryRowQtyBadge)
        val tvPriorityBadge = view.findViewById<TextView>(R.id.tvDeliveryRowPriorityBadge)

        // Set time slots based on index
        val slots = arrayOf("09:00 - 11:00", "11:00 - 13:00", "13:00 - 15:00", "15:00 - 17:00")
        tvTime.text = slots[position % slots.size]

        tvRecipient.text = item.recipientName.uppercase()
        tvAddress.text = item.address

        // Set dynamic quantity
        val rand = Random(item.shipId.hashCode().toLong())
        val qty = rand.nextInt(3) + 1
        tvQtyBadge.text = if (qty == 1) "1 ITEM" else "$qty ITEMS"

        // Set Priority / status badges
        tvPriorityBadge.text = item.status.uppercase()
        when (item.status.lowercase()) {
            "assigned" -> {
                tvPriorityBadge.setTextColor(Color.parseColor("#2980B9"))
                tvPriorityBadge.setBackgroundColor(Color.parseColor("#EBF5FB"))
            }
            "out for delivery", "shipped" -> {
                tvPriorityBadge.setTextColor(Color.parseColor("#E67E22"))
                tvPriorityBadge.setBackgroundColor(Color.parseColor("#FDF6EC"))
            }
            "completed", "delivered" -> {
                tvPriorityBadge.setTextColor(Color.parseColor("#27AE60"))
                tvPriorityBadge.setBackgroundColor(Color.parseColor("#F0F9F4"))
            }
            else -> {
                tvPriorityBadge.setTextColor(Color.parseColor("#7F8C8D"))
                tvPriorityBadge.setBackgroundColor(Color.parseColor("#ECEFF1"))
            }
        }
        tvPriorityBadge.visibility = View.VISIBLE

        return view
    }
}
