package com.example.zaloraapplication.customer

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.CartItem
import com.example.zaloraapplication.models.ProductVariant
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.toProduct
import com.example.zaloraapplication.utils.toProductVariant
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.*

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var ivImage: ImageView
    private lateinit var tvBrand: TextView
    private lateinit var tvName: TextView
    private lateinit var tvPrice: TextView
    private lateinit var tvDesc: TextView
    private lateinit var spinnerSize: Spinner
    private lateinit var spinnerColor: Spinner
    private lateinit var btnAddToBag: Button
    private lateinit var btnWishlistToggle: ImageButton

    private var wishlistId: String = ""
    private var isWishlisted: Boolean = false
    private var wishlistItemId: String = ""

    private var productId: String = ""
    private var basePrice: Double = 0.0
    private val variants = ArrayList<ProductVariant>()
    
    private val sizes = ArrayList<String>()
    private val colors = ArrayList<String>()
    private lateinit var sizeAdapter: ArrayAdapter<String>
    private lateinit var colorAdapter: ArrayAdapter<String>

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        sessionManager = SessionManager(this)

        btnBack = findViewById(R.id.btnBack)
        ivImage = findViewById(R.id.ivDetailImage)
        tvBrand = findViewById(R.id.tvDetailBrand)
        tvName = findViewById(R.id.tvDetailName)
        tvPrice = findViewById(R.id.tvDetailPrice)
        tvDesc = findViewById(R.id.tvDetailDesc)
        spinnerSize = findViewById(R.id.spinnerSize)
        spinnerColor = findViewById(R.id.spinnerColor)
        btnAddToBag = findViewById(R.id.btnAddToBag)
        btnWishlistToggle = findViewById(R.id.btnWishlistToggle)
        btnWishlistToggle.isEnabled = false // Disabled until variants load

        btnWishlistToggle.setOnClickListener {
            toggleWishlist()
        }

        productId = intent.getStringExtra("PRODUCT_ID") ?: ""
        tvName.text = intent.getStringExtra("PRODUCT_NAME") ?: "Product Details"
        tvBrand.text = (intent.getStringExtra("BRAND_NAME") ?: "Zalora").uppercase()

        val imgUrl = intent.getStringExtra("IMAGE_URL") ?: ""
        if (imgUrl.isNotEmpty()) {
            if (imgUrl.startsWith("data:image/") && imgUrl.contains("base64,")) {
                val base64Str = imgUrl.substringAfter("base64,")
                try {
                    val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                    Glide.with(this)
                        .load(imageBytes)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_report_image)
                        .into(ivImage)
                } catch (e: Exception) {
                    ivImage.setImageResource(android.R.drawable.ic_menu_report_image)
                }
            } else {
                val fullUrl = if (imgUrl.startsWith("http://") || imgUrl.startsWith("https://")) {
                    imgUrl
                } else {
                    "http://10.0.2.2/ZaloraWebsite/$imgUrl"
                }
                Glide.with(this)
                    .load(fullUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivImage)
            }
        } else {
            loadImage()
        }

        btnBack.setOnClickListener {
            finish()
        }

        sizeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sizes)
        sizeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSize.adapter = sizeAdapter

        colorAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, colors)
        colorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerColor.adapter = colorAdapter

        spinnerSize.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updatePriceDisplay()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerColor.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updatePriceDisplay()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnAddToBag.setOnClickListener {
            performAddToBag()
        }

        loadProductDetails()
        loadVariants()
    }

    private fun loadProductDetails() {
        FirebaseHelper.productsRef().orderByChild("Prod_Id").equalTo(productId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val child = snapshot.children.firstOrNull() ?: return
                        val prod = child.toProduct()
                        
                        tvDesc.text = if (prod.Prod_Desc.trim().isNotEmpty()) {
                            prod.Prod_Desc
                        } else {
                            "Crafted with refined elegance and premium materials. This classic piece features a timeless silhouette, sophisticated detailing, and superior comfort designed to seamlessly integrate into your daily wardrobe."
                        }
                        
                        basePrice = prod.Prod_BasePrice
                        updatePriceDisplay()
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadImage() {
        FirebaseHelper.imagesRef().orderByChild("Prod_Id").equalTo(productId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var imgUrl = ""
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            val isPrimary = child.child("PImg_IsPrimary").value?.toString()?.toIntOrNull() ?: 0
                            val url = child.child("PImg_ImgUrl").value?.toString() ?: ""
                            if (isPrimary == 1 || imgUrl.isEmpty()) {
                                imgUrl = url
                            }
                        }
                    }
                    
                    if (imgUrl.isNotEmpty()) {
                        if (imgUrl.startsWith("data:image/") && imgUrl.contains("base64,")) {
                            val base64Str = imgUrl.substringAfter("base64,")
                            try {
                                val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                                Glide.with(this@ProductDetailActivity)
                                    .load(imageBytes)
                                    .placeholder(android.R.drawable.ic_menu_gallery)
                                    .error(android.R.drawable.ic_menu_report_image)
                                    .into(ivImage)
                            } catch (e: Exception) {
                                ivImage.setImageResource(android.R.drawable.ic_menu_report_image)
                            }
                        } else {
                            val fullUrl = if (imgUrl.startsWith("http://") || imgUrl.startsWith("https://")) {
                                imgUrl
                            } else {
                                "http://10.0.2.2/ZaloraWebsite/$imgUrl"
                            }
                            Glide.with(this@ProductDetailActivity)
                                .load(fullUrl)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .error(android.R.drawable.ic_menu_report_image)
                                .into(ivImage)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadVariants() {
        FirebaseHelper.variantsRef().orderByChild("Prod_Id").equalTo(productId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    variants.clear()
                    sizes.clear()
                    colors.clear()

                    for (child in snapshot.children) {
                        val variant = child.toProductVariant()
                        variants.add(variant)

                        if (variant.PVar_Size.isNotEmpty() && !sizes.contains(variant.PVar_Size)) {
                            sizes.add(variant.PVar_Size)
                        }
                        if (variant.PVar_Color.isNotEmpty() && !colors.contains(variant.PVar_Color)) {
                            colors.add(variant.PVar_Color)
                        }
                    }

                    if (sizes.isEmpty()) sizes.add("Standard Size")
                    if (colors.isEmpty()) colors.add("Standard Color")

                    sizeAdapter.notifyDataSetChanged()
                    colorAdapter.notifyDataSetChanged()
                    updatePriceDisplay()

                    btnWishlistToggle.isEnabled = true
                    checkWishlistStatus()
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun updatePriceDisplay() {
        val selectedSize = spinnerSize.selectedItem?.toString() ?: ""
        val selectedColor = spinnerColor.selectedItem?.toString() ?: ""

        val matchedVariant = variants.find {
            (it.PVar_Size == selectedSize || (selectedSize == "Standard Size" && it.PVar_Size.isEmpty())) &&
            (it.PVar_Color == selectedColor || (selectedColor == "Standard Color" && it.PVar_Color.isEmpty()))
        }

        val displayPrice = if (matchedVariant != null && matchedVariant.PVar_Price > 0.0) {
            matchedVariant.PVar_Price
        } else {
            basePrice
        }

        tvPrice.text = String.format("₱%.2f", displayPrice)
    }

    private fun performAddToBag() {
        val selectedSize = spinnerSize.selectedItem?.toString() ?: ""
        val selectedColor = spinnerColor.selectedItem?.toString() ?: ""

        val matchedVariant = variants.find {
            (it.PVar_Size == selectedSize || (selectedSize == "Standard Size" && it.PVar_Size.isEmpty())) &&
            (it.PVar_Color == selectedColor || (selectedColor == "Standard Color" && it.PVar_Color.isEmpty()))
        }

        val pvarId = matchedVariant?.PVar_Id ?: ""
        if (pvarId.isEmpty()) {
            Toast.makeText(this, "Valid variant is not available", Toast.LENGTH_SHORT).show()
            return
        }

        if (matchedVariant != null && matchedVariant.PVar_StockQuantity <= 0) {
            Toast.makeText(this, "This size/color is out of stock!", Toast.LENGTH_SHORT).show()
            return
        }

        val custId = sessionManager.getUserId() ?: return

        btnAddToBag.isEnabled = false
        btnAddToBag.text = "ADDING..."

        // 1. Get or Create Cart
        val cartsRef = FirebaseHelper.cartsRef()
        cartsRef.orderByChild("Cust_Id").equalTo(custId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var cartId = ""
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            cartId = child.child("Cart_Id").value?.toString() ?: child.key ?: ""
                            break
                        }
                    }

                    if (cartId.isEmpty()) {
                        // Create a new cart
                        val newCartRef = cartsRef.push()
                        cartId = newCartRef.key ?: ""
                        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

                        val cartMap = mapOf(
                            "Cart_Id" to cartId,
                            "Cust_Id" to custId,
                            "Cart_CreatedAt" to nowStr,
                            "Cart_UpdatedAt" to nowStr
                        )

                        newCartRef.setValue(cartMap)
                            .addOnSuccessListener {
                                checkAndAddCartItem(cartId, pvarId)
                            }
                            .addOnFailureListener {
                                btnAddToBag.isEnabled = true
                                btnAddToBag.text = "ADD TO BAG"
                                Toast.makeText(this@ProductDetailActivity, "Failed to create bag", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        checkAndAddCartItem(cartId, pvarId)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    btnAddToBag.isEnabled = true
                    btnAddToBag.text = "ADD TO BAG"
                }
            })
    }

    private fun checkAndAddCartItem(cartId: String, pvarId: String) {
        val cartItemsRef = FirebaseHelper.cartItemsRef()
        cartItemsRef.orderByChild("Cart_Id").equalTo(cartId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var existingKey = ""
                    var existingQty = 0

                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            val childPVarId = child.child("PVar_Id").value?.toString() ?: ""
                            if (childPVarId == pvarId) {
                                existingKey = child.key ?: ""
                                existingQty = child.child("CItm_Quantity").value?.toString()?.toIntOrNull() ?: 0
                                break
                            }
                        }
                    }

                    val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

                    if (existingKey.isNotEmpty()) {
                        // Update existing quantity
                        cartItemsRef.child(existingKey).child("CItm_Quantity").setValue(existingQty + 1)
                            .addOnSuccessListener {
                                onAddSuccess()
                            }
                            .addOnFailureListener {
                                onAddFailure()
                            }
                    } else {
                        // Insert new cart item using Map to enforce exact case matching
                        val newItemRef = cartItemsRef.push()
                        val newItemId = newItemRef.key ?: ""

                        val itemMap = mapOf(
                            "CItm_Id" to newItemId,
                            "Cart_Id" to cartId,
                            "PVar_Id" to pvarId,
                            "CItm_Quantity" to 1,
                            "CItm_AddedAt" to nowStr
                        )

                        newItemRef.setValue(itemMap)
                            .addOnSuccessListener {
                                onAddSuccess()
                            }
                            .addOnFailureListener {
                                onAddFailure()
                            }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    btnAddToBag.isEnabled = true
                    btnAddToBag.text = "ADD TO BAG"
                }
            })
    }

    private fun onAddSuccess() {
        btnAddToBag.isEnabled = true
        btnAddToBag.text = "ADDED TO BAG!"
        Toast.makeText(this, "Added to shopping bag!", Toast.LENGTH_SHORT).show()
        
        // Reset button text after 2 seconds
        btnBack.postDelayed({
            btnAddToBag.text = "ADD TO BAG"
        }, 2000)
    }

    private fun onAddFailure() {
        btnAddToBag.isEnabled = true
        btnAddToBag.text = "ADD TO BAG"
        Toast.makeText(this, "Failed to add to bag", Toast.LENGTH_SHORT).show()
    }

    private fun checkWishlistStatus() {
        val custId = sessionManager.getUserId() ?: return

        FirebaseHelper.wishlistRef().orderByChild("Cust_Id").equalTo(custId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            wishlistId = child.child("Wish_Id").value?.toString() ?: child.child("wish_Id").value?.toString() ?: child.key ?: ""
                            break
                        }
                        if (wishlistId.isNotEmpty()) {
                            checkIfProductInWishlist()
                        }
                    } else {
                        // Create a wishlist if none exists
                        val newWishId = FirebaseHelper.wishlistRef().push().key ?: ""
                        val newWishlistNode = mapOf(
                            "Wish_Id" to newWishId,
                            "Cust_Id" to custId,
                            "Wish_CreatedAt" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                        )
                        FirebaseHelper.wishlistRef().child(newWishId).setValue(newWishlistNode)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun checkIfProductInWishlist() {
        FirebaseHelper.wishlistItemsRef().orderByChild("Wish_Id").equalTo(wishlistId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    isWishlisted = false
                    wishlistItemId = ""
                    val variantIds = variants.map { it.PVar_Id }.toSet()
                    
                    for (child in snapshot.children) {
                        val pvarId = child.child("PVar_Id").value?.toString() ?: child.child("pvar_Id").value?.toString() ?: ""
                        val legacyProdId = child.child("Prod_Id").value?.toString() ?: child.child("prod_Id").value?.toString() ?: ""
                        
                        if ((pvarId.isNotEmpty() && (variantIds.contains(pvarId) || pvarId == productId)) || legacyProdId == productId) {
                            isWishlisted = true
                            wishlistItemId = child.child("WItm_Id").value?.toString() ?: child.child("witm_Id").value?.toString() ?: child.key ?: ""
                            break
                        }
                    }

                    if (isWishlisted) {
                        btnWishlistToggle.setImageResource(android.R.drawable.btn_star_big_on)
                        btnWishlistToggle.setColorFilter(android.graphics.Color.parseColor("#FFD700")) // Golden Star!
                    } else {
                        btnWishlistToggle.setImageResource(android.R.drawable.btn_star_big_off)
                        btnWishlistToggle.setColorFilter(android.graphics.Color.parseColor("#888888")) // Grey Star!
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun toggleWishlist() {
        if (wishlistId.isEmpty()) {
            Toast.makeText(this, "Loading wishlist, please wait...", Toast.LENGTH_SHORT).show()
            return
        }

        if (isWishlisted) {
            // Remove from wishlist
            FirebaseHelper.wishlistItemsRef().child(wishlistItemId).removeValue()
                .addOnSuccessListener {
                    Toast.makeText(this, "Removed from Wishlist!", Toast.LENGTH_SHORT).show()
                }
        } else {
            // Add to wishlist
            var targetPVarId = variants.firstOrNull()?.PVar_Id ?: ""
            if (targetPVarId.isEmpty()) {
                targetPVarId = productId // Fallback to productId if no variants found
            }

            val newItmId = FirebaseHelper.wishlistItemsRef().push().key ?: ""
            val newItmMap = mapOf(
                "WItm_Id" to newItmId,
                "Wish_Id" to wishlistId,
                "PVar_Id" to targetPVarId,
                "WItm_AddedAt" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            )
            FirebaseHelper.wishlistItemsRef().child(newItmId).setValue(newItmMap)
                .addOnSuccessListener {
                    Toast.makeText(this, "Added to Wishlist!", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
