package com.example.zaloraapplication.customer

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.Product
import com.example.zaloraapplication.models.ResolvedProduct
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.toProduct
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.bumptech.glide.Glide

class CategoryProductsFragment : Fragment() {

    private lateinit var ivBack: ImageView
    private lateinit var etSearch: EditText
    private lateinit var tvCategoryTitle: TextView
    private lateinit var llProductsContainer: LinearLayout

    private var targetCategory: String = "All Products"

    private val allProducts = ArrayList<Product>()
    private val brandsMap = HashMap<String, String>()
    private val categoriesMap = HashMap<String, String>()
    private val imagesMap = HashMap<String, String>()

    private val resolvedProducts = ArrayList<ResolvedProduct>()
    private val filteredProducts = ArrayList<ResolvedProduct>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_category_products, container, false)

        targetCategory = arguments?.getString("CATEGORY_NAME") ?: "All Products"

        ivBack = view.findViewById(R.id.ivBack)
        etSearch = view.findViewById(R.id.etSearchCategoryProducts)
        tvCategoryTitle = view.findViewById(R.id.tvCategoryTitle)
        llProductsContainer = view.findViewById(R.id.llCategoryProductsContainer)

        // Pre-fill search box styling representing active category filter
        etSearch.setText(targetCategory)
        tvCategoryTitle.text = "Just For You in $targetCategory"

        ivBack.setOnClickListener {
            // Smoothly go back to the Categories list fragment
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, CategoriesFragment())
                .commit()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadData()

        return view
    }

    private fun loadData() {
        val ctx = context ?: return
        FirebaseHelper.brandsRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(brandSnapshot: DataSnapshot) {
                brandsMap.clear()
                for (child in brandSnapshot.children) {
                    val id = child.child("Brand_Id").value?.toString() ?: child.key ?: ""
                    val name = child.child("Brand_Name").value?.toString() ?: ""
                    if (id.isNotEmpty()) {
                        brandsMap[id] = name
                    }
                }
                loadCategories()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(ctx, "Failed to load brands", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun loadCategories() {
        FirebaseHelper.categoriesRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(catSnapshot: DataSnapshot) {
                categoriesMap.clear()
                for (child in catSnapshot.children) {
                    val id = child.child("Ctgry_Id").value?.toString() ?: child.key ?: ""
                    val name = child.child("Ctgry_Name").value?.toString() ?: ""
                    if (id.isNotEmpty()) {
                        categoriesMap[id] = name
                    }
                }
                loadImages()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadImages() {
        FirebaseHelper.imagesRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(imgSnapshot: DataSnapshot) {
                imagesMap.clear()
                for (child in imgSnapshot.children) {
                    val prodId = child.child("Prod_Id").value?.toString() ?: ""
                    val url = child.child("PImg_ImgUrl").value?.toString() ?: ""
                    val isPrimary = child.child("PImg_IsPrimary").value?.toString()?.toIntOrNull() ?: 0
                    
                    if (prodId.isNotEmpty()) {
                        if (isPrimary == 1 || !imagesMap.containsKey(prodId)) {
                            imagesMap[prodId] = url
                        }
                    }
                }
                loadProducts()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadProducts() {
        FirebaseHelper.productsRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(prodSnapshot: DataSnapshot) {
                allProducts.clear()
                resolvedProducts.clear()
                for (child in prodSnapshot.children) {
                    val prod = child.toProduct()

                    if (prod.Prod_IsActive == 1 && prod.Prod_IsDeleted == 0) {
                        allProducts.add(prod)
                        
                        val brandName = brandsMap[prod.Brand_Id] ?: "Zalora Brand"
                        val catName = categoriesMap[prod.Ctgry_Id] ?: "General"
                        val imgUrl = imagesMap[prod.Prod_Id] ?: ""

                        resolvedProducts.add(ResolvedProduct(prod, brandName, catName, imgUrl))
                    }
                }
                applyFilters()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun applyFilters() {
        val query = etSearch.text.toString().trim().lowercase()

        filteredProducts.clear()
        for (item in resolvedProducts) {
            val matchesSearch = item.product.Prod_Name.lowercase().contains(query) ||
                    item.brandName.lowercase().contains(query)
            
            // Only filter category if we are not displaying "All Products"
            val matchesCategory = targetCategory.equals("All Products", ignoreCase = true) ||
                    item.categoryName.equals(targetCategory, ignoreCase = true)

            if (matchesCategory) {
                // If query is different from category name, filter by it too
                if (query.isNotEmpty() && !query.equals(targetCategory, ignoreCase = true)) {
                    if (matchesSearch) {
                        filteredProducts.add(item)
                    }
                } else {
                    filteredProducts.add(item)
                }
            }
        }
        renderProductsGrid()
    }

    private fun renderProductsGrid() {
        val ctx = context ?: return
        llProductsContainer.removeAllViews()
        val inflater = layoutInflater

        var i = 0
        while (i < filteredProducts.size) {
            val rowLayout = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val product1 = filteredProducts[i]
            val view1 = inflater.inflate(R.layout.item_product, rowLayout, false).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            bindProductView(view1, product1)
            rowLayout.addView(view1)

            if (i + 1 < filteredProducts.size) {
                val product2 = filteredProducts[i + 1]
                val view2 = inflater.inflate(R.layout.item_product, rowLayout, false).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
                }
                bindProductView(view2, product2)
                rowLayout.addView(view2)
            } else {
                val spacer = View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
                }
                rowLayout.addView(spacer)
            }

            llProductsContainer.addView(rowLayout)
            i += 2
        }
    }

    private fun bindProductView(view: View, resolvedProduct: ResolvedProduct) {
        val ivImage = view.findViewById<ImageView>(R.id.ivProductImage)
        val tvBrand = view.findViewById<TextView>(R.id.tvProductBrand)
        val tvName = view.findViewById<TextView>(R.id.tvProductName)
        val tvPrice = view.findViewById<TextView>(R.id.tvProductPrice)

        tvBrand.text = resolvedProduct.brandName.uppercase()
        tvName.text = resolvedProduct.product.Prod_Name
        tvPrice.text = String.format("₱%,.2f", resolvedProduct.product.Prod_BasePrice)

        val imgUrl = resolvedProduct.imageUrl
        if (imgUrl.isNotEmpty()) {
            if (imgUrl.startsWith("data:image/") && imgUrl.contains("base64,")) {
                val base64Str = imgUrl.substringAfter("base64,")
                try {
                    val imageBytes = android.util.Base64.decode(base64Str, android.util.Base64.DEFAULT)
                    Glide.with(view.context)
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
                Glide.with(view.context)
                    .load(fullUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivImage)
            }
        } else {
            ivImage.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        view.setOnClickListener {
            val intent = Intent(activity, ProductDetailActivity::class.java).apply {
                putExtra("PRODUCT_ID", resolvedProduct.product.Prod_Id)
                putExtra("PRODUCT_NAME", resolvedProduct.product.Prod_Name)
                putExtra("BRAND_NAME", resolvedProduct.brandName)
                
                val passingImgUrl = if (imgUrl.startsWith("data:image/")) "" else imgUrl
                putExtra("IMAGE_URL", passingImgUrl)
            }
            startActivity(intent)
        }
    }
}
