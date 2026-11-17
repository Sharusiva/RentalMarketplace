
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        val userId = intent.getIntExtra("USER_ID", 1)

        val searchButton =
            findViewById<Button>(R.id.btnSearchListings)

        val myListingsButton =
            findViewById<Button>(R.id.btnMyListings)

        searchButton.setOnClickListener {
            val intent = Intent(
                this,
                SearchListingsActivity::class.java
            )
            startActivity(intent)
        }

        val nearbyButton =
            findViewById<Button>(R.id.btnNearbyListings)

        nearbyButton.setOnClickListener {
            val intent = Intent(
                this,
                NearbyListingsActivity::class.java
            )
            startActivity(intent)
        }

        myListingsButton.setOnClickListener {
            val intent = Intent(
                this,
                MyListingsActivity::class.java
            ).apply {
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }
    }
}
