
package com.example.rentalmarketplace

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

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

        val nameText = findViewById<TextView>(
            R.id.property_name
        )

        val priceText = findViewById<TextView>(
            R.id.property_price
        )

        val cityText = findViewById<TextView>(
            R.id.property_city
        )

        val descriptionText = findViewById<TextView>(
            R.id.property_description
        )

        val imageUrlText = findViewById<TextView>(
            R.id.property_image_url
        )

        nameText.text = property.name

        priceText.text = "$%,.2f / month".format(
            property.monthlyRent
        )

        cityText.text = property.city
        descriptionText.text = property.description
        imageUrlText.text = property.imageUrl
    }
}
