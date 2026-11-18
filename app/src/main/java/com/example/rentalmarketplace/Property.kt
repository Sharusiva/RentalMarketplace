package com.example.rentalmarketplace

data class Property(
    val id: Int,
    val landlordId: Int,
    val name: String,
    val monthlyRent: Double,
    val city: String,
    val description: String,
    val imageUrl: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageData: ByteArray? = null,
    val streetAddress: String = "",
    val postalCode: String = "",
    // Video tour file in app storage; empty when the listing has none.
    val videoPath: String = ""
)
