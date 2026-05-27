package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "address"
 */
data class Address(
    var Addrs_id: String = "",
    var Cust_Id: String = "",
    var Addrs_Street: String = "",
    var Addrs_City: String = "",
    var Addrs_ZipCode: String = "",
    var Addrs_RcpntName: String = "",
    var Addrs_Phone: String = ""
)
