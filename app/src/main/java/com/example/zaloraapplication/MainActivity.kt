package com.example.zaloraapplication

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.zaloraapplication.auth.LoginActivity
import com.example.zaloraapplication.customer.CustomerHomeActivity
import com.example.zaloraapplication.driver.DriverHomeActivity
import com.example.zaloraapplication.seller.SellerHomeActivity
import com.example.zaloraapplication.utils.SessionManager

/**
 * Splash screen that routes to the correct activity based on login state.
 * - Not logged in → LoginActivity
 * - Customer → CustomerHomeActivity
 * - Seller → SellerHomeActivity
 * - Driver → DriverHomeActivity
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Show splash for 1.5 seconds then route
        Handler(Looper.getMainLooper()).postDelayed({
            routeUser()
        }, 1500)
    }

    private fun routeUser() {
        val session = SessionManager(this)

        if (!session.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        when (session.getRole()) {
            "customer" -> {
                startActivity(Intent(this, CustomerHomeActivity::class.java))
                finish()
            }
            "seller" -> {
                startActivity(Intent(this, SellerHomeActivity::class.java))
                finish()
            }
            "driver" -> {
                startActivity(Intent(this, DriverHomeActivity::class.java))
                finish()
            }
            else -> {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
    }
}