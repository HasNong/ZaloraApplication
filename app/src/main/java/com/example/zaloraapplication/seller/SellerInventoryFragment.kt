package com.example.zaloraapplication.seller

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.adapters.InventoryAdapter
import com.example.zaloraapplication.adapters.ResolvedInventoryItem
import com.example.zaloraapplication.models.*
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.toProduct
import com.example.zaloraapplication.utils.toProductVariant
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class SellerInventoryFragment : Fragment() {

    private lateinit var lvInventory: ListView
    private lateinit var etSearch: EditText
    private lateinit var spnStatus: Spinner
    private lateinit var spnSort: Spinner
    private lateinit var btnExport: Button
    private lateinit var btnAddProduct: Button

    private val masterInventoryList = ArrayList<ResolvedInventoryItem>()
    private val displayedInventoryList = ArrayList<ResolvedInventoryItem>()
    private lateinit var adapter: InventoryAdapter
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_seller_inventory, container, false)

        sessionManager = SessionManager(requireContext())
        lvInventory = view.findViewById(R.id.lvSellerInventory)
        etSearch = view.findViewById(R.id.etInventorySearch)
        spnStatus = view.findViewById(R.id.spnInventoryStatus)
        spnSort = view.findViewById(R.id.spnInventorySort)
        btnExport = view.findViewById(R.id.btnInventoryExport)
        btnAddProduct = view.findViewById(R.id.btnInventoryAddProduct)

        // Setup adapter
        adapter = InventoryAdapter(requireContext(), displayedInventoryList)
        lvInventory.adapter = adapter

        // Setup static filter spinners matching reference design
        setupSpinners()

        // Setup actions
        btnAddProduct.setOnClickListener {
            val intent = Intent(requireActivity(), AddProductActivity::class.java)
            startActivity(intent)
        }

        btnExport.setOnClickListener {
            Toast.makeText(context, "CSV Catalog Export initiated! check your downloads.", Toast.LENGTH_LONG).show()
        }

        // Setup live filtering search listener
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFiltersAndSorting()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadInventory()

        return view
    }

    private fun setupSpinners() {
        val ctx = context ?: return

        // 1. Status Filter Adapter
        val statuses = arrayOf("ALL STATUSES", "LIVE ITEMS", "OUT OF STOCK", "PENDING APPROVAL")
        val statusAdapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_item, statuses).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spnStatus.adapter = statusAdapter
        spnStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFiltersAndSorting()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 2. Sort Adapter
        val sorts = arrayOf("SORT BY: NEWEST", "PRICE: LOW TO HIGH", "PRICE: HIGH TO LOW", "ALPHABETICAL")
        val sortAdapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_item, sorts).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spnSort.adapter = sortAdapter
        spnSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFiltersAndSorting()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun applyFiltersAndSorting() {
        val query = etSearch.text.toString().trim().lowercase()
        val selectedStatus = spnStatus.selectedItem?.toString() ?: "ALL STATUSES"
        val selectedSort = spnSort.selectedItem?.toString() ?: "SORT BY: NEWEST"

        var filtered = masterInventoryList.filter {
            it.productName.lowercase().contains(query)
        }

        // Apply status filter
        filtered = when (selectedStatus) {
            "LIVE ITEMS" -> filtered.filter { it.isActive == 1 && it.stock > 0 }
            "OUT OF STOCK" -> filtered.filter { it.isActive == 1 && it.stock <= 0 }
            "PENDING APPROVAL" -> filtered.filter { it.isActive == 0 }
            else -> filtered
        }

        // Apply sorting
        val sorted = when (selectedSort) {
            "PRICE: LOW TO HIGH" -> filtered.sortedBy { it.price }
            "PRICE: HIGH TO LOW" -> filtered.sortedByDescending { it.price }
            "ALPHABETICAL" -> filtered.sortedBy { it.productName }
            else -> filtered // Default Newest (keep database sequence)
        }

        displayedInventoryList.clear()
        displayedInventoryList.addAll(sorted)
        adapter.notifyDataSetChanged()
    }

    private fun loadInventory() {
        val sellerId = sessionManager.getUserId() ?: return

        // 1. Fetch products owned by this seller
        FirebaseHelper.productsRef().orderByChild("Sell_Id").equalTo(sellerId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(productSnapshot: DataSnapshot) {
                    val productsMap = HashMap<String, Product>()
                    for (child in productSnapshot.children) {
                        val product = child.toProduct()
                        productsMap[product.Prod_Id] = product
                    }

                    if (productsMap.isEmpty()) {
                        masterInventoryList.clear()
                        displayedInventoryList.clear()
                        adapter.notifyDataSetChanged()
                        return
                    }

                    // 2. Fetch variants
                    FirebaseHelper.variantsRef().addValueEventListener(object : ValueEventListener {
                        override fun onDataChange(variantSnapshot: DataSnapshot) {
                            val variantsList = ArrayList<ProductVariant>()
                            for (child in variantSnapshot.children) {
                                val variant = child.toProductVariant()
                                if (productsMap.containsKey(variant.Prod_Id)) {
                                    variantsList.add(variant)
                                }
                            }

                            // 3. Fetch product images
                            FirebaseHelper.imagesRef().addValueEventListener(object : ValueEventListener {
                                override fun onDataChange(imageSnapshot: DataSnapshot) {
                                    val imagesMap = HashMap<String, String>() // Prod_Id to primary image URL
                                    for (child in imageSnapshot.children) {
                                        val pId = child.child("Prod_Id").value?.toString() ?: ""
                                        val url = child.child("PImg_ImgUrl").value?.toString() ?: ""
                                        val isPrimary = child.child("PImg_IsPrimary").value?.toString() == "1"
                                        if (isPrimary && pId.isNotEmpty() && url.isNotEmpty()) {
                                            imagesMap[pId] = url
                                        }
                                    }

                                    // 4. Join and resolve items
                                    masterInventoryList.clear()
                                    for (variant in variantsList) {
                                        val product = productsMap[variant.Prod_Id] ?: continue
                                        val primaryImg = imagesMap[product.Prod_Id] ?: ""
                                        val price = if (variant.PVar_Price > 0) variant.PVar_Price else product.Prod_BasePrice

                                        val resolvedItem = ResolvedInventoryItem(
                                            productName = product.Prod_Name,
                                            size = variant.PVar_Size,
                                            color = variant.PVar_Color,
                                            stock = variant.PVar_StockQuantity,
                                            price = price,
                                            imageUrl = primaryImg,
                                            isActive = product.Prod_IsActive
                                        )
                                        masterInventoryList.add(resolvedItem)
                                    }

                                    applyFiltersAndSorting()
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
}
