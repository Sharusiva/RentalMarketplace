
package com.example.rentalmarketplace

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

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

        // Prototype only: simulated logged-in landlord.
        val currentUserId = 1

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

            imageInput.setText(existingProperty.imageUrl ?: "")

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

            val imageUrlInput = imageInput.text.toString().trim()
            val imageUrl = if (imageUrlInput.isEmpty()) {
                "https://images.unsplash.com/photo-1564013799919-ab600027ffc6"
            } else {
                imageUrlInput
            }

            // Validate individual input fields and set errors.
            if (name.isEmpty()) {
                nameInput.error = "Property name is required"
                nameInput.requestFocus()
                Toast.makeText(this, "Please enter a property name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (rent == null || !rent.isFinite() || rent <= 0.0) {
                rentInput.error = "Valid monthly rent is required"
                rentInput.requestFocus()
                Toast.makeText(this, "Please enter a valid monthly rent", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (city.isEmpty()) {
                cityInput.error = "City is required"
                cityInput.requestFocus()
                Toast.makeText(this, "Please enter a city", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (description.isEmpty()) {
                descriptionInput.error = "Description is required"
                descriptionInput.requestFocus()
                Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val property = Property(
                id = if (isEditMode) propertyId else 0,
                landlordId = currentUserId,
                name = name,
                monthlyRent = rent,
                city = city,
                description = description,
                imageUrl = imageUrl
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
