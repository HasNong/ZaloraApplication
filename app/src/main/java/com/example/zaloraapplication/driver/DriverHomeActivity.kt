package com.example.zaloraapplication.driver

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.zaloraapplication.MainActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.utils.SessionManager
import com.google.android.material.bottomnavigation.BottomNavigationView

class DriverHomeActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_home)

        sessionManager = SessionManager(this)
        bottomNavigation = findViewById(R.id.driver_bottom_navigation)

        if (savedInstanceState == null) {
            loadFragment(DriverDashboardFragment())
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_driver_dashboard -> DriverDashboardFragment()
                R.id.nav_driver_earnings -> DriverEarningsFragment()
                R.id.nav_driver_profile -> DriverProfileFragment()
                else -> DriverDashboardFragment()
            }
            loadFragment(fragment)
        }
    }

    private fun logoutDriver() {
        sessionManager.logout()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.driver_fragment_container, fragment)
            .commit()
        return true
    }
}
