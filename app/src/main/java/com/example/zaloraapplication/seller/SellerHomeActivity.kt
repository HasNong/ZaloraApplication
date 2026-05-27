package com.example.zaloraapplication.seller

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.MainActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.utils.SessionManager
import com.google.android.material.bottomnavigation.BottomNavigationView

class SellerHomeActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_seller_home)

        sessionManager = SessionManager(this)
        bottomNavigation = findViewById(R.id.seller_bottom_navigation)

        if (savedInstanceState == null) {
            loadFragment(SellerDashboardFragment())
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_seller_dashboard -> SellerDashboardFragment()
                R.id.nav_seller_inventory -> SellerInventoryFragment()
                R.id.nav_seller_orders -> SellerOrdersFragment()
                R.id.nav_seller_profile -> SellerProfileFragment()
                else -> SellerDashboardFragment()
            }
            loadFragment(fragment)
        }
    }


    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.seller_fragment_container, fragment)
            .commit()
        return true
    }
}
