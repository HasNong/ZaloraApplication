package com.example.zaloraapplication.utils

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

/**
 * Singleton helper for Firebase Realtime Database access.
 * Provides references to all nodes used by the Zalora system.
 * Node names match the PHP web backend exactly.
 */
object FirebaseHelper {

    private val database: FirebaseDatabase by lazy {
        FirebaseDatabase.getInstance("https://zaloramalalay-6eb75-default-rtdb.asia-southeast1.firebasedatabase.app/")
    }

    // ── User Tables ──
    fun customersRef(): DatabaseReference = database.getReference("customer")
    fun sellersRef(): DatabaseReference = database.getReference("seller")
    fun driversRef(): DatabaseReference = database.getReference("driver")

    // ── Product Tables ──
    fun productsRef(): DatabaseReference = database.getReference("product")
    fun variantsRef(): DatabaseReference = database.getReference("product_variant")
    fun imagesRef(): DatabaseReference = database.getReference("product_image")
    fun brandsRef(): DatabaseReference = database.getReference("brand")
    fun categoriesRef(): DatabaseReference = database.getReference("category")

    // ── Shopping Tables ──
    fun cartsRef(): DatabaseReference = database.getReference("cart")
    fun cartItemsRef(): DatabaseReference = database.getReference("cart_item")
    fun wishlistRef(): DatabaseReference = database.getReference("wishlist")
    fun wishlistItemsRef(): DatabaseReference = database.getReference("wishlist_item")

    // ── Order Tables ──
    fun ordersRef(): DatabaseReference = database.getReference("orders")
    fun orderItemsRef(): DatabaseReference = database.getReference("order_item")
    fun addressesRef(): DatabaseReference = database.getReference("address")
    fun paymentsRef(): DatabaseReference = database.getReference("payment")
    fun shipmentsRef(): DatabaseReference = database.getReference("shipment")

    // ── Misc Tables ──
    fun couponsRef(): DatabaseReference = database.getReference("coupon")
    fun reviewsRef(): DatabaseReference = database.getReference("review")
    fun returnsRef(): DatabaseReference = database.getReference("return_request")
    fun supportTicketsRef(): DatabaseReference = database.getReference("support_ticket")
    fun roleApplicationsRef(): DatabaseReference = database.getReference("role_application")

    /**
     * Get a reference to any node by name.
     */
    fun ref(node: String): DatabaseReference = database.getReference(node)
}
