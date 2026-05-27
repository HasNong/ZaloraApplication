package com.example.zaloraapplication.driver

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.models.Shipment
import com.example.zaloraapplication.adapters.ResolvedDeliveryItem
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.util.Random

class DriverDashboardFragment : Fragment() {

    private lateinit var tvName: TextView
    private lateinit var tvDeliveriesCount: TextView
    private lateinit var tvRouteDurationVal: TextView
    private lateinit var btnStartRoute: Button
    private lateinit var llDeliveryQueueContainer: LinearLayout
    private lateinit var tvEmptyQueueMsg: TextView
    private lateinit var tvVehicle: TextView
    private lateinit var tvLicense: TextView

    private lateinit var sessionManager: SessionManager
    private val activeQueueList = ArrayList<ResolvedDeliveryItem>()
    private var isRouteStarted = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_driver_dashboard, container, false)

        sessionManager = SessionManager(requireContext())

        tvName = view.findViewById(R.id.tvDriverDashboardName)
        tvDeliveriesCount = view.findViewById(R.id.tvDeliveriesCount)
        tvRouteDurationVal = view.findViewById(R.id.tvRouteDurationVal)
        btnStartRoute = view.findViewById(R.id.btnStartRoute)
        llDeliveryQueueContainer = view.findViewById(R.id.llDeliveryQueueContainer)
        tvEmptyQueueMsg = view.findViewById(R.id.tvEmptyQueueMsg)
        tvVehicle = view.findViewById(R.id.tvDriverDashboardVehicle)
        tvLicense = view.findViewById(R.id.tvDriverLicense)

        // Setup Route click listener
        btnStartRoute.setOnClickListener {
            isRouteStarted = !isRouteStarted
            if (isRouteStarted) {
                btnStartRoute.text = "ON ROUTE"
                btnStartRoute.setBackgroundColor(Color.parseColor("#27AE60"))
                btnStartRoute.setTextColor(Color.WHITE)
                Toast.makeText(context, "GPS Route started! Navigate safely.", Toast.LENGTH_SHORT).show()
            } else {
                btnStartRoute.text = "START ROUTE"
                btnStartRoute.setBackgroundColor(Color.WHITE)
                btnStartRoute.setTextColor(Color.BLACK)
                Toast.makeText(context, "Route paused.", Toast.LENGTH_SHORT).show()
            }
        }

        loadDriverStats()
        loadDeliveryQueue()

        return view
    }

    private fun loadDriverStats() {
        val driverId = sessionManager.getUserId() ?: return

        FirebaseHelper.driversRef().orderByChild("Driv_Id").equalTo(driverId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists() && snapshot.children.iterator().hasNext()) {
                        val driverNode = snapshot.children.iterator().next()
                        val first = driverNode.child("Driv_FirstName").value?.toString() ?: ""
                        val last = driverNode.child("Driv_LastName").value?.toString() ?: ""
                        tvName.text = "DRIVER ${first.uppercase()} ${last.uppercase()}".trim().ifEmpty { "DRIVER #882" }

                        val vehicle = driverNode.child("Driv_VehicleType").value?.toString() ?: "Motorcycle"
                        tvVehicle.text = "Vehicle Type: $vehicle"

                        val license = driverNode.child("Driv_LicenseNo").value?.toString() ?: "N/A"
                        tvLicense.text = "License No: $license"
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadDeliveryQueue() {
        val driverId = sessionManager.getUserId() ?: return

        FirebaseHelper.shipmentsRef().orderByChild("Driv_Id").equalTo(driverId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(shipSnapshot: DataSnapshot) {
                    val rawShipments = ArrayList<Shipment>()
                    for (child in shipSnapshot.children) {
                        val status = child.child("Ship_Status").value?.toString() ?: "Assigned"
                        if (status.lowercase() != "completed" && status.lowercase() != "delivered") {
                            val shipment = Shipment(
                                Ship_Id = child.child("Ship_Id").value?.toString() ?: child.key ?: "",
                                Order_Id = child.child("Order_Id").value?.toString() ?: "",
                                Driv_Id = child.child("Driv_Id").value?.toString() ?: "",
                                Ship_Status = status,
                                Ship_ProofImg = child.child("Ship_ProofImg").value?.toString() ?: "",
                                Ship_DeliveredAt = child.child("Ship_DeliveredAt").value?.toString() ?: ""
                            )
                            rawShipments.add(shipment)
                        }
                    }

                    if (rawShipments.isEmpty()) {
                        activeQueueList.clear()
                        tvDeliveriesCount.text = "0"
                        tvRouteDurationVal.text = "0h 0m"
                        tvEmptyQueueMsg.visibility = View.VISIBLE
                        llDeliveryQueueContainer.removeAllViews()
                        return
                    }

                    FirebaseHelper.ordersRef().addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(orderSnapshot: DataSnapshot) {
                            activeQueueList.clear()
                            llDeliveryQueueContainer.removeAllViews()

                            for (shipment in rawShipments) {
                                val orderNode = orderSnapshot.child(shipment.Order_Id)
                                if (orderNode.exists()) {
                                    val name = orderNode.child("Addrs_RcpntName").value?.toString() ?: "Customer"
                                    val street = orderNode.child("Addrs_Street").value?.toString() ?: ""
                                    val city = orderNode.child("Addrs_City").value?.toString() ?: ""

                                    val resolvedItem = ResolvedDeliveryItem(
                                        shipId = shipment.Ship_Id,
                                        orderId = shipment.Order_Id,
                                        recipientName = name,
                                        address = "$street, $city",
                                        status = shipment.Ship_Status
                                    )
                                    activeQueueList.add(resolvedItem)

                                    // Inflate custom view for this delivery row
                                    val rowView = LayoutInflater.from(context).inflate(R.layout.item_delivery, llDeliveryQueueContainer, false)
                                    val tvTime = rowView.findViewById<TextView>(R.id.tvDeliveryRowTimeSlot)
                                    val tvRecipient = rowView.findViewById<TextView>(R.id.tvDeliveryRowRecipient)
                                    val tvAddress = rowView.findViewById<TextView>(R.id.tvDeliveryRowAddress)
                                    val tvQtyBadge = rowView.findViewById<TextView>(R.id.tvDeliveryRowQtyBadge)
                                    val tvPriorityBadge = rowView.findViewById<TextView>(R.id.tvDeliveryRowPriorityBadge)

                                    // Map dynamic slots based on index
                                    val slots = arrayOf("09:00 - 11:00", "11:00 - 13:00", "13:00 - 15:00", "15:00 - 17:00")
                                    val idx = activeQueueList.size - 1
                                    tvTime.text = slots[idx % slots.size]

                                    tvRecipient.text = name.uppercase()
                                    tvAddress.text = "$street, $city"

                                    // Generate standard / express pseudo variations
                                    val rand = Random(shipment.Ship_Id.hashCode().toLong())
                                    val qty = rand.nextInt(4) + 1
                                    tvQtyBadge.text = if (qty == 1) "1 ITEM" else "$qty ITEMS"

                                    if (rand.nextBoolean()) {
                                        tvPriorityBadge.text = "EXPRESS"
                                        tvPriorityBadge.setTextColor(Color.parseColor("#E74C3C"))
                                        tvPriorityBadge.setBackgroundColor(Color.parseColor("#FDF2F2"))
                                        tvPriorityBadge.visibility = View.VISIBLE
                                    } else {
                                        tvPriorityBadge.text = "STANDARD"
                                        tvPriorityBadge.setTextColor(Color.parseColor("#7F8C8D"))
                                        tvPriorityBadge.setBackgroundColor(Color.parseColor("#ECEFF1"))
                                        tvPriorityBadge.visibility = View.VISIBLE
                                    }

                                    // Click action
                                    rowView.setOnClickListener {
                                        val intent = Intent(requireActivity(), DeliveryDetailActivity::class.java).apply {
                                            putExtra("SHIPMENT_ID", shipment.Ship_Id)
                                        }
                                        startActivity(intent)
                                    }

                                    llDeliveryQueueContainer.addView(rowView)
                                }
                            }

                            tvDeliveriesCount.text = activeQueueList.size.toString()
                            val totalMin = activeQueueList.size * 35
                            val hrs = totalMin / 60
                            val mins = totalMin % 60
                            tvRouteDurationVal.text = "${hrs}h ${mins}m"
                            tvEmptyQueueMsg.visibility = if (activeQueueList.isEmpty()) View.VISIBLE else View.GONE
                        }

                        override fun onCancelled(error: DatabaseError) {}
                    })
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }
}
