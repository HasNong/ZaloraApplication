package com.example.zaloraapplication.customer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.*
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.toProduct
import com.example.zaloraapplication.utils.toProductVariant
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class OrderDetailActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tvId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvName: TextView
    private lateinit var tvStreet: TextView
    private lateinit var tvCityZip: TextView
    private lateinit var layoutOrderItems: LinearLayout
    private lateinit var tvPayment: TextView
    private lateinit var tvSubtotal: TextView
    private lateinit var tvTotal: TextView

    // Driver tracking views
    private lateinit var layoutDriverInfo: LinearLayout
    private lateinit var tvDriverDetails: TextView
    private lateinit var tvDriverStatus: TextView
    private lateinit var ivProofOfDelivery: ImageView

    private var orderId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_detail)

        orderId = intent.getStringExtra("ORDER_ID") ?: ""

        btnBack = findViewById(R.id.btnBackOrderDetail)
        tvId = findViewById(R.id.tvOrderDetailId)
        tvDate = findViewById(R.id.tvOrderDetailDate)
        tvStatus = findViewById(R.id.tvOrderDetailStatus)
        tvName = findViewById(R.id.tvOrderDetailName)
        tvStreet = findViewById(R.id.tvOrderDetailStreet)
        tvCityZip = findViewById(R.id.tvOrderDetailCityZip)
        layoutOrderItems = findViewById(R.id.layoutOrderItems)
        tvPayment = findViewById(R.id.tvOrderDetailPayment)
        tvSubtotal = findViewById(R.id.tvOrderDetailSubtotal)
        tvTotal = findViewById(R.id.tvOrderDetailTotal)

        layoutDriverInfo = findViewById(R.id.layoutDriverInfo)
        tvDriverDetails = findViewById(R.id.tvDriverDetails)
        tvDriverStatus = findViewById(R.id.tvDriverStatus)
        ivProofOfDelivery = findViewById(R.id.ivProofOfDelivery)

        btnBack.setOnClickListener { finish() }

        loadOrderDetails()
    }

    private fun loadOrderDetails() {
        if (orderId.isEmpty()) return

        FirebaseHelper.ordersRef().child(orderId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val shortId = if (orderId.length > 8) orderId.substring(0, 8).uppercase() else orderId.uppercase()
                        tvId.text = "ORDER #$shortId"

                        val date = snapshot.child("Order_PlacedAt").value?.toString() ?: ""
                        tvDate.text = "Placed on: $date"

                        val status = snapshot.child("Order_Status").value?.toString() ?: "Pending"
                        tvStatus.text = status.uppercase()

                        val name = snapshot.child("Addrs_RcpntName").value?.toString() ?: "Recipient Name"
                        val street = snapshot.child("Addrs_Street").value?.toString() ?: ""
                        val city = snapshot.child("Addrs_City").value?.toString() ?: ""
                        val zip = snapshot.child("Addrs_ZipCode").value?.toString() ?: ""

                        tvName.text = name
                        tvStreet.text = street
                        tvCityZip.text = "$city, $zip"

                        val payment = snapshot.child("Payment_Method").value?.toString() ?: "COD"
                        tvPayment.text = payment

                        val totalPaid = snapshot.child("Order_TotalAmnt").value?.toString()?.toDoubleOrNull() ?: 0.0
                        tvTotal.text = String.format("₱%.2f", totalPaid)
                        tvSubtotal.text = String.format("₱%.2f", (totalPaid - 100.0).coerceAtLeast(0.0))

                        loadOrderItems()
                        loadShipmentDetails()
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadOrderItems() {
        FirebaseHelper.orderItemsRef().orderByChild("Order_Id").equalTo(orderId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    layoutOrderItems.removeAllViews()

                    val rawItems = ArrayList<OrderItem>()
                    for (child in snapshot.children) {
                        val item = OrderItem(
                            OdItm_Id = child.child("OdItm_Id").value?.toString() ?: child.key ?: "",
                            Order_Id = child.child("Order_Id").value?.toString() ?: "",
                            PVar_Id = child.child("PVar_Id").value?.toString() ?: "",
                            OdItm_Quantity = child.child("OdItm_Quantity").value?.toString()?.toIntOrNull() ?: 1,
                            OdItm_Subtotal = child.child("OdItm_Subtotal").value?.toString()?.toDoubleOrNull() ?: 0.0
                        )
                        rawItems.add(item)
                    }

                    if (rawItems.isNotEmpty()) {
                        resolveAndAddItems(rawItems)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun resolveAndAddItems(items: List<OrderItem>) {
        FirebaseHelper.variantsRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(variantSnapshot: DataSnapshot) {
                val variantsMap = HashMap<String, ProductVariant>()
                for (child in variantSnapshot.children) {
                    val variant = child.toProductVariant()
                    variantsMap[variant.PVar_Id] = variant
                }

                FirebaseHelper.productsRef().addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(productSnapshot: DataSnapshot) {
                        val productsMap = HashMap<String, Product>()
                        for (child in productSnapshot.children) {
                            val prod = child.toProduct()
                            productsMap[prod.Prod_Id] = prod
                        }

                        val inflater = LayoutInflater.from(this@OrderDetailActivity)
                        for (item in items) {
                            val variant = variantsMap[item.PVar_Id]
                            val product = productsMap[variant?.Prod_Id]

                            val row = inflater.inflate(R.layout.item_order_detail_row, layoutOrderItems, false)
                            val tvNameRow = row.findViewById<TextView>(R.id.tvDetailItemName)
                            val tvSpecsRow = row.findViewById<TextView>(R.id.tvDetailItemSpecs)
                            val tvPriceRow = row.findViewById<TextView>(R.id.tvDetailItemPrice)
                            val tvQtyRow = row.findViewById<TextView>(R.id.tvDetailItemQty)

                            tvNameRow.text = product?.Prod_Name ?: "ZALORA PRODUCT"
                            tvSpecsRow.text = "Size: ${variant?.PVar_Size ?: "M"} | Color: ${variant?.PVar_Color ?: "Standard"}"
                            tvPriceRow.text = String.format("₱%.2f", item.OdItm_Subtotal)
                            tvQtyRow.text = "Qty: ${item.OdItm_Quantity}"

                            layoutOrderItems.addView(row)
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {}
                })
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadShipmentDetails() {
        FirebaseHelper.shipmentsRef().orderByChild("Order_Id").equalTo(orderId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val child = snapshot.children.firstOrNull() ?: return
                        val driverId = child.child("Driv_Id").value?.toString() ?: ""
                        val shipStatus = child.child("Ship_Status").value?.toString() ?: "Assigned"
                        val proofImg = child.child("Ship_ProofImg").value?.toString() ?: ""

                        layoutDriverInfo.visibility = View.VISIBLE
                        tvDriverStatus.text = "Status: ${shipStatus.uppercase()}"

                        if (proofImg.isNotEmpty()) {
                            ivProofOfDelivery.visibility = View.VISIBLE
                            if (proofImg.startsWith("data:image/") && proofImg.contains("base64,")) {
                                val base64Str = proofImg.substringAfter("base64,")
                                try {
                                    val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                                    Glide.with(this@OrderDetailActivity)
                                        .load(imageBytes)
                                        .placeholder(R.drawable.bg_input_text)
                                        .into(ivProofOfDelivery)
                                } catch (e: Exception) {
                                    ivProofOfDelivery.setImageResource(android.R.drawable.ic_menu_report_image)
                                }
                            } else {
                                Glide.with(this@OrderDetailActivity)
                                    .load(proofImg)
                                    .placeholder(R.drawable.bg_input_text)
                                    .into(ivProofOfDelivery)
                            }
                        } else {
                            ivProofOfDelivery.visibility = View.GONE
                        }

                        if (driverId.isNotEmpty()) {
                            FirebaseHelper.driversRef().orderByChild("Driv_Id").equalTo(driverId)
                                .addListenerForSingleValueEvent(object : ValueEventListener {
                                    override fun onDataChange(driverSnapshot: DataSnapshot) {
                                        if (driverSnapshot.exists() && driverSnapshot.children.iterator().hasNext()) {
                                            val firstNode = driverSnapshot.children.iterator().next()
                                            val first = firstNode.child("Driv_FirstName").value?.toString() ?: ""
                                            val last = firstNode.child("Driv_LastName").value?.toString() ?: ""
                                            val vehicle = firstNode.child("Driv_VehicleType").value?.toString() ?: ""
                                            tvDriverDetails.text = "Driver: $first $last ($vehicle)"
                                        } else {
                                            tvDriverDetails.text = "Driver Assigned"
                                        }
                                    }

                                    override fun onCancelled(error: DatabaseError) {}
                                })
                        } else {
                            tvDriverDetails.text = "Driver Details: Finding a Rider..."
                        }
                    } else {
                        layoutDriverInfo.visibility = View.GONE
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }
}
