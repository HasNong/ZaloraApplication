package com.example.zaloraapplication.customer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.R
import com.google.android.material.bottomnavigation.BottomNavigationView

class CustomerHomeActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    var selectedCategoryFilter: String = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_home)

        bottomNavigation = findViewById(R.id.bottom_navigation)

        // Set default fragment
        if (savedInstanceState == null) {
            loadFragment(ProductListFragment())
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_home -> ProductListFragment()
                R.id.nav_categories -> CategoriesFragment()
                R.id.nav_bag -> CartFragment()
                R.id.nav_wishlist -> WishlistFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> ProductListFragment()
            }
            loadFragment(fragment)
        }
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
        return true
    }
}
