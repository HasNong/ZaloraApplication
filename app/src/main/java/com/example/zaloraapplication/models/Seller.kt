package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "seller"
 */
data class Seller(
    var Sell_Id: String = "",
    var Sell_BusinessName: String = "",
    var Sell_Email: String = "",
    var Sell_PsswdHash: String = "",
    var Sell_IsVerified: Int = 0,
    var Sell_IsActive: Int = 1,
    var Sell_JoinedAt: String = ""
)
