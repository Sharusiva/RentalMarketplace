package com.example.rentalmarketplace

import android.os.Bundle
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class PropertyDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.property_detail)

        val propertyName = findViewById<TextView>(R.id.property_name)
        val propertyPrice = findViewById<TextView>(R.id.property_price)
        val propertyCity = findViewById<TextView>(R.id.property_city)
        val propertyDescription = findViewById<TextView>(R.id.property_description)
        val propertyImage = findViewById<ImageView>(R.id.property_image)

        // Retrieve data passed from MainActivity
        val name = intent.getStringExtra("PROPERTY_NAME")
            ?: "Unknown Property"

        val price = intent.getDoubleExtra("PROPERTY_PRICE", 0.0)

        val city = intent.getStringExtra("PROPERTY_CITY")
            ?: "Unknown City"

        val description = intent.getStringExtra("PROPERTY_DESCRIPTION")
            ?: "No description available"

        // Update the UI
        propertyName.text = name
        propertyPrice.text = "$%,.2f / month".format(price)
        propertyCity.text = city
        propertyDescription.text = description
    }

}
