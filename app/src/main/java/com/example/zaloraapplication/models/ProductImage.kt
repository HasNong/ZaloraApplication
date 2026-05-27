package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "product_image"
 */
data class ProductImage(
    var PImg_Id: String = "",
    var Prod_Id: String = "",
    var PImg_ImgUrl: String = "",
    var PImg_IsPrimary: Int = 0
)
