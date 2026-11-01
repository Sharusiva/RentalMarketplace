package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.ListView
import android.widget.ArrayAdapter
import android.util.Log


class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val propertyDAO = PropertyDAO(this)
        if (propertyDAO.getAllProperties().isEmpty()) {
            propertyDAO.insertProperty(
                Property(
                    1,
                    "27 Lucas Lane",
                    3000.00,
                    "Ajax",
                    "1200-1399 sq feet, with 4 bedrooms and 3 bathrooms",
                    "https://cdn.realtor.ca/listings/TS639286274098970000/reb82/highres/0/e14117940_1.jpg"
                )
            )
            propertyDAO.insertProperty(
                Property(2,
                        "26 LadBrook Crescent E",
                        1099.00,
                        "Brampton",
                        "3500-5000 sq feet 1 bathroom, 1 room ",
                        "https://cdn.realtor.ca/listings/TS639291405361000000/reb82/highres/0/w14136870_1.jpg"
                )
            )
            propertyDAO.insertProperty(
                Property(3,
                    "75 Cornell Centre Boulevard",
                    3500.00,
                    "Markham",
                    "2000 - 2500 Square Feet, 5 bedrooms total, with 4 bathrooms",
                    "https://cdn.realtor.ca/listings/TS639291403708430000/reb82/highres/4/n14136844_1.jpg"
                )
            )

        }
        val properties = propertyDAO.getAllProperties()
        // added logging of DB queries
        Log.d("RentalDB", "Properties retrieved: ${properties.size}")

        properties.forEach { property ->
            Log.d(
                "RentalDB",
                "ID=${property.id}, Name=${property.name}, Rent=${property.monthlyRent}"
            )
        }




        val propertyNames = properties.map {it.name}

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, propertyNames)
        val propertyListView = findViewById<ListView>(R.id.propertyListView)
        propertyListView.adapter = adapter


        propertyListView.setOnItemClickListener {
                parent, view, position, id ->

            val selectedProperty = properties[position]

            val intent = Intent(
                this,
                PropertyDetailsActivity::class.java
            )

            intent.putExtra("PROPERTY_NAME", selectedProperty.name)
            intent.putExtra("PROPERTY_PRICE", selectedProperty.monthlyRent)
            intent.putExtra("PROPERTY_CITY", selectedProperty.city)
            intent.putExtra("PROPERTY_DESCRIPTION", selectedProperty.description)
            intent.putExtra("PROPERTY_IMAGE", selectedProperty.imageUrl)

            startActivity(intent)
        }

    }
}