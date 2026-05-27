package com.example.zaloraapplication.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.ResolvedProduct

class ProductAdapter(context: Context, products: List<ResolvedProduct>) :
    ArrayAdapter<ResolvedProduct>(context, 0, products) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_product, parent, false)
        
        val item = getItem(position) ?: return view

        val ivImage: ImageView = view.findViewById(R.id.ivProductImage)
        val tvBrand: TextView = view.findViewById(R.id.tvProductBrand)
        val tvName: TextView = view.findViewById(R.id.tvProductName)
        val tvPrice: TextView = view.findViewById(R.id.tvProductPrice)

        tvBrand.text = item.brandName.uppercase()
        tvName.text = item.product.Prod_Name
        tvPrice.text = String.format("₱%.2f", item.product.Prod_BasePrice)

        // Resolve Image URL: Supports standard base64 data URLs & standard HTTP urls
        val imageUrl = item.imageUrl
        if (imageUrl.startsWith("data:image/") && imageUrl.contains("base64,")) {
            val base64Str = imageUrl.substringAfter("base64,")
            try {
                val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                Glide.with(context)
                    .load(imageBytes)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivImage)
            } catch (e: Exception) {
                ivImage.setImageResource(android.R.drawable.ic_menu_report_image)
            }
        } else {
            val fullUrl = if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
                imageUrl
            } else {
                "http://10.0.2.2/ZaloraWebsite/$imageUrl"
            }
            Glide.with(context)
                .load(fullUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(ivImage)
        }

        return view
    }
}
