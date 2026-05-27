package com.example.zaloraapplication.customer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.CartItem
import com.example.zaloraapplication.models.Order
import com.example.zaloraapplication.models.OrderItem
import com.example.zaloraapplication.models.ProductVariant
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.PhilippineLocationHelper
import com.example.zaloraapplication.utils.toProductVariant
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.*

class CheckoutActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tvDeliverName: TextView
    private lateinit var tvDeliverStreet: TextView
    private lateinit var tvDeliverCityProvince: TextView
    private lateinit var ivEditAddress: ImageView
    private lateinit var rgPayment: RadioGroup
    private lateinit var tvSubtotal: TextView
    private lateinit var tvTotal: TextView
    private lateinit var btnPlaceOrder: Button

    private lateinit var sessionManager: SessionManager
    private var subtotal: Double = 0.0
    private var total: Double = 0.0
    private var cartId: String = ""
    
    private var activeAddressId: String = ""
    private var currentRecipient: String = ""
    private var currentStreet: String = ""
    private var currentCity: String = ""
    private var currentZip: String = ""

    private val checkoutItems = ArrayList<CartItem>()
    private val resolvedVariants = HashMap<String, ProductVariant>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        sessionManager = SessionManager(this)

        btnBack = findViewById(R.id.btnBackCheckout)
        tvDeliverName = findViewById(R.id.tvCheckoutDeliverName)
        tvDeliverStreet = findViewById(R.id.tvCheckoutDeliverStreet)
        tvDeliverCityProvince = findViewById(R.id.tvCheckoutDeliverCityProvince)
        ivEditAddress = findViewById(R.id.ivCheckoutEditAddress)
        rgPayment = findViewById(R.id.rgPaymentMethod)
        tvSubtotal = findViewById(R.id.tvCheckoutSubtotal)
        tvTotal = findViewById(R.id.tvCheckoutTotal)
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder)

        subtotal = intent.getDoubleExtra("SUBTOTAL", 0.0)
        cartId = intent.getStringExtra("CART_ID") ?: ""
        total = subtotal + 100.0

        tvSubtotal.text = String.format("₱%.2f", subtotal)
        tvTotal.text = String.format("₱%.2f", total)

        btnBack.setOnClickListener { finish() }

        btnPlaceOrder.setOnClickListener {
            validateAndPlaceOrder()
        }

        ivEditAddress.setOnClickListener {
            showEditAddressDialog()
        }

        loadAddress()
        loadCartAndVariants()
    }

    private fun loadAddress() {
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
                            
                            tvDeliverName.text = currentRecipient
                            tvDeliverStreet.text = currentStreet
                            tvDeliverCityProvince.text = "$currentCity, $currentZip"
                            break
                        }
                    } else {
                        createDefaultAddressForUser(custId)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun createDefaultAddressForUser(custId: String) {
        FirebaseHelper.customersRef().child(custId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val firstName = snapshot.child("Cust_Firstname").value?.toString() ?: "Han"
                val lastName = snapshot.child("Cust_Lastname").value?.toString() ?: "Song"
                val fullName = "$firstName $lastName"

                val addrId = FirebaseHelper.addressesRef().push().key ?: ""
                val defaultAddress = com.example.zaloraapplication.models.Address(
                    Addrs_id = addrId,
                    Cust_Id = custId,
                    Addrs_Street = "Beep Street",
                    Addrs_City = "Limay, Bataan",
                    Addrs_ZipCode = "2103",
                    Addrs_RcpntName = fullName,
                    Addrs_Phone = "09123456789"
                )
                FirebaseHelper.addressesRef().child(addrId).setValue(defaultAddress)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun showEditAddressDialog() {
        val builder = android.app.AlertDialog.Builder(this)
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_address, null)
        
        val etRecipient = dialogView.findViewById<EditText>(R.id.etDlgRecipientName)
        val etStreet = dialogView.findViewById<EditText>(R.id.etDlgStreetAddress)
        val spinnerProvince = dialogView.findViewById<Spinner>(R.id.spinnerDlgProvince)
        val spinnerCity = dialogView.findViewById<Spinner>(R.id.spinnerDlgCity)
        val etZip = dialogView.findViewById<EditText>(R.id.etDlgZipCode)

        // Pre-fill text inputs
        etRecipient.setText(currentRecipient)
        etStreet.setText(currentStreet)
        etZip.setText(currentZip)

        // Parse saved city and province
        val cityParts = currentCity.split(",")
        val savedCity = if (cityParts.isNotEmpty()) cityParts[0].trim() else ""
        val savedProvince = if (cityParts.size > 1) cityParts[1].trim() else ""

        // Setup Spinners using PhilippineLocationHelper
        val provinces = PhilippineLocationHelper.getProvinces(this)
        val provinceNames = provinces.map { it.name }

        val provinceAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, provinceNames)
        provinceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerProvince.adapter = provinceAdapter

        // Pre-select province
        val provinceIndex = provinceNames.indexOfFirst { it.equals(savedProvince, ignoreCase = true) }
        if (provinceIndex >= 0) {
            spinnerProvince.setSelection(provinceIndex)
        }

        spinnerProvince.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedProvinceObj = provinces[position]
                val cities = PhilippineLocationHelper.getCitiesForProvince(this@CheckoutActivity, selectedProvinceObj.key)

                val cityAdapter = ArrayAdapter(this@CheckoutActivity, android.R.layout.simple_spinner_item, cities)
                cityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerCity.adapter = cityAdapter

                // Pre-select city once populated
                val cityIndex = cities.indexOfFirst { it.equals(savedCity, ignoreCase = true) }
                if (cityIndex >= 0) {
                    spinnerCity.setSelection(cityIndex)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        builder.setView(dialogView)
        val alertDialog = builder.create()

        // Bind custom action buttons
        val btnSave = dialogView.findViewById<Button>(R.id.btnDlgSave)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnDlgCancel)

        btnSave.setOnClickListener {
            val recipient = etRecipient.text.toString().trim()
            val street = etStreet.text.toString().trim()
            val province = spinnerProvince.selectedItem?.toString() ?: ""
            val city = spinnerCity.selectedItem?.toString() ?: ""
            val zip = etZip.text.toString().trim()

            if (recipient.isEmpty() || street.isEmpty() || province.isEmpty() || city.isEmpty() || zip.isEmpty()) {
                Toast.makeText(this@CheckoutActivity, "Please fill in all shipping fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val custId = sessionManager.getUserId() ?: return@setOnClickListener
            val addrId = if (activeAddressId.isNotEmpty()) activeAddressId else FirebaseHelper.addressesRef().push().key ?: ""
            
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
                    Toast.makeText(this@CheckoutActivity, "Address updated successfully!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(this@CheckoutActivity, "Failed to update address", Toast.LENGTH_SHORT).show()
                }

            alertDialog.dismiss()
        }

        btnCancel.setOnClickListener {
            alertDialog.dismiss()
        }

        alertDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        alertDialog.show()
    }

    private fun loadCartAndVariants() {
        if (cartId.isEmpty()) return

        FirebaseHelper.cartItemsRef().orderByChild("Cart_Id").equalTo(cartId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    checkoutItems.clear()
                    for (child in snapshot.children) {
                        val item = CartItem(
                            CItm_Id = child.child("CItm_Id").value?.toString() ?: child.key ?: "",
                            Cart_Id = child.child("Cart_Id").value?.toString() ?: "",
                            PVar_Id = child.child("PVar_Id").value?.toString() ?: "",
                            CItm_Quantity = child.child("CItm_Quantity").value?.toString()?.toIntOrNull() ?: 1
                        )
                        checkoutItems.add(item)
                    }

                    if (checkoutItems.isNotEmpty()) {
                        loadVariants()
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadVariants() {
        FirebaseHelper.variantsRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                resolvedVariants.clear()
                for (child in snapshot.children) {
                    val variant = child.toProductVariant()
                    resolvedVariants[variant.PVar_Id] = variant
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun validateAndPlaceOrder() {
        if (currentRecipient.isEmpty() || currentStreet.isEmpty() || currentCity.isEmpty() || currentZip.isEmpty()) {
            Toast.makeText(this, "Please set a valid shipping address", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedPaymentId = rgPayment.checkedRadioButtonId
        val paymentMethod = if (selectedPaymentId == R.id.rbWallet) "Z-Pay" else "COD"

        val custId = sessionManager.getUserId() ?: return

        btnPlaceOrder.isEnabled = false
        btnPlaceOrder.text = "PROCESSING..."

        if (paymentMethod == "Z-Pay") {
            FirebaseHelper.customersRef().child(custId)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val currentBalance = snapshot.child("Cust_Balance").value?.toString()?.toDoubleOrNull() ?: 0.0
                        if (currentBalance < total) {
                            Toast.makeText(this@CheckoutActivity, "Insufficient wallet balance", Toast.LENGTH_LONG).show()
                            btnPlaceOrder.isEnabled = true
                            btnPlaceOrder.text = "PLACE ORDER"
                        } else {
                            val newBalance = currentBalance - total
                            FirebaseHelper.customersRef().child(custId).child("Cust_Balance").setValue(newBalance.toString())
                            submitOrder(custId, currentRecipient, currentStreet, currentCity, currentZip, paymentMethod)
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        btnPlaceOrder.isEnabled = true
                        btnPlaceOrder.text = "PLACE ORDER"
                    }
                })
        } else {
            submitOrder(custId, currentRecipient, currentStreet, currentCity, currentZip, paymentMethod)
        }
    }

    private fun submitOrder(
        custId: String,
        name: String,
        street: String,
        city: String,
        zip: String,
        paymentMethod: String
    ) {
        val ordersRef = FirebaseHelper.ordersRef()
        val newOrderKey = ordersRef.push().key ?: UUID.randomUUID().toString()

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val orderData = hashMapOf(
            "Order_Id" to newOrderKey,
            "Cust_Id" to custId,
            "Order_TotalAmnt" to total.toString(),
            "Order_Status" to "Pending",
            "Order_PlacedAt" to timestamp,
            "Addrs_RcpntName" to name,
            "Addrs_Street" to street,
            "Addrs_City" to city,
            "Addrs_ZipCode" to zip,
            "Payment_Method" to paymentMethod
        )

        ordersRef.child(newOrderKey).setValue(orderData).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val orderItemRef = FirebaseHelper.orderItemsRef()
                for (item in checkoutItems) {
                    val variant = resolvedVariants[item.PVar_Id]
                    val price = variant?.PVar_Price ?: 0.0
                    val sub = price * item.CItm_Quantity

                    val itemKey = orderItemRef.push().key ?: UUID.randomUUID().toString()
                    val orderItemData = hashMapOf(
                        "OdItm_Id" to itemKey,
                        "Order_Id" to newOrderKey,
                        "PVar_Id" to item.PVar_Id,
                        "OdItm_Quantity" to item.CItm_Quantity.toString(),
                        "OdItm_Subtotal" to sub.toString()
                    )
                    orderItemRef.child(itemKey).setValue(orderItemData)

                    if (variant != null) {
                        val newQty = (variant.PVar_StockQuantity - item.CItm_Quantity).coerceAtLeast(0)
                        FirebaseHelper.variantsRef().child(variant.PVar_Id)
                            .child("PVar_StockQuantity").setValue(newQty.toString())
                    }
                }

                for (item in checkoutItems) {
                    FirebaseHelper.cartItemsRef().child(item.CItm_Id).removeValue()
                }

                Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_LONG).show()
                finish()
            } else {
                Toast.makeText(this, "Failed to submit order. Please try again.", Toast.LENGTH_SHORT).show()
                btnPlaceOrder.isEnabled = true
                btnPlaceOrder.text = "PLACE ORDER"
            }
        }
    }
}
