package com.example.zaloraapplication.customer

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.zaloraapplication.MainActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.Order
import com.example.zaloraapplication.models.OrderItem
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProfileFragment : Fragment() {

    private lateinit var tvProfileName: TextView
    private lateinit var tvLoyaltyTier: TextView
    private lateinit var tvCardStatusLevel: TextView
    private lateinit var tvLoyaltyPoints: TextView
    private lateinit var tvPointsSub: TextView
    private lateinit var tvWishlistCountBadge: TextView
    private lateinit var tvNoRecentOrdersFallback: TextView
    private lateinit var tvRecentOrdersViewAll: TextView
    private lateinit var tvEditCredentials: TextView
    private lateinit var llRecentOrdersContainer: LinearLayout
    private lateinit var llMenuWishlist: LinearLayout
    private lateinit var llMenuPayments: LinearLayout
    private lateinit var llMenuAddresses: LinearLayout
    private lateinit var llMenuVouchers: LinearLayout
    private lateinit var llMenuHelp: LinearLayout
    private lateinit var ivHeaderBag: ImageView
    private lateinit var ivProfileAvatar: ImageView
    private lateinit var btnLogout: Button
    
    private lateinit var sessionManager: SessionManager

    private var activeAddressId: String = ""
    private var currentRecipient: String = ""
    private var currentStreet: String = ""
    private var currentCity: String = ""
    private var currentZip: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        sessionManager = SessionManager(requireContext())

        // Bind Views
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvLoyaltyTier = view.findViewById(R.id.tvLoyaltyTier)
        tvCardStatusLevel = view.findViewById(R.id.tvCardStatusLevel)
        tvLoyaltyPoints = view.findViewById(R.id.tvLoyaltyPoints)
        tvPointsSub = view.findViewById(R.id.tvPointsSub)
        tvWishlistCountBadge = view.findViewById(R.id.tvWishlistCountBadge)
        tvNoRecentOrdersFallback = view.findViewById(R.id.tvNoRecentOrdersFallback)
        tvRecentOrdersViewAll = view.findViewById(R.id.tvRecentOrdersViewAll)
        tvEditCredentials = view.findViewById(R.id.tvEditCredentials)
        llRecentOrdersContainer = view.findViewById(R.id.llRecentOrdersContainer)
        
        llMenuWishlist = view.findViewById(R.id.llMenuWishlist)
        llMenuPayments = view.findViewById(R.id.llMenuPayments)
        llMenuAddresses = view.findViewById(R.id.llMenuAddresses)
        llMenuVouchers = view.findViewById(R.id.llMenuVouchers)
        llMenuHelp = view.findViewById(R.id.llMenuHelp)
        
        ivHeaderBag = view.findViewById(R.id.ivHeaderBag)
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar)
        btnLogout = view.findViewById(R.id.btnLogout)

        // Set Paint Flags to Underline the View All text
        tvRecentOrdersViewAll.paintFlags = tvRecentOrdersViewAll.paintFlags or Paint.UNDERLINE_TEXT_FLAG

        // Load static details from session
        val rawName = sessionManager.getUserName() ?: "Customer"
        tvProfileName.text = rawName.uppercase()

        // Load gorgeous profile placeholder from Unsplash
        Glide.with(this)
            .load("https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=256&h=256&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivProfileAvatar)

        // Setup click listeners
        btnLogout.setOnClickListener {
            sessionManager.logout()
            val intent = Intent(requireActivity(), MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
        }

        ivHeaderBag.setOnClickListener {
            switchToTab(R.id.nav_bag)
        }

        llMenuWishlist.setOnClickListener {
            switchToTab(R.id.nav_wishlist)
        }

        tvRecentOrdersViewAll.setOnClickListener {
            openOrdersFragment()
        }

        llMenuPayments.setOnClickListener {
            Toast.makeText(requireContext(), "Payment Methods: Active credit cards stored securely.", Toast.LENGTH_SHORT).show()
        }

        llMenuAddresses.setOnClickListener {
            showEditAddressDialog()
        }

        tvEditCredentials.setOnClickListener {
            showEditCredentialsDialog()
        }

        llMenuVouchers.setOnClickListener {
            Toast.makeText(requireContext(), "Vouchers: No active coupons at this moment.", Toast.LENGTH_SHORT).show()
        }

        llMenuHelp.setOnClickListener {
            Toast.makeText(requireContext(), "Help Center: 24/7 ZALORA customer assistance active.", Toast.LENGTH_SHORT).show()
        }

        // Fetch Live Database Info
        fetchLiveBalanceAndLoyalty()
        fetchLiveWishlistCount()
        fetchRecentOrders()
        fetchLiveAddress()

        return view
    }

    private fun switchToTab(navId: Int) {
        val act = activity as? CustomerHomeActivity ?: return
        act.findViewById<BottomNavigationView>(R.id.bottom_navigation)?.selectedItemId = navId
    }

    private fun openOrdersFragment() {
        val act = activity as? CustomerHomeActivity ?: return
        act.supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, OrdersFragment())
            .addToBackStack(null)
            .commit()
    }

    private fun fetchLiveBalanceAndLoyalty() {
        val userId = sessionManager.getUserId() ?: return
        
        FirebaseHelper.ref("customer").child(userId).child("Cust_Balance")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val balanceVal = snapshot.value?.toString()?.toDoubleOrNull() ?: 0.0
                        
                        // Dynamically compute Loyalty Tier based on balance
                        val points = (balanceVal * 1.5).toInt().coerceAtLeast(100)
                        val tier: String
                        val nextTier: String
                        if (points < 500) {
                            tier = "BRONZE"
                            nextTier = "silver"
                        } else if (points < 1500) {
                            tier = "SILVER"
                            nextTier = "gold"
                        } else if (points < 3000) {
                            tier = "GOLD"
                            nextTier = "platinum"
                        } else {
                            tier = "PLATINUM"
                            nextTier = "diamond"
                        }

                        if (isAdded) {
                            tvLoyaltyTier.text = "$tier LOYALTY"
                            tvCardStatusLevel.text = tier
                            tvLoyaltyPoints.text = String.format("%,d PTS", points)
                            tvPointsSub.text = "till $nextTier"
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchLiveWishlistCount() {
        val custId = sessionManager.getUserId() ?: return
        
        FirebaseHelper.wishlistRef().orderByChild("Cust_Id").equalTo(custId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var wishlistId = ""
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            wishlistId = child.child("Wish_Id").value?.toString() ?: child.child("wish_Id").value?.toString() ?: child.key ?: ""
                            break
                        }
                    }
                    if (wishlistId.isNotEmpty()) {
                        FirebaseHelper.wishlistItemsRef().orderByChild("Wish_Id").equalTo(wishlistId)
                            .addValueEventListener(object : ValueEventListener {
                                override fun onDataChange(itemSnapshot: DataSnapshot) {
                                    val count = itemSnapshot.childrenCount
                                    if (isAdded) {
                                        tvWishlistCountBadge.text = "$count ITEMS"
                                    }
                                }
                                override fun onCancelled(error: DatabaseError) {}
                            })
                    } else {
                        if (isAdded) {
                            tvWishlistCountBadge.text = "0 ITEMS"
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchRecentOrders() {
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.ordersRef().orderByChild("Cust_Id").equalTo(custId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val ordersList = ArrayList<Order>()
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

                    // Sort newest first
                    ordersList.sortByDescending { it.Order_PlacedAt }

                    if (!isAdded) return

                    llRecentOrdersContainer.removeAllViews()

                    if (ordersList.isEmpty()) {
                        tvNoRecentOrdersFallback.visibility = View.VISIBLE
                        llRecentOrdersContainer.addView(tvNoRecentOrdersFallback)
                    } else {
                        tvNoRecentOrdersFallback.visibility = View.GONE
                        val topOrders = ordersList.take(3)
                        for (order in topOrders) {
                            val orderCard = layoutInflater.inflate(R.layout.item_recent_order, llRecentOrdersContainer, false)
                            val ivRecentOrderImage = orderCard.findViewById<ImageView>(R.id.ivRecentOrderImage)
                            val tvRecentOrderRef = orderCard.findViewById<TextView>(R.id.tvRecentOrderRef)
                            val tvRecentOrderStatus = orderCard.findViewById<TextView>(R.id.tvRecentOrderStatus)

                            // Set text info
                            val shortId = if (order.Order_Id.length > 5) order.Order_Id.takeLast(5).uppercase() else order.Order_Id.uppercase()
                            tvRecentOrderRef.text = "ORD-$shortId"
                            tvRecentOrderStatus.text = order.Order_Status.uppercase()

                            // Set click listener to open detailed activity
                            orderCard.setOnClickListener {
                                val intent = Intent(requireActivity(), OrderDetailActivity::class.java).apply {
                                    putExtra("ORDER_ID", order.Order_Id)
                                }
                                startActivity(intent)
                            }

                            // Fetch the thumbnail of the first item in this order
                            fetchFirstOrderItemImage(order.Order_Id, ivRecentOrderImage)

                            llRecentOrdersContainer.addView(orderCard)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchFirstOrderItemImage(orderId: String, imageView: ImageView) {
        FirebaseHelper.orderItemsRef().orderByChild("Order_Id").equalTo(orderId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var targetPVarId = ""
                    for (child in snapshot.children) {
                        targetPVarId = child.child("PVar_Id").value?.toString() ?: ""
                        if (targetPVarId.isNotEmpty()) {
                            break
                        }
                    }
                    if (targetPVarId.isNotEmpty()) {
                        fetchProductImageFromVariant(targetPVarId, imageView)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchProductImageFromVariant(pVarId: String, imageView: ImageView) {
        FirebaseHelper.variantsRef().child(pVarId).child("Prod_Id")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val prodId = snapshot.value?.toString() ?: ""
                    if (prodId.isNotEmpty()) {
                        FirebaseHelper.imagesRef().orderByChild("Prod_Id").equalTo(prodId)
                            .addListenerForSingleValueEvent(object : ValueEventListener {
                                override fun onDataChange(imgSnapshot: DataSnapshot) {
                                    var imgUrl = ""
                                    for (child in imgSnapshot.children) {
                                        val url = child.child("PImg_ImgUrl").value?.toString() ?: ""
                                        val isPrimary = child.child("PImg_IsPrimary").value?.toString()?.toIntOrNull() ?: 0
                                        if (url.isNotEmpty()) {
                                            imgUrl = url
                                            if (isPrimary == 1) {
                                                break
                                            }
                                        }
                                    }
                                    if (imgUrl.isNotEmpty() && isAdded) {
                                        Glide.with(this@ProfileFragment)
                                            .load(imgUrl)
                                            .placeholder(android.R.drawable.ic_menu_gallery)
                                            .error(android.R.drawable.ic_menu_gallery)
                                            .into(imageView)
                                    }
                                }

                                override fun onCancelled(error: DatabaseError) {}
                            })
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchLiveAddress() {
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.addressesRef().orderByChild("Cust_Id").equalTo(custId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            activeAddressId = child.child("Addrs_id").value?.toString() ?: child.child("Addrs_Id").value?.toString() ?: child.key ?: ""
                            currentStreet = child.child("Addrs_Street").value?.toString() ?: ""
                            currentCity = child.child("Addrs_City").value?.toString() ?: ""
                            currentZip = child.child("Addrs_ZipCode").value?.toString() ?: ""
                            currentRecipient = child.child("Addrs_RcpntName").value?.toString() ?: ""
                            break
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun showEditAddressDialog() {
        val ctx = context ?: return
        val builder = android.app.AlertDialog.Builder(ctx)
        
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_address, null)
        
        val etRecipient = dialogView.findViewById<android.widget.EditText>(R.id.etDlgRecipientName)
        val etStreet = dialogView.findViewById<android.widget.EditText>(R.id.etDlgStreetAddress)
        val spinnerProvince = dialogView.findViewById<android.widget.Spinner>(R.id.spinnerDlgProvince)
        val spinnerCity = dialogView.findViewById<android.widget.Spinner>(R.id.spinnerDlgCity)
        val etZip = dialogView.findViewById<android.widget.EditText>(R.id.etDlgZipCode)

        // Pre-fill text inputs
        etRecipient.setText(currentRecipient)
        etStreet.setText(currentStreet)
        etZip.setText(currentZip)

        // Parse saved city and province
        val cityParts = currentCity.split(",")
        val savedCity = if (cityParts.isNotEmpty()) cityParts[0].trim() else ""
        val savedProvince = if (cityParts.size > 1) cityParts[1].trim() else ""

        // Setup Spinners using PhilippineLocationHelper
        val provinces = com.example.zaloraapplication.utils.PhilippineLocationHelper.getProvinces(ctx)
        val provinceNames = provinces.map { it.name }

        val provinceAdapter = android.widget.ArrayAdapter(ctx, android.R.layout.simple_spinner_item, provinceNames)
        provinceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerProvince.adapter = provinceAdapter

        // Pre-select province
        val provinceIndex = provinceNames.indexOfFirst { it.equals(savedProvince, ignoreCase = true) }
        if (provinceIndex >= 0) {
            spinnerProvince.setSelection(provinceIndex)
        }

        spinnerProvince.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedProvinceObj = provinces[position]
                val cities = com.example.zaloraapplication.utils.PhilippineLocationHelper.getCitiesForProvince(ctx, selectedProvinceObj.key)

                val cityAdapter = android.widget.ArrayAdapter(ctx, android.R.layout.simple_spinner_item, cities)
                cityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerCity.adapter = cityAdapter

                // Pre-select city once populated
                val cityIndex = cities.indexOfFirst { it.equals(savedCity, ignoreCase = true) }
                if (cityIndex >= 0) {
                    spinnerCity.setSelection(cityIndex)
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }

        builder.setView(dialogView)
        val alertDialog = builder.create()

        // Bind custom action buttons
        val btnSave = dialogView.findViewById<android.widget.Button>(R.id.btnDlgSave)
        val btnCancel = dialogView.findViewById<android.widget.Button>(R.id.btnDlgCancel)

        btnSave.setOnClickListener {
            val recipient = etRecipient.text.toString().trim()
            val street = etStreet.text.toString().trim()
            val province = spinnerProvince.selectedItem?.toString() ?: ""
            val city = spinnerCity.selectedItem?.toString() ?: ""
            val zip = etZip.text.toString().trim()

            if (recipient.isEmpty() || street.isEmpty() || province.isEmpty() || city.isEmpty() || zip.isEmpty()) {
                Toast.makeText(ctx, "Please fill in all shipping fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val custId = sessionManager.getUserId() ?: return@setOnClickListener
            val addrId = if (activeAddressId.isNotEmpty()) activeAddressId else FirebaseHelper.addressesRef().push().key ?: ""
            
            // Format cityStr like "$city, $province" (e.g. "Bangued, Abra") to match web and database standard format
            val cityStr = "$city, $province"

            val addressUpdate = mapOf(
                "Addrs_Id" to addrId,
                "Addrs_id" to addrId,
                "Cust_Id" to custId,
                "Addrs_Street" to street,
                "Addrs_City" to cityStr,
                "Addrs_ZipCode" to zip,
                "Addrs_RcpntName" to recipient,
                "Addrs_Phone" to "09123456789"
            )

            FirebaseHelper.addressesRef().child(addrId).setValue(addressUpdate)
                .addOnSuccessListener {
                    Toast.makeText(ctx, "Address updated successfully!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(ctx, "Failed to update address", Toast.LENGTH_SHORT).show()
                }

            alertDialog.dismiss()
        }

        btnCancel.setOnClickListener {
            alertDialog.dismiss()
        }

        // Apply a transparent window background so the rounded corners of bg_dialog_round render flawlessly!
        alertDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        alertDialog.show()
    }

    private fun showEditCredentialsDialog() {
        val ctx = context ?: return
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.customersRef().child(custId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val firstName = snapshot.child("Cust_Firstname").value?.toString() ?: ""
                val lastName = snapshot.child("Cust_Lastname").value?.toString() ?: ""
                val password = snapshot.child("Cust_Password").value?.toString() ?: ""

                val builder = android.app.AlertDialog.Builder(ctx)
                val dialogView = layoutInflater.inflate(R.layout.dialog_edit_credentials, null)

                val etFirstName = dialogView.findViewById<android.widget.EditText>(R.id.etDlgFirstName)
                val etLastName = dialogView.findViewById<android.widget.EditText>(R.id.etDlgLastName)
                val etPassword = dialogView.findViewById<android.widget.EditText>(R.id.etDlgPassword)

                etFirstName.setText(firstName)
                etLastName.setText(lastName)
                etPassword.setText(password)

                builder.setView(dialogView)
                val alertDialog = builder.create()

                val btnSave = dialogView.findViewById<android.widget.Button>(R.id.btnDlgSaveCreds)
                val btnCancel = dialogView.findViewById<android.widget.Button>(R.id.btnDlgCancelCreds)

                btnSave.setOnClickListener {
                    val newFirst = etFirstName.text.toString().trim()
                    val newLast = etLastName.text.toString().trim()
                    val newPassword = etPassword.text.toString().trim()

                    if (newFirst.isEmpty() || newLast.isEmpty() || newPassword.isEmpty()) {
                        Toast.makeText(ctx, "Please fill in all credential fields", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }

                    val credentialsUpdate = mapOf(
                        "Cust_Firstname" to newFirst,
                        "Cust_Lastname" to newLast,
                        "Cust_Password" to newPassword
                    )

                    FirebaseHelper.customersRef().child(custId).updateChildren(credentialsUpdate)
                        .addOnSuccessListener {
                            Toast.makeText(ctx, "Credentials updated successfully!", Toast.LENGTH_SHORT).show()
                            val fullName = "$newFirst $newLast"
                            sessionManager.setUserName(fullName)
                            tvProfileName.text = fullName.uppercase()
                        }
                        .addOnFailureListener {
                            Toast.makeText(ctx, "Failed to update credentials", Toast.LENGTH_SHORT).show()
                        }

                    alertDialog.dismiss()
                }

                btnCancel.setOnClickListener {
                    alertDialog.dismiss()
                }

                alertDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
                alertDialog.show()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}
