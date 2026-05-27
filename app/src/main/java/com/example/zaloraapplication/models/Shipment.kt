package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "shipment"
 */
data class Shipment(
    var Ship_Id: String = "",
    var Order_Id: String = "",
    var Driv_Id: String = "",
    var Ship_Status: String = "",
    var Ship_ProofImg: String = "",
    var Ship_DeliveredAt: String = ""
)
