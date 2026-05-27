package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "cart_item"
 */
data class CartItem(
    var CItm_Id: String = "",
    var Cart_Id: String = "",
    var PVar_Id: String = "",
    var CItm_Quantity: Int = 1,
    var CItm_AddedAt: String = ""
)
