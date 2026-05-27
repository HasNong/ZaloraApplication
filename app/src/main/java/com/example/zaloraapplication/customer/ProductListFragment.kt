package com.example.zaloraapplication.customer

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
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

class ProductListFragment : Fragment() {

    private lateinit var etSearch: EditText
    private lateinit var spinnerCategory: Spinner
    private lateinit var lvProducts: ListView
    private lateinit var llCategoryPills: LinearLayout
    private lateinit var llProductsContainer: LinearLayout

    private var selectedCategoryTab: String = "All"

    private val allProducts = ArrayList<Product>()
    private val brandsMap = HashMap<String, String>()
    private val categoriesMap = HashMap<String, String>()
    private val imagesMap = HashMap<String, String>() // Prod_Id -> ImgUrl

    private val resolvedProducts = ArrayList<ResolvedProduct>()
    private val filteredProducts = ArrayList<ResolvedProduct>()
    private val categoryList = ArrayList<String>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_product_list, container, false)

        etSearch = view.findViewById(R.id.etSearch)
        spinnerCategory = view.findViewById(R.id.spinnerCategory)
        lvProducts = view.findViewById(R.id.lvProducts)
        llCategoryPills = view.findViewById(R.id.llCategoryPills)
        llProductsContainer = view.findViewById(R.id.llProductsContainer)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Consume dynamic category filter selection from Categories tab
        val act = activity
        if (act is CustomerHomeActivity) {
            selectedCategoryTab = act.selectedCategoryFilter
            act.selectedCategoryFilter = "All" // Reset after consuming
        }

        // Bind gorgeous background banner image views
        val ivPromoBanner1 = view.findViewById<ImageView>(R.id.ivPromoBanner1)
        val ivPromoBanner2 = view.findViewById<ImageView>(R.id.ivPromoBanner2)
        val ivBrandMango = view.findViewById<ImageView>(R.id.ivBrandMango)
        val ivBrandAldo = view.findViewById<ImageView>(R.id.ivBrandAldo)
        val ivBrandHM = view.findViewById<ImageView>(R.id.ivBrandHM)
        val ivStealsBanner = view.findViewById<ImageView>(R.id.ivStealsBanner)

        // Load gorgeous high-fidelity Unsplash fashion images using Glide!
        Glide.with(this)
            .load("https://images.unsplash.com/photo-1511556532299-8f662fc26c06?auto=format&fit=crop&w=800&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivPromoBanner1)

        Glide.with(this)
            .load("https://images.unsplash.com/photo-1469334031218-e382a71b716b?auto=format&fit=crop&w=800&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivPromoBanner2)

        Glide.with(this)
            .load("https://images.unsplash.com/photo-1485968579580-b6d095142e6e?auto=format&fit=crop&w=500&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivBrandMango)

        Glide.with(this)
            .load("https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=500&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivBrandAldo)

        Glide.with(this)
            .load("https://images.unsplash.com/photo-1529139574466-a303027c1d8b?auto=format&fit=crop&w=500&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivBrandHM)

        Glide.with(this)
            .load("https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=800&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivStealsBanner)

        loadData()

        return view
    }

    private fun loadData() {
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
                Toast.makeText(context, "Failed to load brands", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun loadCategories() {
        FirebaseHelper.categoriesRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(catSnapshot: DataSnapshot) {
                categoriesMap.clear()
                categoryList.clear()
                categoryList.add("All")
                for (child in catSnapshot.children) {
                    val id = child.child("Ctgry_Id").value?.toString() ?: child.key ?: ""
                    val name = child.child("Ctgry_Name").value?.toString() ?: ""
                    if (id.isNotEmpty()) {
                        categoriesMap[id] = name
                        categoryList.add(name)
                    }
                }
                buildCategoryPills()
                loadImages()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun buildCategoryPills() {
        val ctx = context ?: return
        llCategoryPills.removeAllViews()
        for (category in categoryList) {
            val tv = TextView(ctx).apply {
                text = category
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setPadding(
                    (16 * resources.displayMetrics.density).toInt(),
                    (8 * resources.displayMetrics.density).toInt(),
                    (16 * resources.displayMetrics.density).toInt(),
                    (8 * resources.displayMetrics.density).toInt()
                )

                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (10 * resources.displayMetrics.density).toInt()
                }
                layoutParams = lp

                if (category.equals(selectedCategoryTab, ignoreCase = true)) {
                    setBackgroundResource(R.drawable.bg_category_pill_selected)
                    setTextColor(Color.WHITE)
                } else {
                    setBackgroundResource(R.drawable.bg_category_pill_unselected)
                    setTextColor(Color.parseColor("#444444"))
                }

                setOnClickListener {
                    selectedCategoryTab = category
                    buildCategoryPills()
                    applyFilters()
                }
            }
            llCategoryPills.addView(tv)
        }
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
        val category = selectedCategoryTab

        filteredProducts.clear()
        for (item in resolvedProducts) {
            val matchesSearch = item.product.Prod_Name.lowercase().contains(query) ||
                    item.brandName.lowercase().contains(query)
            
            val matchesCategory = category == "All" || item.categoryName.equals(category, ignoreCase = true)

            if (matchesSearch && matchesCategory) {
                filteredProducts.add(item)
            }
        }
        renderProductsGrid()
    }

    private fun renderProductsGrid() {
        llProductsContainer.removeAllViews()
        val ctx = context ?: return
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

            // Product 1
            val product1 = filteredProducts[i]
            val view1 = inflater.inflate(R.layout.item_product, rowLayout, false).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            bindProductView(view1, product1)
            rowLayout.addView(view1)

            // Product 2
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

    override fun onResume() {
        super.onResume()
        consumeFilter()
    }

    private fun consumeFilter() {
        val act = activity
        if (act is CustomerHomeActivity) {
            val filter = act.selectedCategoryFilter
            // Force reload if a different filter was requested
            if (filter != "All" || selectedCategoryTab != "All") {
                selectedCategoryTab = filter
                act.selectedCategoryFilter = "All" // Reset
                if (resolvedProducts.isNotEmpty()) {
                    buildCategoryPills()
                    applyFilters()
                }
            }
        }
    }
}
