package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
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

        // Start (or continue) a conversation with this listing's landlord.
        val currentUserId = getSharedPreferences("UserSession", MODE_PRIVATE)
            .getInt("USER_ID", -1)

        val messageButton = findViewById<Button>(R.id.btnMessageLandlord)

        if (currentUserId <= 0 || currentUserId == property.landlordId) {
            messageButton.visibility = View.GONE
        } else {
            messageButton.setOnClickListener {
                val intent = Intent(
                    this,
                    ConversationActivity::class.java
                ).apply {
                    putExtra("PROPERTY_ID", property.id)
                    putExtra("USER_ID", currentUserId)
                    putExtra("OTHER_USER_ID", property.landlordId)
                }
                startActivity(intent)


            }
        }

        val btnBack = findViewById<Button>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

    }
}
