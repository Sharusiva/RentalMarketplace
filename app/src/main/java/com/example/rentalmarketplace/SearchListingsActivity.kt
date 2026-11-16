
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SearchListingsActivity : AppCompatActivity() {

    private lateinit var propertyDAO: PropertyDAO
    private lateinit var propertyListView: ListView
    private lateinit var searchInput: EditText
    private lateinit var resultCount: TextView

    private var allProperties: List<Property> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_listings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Search Listings"

        propertyDAO = PropertyDAO(this)

        propertyListView = findViewById(R.id.searchPropertyListView)
        searchInput = findViewById(R.id.searchInput)
        resultCount = findViewById(R.id.searchResultCount)

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                filterProperties(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        allProperties = propertyDAO.getAllProperties()
        filterProperties(searchInput.text.toString())
    }

    private fun filterProperties(query: String) {

        val filtered = allProperties.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.city.contains(query, ignoreCase = true)
        }

        resultCount.text = "${filtered.size} properties found"

        val adapter = PropertyAdapter(
            context = this,
            properties = filtered,
            showManagementActions = false
        )

        propertyListView.adapter = adapter

        propertyListView.setOnItemClickListener {
                _, _, position, _ ->

            val property = adapter.getItem(position)
                ?: return@setOnItemClickListener

            val intent = Intent(
                this,
                PropertyDetailsActivity::class.java
            )

            intent.putExtra("PROPERTY_ID", property.id)
            startActivity(intent)
        }
    }
    override fun onSupportNavigateUp(): Boolean {
    finish()
    return true
}
}
