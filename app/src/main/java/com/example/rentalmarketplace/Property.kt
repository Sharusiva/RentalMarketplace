package com.example.rentalmarketplace
// represents record as a kotlin object
data class Property(
    val id: Int,
    val name: String,
    val monthlyRent: Double,
    val city : String,
    val description: String,
    val imageUrl: String
)
