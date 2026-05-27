package com.example.zaloraapplication.models

/**
 * Maps to Firebase node: "driver"
 */
data class Driver(
    var Driv_Id: String = "",
    var Driv_FirstName: String = "",
    var Driv_LastName: String = "",
    var Driv_Email: String = "",
    var Driv_PsswdHash: String = "",
    var Driv_Phone: String = "",
    var Driv_VehicleType: String = "",
    var Driv_LicenseNo: String = "",
    var Driv_Status: String = "OFFLINE",
    var Driv_IsActive: Int = 1,
    var Driv_Balance: Double = 0.0,
    var Driv_CreatedAt: String = ""
)
