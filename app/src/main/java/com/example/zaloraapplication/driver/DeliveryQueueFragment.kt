package com.example.zaloraapplication.driver

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.LinearLayout
import android.widget.ListView
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.adapters.DeliveryAdapter
import com.example.zaloraapplication.adapters.ResolvedDeliveryItem
import com.example.zaloraapplication.models.*
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class DeliveryQueueFragment : Fragment() {

    private lateinit var lvQueue: ListView
    private lateinit var layoutEmptyQueue: LinearLayout

    private val queueList = ArrayList<ResolvedDeliveryItem>()
    private lateinit var adapter: DeliveryAdapter
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_delivery_queue, container, false)

        sessionManager = SessionManager(requireContext())
        lvQueue = view.findViewById(R.id.lvDriverQueue)
        layoutEmptyQueue = view.findViewById(R.id.layoutEmptyDriverQueue)

        adapter = DeliveryAdapter(requireContext(), queueList)
        lvQueue.adapter = adapter

        lvQueue.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val clickedItem = queueList[position]
            val intent = Intent(requireActivity(), DeliveryDetailActivity::class.java).apply {
                putExtra("SHIPMENT_ID", clickedItem.shipId)
            }
            startActivity(intent)
        }

        loadDeliveryQueue()

        return view
    }

    private fun loadDeliveryQueue() {
        val driverId = sessionManager.getUserId() ?: return

        // 1. Fetch shipments for this driver
        FirebaseHelper.shipmentsRef().orderByChild("Driv_Id").equalTo(driverId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(shipSnapshot: DataSnapshot) {
                    val rawShipments = ArrayList<Shipment>()
                    for (child in shipSnapshot.children) {
                        val status = child.child("Ship_Status").value?.toString() ?: "Assigned"
                        // Only show non-completed active shipments in queue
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
                        queueList.clear()
                        layoutEmptyQueue.visibility = View.VISIBLE
                        lvQueue.visibility = View.GONE
                        adapter.notifyDataSetChanged()
                        return
                    }

                    // 2. Fetch order details to perform relational join in memory
                    FirebaseHelper.ordersRef().addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(orderSnapshot: DataSnapshot) {
                            queueList.clear()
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
                                    queueList.add(resolvedItem)
                                }
                            }

                            if (queueList.isEmpty()) {
                                layoutEmptyQueue.visibility = View.VISIBLE
                                lvQueue.visibility = View.GONE
                            } else {
                                layoutEmptyQueue.visibility = View.GONE
                                lvQueue.visibility = View.VISIBLE
                            }
                            adapter.notifyDataSetChanged()
                        }

                        override fun onCancelled(error: DatabaseError) {}
                    })
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }
}
