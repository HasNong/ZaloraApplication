package com.example.zaloraapplication.seller

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.*
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.toProduct
import com.example.zaloraapplication.utils.toProductVariant
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class SellerDashboardFragment : Fragment() {

    private lateinit var tvRevenue: TextView
    private lateinit var tvActiveOrders: TextView
    private lateinit var tvOverdueShipments: TextView
    private lateinit var lvAlerts: ListView
    private lateinit var tvNoAlerts: TextView

    private lateinit var tvInsightsOutOfStock: TextView
    private lateinit var tvInsightsLowStock: TextView
    private lateinit var tvInsightsTotalItems: TextView

    private lateinit var btnExportReport: Button
    private lateinit var btnDashboardAddProduct: Button
    private lateinit var btnInsightsViewInventory: Button
    private lateinit var ivSellerGrowthPromo: ImageView

    private lateinit var llManageListProduct: View
    private lateinit var llManageJoinEvent: View
    private lateinit var llManageCoupons: View
    private lateinit var llManageChat: View

    private lateinit var sessionManager: SessionManager
    private val restockAlertsList = ArrayList<Pair<String, Int>>() // Name to Stock Count
    private lateinit var adapter: RestockAlertAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_seller_dashboard, container, false)

        sessionManager = SessionManager(requireContext())
        tvRevenue = view.findViewById(R.id.tvSellerRevenue)
        tvActiveOrders = view.findViewById(R.id.tvSellerOrdersCount)
        tvOverdueShipments = view.findViewById(R.id.tvOverdueShipments)
        lvAlerts = view.findViewById(R.id.lvSellerRestockAlerts)
        tvNoAlerts = view.findViewById(R.id.tvNoRestockAlerts)

        tvInsightsOutOfStock = view.findViewById(R.id.tvInsightsOutOfStock)
        tvInsightsLowStock = view.findViewById(R.id.tvInsightsLowStock)
        tvInsightsTotalItems = view.findViewById(R.id.tvInsightsTotalItems)

        btnExportReport = view.findViewById(R.id.btnExportReport)
        btnDashboardAddProduct = view.findViewById(R.id.btnDashboardAddProduct)
        btnInsightsViewInventory = view.findViewById(R.id.btnInsightsViewInventory)
        ivSellerGrowthPromo = view.findViewById(R.id.ivSellerGrowthPromo)

        llManageListProduct = view.findViewById(R.id.llManageListProduct)
        llManageJoinEvent = view.findViewById(R.id.llManageJoinEvent)
        llManageCoupons = view.findViewById(R.id.llManageCoupons)
        llManageChat = view.findViewById(R.id.llManageChat)

        // Load premium growth banner
        Glide.with(this)
            .load("https://images.unsplash.com/photo-1489987707025-afc232f7ea0f?auto=format&fit=crop&w=800&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivSellerGrowthPromo)

        adapter = RestockAlertAdapter()
        lvAlerts.adapter = adapter

        // Setup actions
        val openAddProduct = View.OnClickListener {
            val intent = Intent(requireActivity(), AddProductActivity::class.java)
            startActivity(intent)
        }
        btnDashboardAddProduct.setOnClickListener(openAddProduct)
        llManageListProduct.setOnClickListener(openAddProduct)

        val switchInventory = View.OnClickListener {
            val act = activity
            if (act is SellerHomeActivity) {
                act.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.seller_bottom_navigation)
                    ?.selectedItemId = R.id.nav_seller_inventory
            }
        }
        btnInsightsViewInventory.setOnClickListener(switchInventory)

        val mockToast = View.OnClickListener {
            Toast.makeText(context, "Feature coming soon in Next Release!", Toast.LENGTH_SHORT).show()
        }
        btnExportReport.setOnClickListener(mockToast)
        llManageJoinEvent.setOnClickListener(mockToast)
        llManageCoupons.setOnClickListener(mockToast)
        llManageChat.setOnClickListener(mockToast)

        loadDashboardStats()

        return view
    }

    private fun loadDashboardStats() {
        val sellerId = sessionManager.getUserId() ?: return

        // 1. Fetch products owned by this seller
        FirebaseHelper.productsRef().orderByChild("Sell_Id").equalTo(sellerId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(productSnapshot: DataSnapshot) {
                    val sellerProductsMap = HashMap<String, Product>()
                    for (child in productSnapshot.children) {
                        val product = child.toProduct()
                        sellerProductsMap[product.Prod_Id] = product
                    }

                    if (sellerProductsMap.isEmpty()) {
                        tvRevenue.text = "₱0.00"
                        tvActiveOrders.text = "0"
                        tvOverdueShipments.text = "●  0 Overdue Shipments"
                        tvInsightsOutOfStock.text = "0 SKUs"
                        tvInsightsLowStock.text = "0 SKUs"
                        tvInsightsTotalItems.text = "0 SKUs"
                        restockAlertsList.clear()
                        tvNoAlerts.visibility = View.VISIBLE
                        lvAlerts.visibility = View.GONE
                        adapter.notifyDataSetChanged()
                        return
                    }

                    // 2. Fetch variants of these products
                    FirebaseHelper.variantsRef().addValueEventListener(object : ValueEventListener {
                        override fun onDataChange(variantSnapshot: DataSnapshot) {
                            val sellerVariantsMap = HashMap<String, ProductVariant>()
                            restockAlertsList.clear()

                            var outOfStockCount = 0
                            var lowStockCount = 0
                            var totalSkusCount = 0

                            for (child in variantSnapshot.children) {
                                val variant = child.toProductVariant()
                                if (sellerProductsMap.containsKey(variant.Prod_Id)) {
                                    sellerVariantsMap[variant.PVar_Id] = variant
                                    totalSkusCount++

                                    if (variant.PVar_StockQuantity <= 0) {
                                        outOfStockCount++
                                        val parentProduct = sellerProductsMap[variant.Prod_Id]
                                        val displayName = "${parentProduct?.Prod_Name} (${variant.PVar_Size} / ${variant.PVar_Color})"
                                        restockAlertsList.add(Pair(displayName, 0))
                                    } else if (variant.PVar_StockQuantity <= 5) {
                                        lowStockCount++
                                        val parentProduct = sellerProductsMap[variant.Prod_Id]
                                        val displayName = "${parentProduct?.Prod_Name} (${variant.PVar_Size} / ${variant.PVar_Color})"
                                        restockAlertsList.add(Pair(displayName, variant.PVar_StockQuantity))
                                    }
                                }
                            }

                            // Update inventory insights
                            tvInsightsOutOfStock.text = "$outOfStockCount SKUs"
                            tvInsightsLowStock.text = "$lowStockCount SKUs"
                            tvInsightsTotalItems.text = "$totalSkusCount SKUs"

                            if (restockAlertsList.isEmpty()) {
                                tvNoAlerts.visibility = View.VISIBLE
                                lvAlerts.visibility = View.GONE
                            } else {
                                tvNoAlerts.visibility = View.GONE
                                lvAlerts.visibility = View.VISIBLE
                            }
                            adapter.notifyDataSetChanged()

                            // 3. Fetch order items to compute revenue and active order count
                            FirebaseHelper.orderItemsRef().addValueEventListener(object : ValueEventListener {
                                override fun onDataChange(orderItemSnapshot: DataSnapshot) {
                                    var totalRevenue = 0.0
                                    val sellerOrdersSet = HashSet<String>()

                                    for (child in orderItemSnapshot.children) {
                                        val pVarId = child.child("PVar_Id").value?.toString() ?: ""
                                        if (sellerVariantsMap.containsKey(pVarId)) {
                                            val subtotal = child.child("OdItm_Subtotal").value?.toString()?.toDoubleOrNull() ?: 0.0
                                            val orderId = child.child("Order_Id").value?.toString() ?: ""
                                            totalRevenue += subtotal
                                            if (orderId.isNotEmpty()) {
                                                sellerOrdersSet.add(orderId)
                                            }
                                        }
                                    }

                                    tvRevenue.text = String.format("₱%,.2f", totalRevenue)

                                    if (sellerOrdersSet.isEmpty()) {
                                        tvActiveOrders.text = "0"
                                        tvOverdueShipments.text = "●  0 Overdue Shipments"
                                        return
                                    }

                                    // 4. Filter only active orders
                                    FirebaseHelper.ordersRef().addValueEventListener(object : ValueEventListener {
                                        override fun onDataChange(ordersSnapshot: DataSnapshot) {
                                            var activeOrdersCount = 0
                                            var overdueCount = 0
                                            for (orderId in sellerOrdersSet) {
                                                val orderNode = ordersSnapshot.child(orderId)
                                                if (orderNode.exists()) {
                                                    val status = orderNode.child("Order_Status").value?.toString() ?: ""
                                                    if (status.lowercase() != "delivered" && status.lowercase() != "cancelled") {
                                                        activeOrdersCount++
                                                        // Mock simulated overdue calculation
                                                        if (status.lowercase() == "pending") {
                                                            overdueCount++
                                                        }
                                                    }
                                                }
                                            }
                                            tvActiveOrders.text = activeOrdersCount.toString()
                                            tvOverdueShipments.text = "●  $overdueCount Overdue Shipments"
                                        }

                                        override fun onCancelled(error: DatabaseError) {}
                                    })
                                }

                                override fun onCancelled(error: DatabaseError) {}
                            })
                        }

                        override fun onCancelled(error: DatabaseError) {}
                    })
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // Inner Adapter for Custom Restock Alerts Row inflating item_restock_alert.xml
    private inner class RestockAlertAdapter : BaseAdapter() {

        override fun getCount(): Int = restockAlertsList.size
        override fun getItem(position: Int): Any = restockAlertsList[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_restock_alert, parent, false)
            val item = restockAlertsList[position]

            val tvName = view.findViewById<TextView>(R.id.tvAlertItemName)
            val tvStatus = view.findViewById<TextView>(R.id.tvAlertStockStatus)

            tvName.text = item.first
            if (item.second <= 0) {
                tvStatus.text = "OUT OF STOCK  (0 units left)"
                tvStatus.setTextColor(android.graphics.Color.parseColor("#E74C3C"))
            } else {
                tvStatus.text = "LOW STOCK  (${item.second} units left)"
                tvStatus.setTextColor(android.graphics.Color.parseColor("#F39C12"))
            }

            return view
        }
    }
}
