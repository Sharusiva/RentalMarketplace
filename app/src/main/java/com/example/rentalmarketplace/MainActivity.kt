package com.example.rentalmarketplace

import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.Toast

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

        val viewPropertyButton: Button = findViewById(R.id.btnViewProperty)

        viewPropertyButton.setOnClickListener {
           val intent = Intent(
               this,
               PropertyDetailsActivity::class.java
           )
           intent.putExtra("PROPERTY_NAME", "Toronto Condo")
           intent.putExtra("PROPERTY_PRICE", 2100)
           intent.putExtra("PROPERTY_CITY","Toronto")

           startActivity(intent)
        }
    }
}