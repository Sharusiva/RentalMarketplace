package com.example.rentalmarketplace
// Data access object, separates the SQL operations from the UI, knows how to insert and retrieve property records
import android.content.ContentValues
import android.content.Context

class PropertyDAO(context: Context) {

    private val dbHelper = PropertyDatabaseHelper(context)

    fun insertProperty(property: Property): Long {
        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("id", property.id)
            put("name", property.name)
            put("monthlyRent", property.monthlyRent)
            put("city", property.city)
            put("description", property.description)
            put("imageUrl", property.imageUrl)
        }

        return db.insert(
            PropertyDatabaseHelper.TABLE_PROPERTIES,
            null,
            values
        )
    }

    fun getAllProperties(): List<Property> {
        val properties = mutableListOf<Property>()
        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            "SELECT * FROM ${PropertyDatabaseHelper.TABLE_PROPERTIES} ORDER BY id",
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                properties.add(
                    Property(
                        id = it.getInt(
                            it.getColumnIndexOrThrow("id")
                        ),
                        name = it.getString(
                            it.getColumnIndexOrThrow("name")
                        ),
                        monthlyRent = it.getDouble(
                            it.getColumnIndexOrThrow("monthlyRent")
                        ),
                        city = it.getString(
                            it.getColumnIndexOrThrow("city")
                        ),
                        description = it.getString(
                            it.getColumnIndexOrThrow("description")
                        ),
                        imageUrl = it.getString(
                            it.getColumnIndexOrThrow("imageUrl")
                        )
                    )
                )
            }
        }

        return properties
    }
}
