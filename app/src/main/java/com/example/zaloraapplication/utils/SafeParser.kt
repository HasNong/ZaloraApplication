package com.example.zaloraapplication.utils

import com.example.zaloraapplication.models.Customer
import com.example.zaloraapplication.models.Driver
import com.example.zaloraapplication.models.Seller
import com.google.firebase.database.DataSnapshot

/**
 * Extension functions to safely parse database models from DataSnapshot.
 * Mismatched types (e.g. String vs Int, Double vs String) are converted safely to prevent crashes.
 */
fun DataSnapshot.toCustomer(): Customer {
    return Customer(
        Cust_Id = this.child("Cust_Id").value?.toString() ?: "",
        Cust_Firstname = this.child("Cust_Firstname").value?.toString() ?: "",
        Cust_Lastname = this.child("Cust_Lastname").value?.toString() ?: "",
        Cust_Email = this.child("Cust_Email").value?.toString() ?: "",
        Cust_PsswdHash = this.child("Cust_PsswdHash").value?.toString() ?: "",
        Cust_Balance = this.child("Cust_Balance").value?.toString()?.toDoubleOrNull() ?: 0.0,
        Cust_IsActive = this.child("Cust_IsActive").value?.toString()?.toIntOrNull() ?: 1,
        Cust_CreatedAt = this.child("Cust_CreatedAt").value?.toString() ?: "",
        Cust_UpdatedAt = this.child("Cust_UpdatedAt").value?.toString() ?: ""
    )
}

fun DataSnapshot.toSeller(): Seller {
    return Seller(
        Sell_Id = this.child("Sell_Id").value?.toString() ?: "",
        Sell_BusinessName = this.child("Sell_BusinessName").value?.toString() ?: "",
        Sell_Email = this.child("Sell_Email").value?.toString() ?: "",
        Sell_PsswdHash = this.child("Sell_PsswdHash").value?.toString() ?: "",
        Sell_IsVerified = this.child("Sell_IsVerified").value?.toString()?.toIntOrNull() ?: 0,
        Sell_IsActive = this.child("Sell_IsActive").value?.toString()?.toIntOrNull() ?: 1,
        Sell_JoinedAt = this.child("Sell_JoinedAt").value?.toString() ?: ""
    )
}

fun DataSnapshot.toDriver(): Driver {
    return Driver(
        Driv_Id = this.child("Driv_Id").value?.toString() ?: "",
        Driv_FirstName = this.child("Driv_FirstName").value?.toString() ?: "",
        Driv_LastName = this.child("Driv_LastName").value?.toString() ?: "",
        Driv_Email = this.child("Driv_Email").value?.toString() ?: "",
        Driv_PsswdHash = this.child("Driv_PsswdHash").value?.toString() ?: "",
        Driv_Phone = this.child("Driv_Phone").value?.toString() ?: "",
        Driv_VehicleType = this.child("Driv_VehicleType").value?.toString() ?: "",
        Driv_LicenseNo = this.child("Driv_LicenseNo").value?.toString() ?: "",
        Driv_Status = this.child("Driv_Status").value?.toString() ?: "OFFLINE",
        Driv_IsActive = this.child("Driv_IsActive").value?.toString()?.toIntOrNull() ?: 1,
        Driv_Balance = this.child("Driv_Balance").value?.toString()?.toDoubleOrNull() ?: 0.0,
        Driv_CreatedAt = this.child("Driv_CreatedAt").value?.toString() ?: ""
    )
}

fun DataSnapshot.toProduct(): com.example.zaloraapplication.models.Product {
    val id = this.child("Prod_Id").value?.toString() ?: this.key ?: ""
    val name = this.child("Prod_Name").value?.toString() ?: ""
    val desc = this.child("Prod_Desc").value?.toString() ?: ""
    val basePrice = this.child("Prod_BasePrice").value?.toString()?.toDoubleOrNull() ?: 0.0
    val isActive = this.child("Prod_IsActive").value?.toString()?.toIntOrNull() ?: 1
    val isDeleted = this.child("Prod_IsDeleted").value?.toString()?.toIntOrNull() ?: 0
    val sellId = this.child("Sell_Id").value?.toString() ?: this.child("Sell_id").value?.toString() ?: ""
    val brandId = this.child("Brand_Id").value?.toString() ?: this.child("Brand_id").value?.toString() ?: ""
    val ctgryId = this.child("Ctgry_Id").value?.toString() ?: this.child("Ctgry_id").value?.toString() ?: ""
    
    return com.example.zaloraapplication.models.Product(
        Prod_Id = id,
        Prod_Name = name,
        Prod_Desc = desc,
        Prod_BasePrice = basePrice,
        Prod_IsActive = isActive,
        Prod_IsDeleted = isDeleted,
        Sell_Id = sellId,
        Brand_Id = brandId,
        Ctgry_Id = ctgryId
    )
}

fun DataSnapshot.toProductVariant(): com.example.zaloraapplication.models.ProductVariant {
    val id = this.child("PVar_Id").value?.toString() ?: this.key ?: ""
    val prodId = this.child("Prod_Id").value?.toString() ?: this.child("Prod_id").value?.toString() ?: ""
    val size = this.child("PVar_Size").value?.toString() ?: ""
    val color = this.child("PVar_Color").value?.toString() ?: ""
    val stock = this.child("PVar_StockQuantity").value?.toString()?.toIntOrNull() ?: 
                this.child("PVar_Stock").value?.toString()?.toIntOrNull() ?: 0
    val price = this.child("PVar_Price").value?.toString()?.toDoubleOrNull() ?: 0.0
    
    return com.example.zaloraapplication.models.ProductVariant(
        PVar_Id = id,
        Prod_Id = prodId,
        PVar_Size = size,
        PVar_Color = color,
        PVar_StockQuantity = stock,
        PVar_Price = price
    )
}
