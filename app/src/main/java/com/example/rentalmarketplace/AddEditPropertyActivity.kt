
package com.example.rentalmarketplace

import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.IOException
import java.util.Locale

class AddEditPropertyActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_property)

        val nameInput = findViewById<EditText>(
            R.id.editPropertyName
        )

        val rentInput = findViewById<EditText>(
            R.id.editMonthlyRent
        )

        val cityInput = findViewById<EditText>(
            R.id.editCity
        )

        val descriptionInput = findViewById<EditText>(
            R.id.editDescription
        )

        val imageInput = findViewById<EditText>(
            R.id.editImageUrl
        )

        val saveButton = findViewById<Button>(
            R.id.btnSaveProperty
        )

        val propertyDAO = PropertyDAO(this)

        val currentUserId = intent.getIntExtra("USER_ID", 1)

        // -1 means no property ID was provided.
        val propertyId = intent.getIntExtra(
            "PROPERTY_ID",
            -1
        )

        val isEditMode = propertyId != -1

        if (isEditMode) {

            val existingProperty = propertyDAO.getPropertyForEdit(
                propertyId,
                currentUserId
            )

            if (existingProperty == null) {
                Toast.makeText(
                    this,
                    "Property not found or access denied",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
                return
            }

            // Populate the form with existing values.
            nameInput.setText(existingProperty.name)

            rentInput.setText(
                existingProperty.monthlyRent.toString()
            )

            cityInput.setText(existingProperty.city)

            descriptionInput.setText(
                existingProperty.description
            )

            imageInput.setText(existingProperty.imageUrl)

            saveButton.text = "Update Property"

        } else {
            saveButton.text = "Create Property"
        }

        saveButton.setOnClickListener {

            val name = nameInput.text.toString().trim()

            val rent = rentInput.text.toString()
                .toDoubleOrNull()

            val city = cityInput.text.toString().trim()

            val description = descriptionInput.text.toString()
                .trim()

            val imageUrl = imageInput.text.toString().trim()

            // Validate the input fields.
            if (
                name.isEmpty() ||
                rent == null ||
                !rent.isFinite() ||
                rent <= 0.0 ||
                city.isEmpty() ||
                description.isEmpty() ||
                imageUrl.isEmpty()
            ) {
                Toast.makeText(
                    this,
                    "Please enter valid property details",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            var latitude = 0.0
            var longitude = 0.0

            if (Geocoder.isPresent()) {
                try {
                    val geocoder = Geocoder(this, Locale.getDefault())
                    val locationList = geocoder.getFromLocationName(city, 1)

                    if (!locationList.isNullOrEmpty()) {
                        latitude = locationList[0].latitude
                        longitude = locationList[0].longitude
                    }
                } catch (e: IOException) {
                    Log.e("Geocoding", "Network or I/O error", e)
                }
            }

            val property = Property(
                id = if (isEditMode) propertyId else 0,
                landlordId = currentUserId,
                name = name,
                monthlyRent = rent,
                city = city,
                description = description,
                imageUrl = imageUrl,
                latitude = latitude,
                longitude = longitude
            )

            if (isEditMode) {

                // UPDATE existing property.
                val rowsUpdated = propertyDAO.updateProperty(
                    property,
                    currentUserId
                )

                if (rowsUpdated > 0) {
                    Toast.makeText(
                        this,
                        "Property updated successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Update failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {

                // INSERT new property.
                val newId = propertyDAO.insertProperty(property)

                if (newId != -1L) {
                    Toast.makeText(
                        this,
                        "Property created successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Insert failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
