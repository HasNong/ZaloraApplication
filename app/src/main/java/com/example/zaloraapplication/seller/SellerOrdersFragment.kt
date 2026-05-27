package com.example.zaloraapplication.seller

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.adapters.SellerOrderAdapter
import com.example.zaloraapplication.models.*
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.toProduct
import com.example.zaloraapplication.utils.toProductVariant
import com.example.zaloraapplication.utils.toDriver
import android.widget.Spinner
import android.widget.ArrayAdapter
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.util.*

class SellerOrdersFragment : Fragment() {

    private lateinit var lvOrders: ListView
    private lateinit var btnTabToShip: Button
    private lateinit var btnTabShipped: Button

    private val allOrdersList = ArrayList<Order>()
    private val displayedOrdersList = ArrayList<Order>()
    private lateinit var adapter: SellerOrderAdapter
    private lateinit var sessionManager: SessionManager

    private var activeTab = "TO_SHIP" // "TO_SHIP" or "SHIPPED"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_seller_orders, container, false)

        sessionManager = SessionManager(requireContext())
        lvOrders = view.findViewById(R.id.lvSellerOrders)
        btnTabToShip = view.findViewById(R.id.btnTabToShip)
        btnTabShipped = view.findViewById(R.id.btnTabShipped)

        adapter = SellerOrderAdapter(requireContext(), displayedOrdersList, onShipClicked = { order ->
            shipOrderAndAssignDriver(order)
        })
        lvOrders.adapter = adapter

        // Setup tab switch actions
        btnTabToShip.setOnClickListener {
            activeTab = "TO_SHIP"
            updateTabButtons()
            applyFilter()
        }

        btnTabShipped.setOnClickListener {
            activeTab = "SHIPPED"
            updateTabButtons()
            applyFilter()
        }

        loadSellerOrders()

        return view
    }

    private fun updateTabButtons() {
        if (activeTab == "TO_SHIP") {
            btnTabToShip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.BLACK))
            btnTabToShip.setTextColor(android.graphics.Color.WHITE)

            btnTabShipped.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE))
            btnTabShipped.setTextColor(android.graphics.Color.BLACK)
            btnTabShipped.setBackgroundResource(R.drawable.bg_input_text)
        } else {
            btnTabShipped.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.BLACK))
            btnTabShipped.setTextColor(android.graphics.Color.WHITE)

            btnTabToShip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE))
            btnTabToShip.setTextColor(android.graphics.Color.BLACK)
            btnTabToShip.setBackgroundResource(R.drawable.bg_input_text)
        }
    }

    private fun applyFilter() {
        displayedOrdersList.clear()
        if (activeTab == "TO_SHIP") {
            displayedOrdersList.addAll(allOrdersList.filter { it.Order_Status.lowercase() == "pending" })
        } else {
            displayedOrdersList.addAll(allOrdersList.filter { 
                it.Order_Status.lowercase() == "shipped" || it.Order_Status.lowercase() == "delivered" 
            })
        }
        adapter.notifyDataSetChanged()
    }

    private fun loadSellerOrders() {
        val sellerId = sessionManager.getUserId() ?: return

        // 1. Fetch products owned by this seller
        FirebaseHelper.productsRef().orderByChild("Sell_Id").equalTo(sellerId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(productSnapshot: DataSnapshot) {
                    val sellerProducts = HashMap<String, Product>()
                    for (child in productSnapshot.children) {
                        val p = child.toProduct()
                        sellerProducts[p.Prod_Id] = p
                    }

                    if (sellerProducts.isEmpty()) {
                        allOrdersList.clear()
                        applyFilter()
                        return
                    }

                    // 2. Fetch variants for these products
                    FirebaseHelper.variantsRef().addValueEventListener(object : ValueEventListener {
                        override fun onDataChange(variantSnapshot: DataSnapshot) {
                            val sellerVariants = HashMap<String, ProductVariant>()
                            for (child in variantSnapshot.children) {
                                val v = child.toProductVariant()
                                if (sellerProducts.containsKey(v.Prod_Id)) {
                                    sellerVariants[v.PVar_Id] = v
                                }
                            }

                            // 3. Fetch order items matching variants
                            FirebaseHelper.orderItemsRef().addValueEventListener(object : ValueEventListener {
                                override fun onDataChange(orderItemSnapshot: DataSnapshot) {
                                    val matchedOrderIds = HashSet<String>()
                                    val orderToItemSummaryMap = HashMap<String, String>()
                                    val orderToSpecsSummaryMap = HashMap<String, String>()

                                    for (child in orderItemSnapshot.children) {
                                        val pVarId = child.child("PVar_Id").value?.toString() ?: ""
                                        if (sellerVariants.containsKey(pVarId)) {
                                            val oId = child.child("Order_Id").value?.toString() ?: ""
                                            if (oId.isNotEmpty()) {
                                                matchedOrderIds.add(oId)

                                                // Build description summaries
                                                val variant = sellerVariants[pVarId]!!
                                                val product = sellerProducts[variant.Prod_Id]!!
                                                val qty = child.child("OdItm_Quantity").value?.toString()?.toIntOrNull() ?: 1

                                                orderToItemSummaryMap[oId] = product.Prod_Name
                                                orderToSpecsSummaryMap[oId] = "Qty: ${String.format("%02d", qty)}  -  Size: ${variant.PVar_Size}  -  Color: ${variant.PVar_Color}"
                                            }
                                        }
                                    }

                                    if (matchedOrderIds.isEmpty()) {
                                        allOrdersList.clear()
                                        applyFilter()
                                        return
                                    }

                                    // 4. Fetch orders details
                                    FirebaseHelper.ordersRef().addValueEventListener(object : ValueEventListener {
                                        override fun onDataChange(ordersSnapshot: DataSnapshot) {
                                            allOrdersList.clear()
                                            for (child in ordersSnapshot.children) {
                                                val orderId = child.child("Order_Id").value?.toString() ?: child.key ?: ""
                                                if (matchedOrderIds.contains(orderId)) {
                                                    val order = Order(
                                                        Order_Id = orderId,
                                                        Cust_Id = child.child("Cust_Id").value?.toString() ?: "",
                                                        Order_TotalAmnt = child.child("Order_TotalAmnt").value?.toString()?.toDoubleOrNull() ?: 0.0,
                                                        Order_Status = child.child("Order_Status").value?.toString() ?: "Pending",
                                                        Order_PlacedAt = child.child("Order_PlacedAt").value?.toString() ?: "",
                                                        Addrs_Id = child.child("Addrs_Id").value?.toString() ?: "",
                                                        Addrs_RcpntName = child.child("Addrs_RcpntName").value?.toString() ?: "",
                                                        Addrs_Street = child.child("Addrs_Street").value?.toString() ?: "",
                                                        Addrs_City = child.child("Addrs_City").value?.toString() ?: "",
                                                        Addrs_ZipCode = child.child("Addrs_ZipCode").value?.toString() ?: "",
                                                        Payment_Method = child.child("Payment_Method").value?.toString() ?: "COD",
                                                        itemsSummaryText = orderToItemSummaryMap[orderId] ?: "",
                                                        specsSummaryText = orderToSpecsSummaryMap[orderId] ?: ""
                                                    )
                                                    allOrdersList.add(order)
                                                }
                                            }

                                            // Sort orders newest first
                                            allOrdersList.sortByDescending { it.Order_PlacedAt }
                                            applyFilter()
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

    private fun shipOrderAndAssignDriver(order: Order) {
        val ctx = context ?: return

        // 1. Query registered drivers from Firebase
        FirebaseHelper.driversRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val driversList = ArrayList<Driver>()
                for (child in snapshot.children) {
                    val driver = child.toDriver()
                    if (driver.Driv_Id.isNotEmpty()) {
                        driversList.add(driver)
                    }
                }

                // If absolutely no driver exists, add a standard system dispatch rider
                if (driversList.isEmpty()) {
                    driversList.add(
                        Driver(
                            Driv_Id = "driv_1",
                            Driv_FirstName = "Zalora",
                            Driv_LastName = "Express Rider",
                            Driv_Status = "ACTIVE"
                        )
                    )
                }

                // Create and inflate custom assignment dialog
                val builder = android.app.AlertDialog.Builder(ctx)
                val dialogView = layoutInflater.inflate(R.layout.dialog_assign_driver, null)

                val spnDriver = dialogView.findViewById<Spinner>(R.id.spnDialogAssignDriver)
                val btnConfirm = dialogView.findViewById<Button>(R.id.btnDlgConfirmDispatch)
                val btnCancel = dialogView.findViewById<Button>(R.id.btnDlgCancelDispatch)

                // Format driver names for spinner dropdown
                val driverNames = driversList.map {
                    "${it.Driv_FirstName} ${it.Driv_LastName} (${it.Driv_Status.uppercase()})"
                }

                val spinnerAdapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_item, driverNames).apply {
                    setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                }
                spnDriver.adapter = spinnerAdapter

                builder.setView(dialogView)
                val alertDialog = builder.create()

                btnConfirm.setOnClickListener {
                    val selectedPosition = spnDriver.selectedItemPosition
                    if (selectedPosition < 0 || selectedPosition >= driversList.size) {
                        Toast.makeText(ctx, "Please select a valid driver", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }

                    val chosenDriver = driversList[selectedPosition]

                    // Update Order Status to "Shipped" in Firebase Realtime Database
                    FirebaseHelper.ordersRef().child(order.Order_Id).child("Order_Status").setValue("Shipped")

                    // Create dynamic Shipment logistics record in Firebase Realtime Database
                    val shipmentRef = FirebaseHelper.shipmentsRef()
                    val shipKey = shipmentRef.push().key ?: UUID.randomUUID().toString()

                    val shipmentData = hashMapOf(
                        "Ship_Id" to shipKey,
                        "Order_Id" to order.Order_Id,
                        "Driv_Id" to chosenDriver.Driv_Id,
                        "Ship_Status" to "Assigned",
                        "Ship_ProofImg" to "",
                        "Ship_DeliveredAt" to ""
                    )

                    shipmentRef.child(shipKey).setValue(shipmentData).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(
                                ctx,
                                "Order shipped! Assigned to ${chosenDriver.Driv_FirstName} ${chosenDriver.Driv_LastName}.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(ctx, "Failed to create shipment logs", Toast.LENGTH_SHORT).show()
                        }
                    }

                    alertDialog.dismiss()
                }

                btnCancel.setOnClickListener {
                    alertDialog.dismiss()
                }

                alertDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
                alertDialog.show()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(ctx, "Failed to load logistics roster", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
