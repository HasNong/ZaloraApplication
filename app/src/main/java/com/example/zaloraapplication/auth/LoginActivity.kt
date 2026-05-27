package com.example.zaloraapplication.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.customer.CustomerHomeActivity
import com.example.zaloraapplication.driver.DriverHomeActivity
import com.example.zaloraapplication.models.Customer
import com.example.zaloraapplication.models.Driver
import com.example.zaloraapplication.models.Seller
import com.example.zaloraapplication.seller.SellerHomeActivity
import com.example.zaloraapplication.utils.BCryptHelper
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.example.zaloraapplication.utils.toCustomer
import com.example.zaloraapplication.utils.toDriver
import com.example.zaloraapplication.utils.toSeller
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvRegisterLink: TextView
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        sessionManager = SessionManager(this)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegisterLink = findViewById(R.id.tvRegisterLink)

        btnLogin.setOnClickListener {
            performLogin()
        }

        tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun performLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Checking credentials...", Toast.LENGTH_SHORT).show()

        // 1. Check Customer Table
        FirebaseHelper.customersRef().orderByChild("Cust_Email").equalTo(email)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            val customer = child.toCustomer()
                            if (customer.Cust_IsActive == 1) {
                                if (BCryptHelper.verifyPassword(password, customer.Cust_PsswdHash)) {
                                    val name = "${customer.Cust_Firstname} ${customer.Cust_Lastname}"
                                    val id = customer.Cust_Id.ifEmpty { child.key ?: "" }
                                    sessionManager.createSession(id, name, email, "customer")
                                    
                                    Toast.makeText(this@LoginActivity, "Logged in as Customer!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this@LoginActivity, CustomerHomeActivity::class.java))
                                    finish()
                                    return
                                }
                            }
                        }
                    }
                    // If not found in Customer, check Seller
                    checkSeller(email, password)
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@LoginActivity, "Database error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun checkSeller(email: String, password: String) {
        FirebaseHelper.sellersRef().orderByChild("Sell_Email").equalTo(email)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            val seller = child.toSeller()
                            if (seller.Sell_IsActive == 1) {
                                if (BCryptHelper.verifyPassword(password, seller.Sell_PsswdHash)) {
                                    val name = seller.Sell_BusinessName
                                    val id = seller.Sell_Id.ifEmpty { child.key ?: "" }
                                    sessionManager.createSession(id, name, email, "seller")
                                    
                                    Toast.makeText(this@LoginActivity, "Logged in as Seller!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this@LoginActivity, SellerHomeActivity::class.java))
                                    finish()
                                    return
                                }
                            }
                        }
                    }
                    // If not found in Seller, check Driver
                    checkDriver(email, password)
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@LoginActivity, "Database error", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun checkDriver(email: String, password: String) {
        FirebaseHelper.driversRef().orderByChild("Driv_Email").equalTo(email)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            val driver = child.toDriver()
                            if (driver.Driv_IsActive == 1) {
                                if (BCryptHelper.verifyPassword(password, driver.Driv_PsswdHash)) {
                                    val name = "${driver.Driv_FirstName} ${driver.Driv_LastName}"
                                    val id = driver.Driv_Id.ifEmpty { child.key ?: "" }
                                    sessionManager.createSession(id, name, email, "driver")
                                    
                                    Toast.makeText(this@LoginActivity, "Logged in as Driver!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this@LoginActivity, DriverHomeActivity::class.java))
                                    finish()
                                    return
                                }
                            }
                        }
                    }
                    // If none matched
                    Toast.makeText(this@LoginActivity, "Invalid email or password", Toast.LENGTH_LONG).show()
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@LoginActivity, "Database error", Toast.LENGTH_SHORT).show()
                }
            })
    }
}
