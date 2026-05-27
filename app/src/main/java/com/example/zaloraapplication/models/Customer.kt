package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "customer"
 * Matches the PHP web app field names exactly for shared RTDB compatibility.
 */
data class Customer(
    var Cust_Id: String = "",
    var Cust_Firstname: String = "",
    var Cust_Lastname: String = "",
    var Cust_Email: String = "",
    var Cust_PsswdHash: String = "",
    var Cust_Balance: Double = 0.0,
    var Cust_IsActive: Int = 1,
    var Cust_CreatedAt: String = "",
    var Cust_UpdatedAt: String = ""
)
