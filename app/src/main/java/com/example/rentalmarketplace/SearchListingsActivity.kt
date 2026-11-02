
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity

class SearchListingsActivity : AppCompatActivity() {

    private lateinit var propertyDAO: PropertyDAO
    private lateinit var propertyListView: ListView

    private var properties: List<Property> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_listings)

        propertyDAO = PropertyDAO(this)

        propertyListView = findViewById(
            R.id.searchPropertyListView
        )

        propertyListView.setOnItemClickListener {
                _, _, position, _ ->

            val selectedProperty = properties[position]

            val intent = Intent(
                this,
                PropertyDetailsActivity::class.java
            )

            intent.putExtra(
                "PROPERTY_ID",
                selectedProperty.id
            )

            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadProperties()
    }

    private fun loadProperties() {

        properties = propertyDAO.getAllProperties()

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
