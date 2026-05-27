package com.example.zaloraapplication.customer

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
import com.example.zaloraapplication.adapters.OrderAdapter
import com.example.zaloraapplication.models.Order
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class OrdersFragment : Fragment() {

    private lateinit var lvOrders: ListView
    private lateinit var layoutEmpty: LinearLayout
    private val ordersList = ArrayList<Order>()
    private lateinit var adapter: OrderAdapter
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_orders, container, false)

        sessionManager = SessionManager(requireContext())
        lvOrders = view.findViewById(R.id.lvOrders)
        layoutEmpty = view.findViewById(R.id.layoutEmptyOrders)

        adapter = OrderAdapter(requireContext(), ordersList)
        lvOrders.adapter = adapter

        lvOrders.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val clickedOrder = ordersList[position]
            val intent = Intent(requireActivity(), OrderDetailActivity::class.java).apply {
                putExtra("ORDER_ID", clickedOrder.Order_Id)
            }
            startActivity(intent)
        }

        loadOrders()

        return view
    }

    private fun loadOrders() {
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.ordersRef().orderByChild("Cust_Id").equalTo(custId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    ordersList.clear()
                    for (child in snapshot.children) {
                        val order = Order(
                            Order_Id = child.child("Order_Id").value?.toString() ?: child.key ?: "",
                            Cust_Id = child.child("Cust_Id").value?.toString() ?: "",
                            Order_TotalAmnt = child.child("Order_TotalAmnt").value?.toString()?.toDoubleOrNull() ?: 0.0,
                            Order_Status = child.child("Order_Status").value?.toString() ?: "Pending",
                            Order_PlacedAt = child.child("Order_PlacedAt").value?.toString() ?: "",
                            Addrs_Id = child.child("Addrs_Id").value?.toString() ?: "",
                            Addrs_RcpntName = child.child("Addrs_RcpntName").value?.toString() ?: "",
                            Addrs_Street = child.child("Addrs_Street").value?.toString() ?: "",
                            Addrs_City = child.child("Addrs_City").value?.toString() ?: "",
                            Addrs_ZipCode = child.child("Addrs_ZipCode").value?.toString() ?: "",
                            Payment_Method = child.child("Payment_Method").value?.toString() ?: "COD"
                        )
                        ordersList.add(order)
                    }

                    // Sort orders by timestamp descending (newest first)
                    ordersList.sortByDescending { it.Order_PlacedAt }

                    if (ordersList.isEmpty()) {
                        layoutEmpty.visibility = View.VISIBLE
                        lvOrders.visibility = View.GONE
                    } else {
                        layoutEmpty.visibility = View.GONE
                        lvOrders.visibility = View.VISIBLE
                    }
                    adapter.notifyDataSetChanged()
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }
}
