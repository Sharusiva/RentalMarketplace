package com.example.rentalmarketplace

data class Property(
    val id: Int,
    val landlordId: Int,
    val name: String,
    val monthlyRent: Double,
    val city: String,
    val description: String,
    val imageUrl: String?
)
