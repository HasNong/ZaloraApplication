package com.example.zaloraapplication.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.Customer
import com.example.zaloraapplication.utils.BCryptHelper
import com.example.zaloraapplication.utils.FirebaseHelper
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegisterActivity : AppCompatActivity() {

    private lateinit var etFirstName: EditText
    private lateinit var etLastName: EditText
    private lateinit var etRegisterEmail: EditText
    private lateinit var etRegisterPassword: EditText
    private lateinit var etRegisterConfirmPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvLoginLink: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etFirstName = findViewById(R.id.etFirstName)
        etLastName = findViewById(R.id.etLastName)
        etRegisterEmail = findViewById(R.id.etRegisterEmail)
        etRegisterPassword = findViewById(R.id.etRegisterPassword)
        etRegisterConfirmPassword = findViewById(R.id.etRegisterConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvLoginLink = findViewById(R.id.tvLoginLink)

        btnRegister.setOnClickListener {
            performRegistration()
        }

        tvLoginLink.setOnClickListener {
            finish() // go back to LoginActivity
        }
    }

    private fun performRegistration() {
        val firstName = etFirstName.text.toString().trim()
        val lastName = etLastName.text.toString().trim()
        val email = etRegisterEmail.text.toString().trim()
        val password = etRegisterPassword.text.toString()
        val confirmPassword = etRegisterConfirmPassword.text.toString()

        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != confirmPassword) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Checking email availability...", Toast.LENGTH_SHORT).show()

        // Verify if email is already taken
        FirebaseHelper.customersRef().orderByChild("Cust_Email").equalTo(email)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        Toast.makeText(this@RegisterActivity, "Email is already registered", Toast.LENGTH_LONG).show()
                    } else {
                        // Email is unique, create customer account
                        registerNewCustomer(firstName, lastName, email, password)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@RegisterActivity, "Database check failed", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun registerNewCustomer(first: String, last: String, email: String, pass: String) {
        try {
            val hashedPass = BCryptHelper.hashPassword(pass)
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val nowStr = dateFormat.format(Date())

            val customerRef = FirebaseHelper.customersRef().push()
            val customerId = customerRef.key ?: ""

            android.util.Log.d("ZaloraRegister", "Writing new customer to: ${customerRef.path}")
            android.util.Log.d("ZaloraRegister", "Customer ID: $customerId, Email: $email")

            val customerMap = mapOf(
                "Cust_Id" to customerId,
                "Cust_Firstname" to first,
                "Cust_Lastname" to last,
                "Cust_Email" to email,
                "Cust_PsswdHash" to hashedPass,
                "Cust_Balance" to 0.0,
                "Cust_IsActive" to 1,
                "Cust_CreatedAt" to nowStr,
                "Cust_UpdatedAt" to nowStr
            )

            customerRef.setValue(customerMap)
                .addOnSuccessListener {
                    android.util.Log.d("ZaloraRegister", "Database write SUCCESS for: $email")
                    Toast.makeText(this, "Registration successful! Please login.", Toast.LENGTH_LONG).show()
                    startActivity(Intent(this, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    })
                    finish()
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("ZaloraRegister", "Database write FAILED", e)
                    Toast.makeText(this, "Failed to save data: ${e.message}", Toast.LENGTH_LONG).show()
                }
        } catch (e: Exception) {
            android.util.Log.e("ZaloraRegister", "Registration failed with exception", e)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
