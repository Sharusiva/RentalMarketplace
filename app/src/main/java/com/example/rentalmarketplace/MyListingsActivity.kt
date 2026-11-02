package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MyListingsActivity : AppCompatActivity() {

    private val currentUserId = 1

    private lateinit var propertyDAO: PropertyDAO
    private lateinit var propertyListView: ListView

    private var properties: List<Property> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_listings)

        propertyDAO = PropertyDAO(this)

        propertyListView = findViewById(R.id.myPropertyListView)

        val addButton = findViewById<Button>(
            R.id.btnAddProperty
        )

        addButton.setOnClickListener {
            startActivity(
                Intent(this, AddEditPropertyActivity::class.java)
            )
        }

        // Tap a property to edit.
        propertyListView.setOnItemClickListener {
                _, _, position, _ ->

            val selectedProperty = properties[position]

            val intent = Intent(
                this,
                AddEditPropertyActivity::class.java
            )

            intent.putExtra("PROPERTY_ID", selectedProperty.id)

            startActivity(intent)
        }

        // Long-press a property to delete.
        propertyListView.setOnItemLongClickListener {
                _, _, position, _ ->

            val selectedProperty = properties[position]

            AlertDialog.Builder(this)
                .setTitle("Delete Property")
                .setMessage(
                    "Are you sure you want to delete ${selectedProperty.name}?"
                )
                .setPositiveButton("Delete") { _, _ ->

                    val deletedRows = propertyDAO.deleteProperty(
                        selectedProperty.id,
                        currentUserId
                    )

                    if (deletedRows > 0) {
                        Toast.makeText(
                            this,
                            "Property deleted",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadMyProperties()
                    } else {
                        Toast.makeText(
                            this,
                            "Delete failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()

            true
        }
    }

    override fun onResume() {
        super.onResume()
        loadMyProperties()
    }

    private fun loadMyProperties() {

        properties = propertyDAO.getPropertiesByLandlordId(
            currentUserId
        )

        val displayItems = properties.map {
            "${it.name}\n${it.city} - $${"%,.2f".format(it.monthlyRent)} / month"
        }

        propertyListView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            displayItems
        )
    }
}
