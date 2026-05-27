package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "product"
 */
data class Product(
    var Prod_Id: String = "",
    var Prod_Name: String = "",
    var Prod_Desc: String = "",
    var Prod_BasePrice: Double = 0.0,
    var Prod_IsActive: Int = 0,
    var Prod_IsDeleted: Int = 0,
    var Sell_Id: String = "",
    var Brand_Id: String = "",
    var Ctgry_Id: String = ""
)
