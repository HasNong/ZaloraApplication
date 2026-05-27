package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "order_item"
 */
data class OrderItem(
    var OdItm_Id: String = "",
    var Order_Id: String = "",
    var PVar_Id: String = "",
    var OdItm_Quantity: Int = 0,
    var OdItm_Subtotal: Double = 0.0
)
