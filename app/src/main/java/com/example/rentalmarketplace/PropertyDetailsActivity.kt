package com.example.rentalmarketplace

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil3.load
import android.graphics.BitmapFactory

class PropertyDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.property_detail)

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


        val imageBytes = property.imageData

        if (imageBytes != null && imageBytes.isNotEmpty()) {

            // Convert SQLite BLOB bytes back into a Bitmap
            val bitmap = BitmapFactory.decodeByteArray(
                imageBytes,
                0,
                imageBytes.size
            )

            propertyImage.setImageBitmap(bitmap)

        } else if (property.imageUrl.isNotEmpty()) {

            // Support older listings that stored image URLs
            propertyImage.load(property.imageUrl)

        } else {

            // No photo available
            propertyImage.setImageResource(
                android.R.drawable.ic_menu_gallery
            )
        }

    }
}
