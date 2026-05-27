package com.example.zaloraapplication.models

data class ResolvedWishlistItem(
    val wishlistItem: WishlistItem,
    val variant: ProductVariant,
    val product: Product,
    val brandName: String,
    val imageUrl: String
)
