package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.MediaController
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import coil3.load
import android.graphics.BitmapFactory

class PropertyDetailsActivity : AppCompatActivity() {

    private var videoTour: VideoView? = null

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

        setUpVideoTour(property.videoPath)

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

    // VIDEO: plays the listing's video tour with Android's VideoView and
    // MediaController (play/pause, seek bar, time).
    private fun setUpVideoTour(videoPath: String) {
        if (!PropertyVideoHelper.exists(videoPath)) return

        val card = findViewById<View>(R.id.videoTourCard)
        val frame = findViewById<FrameLayout>(R.id.videoTourFrame)
        val playOverlay = findViewById<ImageView>(R.id.videoTourPlayOverlay)
        val video = findViewById<VideoView>(R.id.videoTour)

        videoTour = video
        card.visibility = View.VISIBLE

        val controller = MediaController(this)
        controller.setAnchorView(frame)
        video.setMediaController(controller)
        video.setVideoPath(videoPath)

        video.setOnPreparedListener {
            // Show the first frame instead of a black box until played.
            if (!video.isPlaying) video.seekTo(1)
        }

        video.setOnCompletionListener {
            playOverlay.visibility = View.VISIBLE
        }

        video.setOnErrorListener { _, what, extra ->
            Log.e("PropertyVideo", "Playback error $what / $extra")
            card.visibility = View.GONE
            Toast.makeText(
                this,
                "Unable to play video tour",
                Toast.LENGTH_SHORT
            ).show()
            true
        }

        // Touching the video shows the MediaController, whose own play
        // button takes over, so the big overlay is no longer needed.
        video.setOnTouchListener { view, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                playOverlay.visibility = View.GONE
                view.performClick()
            }
            false
        }

        playOverlay.setOnClickListener {
            playOverlay.visibility = View.GONE
            video.start()
            controller.show()
        }
    }

    // Pause the tour when the screen is left, and keep the position.
    override fun onPause() {
        super.onPause()
        videoTour?.let {
            if (it.isPlaying) {
                it.pause()
                findViewById<ImageView>(R.id.videoTourPlayOverlay)
                    .visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        videoTour?.stopPlayback()
    }
}
