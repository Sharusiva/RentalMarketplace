
package com.example.rentalmarketplace

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import coil3.load
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Locale

class AddEditPropertyActivity : AppCompatActivity() {

    private var selectedImageData: ByteArray? = null

    // Select image from gallery
    private val galleryPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            Thread {
                try {
                    // Decode a smaller version to save memory
                    val options = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }

                    contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    }

                    var sampleSize = 1
                    while (
                        options.outWidth / sampleSize > 1024 ||
                        options.outHeight / sampleSize > 1024
                    ) {
                        sampleSize *= 2
                    }

                    options.inJustDecodeBounds = false
                    options.inSampleSize = sampleSize

                    val bitmap = contentResolver.openInputStream(uri)
                        ?.use {
                            BitmapFactory.decodeStream(it, null, options)
                        } ?: throw IOException("Unable to read photo")

                    val imageBytes = compressBitmap(bitmap)

                    runOnUiThread {
                        selectedImageData = imageBytes
                        findViewById<ImageView>(
                            R.id.propertyImagePreview
                        ).setImageBitmap(bitmap)
                    }

                } catch (e: Exception) {
                    Log.e("PropertyImage", "Gallery image error", e)

                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "Unable to load image",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }.start()
        }
    }

    // Take photo using camera
    private val cameraPicker = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            selectedImageData = compressBitmap(bitmap)

            findViewById<ImageView>(
                R.id.propertyImagePreview
            ).setImageBitmap(bitmap)
        }
    }

    // Resize and compress Bitmap before storing in SQLite
    private fun compressBitmap(bitmap: Bitmap): ByteArray {

        val maxSize = 800
        val scale = minOf(
            1f,
            maxSize.toFloat() / bitmap.width,
            maxSize.toFloat() / bitmap.height
        )

        val resizedBitmap = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )

        val outputStream = ByteArrayOutputStream()

        resizedBitmap.compress(
            Bitmap.CompressFormat.JPEG,
            75,
            outputStream
        )

        return outputStream.toByteArray()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_property)

        val nameInput =
            findViewById<EditText>(R.id.editPropertyName)

        val rentInput =
            findViewById<EditText>(R.id.editMonthlyRent)

        val cityInput =
            findViewById<EditText>(R.id.editCity)

        val descriptionInput =
            findViewById<EditText>(R.id.editDescription)

        val imagePreview =
            findViewById<ImageView>(R.id.propertyImagePreview)

        val galleryButton =
            findViewById<Button>(R.id.btnGallery)

        val cameraButton =
            findViewById<Button>(R.id.btnCamera)

        val saveButton =
            findViewById<Button>(R.id.btnSaveProperty)

        val streetAddressInput = findViewById<EditText>(R.id.editStreetAddress)
        val postalCodeInput = findViewById<EditText>(R.id.editPostalCode)


        val propertyDAO = PropertyDAO(this)

        val currentUserId = intent.getIntExtra("USER_ID", -1)

        if (currentUserId <= 0) {
            Toast.makeText(
                this,
                "Please log in to continue",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val propertyId = intent.getIntExtra("PROPERTY_ID", -1)
        val isEditMode = propertyId != -1

        var originalProperty: Property? = null

        // Load property details when editing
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

            originalProperty = existingProperty

            nameInput.setText(existingProperty.name)
            rentInput.setText(existingProperty.monthlyRent.toString())
            cityInput.setText(existingProperty.city)
            streetAddressInput.setText(existingProperty.streetAddress)
            postalCodeInput.setText(existingProperty.postalCode)
            descriptionInput.setText(existingProperty.description)

            // Display saved SQLite image
            val imageBytes = existingProperty.imageData

            if (imageBytes != null) {
                val bitmap = BitmapFactory.decodeByteArray(
                    imageBytes,
                    0,
                    imageBytes.size
                )
                imagePreview.setImageBitmap(bitmap)
            } else if (existingProperty.imageUrl.isNotEmpty()) {
                // Support older listings that use image URLs
                imagePreview.load(existingProperty.imageUrl)
            }

            saveButton.text = "Update Property"
        } else {
            saveButton.text = "Create Property"
        }

        // Gallery button
        galleryButton.setOnClickListener {
            galleryPicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        // Camera button
        cameraButton.setOnClickListener {
            cameraPicker.launch(null)
        }

        // Save property
        saveButton.setOnClickListener {

            val name = nameInput.text.toString().trim()
            val rent = rentInput.text.toString().toDoubleOrNull()
            val city = cityInput.text.toString().trim()
            val streetAddress = streetAddressInput.text.toString().trim()
            val postalCode = postalCodeInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()

            if (
                name.isEmpty() ||
                rent == null ||
                !rent.isFinite() ||
                rent <= 0.0 ||
                city.isEmpty() ||
                streetAddress.isEmpty() ||
                postalCode.isEmpty() ||
                description.isEmpty()
            ) {
                Toast.makeText(
                    this,
                    "Please enter valid property details",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            saveButton.isEnabled = false

            val fullAddress = "$streetAddress, $city, Ontario, $postalCode, Canada"

            // Preserve selected or previously saved photo
            val imageData = selectedImageData
                ?: originalProperty?.imageData

            // Keep old URL only if no new image is selected
            val imageUrl = if (selectedImageData != null) {
                ""
            } else {
                originalProperty?.imageUrl ?: ""
            }

            Thread {
                val previousProperty = originalProperty

                var latitude = previousProperty?.latitude ?: 0.0
                var longitude = previousProperty?.longitude ?: 0.0

                val addressChanged =
                    previousProperty == null ||
                            previousProperty.city != city ||
                            previousProperty.streetAddress != streetAddress ||
                            previousProperty.postalCode != postalCode

                if (addressChanged && Geocoder.isPresent()) {
                    try {
                        val geocoder = Geocoder(
                            this,
                            Locale.getDefault()
                        )

                        val locations = geocoder.getFromLocationName(
                            fullAddress,
                            1
                        )

                        if (!locations.isNullOrEmpty()) {
                            latitude = locations[0].latitude
                            longitude = locations[0].longitude
                        } else {
                            latitude = 0.0
                            longitude = 0.0
                        }

                    } catch (e: IOException) {
                        Log.e("Geocoding", "Geocoding failed", e)
                    } catch (e: IllegalArgumentException) {
                        Log.e("Geocoding", "Invalid address", e)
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
                    longitude = longitude,
                    imageData = imageData,
                    streetAddress = streetAddress,
                    postalCode = postalCode
                )

                val success = try {
                    if (isEditMode) {
                        propertyDAO.updateProperty(
                            property,
                            currentUserId
                        ) > 0
                    } else {
                        propertyDAO.insertProperty(property) != -1L
                    }
                } catch (e: Exception) {
                    Log.e("PropertyDatabase", "Save failed", e)
                    false
                }

                runOnUiThread {
                    saveButton.isEnabled = true

                    if (success) {
                        Toast.makeText(
                            this,
                            if (isEditMode)
                                "Property updated successfully"
                            else
                                "Property created successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    } else {
                        Toast.makeText(
                            this,
                            "Failed to save property",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

            }.start()
        }

        val backButton = findViewById<Button>(R.id.btnBack)

        backButton.setOnClickListener {
            finish()
        }
    }
}
