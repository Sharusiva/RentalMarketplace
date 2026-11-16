package com.example.rentalmarketplace

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil3.load

class PropertyDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.property_detail)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Property Details"

        val propertyDAO = PropertyDAO(this)

        val propertyId = intent.getIntExtra(
            "PROPERTY_ID",
            -1
        )

        val property = propertyDAO.getPropertyById(propertyId)

        if (property == null) {
            Toast.makeText(
                this,
                "Property not found",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val propertyName = findViewById<TextView>(
            R.id.property_name
        )

        val propertyPrice = findViewById<TextView>(
            R.id.property_price
        )

        val propertyCity = findViewById<TextView>(
            R.id.property_city
        )

        val propertyDescription = findViewById<TextView>(
            R.id.property_description
        )

        val propertyImage = findViewById<ImageView>(
            R.id.property_image
        )

        propertyName.text = property.name

        propertyPrice.text = "$%,.2f / month".format(
            property.monthlyRent
        )

        propertyCity.text = property.city

        propertyDescription.text = property.description

        // Load the remote image URL into the ImageView.
        propertyImage.load(property.imageUrl)
    }
    override fun onSupportNavigateUp(): Boolean {
    finish()
    return true
}
}
