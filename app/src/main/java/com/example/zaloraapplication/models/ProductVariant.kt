package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "product_variant"
 */
data class ProductVariant(
    var PVar_Id: String = "",
    var Prod_Id: String = "",
    var PVar_Size: String = "",
    var PVar_Color: String = "",
    var PVar_StockQuantity: Int = 0,
    var PVar_Price: Double = 0.0
)
