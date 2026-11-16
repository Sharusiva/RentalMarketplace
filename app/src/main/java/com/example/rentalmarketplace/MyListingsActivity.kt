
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

    // Simulated authenticated landlord for the prototype.
    private val currentUserId = 1

    private lateinit var propertyDAO: PropertyDAO
    private lateinit var propertyListView: ListView
    private lateinit var listingsCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_listings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "My Listings"

        propertyDAO = PropertyDAO(this)

        propertyListView = findViewById(R.id.myPropertyListView)
        listingsCount = findViewById(R.id.myListingsCount)

        val addButton = findViewById<Button>(R.id.btnAddProperty)

        addButton.setOnClickListener {
            startActivity(
                Intent(this, AddEditPropertyActivity::class.java)
            )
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
                )

                intent.putExtra("PROPERTY_ID", property.id)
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
    override fun onSupportNavigateUp(): Boolean {
    finish()
    return true
}
}
