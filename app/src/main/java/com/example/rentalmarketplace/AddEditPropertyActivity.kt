
package com.example.rentalmarketplace

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import coil3.load
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.Locale

class AddEditPropertyActivity : AppCompatActivity() {

    private var selectedImageData: ByteArray? = null

    // Video tour: the path saved with the listing when it was opened, and the
    // path that will be saved now ("" = no video). Files this screen created
    // are tracked so unsaved ones can be cleaned up.
    private var originalVideoPath = ""
    private var currentVideoPath = ""
    private val createdVideoPaths = mutableListOf<String>()
    private var pendingRecording: File? = null
    private var savedSuccessfully = false

    private lateinit var videoStatus: TextView
    private lateinit var pickVideoButton: Button
    private lateinit var recordVideoButton: Button
    private lateinit var removeVideoButton: Button

    // Choose an existing video. It is copied into app storage on a
    // background thread because videos can be large.
    private val videoPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@registerForActivityResult

        setVideoButtonsEnabled(false)
        videoStatus.text = "Adding video…"

        Thread {
            val path = try {
                PropertyVideoHelper.copyIntoAppStorage(this, uri)
            } catch (e: Exception) {
                Log.e("PropertyVideo", "Unable to copy picked video", e)
                null
            }

            runOnUiThread {
                setVideoButtonsEnabled(true)

                if (path == null) {
                    Toast.makeText(
                        this,
                        "Unable to load video",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    createdVideoPaths.add(path)
                    currentVideoPath = path
                }

                showVideoStatus()
            }
        }.start()
    }

    // Record a new video with the device's camera app. It writes straight
    // into our app storage through the FileProvider Uri.
    private val videoRecorder = registerForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { recorded ->
        val file = pendingRecording ?: return@registerForActivityResult
        pendingRecording = null

        if (recorded && PropertyVideoHelper.exists(file.absolutePath)) {
            createdVideoPaths.add(file.absolutePath)
            currentVideoPath = file.absolutePath
        } else {
            file.delete()
        }

        showVideoStatus()
    }

    private fun setVideoButtonsEnabled(enabled: Boolean) {
        pickVideoButton.isEnabled = enabled
        recordVideoButton.isEnabled = enabled
        removeVideoButton.isEnabled = enabled
    }

    private fun fileSizeLabel(path: String): String {
        val bytes = File(path).length()
        return if (bytes >= 1024 * 1024) "%.1f MB".format(bytes / (1024.0 * 1024.0))
        else "${(bytes + 1023) / 1024} KB"
    }

    private fun showVideoStatus() {
        val hasVideo = PropertyVideoHelper.exists(currentVideoPath)

        videoStatus.text =
            if (!hasVideo) "No video tour added"
            else if (currentVideoPath == originalVideoPath) "🎬 Video tour attached"
            else "🎬 New video tour ready (${fileSizeLabel(currentVideoPath)}). Save to keep it."

        removeVideoButton.visibility =
            if (hasVideo) View.VISIBLE else View.GONE
    }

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

            originalVideoPath = existingProperty.videoPath
            currentVideoPath = existingProperty.videoPath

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

        // Video tour buttons
        videoStatus = findViewById(R.id.videoTourStatus)
        pickVideoButton = findViewById(R.id.btnPickVideo)
        recordVideoButton = findViewById(R.id.btnRecordVideo)
        removeVideoButton = findViewById(R.id.btnRemoveVideo)

        showVideoStatus()

        pickVideoButton.setOnClickListener {
            videoPicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.VideoOnly
                )
            )
        }

        recordVideoButton.setOnClickListener {
            val (file, uri) = PropertyVideoHelper.createRecordingTarget(this)
            pendingRecording = file

            try {
                videoRecorder.launch(uri)
            } catch (e: Exception) {
                Log.e("PropertyVideo", "No camera app for video", e)
                pendingRecording = null
                file.delete()

                Toast.makeText(
                    this,
                    "No camera app available to record video",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        removeVideoButton.setOnClickListener {
            currentVideoPath = ""
            showVideoStatus()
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

            val videoPath = currentVideoPath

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
                    postalCode = postalCode,
                    videoPath = videoPath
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
                        savedSuccessfully = true

                        // Remove video files that are no longer used:
                        // a replaced original, and any unsaved extras.
                        (createdVideoPaths + originalVideoPath)
                            .filter { it != videoPath }
                            .forEach { PropertyVideoHelper.delete(this, it) }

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

    // Leaving without saving: delete videos added on this screen.
    override fun onDestroy() {
        super.onDestroy()

        if (isFinishing && !savedSuccessfully) {
            createdVideoPaths.forEach { PropertyVideoHelper.delete(this, it) }
        }
    }
}
