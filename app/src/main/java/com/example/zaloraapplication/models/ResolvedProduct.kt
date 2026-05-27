package com.example.zaloraapplication.models

/**
 * A product model join class containing pre-resolved brand names,
 * category names, and primary image URLs for immediate UI rendering.
 */
data class ResolvedProduct(
    val product: Product,
    val brandName: String,
    val categoryName: String,
    val imageUrl: String
)
