package com.example.zaloraapplication.customer

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.*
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

class WishlistFragment : Fragment() {

    private lateinit var llWishlistItemsContainer: LinearLayout
    private lateinit var layoutEmptyWishlist: LinearLayout
    private lateinit var tvWishlistTitle: TextView

    private val resolvedItems = ArrayList<ResolvedWishlistItem>()

    private lateinit var sessionManager: SessionManager
    private var wishlistId: String = ""
    private var cartId: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_wishlist, container, false)

        sessionManager = SessionManager(requireContext())

        llWishlistItemsContainer = view.findViewById(R.id.llWishlistItemsContainer)
        layoutEmptyWishlist = view.findViewById(R.id.layoutEmptyWishlist)
        tvWishlistTitle = view.findViewById(R.id.tvWishlistTitle)

        loadWishlist()
        loadCartId()

        return view
    }

    private fun loadCartId() {
        val custId = sessionManager.getUserId() ?: return
        FirebaseHelper.cartsRef().orderByChild("Cust_Id").equalTo(custId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            cartId = child.child("Cart_Id").value?.toString() ?: child.key ?: ""
                            break
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadWishlist() {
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
                            loadWishlistItems()
                        } else {
                            showEmptyState()
                        }
                    } else {
                        provisionNewWishlist(custId)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun provisionNewWishlist(custId: String) {
        val newWishId = FirebaseHelper.wishlistRef().push().key ?: ""
        val newWishlistNode = mapOf(
            "Wish_Id" to newWishId,
            "Cust_Id" to custId,
            "Wish_CreatedAt" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        )
        FirebaseHelper.wishlistRef().child(newWishId).setValue(newWishlistNode)
    }

    private fun loadWishlistItems() {
        FirebaseHelper.wishlistItemsRef().orderByChild("Wish_Id").equalTo(wishlistId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val rawItems = ArrayList<WishlistItem>()
                    for (child in snapshot.children) {
                        val wItem = WishlistItem(
                            WItm_Id = child.child("WItm_Id").value?.toString() ?: child.child("witm_Id").value?.toString() ?: child.key ?: "",
                            Wish_Id = child.child("Wish_Id").value?.toString() ?: child.child("wish_Id").value?.toString() ?: "",
                            PVar_Id = child.child("PVar_Id").value?.toString() ?: child.child("pvar_Id").value?.toString() ?: "",
                            WItm_AddedAt = child.child("WItm_AddedAt").value?.toString() ?: child.child("witm_AddedAt").value?.toString() ?: ""
                        )
                        rawItems.add(wItem)
                    }

                    if (rawItems.isEmpty()) {
                        showEmptyState()
                        return
                    }

                    resolveWishlistDetails(rawItems)
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun resolveWishlistDetails(rawItems: List<WishlistItem>) {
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
                                             var variant = variantsMap[rawItem.PVar_Id]
                                             var product = if (variant != null) productsMap[variant.Prod_Id] else productsMap[rawItem.PVar_Id]
                                             
                                             if (product == null && variant != null) {
                                                 product = productsMap[variant.Prod_Id]
                                             }
                                             
                                             if (product == null) continue
                                             
                                             if (variant == null) {
                                                 variant = ProductVariant(
                                                     PVar_Id = rawItem.PVar_Id,
                                                     Prod_Id = product.Prod_Id,
                                                     PVar_Size = "Standard Size",
                                                     PVar_Color = "Standard Color",
                                                     PVar_Price = product.Prod_BasePrice,
                                                     PVar_StockQuantity = 99
                                                 )
                                             }

                                             val brandName = brandsMap[product.Brand_Id] ?: "Zalora Brand"
                                             val imgUrl = imagesMap[product.Prod_Id] ?: ""

                                             resolvedItems.add(ResolvedWishlistItem(rawItem, variant, product, brandName, imgUrl))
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

    private fun rebuildWishlist() {
        val ctx = context ?: return
        llWishlistItemsContainer.removeAllViews()
        val inflater = layoutInflater

        for (item in resolvedItems) {
            val itemView = inflater.inflate(R.layout.item_wishlist, llWishlistItemsContainer, false)

            val ivImage = itemView.findViewById<ImageView>(R.id.ivWishlistImage)
            val tvBrand = itemView.findViewById<TextView>(R.id.tvWishlistBrand)
            val tvName = itemView.findViewById<TextView>(R.id.tvWishlistName)
            val tvPrice = itemView.findViewById<TextView>(R.id.tvWishlistPrice)
            val tvOriginalPrice = itemView.findViewById<TextView>(R.id.tvWishlistOriginalPrice)
            val btnDelete = itemView.findViewById<ImageView>(R.id.btnWishlistDelete)
            val btnAddToBag = itemView.findViewById<Button>(R.id.btnWishlistAddToBag)

            tvBrand.text = item.brandName.uppercase()
            tvName.text = item.product.Prod_Name

            val unitPrice = if (item.variant.PVar_Price > 0.0) item.variant.PVar_Price else item.product.Prod_BasePrice
            val activePrice = unitPrice * 0.80 // standard 20% discount on wishlist favorite steels

            tvPrice.text = String.format("Php %,.2f", activePrice)
            tvOriginalPrice.text = String.format("Php %,.2f", unitPrice)
            tvOriginalPrice.paintFlags = tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

            val imgUrl = item.imageUrl
            if (imgUrl.isNotEmpty()) {
                if (imgUrl.startsWith("data:image/") && imgUrl.contains("base64,")) {
                    val base64Str = imgUrl.substringAfter("base64,")
                    try {
                        val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                        Glide.with(ctx).load(imageBytes).into(ivImage)
                    } catch (e: Exception) {}
                } else {
                    val fullUrl = if (imgUrl.startsWith("http://") || imgUrl.startsWith("https://")) {
                        imgUrl
                    } else {
                        "http://10.0.2.2/ZaloraWebsite/$imgUrl"
                    }
                    Glide.with(ctx).load(fullUrl).into(ivImage)
                }
            }

            btnDelete.setOnClickListener {
                removeFromWishlist(item.wishlistItem.WItm_Id)
            }

            btnAddToBag.setOnClickListener {
                val custId = sessionManager.getUserId() ?: return@setOnClickListener

                btnAddToBag.isEnabled = false
                btnAddToBag.text = "ADDING..."

                val cartsRef = FirebaseHelper.cartsRef()
                cartsRef.orderByChild("Cust_Id").equalTo(custId)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            var resolvedCartId = ""
                            if (snapshot.exists()) {
                                for (child in snapshot.children) {
                                    resolvedCartId = child.child("Cart_Id").value?.toString() ?: child.key ?: ""
                                    break
                                }
                            }

                            if (resolvedCartId.isEmpty()) {
                                val newCartRef = cartsRef.push()
                                resolvedCartId = newCartRef.key ?: ""
                                val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                                val cartMap = mapOf(
                                    "Cart_Id" to resolvedCartId,
                                    "Cust_Id" to custId,
                                    "Cart_CreatedAt" to nowStr,
                                    "Cart_UpdatedAt" to nowStr
                                )
                                newCartRef.setValue(cartMap)
                                    .addOnSuccessListener {
                                        addWishlistItemToCart(resolvedCartId, item, btnAddToBag)
                                    }
                                    .addOnFailureListener {
                                        btnAddToBag.isEnabled = true
                                        btnAddToBag.text = "Add to Bag"
                                        Toast.makeText(ctx, "Failed to create bag", Toast.LENGTH_SHORT).show()
                                    }
                            } else {
                                addWishlistItemToCart(resolvedCartId, item, btnAddToBag)
                            }
                        }

                        override fun onCancelled(error: DatabaseError) {
                            btnAddToBag.isEnabled = true
                            btnAddToBag.text = "Add to Bag"
                        }
                    })
            }

            llWishlistItemsContainer.addView(itemView)
        }
    }

    private fun removeFromWishlist(itemId: String) {
        FirebaseHelper.wishlistItemsRef().child(itemId).removeValue()
    }

    private fun addWishlistItemToCart(resolvedCartId: String, item: ResolvedWishlistItem, button: Button) {
        val ctx = context ?: return
        val cartItemsRef = FirebaseHelper.cartItemsRef()

        cartItemsRef.orderByChild("Cart_Id").equalTo(resolvedCartId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var existingKey = ""
                    var existingQty = 0

                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            val childPVarId = child.child("PVar_Id").value?.toString() ?: ""
                            if (childPVarId == item.variant.PVar_Id) {
                                existingKey = child.key ?: ""
                                existingQty = child.child("CItm_Quantity").value?.toString()?.toIntOrNull() ?: 0
                                break
                            }
                        }
                    }

                    if (existingKey.isNotEmpty()) {
                        cartItemsRef.child(existingKey).child("CItm_Quantity").setValue(existingQty + 1)
                            .addOnSuccessListener {
                                Toast.makeText(ctx, "Added another ${item.product.Prod_Name} to Bag!", Toast.LENGTH_SHORT).show()
                                removeFromWishlist(item.wishlistItem.WItm_Id)
                            }
                            .addOnFailureListener {
                                button.isEnabled = true
                                button.text = "Add to Bag"
                            }
                    } else {
                        val newItemRef = cartItemsRef.push()
                        val newItemId = newItemRef.key ?: ""
                        val cartItemMap = mapOf(
                            "CItm_Id" to newItemId,
                            "Cart_Id" to resolvedCartId,
                            "PVar_Id" to item.variant.PVar_Id,
                            "CItm_Quantity" to 1,
                            "CItm_AddedAt" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                        )
                        cartItemsRef.child(newItemId).setValue(cartItemMap)
                            .addOnSuccessListener {
                                Toast.makeText(ctx, "${item.product.Prod_Name} moved to Bag!", Toast.LENGTH_SHORT).show()
                                removeFromWishlist(item.wishlistItem.WItm_Id)
                            }
                            .addOnFailureListener {
                                button.isEnabled = true
                                button.text = "Add to Bag"
                            }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    button.isEnabled = true
                    button.text = "Add to Bag"
                }
            })
    }

    private fun showEmptyState() {
        resolvedItems.clear()
        llWishlistItemsContainer.removeAllViews()
        layoutEmptyWishlist.visibility = View.VISIBLE
        tvWishlistTitle.text = "Wishlist"
    }

    private fun hideEmptyState() {
        layoutEmptyWishlist.visibility = View.GONE
        rebuildWishlist()
        tvWishlistTitle.text = "Wishlist (${resolvedItems.size})"
    }
}
