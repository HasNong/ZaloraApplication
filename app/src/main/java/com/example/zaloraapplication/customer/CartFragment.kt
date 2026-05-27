package com.example.zaloraapplication.customer

import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.CartItem
import com.example.zaloraapplication.models.Product
import com.example.zaloraapplication.models.ProductVariant
import com.example.zaloraapplication.models.ResolvedCartItem
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.toProduct
import com.example.zaloraapplication.utils.toProductVariant
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CartFragment : Fragment() {

    private lateinit var tvCartTitle: TextView
    private lateinit var llCartItemsContainer: LinearLayout
    private lateinit var llActiveCartBlock: LinearLayout
    private lateinit var layoutEmptyCart: LinearLayout
    private lateinit var tvCartTotal: TextView
    private lateinit var btnCheckout: Button
    private lateinit var cbAllItems: CheckBox

    // Summary elements
    private lateinit var tvSummarySubtotalLabel: TextView
    private lateinit var tvSummarySubtotal: TextView
    private lateinit var tvSummarySaving: TextView

    // Top Finds
    private lateinit var llTopFindsContainer: LinearLayout

    private val resolvedItems = ArrayList<ResolvedCartItem>()
    private val selectedItemIds = HashSet<String>() // Set to track selected cart items

    // Address elements
    private lateinit var tvDeliverName: TextView
    private lateinit var tvDeliverStreet: TextView
    private lateinit var tvDeliverCityProvince: TextView
    private lateinit var ivEditAddress: ImageView
    private var activeAddressId: String = ""

    private lateinit var sessionManager: SessionManager
    private var cartId: String = ""
    private var cartSubtotal: Double = 0.0
    private var cartSavings: Double = 0.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_cart, container, false)

        sessionManager = SessionManager(requireContext())

        tvCartTitle = view.findViewById(R.id.tvCartTitle)
        llCartItemsContainer = view.findViewById(R.id.llCartItemsContainer)
        llActiveCartBlock = view.findViewById(R.id.llActiveCartBlock)
        layoutEmptyCart = view.findViewById(R.id.layoutEmptyCart)
        tvCartTotal = view.findViewById(R.id.tvCartTotal)
        btnCheckout = view.findViewById(R.id.btnCheckout)
        cbAllItems = view.findViewById(R.id.cbAllItems)

        tvSummarySubtotalLabel = view.findViewById(R.id.tvSummarySubtotalLabel)
        tvSummarySubtotal = view.findViewById(R.id.tvSummarySubtotal)
        tvSummarySaving = view.findViewById(R.id.tvSummarySaving)

        llTopFindsContainer = view.findViewById(R.id.llTopFindsContainer)

        // Bind Address Views
        tvDeliverName = view.findViewById(R.id.tvDeliverName)
        tvDeliverStreet = view.findViewById(R.id.tvDeliverStreet)
        tvDeliverCityProvince = view.findViewById(R.id.tvDeliverCityProvince)
        ivEditAddress = view.findViewById(R.id.ivEditAddress)

        ivEditAddress.setOnClickListener {
            showEditAddressDialog()
        }

        btnCheckout.setOnClickListener {
            val selectedCartItems = resolvedItems.filter { selectedItemIds.contains(it.cartItem.CItm_Id) }
            if (selectedCartItems.isEmpty()) {
                Toast.makeText(context, "Please select at least one item to checkout", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(requireActivity(), CheckoutActivity::class.java).apply {
                    putExtra("SUBTOTAL", cartSubtotal - cartSavings)
                    putExtra("CART_ID", cartId)
                }
                startActivity(intent)
            }
        }

        // Toggle all checkboxes
        cbAllItems.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedItemIds.addAll(resolvedItems.map { it.cartItem.CItm_Id })
            } else {
                selectedItemIds.clear()
            }
            refreshPrices()
            rebuildCartList()
        }

        loadCart()
        loadTopFinds()
        loadAddress()

        return view
    }

    private fun loadCart() {
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.cartsRef().orderByChild("Cust_Id").equalTo(custId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            cartId = child.child("Cart_Id").value?.toString() ?: child.key ?: ""
                            break
                        }
                        if (cartId.isNotEmpty()) {
                            loadCartItems()
                        } else {
                            showEmptyState()
                        }
                    } else {
                        showEmptyState()
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadCartItems() {
        val cartItemsRef = FirebaseHelper.cartItemsRef()
        cartItemsRef.orderByChild("Cart_Id").equalTo(cartId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(cartItemsSnapshot: DataSnapshot) {
                    val rawItems = ArrayList<CartItem>()
                    for (child in cartItemsSnapshot.children) {
                        val cItem = CartItem(
                            CItm_Id = child.child("CItm_Id").value?.toString() ?: child.key ?: "",
                            Cart_Id = child.child("Cart_Id").value?.toString() ?: "",
                            PVar_Id = child.child("PVar_Id").value?.toString() ?: "",
                            CItm_Quantity = child.child("CItm_Quantity").value?.toString()?.toIntOrNull() ?: 1,
                            CItm_AddedAt = child.child("CItm_AddedAt").value?.toString() ?: ""
                        )
                        rawItems.add(cItem)
                    }

                    if (rawItems.isEmpty()) {
                        showEmptyState()
                        return
                    }

                    resolveCartDetails(rawItems)
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun resolveCartDetails(rawItems: List<CartItem>) {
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

                        FirebaseHelper.brandsRef().addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(brandSnapshot: DataSnapshot) {
                                val brandsMap = HashMap<String, String>()
                                for (child in brandSnapshot.children) {
                                    val bId = child.child("Brand_Id").value?.toString() ?: child.key ?: ""
                                    val bName = child.child("Brand_Name").value?.toString() ?: ""
                                    brandsMap[bId] = bName
                                }

                                FirebaseHelper.imagesRef().addListenerForSingleValueEvent(object : ValueEventListener {
                                    override fun onDataChange(imageSnapshot: DataSnapshot) {
                                        val imagesMap = HashMap<String, String>()
                                        for (child in imageSnapshot.children) {
                                            val pId = child.child("Prod_Id").value?.toString() ?: ""
                                            val url = child.child("PImg_ImgUrl").value?.toString() ?: ""
                                            val isPrimary = child.child("PImg_IsPrimary").value?.toString()?.toIntOrNull() ?: 0
                                            
                                            if (pId.isNotEmpty()) {
                                                if (isPrimary == 1 || !imagesMap.containsKey(pId)) {
                                                    imagesMap[pId] = url
                                                }
                                            }
                                        }

                                        resolvedItems.clear()
                                        for (rawItem in rawItems) {
                                            val variant = variantsMap[rawItem.PVar_Id] ?: continue
                                            val product = productsMap[variant.Prod_Id] ?: continue
                                            val brandName = brandsMap[product.Brand_Id] ?: "Zalora Brand"
                                            val imgUrl = imagesMap[product.Prod_Id] ?: ""

                                            resolvedItems.add(ResolvedCartItem(rawItem, variant, product, brandName, imgUrl))
                                        }

                                        // Auto-select items by default
                                        for (item in resolvedItems) {
                                            if (!selectedItemIds.contains(item.cartItem.CItm_Id)) {
                                                selectedItemIds.add(item.cartItem.CItm_Id)
                                            }
                                        }

                                        if (resolvedItems.isEmpty()) {
                                            showEmptyState()
                                        } else {
                                            hideEmptyState()
                                        }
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

    private fun rebuildCartList() {
        val ctx = context ?: return
        llCartItemsContainer.removeAllViews()
        val inflater = layoutInflater

        for (item in resolvedItems) {
            val itemView = inflater.inflate(R.layout.item_cart, llCartItemsContainer, false)

            val cbSelect = itemView.findViewById<CheckBox>(R.id.cbSelectItem)
            val ivImage = itemView.findViewById<ImageView>(R.id.ivCartImage)
            val tvBrand = itemView.findViewById<TextView>(R.id.tvCartBrand)
            val tvName = itemView.findViewById<TextView>(R.id.tvCartName)
            val tvVariant = itemView.findViewById<TextView>(R.id.tvCartVariant)
            val tvQtyLabel = itemView.findViewById<TextView>(R.id.tvCartQtyLabel)
            val tvPrice = itemView.findViewById<TextView>(R.id.tvCartPrice)
            val tvOriginalPrice = itemView.findViewById<TextView>(R.id.tvCartOriginalPrice)
            val tvDiscountPercentage = itemView.findViewById<TextView>(R.id.tvCartDiscountPercentage)
            val btnDelete = itemView.findViewById<ImageView>(R.id.btnCartDelete)

            tvBrand.text = item.brandName.uppercase()
            tvName.text = item.product.Prod_Name
            
            // Format dynamic size descriptor
            val size = if (item.variant.PVar_Size.isNotEmpty()) item.variant.PVar_Size else "Standard"
            tvVariant.text = "Size: $size"
            
            // Format dynamic Qty selector pill
            tvQtyLabel.text = "Qty: ${item.cartItem.CItm_Quantity} ▾"

            val basePrice = item.product.Prod_BasePrice
            val discountFraction = 0.20 // 20% discount standard across storefront ZALORA Steals
            val unitPrice = if (item.variant.PVar_Price > 0.0) item.variant.PVar_Price else basePrice
            val activePrice = unitPrice * (1.0 - discountFraction)

            tvPrice.text = String.format("Php %,.2f", activePrice * item.cartItem.CItm_Quantity)
            tvOriginalPrice.text = String.format("Php %,.2f", unitPrice * item.cartItem.CItm_Quantity)
            tvOriginalPrice.paintFlags = tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            tvDiscountPercentage.text = "-20%"

            // Selection change handler
            cbSelect.isChecked = selectedItemIds.contains(item.cartItem.CItm_Id)
            cbSelect.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedItemIds.add(item.cartItem.CItm_Id)
                } else {
                    selectedItemIds.remove(item.cartItem.CItm_Id)
                }
                refreshPrices()
            }

            // Image binding (support base64 and remote HTTP urls)
            val imgUrl = item.imageUrl
            if (imgUrl.isNotEmpty()) {
                if (imgUrl.startsWith("data:image/") && imgUrl.contains("base64,")) {
                    val base64Str = imgUrl.substringAfter("base64,")
                    try {
                        val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                        Glide.with(ctx).load(imageBytes).into(ivImage)
                    } catch (e: Exception) {
                        ivImage.setImageResource(android.R.drawable.ic_menu_report_image)
                    }
                } else {
                    val fullUrl = if (imgUrl.startsWith("http://") || imgUrl.startsWith("https://")) {
                        imgUrl
                    } else {
                        "http://10.0.2.2/ZaloraWebsite/$imgUrl"
                    }
                    Glide.with(ctx).load(fullUrl).into(ivImage)
                }
            } else {
                ivImage.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            // Bind Qty dropdown action
            tvQtyLabel.setOnClickListener {
                val popup = PopupMenu(ctx, tvQtyLabel)
                for (qtyVal in 1..10) {
                    popup.menu.add("$qtyVal")
                }
                popup.setOnMenuItemClickListener { menuItm ->
                    val chosenQty = menuItm.title.toString().toIntOrNull() ?: 1
                    updateQuantityInDb(item.cartItem.CItm_Id, chosenQty)
                    true
                }
                popup.show()
            }

            // Bind Delete action
            btnDelete.setOnClickListener {
                deleteItemFromDb(item.cartItem.CItm_Id)
            }

            llCartItemsContainer.addView(itemView)
        }
    }

    private fun refreshPrices() {
        var subtotal = 0.0
        var totalSaving = 0.0
        var totalCount = 0

        for (item in resolvedItems) {
            if (selectedItemIds.contains(item.cartItem.CItm_Id)) {
                val basePrice = item.product.Prod_BasePrice
                val unitPrice = if (item.variant.PVar_Price > 0.0) item.variant.PVar_Price else basePrice
                val quantity = item.cartItem.CItm_Quantity

                subtotal += unitPrice * quantity
                totalSaving += (unitPrice * 0.20) * quantity
                totalCount += quantity
            }
        }

        cartSubtotal = subtotal
        cartSavings = totalSaving

        val displayTotal = subtotal - totalSaving + 149.00 // PHP 149 standard shipping included

        tvCartTotal.text = String.format("Php %,.2f", displayTotal)
        tvCartTitle.text = "Bag ($totalCount)"

        // Summary details card updates
        tvSummarySubtotalLabel.text = "Sub-total ($totalCount item${if (totalCount > 1) "s" else ""})"
        tvSummarySubtotal.text = String.format("Php %,.2f", subtotal)
        tvSummarySaving.text = String.format("- Php %,.2f", totalSaving)
    }

    private fun updateQuantityInDb(itemId: String, newQty: Int) {
        val cartItemsRef = FirebaseHelper.cartItemsRef()
        cartItemsRef.child(itemId).child("CItm_Quantity").setValue(newQty)
    }

    private fun deleteItemFromDb(itemId: String) {
        val cartItemsRef = FirebaseHelper.cartItemsRef()
        cartItemsRef.child(itemId).removeValue()
    }

    private fun showEmptyState() {
        resolvedItems.clear()
        llCartItemsContainer.removeAllViews()
        layoutEmptyCart.visibility = View.VISIBLE
        llActiveCartBlock.visibility = View.GONE
        tvCartTotal.text = "Php 0.00"
        tvCartTitle.text = "Bag"
        cartSubtotal = 0.0
        cartSavings = 0.0
    }

    private fun hideEmptyState() {
        layoutEmptyCart.visibility = View.GONE
        llActiveCartBlock.visibility = View.VISIBLE
        rebuildCartList()
        refreshPrices()
    }

    private fun loadTopFinds() {
        val ctx = context ?: return
        FirebaseHelper.productsRef().limitToFirst(8).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                llTopFindsContainer.removeAllViews()
                val inflater = layoutInflater

                // Preload categories and images mapping for recommended products
                FirebaseHelper.brandsRef().addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(brandSnapshot: DataSnapshot) {
                        val localBrands = HashMap<String, String>()
                        for (child in brandSnapshot.children) {
                            val id = child.child("Brand_Id").value?.toString() ?: child.key ?: ""
                            val name = child.child("Brand_Name").value?.toString() ?: ""
                            localBrands[id] = name
                        }

                        FirebaseHelper.imagesRef().addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(imageSnapshot: DataSnapshot) {
                                val localImages = HashMap<String, String>()
                                for (child in imageSnapshot.children) {
                                    val pId = child.child("Prod_Id").value?.toString() ?: ""
                                    val url = child.child("PImg_ImgUrl").value?.toString() ?: ""
                                    localImages[pId] = url
                                }

                                for (child in snapshot.children) {
                                    val prod = child.toProduct()
                                    if (prod.Prod_IsActive == 1 && prod.Prod_IsDeleted == 0) {
                                        val recView = inflater.inflate(R.layout.item_recommended_product, llTopFindsContainer, false)

                                        val ivRecImage = recView.findViewById<ImageView>(R.id.ivRecImage)
                                        val tvRecBrand = recView.findViewById<TextView>(R.id.tvRecBrand)
                                        val tvRecName = recView.findViewById<TextView>(R.id.tvRecName)
                                        val tvRecPrice = recView.findViewById<TextView>(R.id.tvRecPrice)
                                        val tvRecOriginalPrice = recView.findViewById<TextView>(R.id.tvRecOriginalPrice)
                                        val tvRecDiscount = recView.findViewById<TextView>(R.id.tvRecDiscount)
                                        val btnAdd = recView.findViewById<Button>(R.id.btnRecAddToBag)

                                        val brandName = localBrands[prod.Brand_Id] ?: "Zalora Brand"
                                        tvRecBrand.text = brandName.uppercase()
                                        tvRecName.text = prod.Prod_Name

                                        val unitPrice = prod.Prod_BasePrice
                                        val activePrice = unitPrice * 0.65 // standard 35% recommendation discount

                                        tvRecPrice.text = String.format("Php %,.2f", activePrice)
                                        tvRecOriginalPrice.text = String.format("Php %,.2f", unitPrice)
                                        tvRecOriginalPrice.paintFlags = tvRecOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                                        tvRecDiscount.text = "-35%"

                                        val imgUrl = localImages[prod.Prod_Id] ?: ""
                                        if (imgUrl.isNotEmpty()) {
                                            if (imgUrl.startsWith("data:image/") && imgUrl.contains("base64,")) {
                                                val base64Str = imgUrl.substringAfter("base64,")
                                                try {
                                                    val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                                                    Glide.with(ctx).load(imageBytes).into(ivRecImage)
                                                } catch (e: Exception) {}
                                            } else {
                                                val fullUrl = if (imgUrl.startsWith("http://") || imgUrl.startsWith("https://")) {
                                                    imgUrl
                                                } else {
                                                    "http://10.0.2.2/ZaloraWebsite/$imgUrl"
                                                }
                                                Glide.with(ctx).load(fullUrl).into(ivRecImage)
                                            }
                                        }

                                        // Dynamic interactive ADD TO BAG!
                                        btnAdd.setOnClickListener {
                                            if (cartId.isEmpty()) {
                                                Toast.makeText(ctx, "Loading cart, please wait...", Toast.LENGTH_SHORT).show()
                                                return@setOnClickListener
                                            }

                                            // Resolve first variant of product from db
                                            FirebaseHelper.variantsRef().orderByChild("Prod_Id").equalTo(prod.Prod_Id)
                                                .addListenerForSingleValueEvent(object : ValueEventListener {
                                                    override fun onDataChange(varSnapshot: DataSnapshot) {
                                                        var varId = ""
                                                        for (varChild in varSnapshot.children) {
                                                            varId = varChild.child("PVar_Id").value?.toString() ?: varChild.key ?: ""
                                                            break
                                                        }
                                                        if (varId.isEmpty()) {
                                                            varId = FirebaseHelper.variantsRef().push().key ?: ""
                                                            val defaultVariant = ProductVariant(
                                                                PVar_Id = varId,
                                                                Prod_Id = prod.Prod_Id,
                                                                PVar_Size = "Standard",
                                                                PVar_Color = "Default",
                                                                PVar_StockQuantity = 10,
                                                                PVar_Price = prod.Prod_BasePrice
                                                            )
                                                            FirebaseHelper.variantsRef().child(varId).setValue(defaultVariant)
                                                        }

                                                        // Check if this variant is already in their bag!
                                                        var alreadyInBag = false
                                                        var existingItemId = ""
                                                        var existingQty = 1
                                                        for (resolvedItem in resolvedItems) {
                                                            if (resolvedItem.variant.PVar_Id == varId) {
                                                                alreadyInBag = true
                                                                existingItemId = resolvedItem.cartItem.CItm_Id
                                                                existingQty = resolvedItem.cartItem.CItm_Quantity
                                                                break
                                                            }
                                                        }

                                                        if (alreadyInBag) {
                                                            // Just increment quantity!
                                                            FirebaseHelper.cartItemsRef().child(existingItemId).child("CItm_Quantity").setValue(existingQty + 1)
                                                            Toast.makeText(ctx, "Incremented ${prod.Prod_Name} quantity in bag!", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            // Add new item node!
                                                            val newItemId = FirebaseHelper.cartItemsRef().push().key ?: ""
                                                            val newCartItem = CartItem(
                                                                CItm_Id = newItemId,
                                                                Cart_Id = cartId,
                                                                PVar_Id = varId,
                                                                CItm_Quantity = 1,
                                                                CItm_AddedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                                                            )
                                                            FirebaseHelper.cartItemsRef().child(newItemId).setValue(newCartItem)
                                                            Toast.makeText(ctx, "Added ${prod.Prod_Name} to your shopping bag!", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }

                                                    override fun onCancelled(error: DatabaseError) {}
                                                })
                                        }

                                        llTopFindsContainer.addView(recView)
                                    }
                                }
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

    private fun loadAddress() {
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.addressesRef().orderByChild("Cust_Id").equalTo(custId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            activeAddressId = child.child("Addrs_id").value?.toString() ?: child.key ?: ""
                            val street = child.child("Addrs_Street").value?.toString() ?: ""
                            val city = child.child("Addrs_City").value?.toString() ?: ""
                            val zip = child.child("Addrs_ZipCode").value?.toString() ?: ""
                            val recipient = child.child("Addrs_RcpntName").value?.toString() ?: ""
                            
                            tvDeliverName.text = recipient
                            tvDeliverStreet.text = street
                            tvDeliverCityProvince.text = "$city, $zip"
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
                val firstName = snapshot.child("Cust_Firstname").value?.toString() ?: "Tenkai"
                val lastName = snapshot.child("Cust_Lastname").value?.toString() ?: "Yu"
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
        val ctx = context ?: return
        val builder = android.app.AlertDialog.Builder(ctx)
        builder.setTitle("Edit Delivery Address")

        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val density = resources.displayMetrics.density
            val pad = (16 * density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val etRecipient = EditText(ctx).apply {
            hint = "Recipient Name"
            setText(tvDeliverName.text)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8, 0, 8) }
        }

        val etStreet = EditText(ctx).apply {
            hint = "Street Address"
            setText(tvDeliverStreet.text)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8, 0, 8) }
        }

        val etCity = EditText(ctx).apply {
            hint = "City / Province"
            val textParts = tvDeliverCityProvince.text.split(",")
            val cityVal = if (textParts.isNotEmpty()) textParts[0].trim() else ""
            setText(cityVal)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8, 0, 8) }
        }

        val etZip = EditText(ctx).apply {
            hint = "Zip Code"
            val textParts = tvDeliverCityProvince.text.split(",")
            val zipVal = if (textParts.size > 1) textParts[1].trim() else ""
            setText(zipVal)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8, 0, 8) }
        }

        layout.addView(etRecipient)
        layout.addView(etStreet)
        layout.addView(etCity)
        layout.addView(etZip)

        builder.setView(layout)

        builder.setPositiveButton("Save") { dialog, _ ->
            val recipient = etRecipient.text.toString().trim()
            val street = etStreet.text.toString().trim()
            val city = etCity.text.toString().trim()
            val zip = etZip.text.toString().trim()

            if (recipient.isEmpty() || street.isEmpty() || city.isEmpty() || zip.isEmpty()) {
                Toast.makeText(ctx, "Please fill in all address fields", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            val custId = sessionManager.getUserId() ?: return@setPositiveButton
            val addrId = if (activeAddressId.isNotEmpty()) activeAddressId else FirebaseHelper.addressesRef().push().key ?: ""

            val addressUpdate = com.example.zaloraapplication.models.Address(
                Addrs_id = addrId,
                Cust_Id = custId,
                Addrs_Street = street,
                Addrs_City = city,
                Addrs_ZipCode = zip,
                Addrs_RcpntName = recipient,
                Addrs_Phone = "09123456789"
            )

            FirebaseHelper.addressesRef().child(addrId).setValue(addressUpdate)
                .addOnSuccessListener {
                    Toast.makeText(ctx, "Address updated successfully!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(ctx, "Failed to update address", Toast.LENGTH_SHORT).show()
                }

            dialog.dismiss()
        }

        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.dismiss()
        }

        builder.show()
    }
}
