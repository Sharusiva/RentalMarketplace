
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MyListingsActivity : AppCompatActivity() {

    private var currentUserId = -1

    private lateinit var propertyDAO: PropertyDAO
    private lateinit var propertyListView: ListView
    private lateinit var listingsCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_listings)

        currentUserId = intent.getIntExtra("USER_ID", -1)
        if (currentUserId <= 0) {
            Toast.makeText(
                this,
                "Please log in to continue",
                Toast.LENGTH_SHORT
            ).show()
            startActivity(Intent(this, Login::class.java))
            finish()
            return
        }

        propertyDAO = PropertyDAO(this)

        propertyListView = findViewById(R.id.myPropertyListView)
        listingsCount = findViewById(R.id.myListingsCount)

        val addButton = findViewById<Button>(R.id.btnAddProperty)

        addButton.setOnClickListener {
            val intent = Intent(this, AddEditPropertyActivity::class.java).apply {
                putExtra("USER_ID", currentUserId)
            }
            startActivity(intent)
        }

        val btnBack = findViewById<Button>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        loadMyProperties()
    }

    private fun loadMyProperties() {

        val properties = propertyDAO.getPropertiesByLandlordId(
            currentUserId
        )

        listingsCount.text = "${properties.size} properties"

        val adapter = PropertyAdapter(
            context = this,
            properties = properties,
            showManagementActions = true,

            onEdit = { property ->
                val intent = Intent(
                    this,
                    AddEditPropertyActivity::class.java
                ).apply {
                    putExtra("PROPERTY_ID", property.id)
                    putExtra("USER_ID", currentUserId)
                }
                startActivity(intent)
            },

            onDelete = { property ->
                confirmDelete(property)
            }
        )

        propertyListView.adapter = adapter
    }

    private fun confirmDelete(property: Property) {

        AlertDialog.Builder(this)
            .setTitle("Delete Property")
            .setMessage(
                "Are you sure you want to delete ${property.name}?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->

                val rowsDeleted = propertyDAO.deleteProperty(
                    property.id,
                    currentUserId
                )

                if (rowsDeleted > 0) {
                    // The video tour file is not in the database row.
                    PropertyVideoHelper.delete(this, property.videoPath)

                    Toast.makeText(
                        this,
                        "Property deleted successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadMyProperties()
                } else {
                    Toast.makeText(
                        this,
                        "Unable to delete property",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .show()
    }
}
