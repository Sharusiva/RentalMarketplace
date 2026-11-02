package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.activity.enableEdgeToEdge

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val myListingsButton = findViewById<Button>(
            R.id.btnMyListings
        )

        val searchButton = findViewById<Button>(
            R.id.btnSearchListings
        )

        myListingsButton.setOnClickListener {
            startActivity(
                Intent(this, MyListingsActivity::class.java)
            )
        }

        searchButton.setOnClickListener {
            startActivity(
                Intent(this, SearchListingsActivity::class.java)
            )
        }
    }
}
