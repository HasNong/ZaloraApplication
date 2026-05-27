package com.example.zaloraapplication.customer

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.example.zaloraapplication.utils.FirebaseHelper
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.bumptech.glide.Glide

class CategoriesFragment : Fragment() {

    private lateinit var llCategoriesContainer: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_categories, container, false)

        llCategoriesContainer = view.findViewById(R.id.llCategoriesContainer)

        loadCategoriesFromDb()

        return view
    }

    private fun loadCategoriesFromDb() {
        FirebaseHelper.categoriesRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                llCategoriesContainer.removeAllViews()
                val ctx = context ?: return
                val inflater = layoutInflater

                // 1. Manually add "All Products" Card
                val allCard = inflater.inflate(R.layout.item_category_card, llCategoriesContainer, false)
                val tvAllName = allCard.findViewById<TextView>(R.id.tvCategoryName)
                val ivAllImage = allCard.findViewById<ImageView>(R.id.ivCategoryImage)

                tvAllName.text = "All Products"
                Glide.with(ctx)
                    .load("https://images.unsplash.com/photo-1483985988355-763728e1935b?w=300&q=80")
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivAllImage)

                allCard.setOnClickListener {
                    val fragment = CategoryProductsFragment().apply {
                        arguments = Bundle().apply {
                            putString("CATEGORY_NAME", "All Products")
                        }
                    }
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .commit()
                }
                llCategoriesContainer.addView(allCard)

                // 2. Add database categories dynamically
                for (child in snapshot.children) {
                    val catName = child.child("Ctgry_Name").value?.toString() ?: ""
                    if (catName.isEmpty()) continue

                    // Inflate reusable premium category card
                    val cardView = inflater.inflate(R.layout.item_category_card, llCategoriesContainer, false)
                    val tvName = cardView.findViewById<TextView>(R.id.tvCategoryName)
                    val ivImage = cardView.findViewById<ImageView>(R.id.ivCategoryImage)

                    tvName.text = catName

                    // Map beautiful fashion look matching database category name
                    val lowerName = catName.lowercase()
                    val imageUrl = when {
                        lowerName.contains("women") -> "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=300&q=80"
                        lowerName.contains("men") -> "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&q=80"
                        lowerName.contains("kids") -> "https://images.unsplash.com/photo-1519457431-44ccd64a579b?w=300&q=80"
                        lowerName.contains("beauty") -> "https://images.unsplash.com/photo-1522335789203-aabd1fc54bc9?w=300&q=80"
                        lowerName.contains("luxury") -> "https://images.unsplash.com/photo-1483985988355-763728e1935b?w=300&q=80"
                        else -> "https://images.unsplash.com/photo-1490481651871-ab68de25d43d?w=300&q=80"
                    }

                    Glide.with(ctx)
                        .load(imageUrl)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(ivImage)

                    // Click action: Select storefront category instantly and navigate back to Home storefront
                    cardView.setOnClickListener {
                        val fragment = CategoryProductsFragment().apply {
                            arguments = Bundle().apply {
                                putString("CATEGORY_NAME", catName)
                            }
                        }
                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .commit()
                    }

                    llCategoriesContainer.addView(cardView)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Failed to load categories", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
