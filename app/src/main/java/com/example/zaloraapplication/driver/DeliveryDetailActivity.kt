package com.example.zaloraapplication.driver

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.*

class DeliveryDetailActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tvId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvName: TextView
    private lateinit var tvStreet: TextView
    private lateinit var tvCity: TextView
    private lateinit var tvPaymentMode: TextView
    private lateinit var tvCashCollect: TextView
    private lateinit var btnStartTransit: Button
    private lateinit var btnMarkDelivered: Button

    private lateinit var sessionManager: SessionManager
    private var shipmentId: String = ""
    private var orderId: String = ""
    private var driverId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_detail)

        sessionManager = SessionManager(this)
        shipmentId = intent.getStringExtra("SHIPMENT_ID") ?: ""
        driverId = sessionManager.getUserId() ?: ""

        btnBack = findViewById(R.id.btnBackDeliveryDetail)
        tvId = findViewById(R.id.tvDeliveryDetailOrderId)
        tvDate = findViewById(R.id.tvDeliveryDetailDate)
        tvStatus = findViewById(R.id.tvDeliveryDetailStatus)
        tvName = findViewById(R.id.tvDeliveryDetailName)
        tvStreet = findViewById(R.id.tvDeliveryDetailStreet)
        tvCity = findViewById(R.id.tvDeliveryDetailCity)
        tvPaymentMode = findViewById(R.id.tvDeliveryPaymentMode)
        tvCashCollect = findViewById(R.id.tvDeliveryCashCollect)
        btnStartTransit = findViewById(R.id.btnStartTransit)
        btnMarkDelivered = findViewById(R.id.btnMarkDelivered)

        btnBack.setOnClickListener { finish() }

        btnStartTransit.setOnClickListener {
            startTransit()
        }

        btnMarkDelivered.setOnClickListener {
            completeDelivery()
        }

        loadShipmentDetails()
    }

    private fun loadShipmentDetails() {
        if (shipmentId.isEmpty()) return

        FirebaseHelper.shipmentsRef().child(shipmentId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        orderId = snapshot.child("Order_Id").value?.toString() ?: ""
                        val shipStatus = snapshot.child("Ship_Status").value?.toString() ?: "Assigned"

                        tvStatus.text = shipStatus.uppercase()

                        // Sync button states
                        when (shipStatus.lowercase()) {
                            "assigned" -> {
                                btnStartTransit.isEnabled = true
                                btnStartTransit.visibility = View.VISIBLE
                                btnMarkDelivered.isEnabled = false
                            }
                            "out for delivery", "shipped" -> {
                                btnStartTransit.isEnabled = false
                                btnStartTransit.visibility = View.GONE
                                btnMarkDelivered.isEnabled = true
                            }
                            "completed" -> {
                                btnStartTransit.visibility = View.GONE
                                btnMarkDelivered.visibility = View.GONE
                            }
                        }

                        if (orderId.isNotEmpty()) {
                            loadOrderDetails(orderId)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadOrderDetails(oId: String) {
        FirebaseHelper.ordersRef().child(oId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val shortId = if (oId.length > 8) oId.substring(0, 8).uppercase() else oId.uppercase()
                        tvId.text = "ORDER ID: #$shortId"

                        val date = snapshot.child("Order_PlacedAt").value?.toString() ?: ""
                        tvDate.text = "Placed on: $date"

                        val name = snapshot.child("Addrs_RcpntName").value?.toString() ?: "Customer"
                        val street = snapshot.child("Addrs_Street").value?.toString() ?: ""
                        val city = snapshot.child("Addrs_City").value?.toString() ?: ""
                        val zip = snapshot.child("Addrs_ZipCode").value?.toString() ?: ""

                        tvName.text = name
                        tvStreet.text = street
                        tvCity.text = "$city, $zip"

                        val payment = snapshot.child("Payment_Method").value?.toString() ?: "COD"
                        tvPaymentMode.text = if (payment == "Z-Pay") "Paid Online (Z-Pay)" else "Cash on Delivery (COD)"

                        val totalAmnt = snapshot.child("Order_TotalAmnt").value?.toString()?.toDoubleOrNull() ?: 0.0
                        if (payment == "Z-Pay") {
                            tvCashCollect.text = "₱0.00 (Z-Pay)"
                            tvCashCollect.setTextColor(resources.getColor(android.R.color.holo_green_dark))
                        } else {
                            tvCashCollect.text = String.format("₱%.2f", totalAmnt)
                            tvCashCollect.setTextColor(resources.getColor(android.R.color.holo_red_dark))
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun startTransit() {
        if (shipmentId.isEmpty() || orderId.isEmpty()) return

        FirebaseHelper.shipmentsRef().child(shipmentId).child("Ship_Status").setValue("Out for Delivery")
        FirebaseHelper.ordersRef().child(orderId).child("Order_Status").setValue("Shipped")

        Toast.makeText(this, "Order is now in transit!", Toast.LENGTH_SHORT).show()
        loadShipmentDetails()
    }

    private fun completeDelivery() {
        if (shipmentId.isEmpty() || orderId.isEmpty() || driverId.isEmpty()) return

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        btnMarkDelivered.isEnabled = false
        btnMarkDelivered.text = "PROCESSING..."

        // 1. Update Shipment record status and timestamp
        FirebaseHelper.shipmentsRef().child(shipmentId).child("Ship_Status").setValue("Completed")
        FirebaseHelper.shipmentsRef().child(shipmentId).child("Ship_DeliveredAt").setValue(timestamp)
        FirebaseHelper.shipmentsRef().child(shipmentId).child("Ship_ProofImg").setValue("assets/uploads/proofs/proof_delivered.jpg")

        // 2. Update Order status to "Delivered"
        FirebaseHelper.ordersRef().child(orderId).child("Order_Status").setValue("Delivered")

        // 3. Award ₱100.00 delivery fee to Driver's wallet balance
        FirebaseHelper.driversRef().orderByChild("Driv_Id").equalTo(driverId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists() && snapshot.children.iterator().hasNext()) {
                        val driverNode = snapshot.children.iterator().next()
                        val key = driverNode.key ?: ""
                        if (key.isNotEmpty()) {
                            val currentBalance = driverNode.child("Driv_Balance").value?.toString()?.toDoubleOrNull() ?: 0.0
                            val newBalance = currentBalance + 100.0
                            FirebaseHelper.driversRef().child(key).child("Driv_Balance").setValue(newBalance.toString())
                        }
                    }

                    Toast.makeText(this@DeliveryDetailActivity, "Delivery completed! ₱100.00 credited.", Toast.LENGTH_LONG).show()
                    finish()
                }

                override fun onCancelled(error: DatabaseError) {
                    finish()
                }
            })
    }
}
