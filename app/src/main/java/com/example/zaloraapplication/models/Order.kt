package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "orders"
 */
data class Order(
    var Order_Id: String = "",
    var Cust_Id: String = "",
    var Order_TotalAmnt: Double = 0.0,
    var Order_Status: String = "PENDING",
    var Order_PlacedAt: String = "",
    var Addrs_Id: String = "",
    var Addrs_RcpntName: String = "",
    var Addrs_Street: String = "",
    var Addrs_City: String = "",
    var Addrs_ZipCode: String = "",
    var Payment_Method: String = "",
    var itemsSummaryText: String = "",
    var specsSummaryText: String = ""
)
