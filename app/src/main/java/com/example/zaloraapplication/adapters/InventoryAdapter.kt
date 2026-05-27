package com.example.zaloraapplication.adapters

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.bumptech.glide.Glide
import com.example.zaloraapplication.R

data class ResolvedInventoryItem(
    val productName: String,
    val size: String,
    val color: String,
    val stock: Int,
    val price: Double,
    val imageUrl: String,
    val isActive: Int // 0: Pending, 1: Live, 2: Rejected
)

class InventoryAdapter(
    context: Context,
    private val items: List<ResolvedInventoryItem>
) : ArrayAdapter<ResolvedInventoryItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_inventory, parent, false)
        val item = items[position]

        val ivImg = view.findViewById<ImageView>(R.id.ivInventoryProductImg)
        val tvName = view.findViewById<TextView>(R.id.tvInventoryProductName)
        val tvSku = view.findViewById<TextView>(R.id.tvInventorySku)
        val tvCategory = view.findViewById<TextView>(R.id.tvInventoryCategory)
        val tvStatus = view.findViewById<TextView>(R.id.tvInventoryStatusTag)
        val tvStock = view.findViewById<TextView>(R.id.tvInventoryStock)
        val tvPrice = view.findViewById<TextView>(R.id.tvInventoryPrice)
        val btnEdit = view.findViewById<TextView>(R.id.btnInventoryEdit)
        val btnAction = view.findViewById<TextView>(R.id.btnInventoryAction)

        // Title and Specifications
        tvName.text = item.productName.uppercase()
        
        // Generate pseudo-SKU based on details
        val hash = Math.abs((item.productName + item.size + item.color).hashCode()) % 900000 + 100000
        tvSku.text = "SKU: ZAL-$hash"

        // Set Category
        tvCategory.text = "APPAREL / " + (if (item.productName.lowercase().contains("shoe") || item.productName.lowercase().contains("sneaker")) "FOOTWEAR" else "ACTIVEWEAR")

        // Stock quantity
        tvStock.text = "${item.stock} units"
        tvPrice.text = String.format("₱%,.2f", item.price)

        // Status tagging and actions
        if (item.isActive == 0) {
            tvStatus.text = "●  PENDING APPROVAL"
            tvStatus.setTextColor(Color.parseColor("#E67E22"))
            tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FDF6EC"))
            btnAction.text = "AWAITING ADMIN"
            btnAction.isEnabled = false
            btnAction.alpha = 0.5f
        } else if (item.isActive == 2) {
            tvStatus.text = "●  REJECTED"
            tvStatus.setTextColor(Color.parseColor("#7F8C8D"))
            tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#ECEFF1"))
            btnAction.text = "RE-SUBMIT"
            btnAction.isEnabled = true
            btnAction.alpha = 1.0f
        } else if (item.stock <= 0) {
            tvStatus.text = "●  OUT OF STOCK"
            tvStatus.setTextColor(Color.parseColor("#E74C3C"))
            tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FDF2F2"))
            btnAction.text = "RESTOCK"
            btnAction.isEnabled = true
            btnAction.alpha = 1.0f
        } else {
            tvStatus.text = "●  LIVE"
            tvStatus.setTextColor(Color.parseColor("#27AE60"))
            tvStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F0F9F4"))
            btnAction.text = "HIDE"
            btnAction.isEnabled = true
            btnAction.alpha = 1.0f
        }

        // Inline click handlers
        btnEdit.setOnClickListener {
            Toast.makeText(context, "Editing ${item.productName}", Toast.LENGTH_SHORT).show()
        }

        btnAction.setOnClickListener {
            if (btnAction.text == "RESTOCK") {
                Toast.makeText(context, "Restock order placed for SKU: ZAL-$hash", Toast.LENGTH_SHORT).show()
            } else if (btnAction.text == "RE-SUBMIT") {
                Toast.makeText(context, "Re-submitted product approval request to Admin", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Item successfully hidden from customer storefront", Toast.LENGTH_SHORT).show()
            }
        }

        // Resolve absolute URL
        val displayUrl = item.imageUrl
        if (displayUrl.startsWith("data:image/") && displayUrl.contains("base64,")) {
            val base64Str = displayUrl.substringAfter("base64,")
            try {
                val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                Glide.with(context)
                    .load(imageBytes)
                    .placeholder(R.drawable.bg_input_text)
                    .into(ivImg)
            } catch (e: Exception) {
                ivImg.setImageResource(android.R.drawable.ic_menu_report_image)
            }
        } else {
            val fullUrl = if (displayUrl.startsWith("http")) {
                displayUrl
            } else {
                "http://10.0.2.2/ZaloraWebsite/" + displayUrl
            }
            Glide.with(context)
                .load(fullUrl)
                .placeholder(R.drawable.bg_input_text)
                .into(ivImg)
        }

        return view
    }
}
