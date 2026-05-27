package com.example.zaloraapplication.models

/**
 * A joined model representing a cart item fully populated with its corresponding
 * variant, parent product details, brand names, and display images.
 */
data class ResolvedCartItem(
    val cartItem: CartItem,
    val variant: ProductVariant,
    val product: Product,
    val brandName: String,
    val imageUrl: String
)
