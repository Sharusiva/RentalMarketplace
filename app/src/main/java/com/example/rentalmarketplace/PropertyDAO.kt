
package com.example.rentalmarketplace

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.location.Location

// Data Access Object: handles SQLite operations.
class PropertyDAO(context: Context) {

    private val dbHelper = PropertyDatabaseHelper(context)

    // Converts a database row into a Property object.
    private fun cursorToProperty(cursor: Cursor): Property {
        return Property(
            id = cursor.getInt(
                cursor.getColumnIndexOrThrow("id")
            ),
            landlordId = cursor.getInt(
                cursor.getColumnIndexOrThrow("landlordId")
            ),
            name = cursor.getString(
                cursor.getColumnIndexOrThrow("name")
            ),
            monthlyRent = cursor.getDouble(
                cursor.getColumnIndexOrThrow("monthlyRent")
            ),
            city = cursor.getString(
                cursor.getColumnIndexOrThrow("city")
            ),
            description = cursor.getString(
                cursor.getColumnIndexOrThrow("description")
            ),
            imageUrl = cursor.getString(
                cursor.getColumnIndexOrThrow("imageUrl")
            ),
            latitude = cursor.getDouble(
                cursor.getColumnIndexOrThrow("latitude")
            ),
            longitude = cursor.getDouble(
                cursor.getColumnIndexOrThrow("longitude")
            ),
            imageData = cursor.getColumnIndexOrThrow("imageData").let { index ->
                if (cursor.isNull(index)) null else cursor.getBlob(index)
            },
            streetAddress = cursor.getString(
                cursor.getColumnIndexOrThrow("streetAddress")
            ),
            postalCode = cursor.getString(
                cursor.getColumnIndexOrThrow("postalCode")
            ),
            videoPath = cursor.getString(
                cursor.getColumnIndexOrThrow("videoPath")
            )
        )
    }

    // CREATE: Add a new property.
    fun insertProperty(property: Property): Long {
        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("landlordId", property.landlordId)
            put("name", property.name)
            put("monthlyRent", property.monthlyRent)
            put("city", property.city)
            put("description", property.description)
            put("imageUrl", property.imageUrl)
            put("latitude", property.latitude)
            put("longitude", property.longitude)
            put("imageData", property.imageData)
            put("streetAddress", property.streetAddress)
            put("postalCode", property.postalCode)
            put("videoPath", property.videoPath)
        }

        return db.insert(
            PropertyDatabaseHelper.TABLE_PROPERTIES,
            null,
            values
        )
    }

    // READ: Retrieve all properties for Search Listings.
    fun getAllProperties(): List<Property> {
        val properties = mutableListOf<Property>()
        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT * FROM ${PropertyDatabaseHelper.TABLE_PROPERTIES}
            ORDER BY id DESC
            """.trimIndent(),
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                properties.add(cursorToProperty(it))
            }
        }

        return properties
    }

    fun getPropertiesNearby(
        latitude: Double,
        longitude: Double,
        radiusKm: Double
    ): List<Property> {

        val properties = mutableListOf<Property>()
        val db = dbHelper.readableDatabase

        val latRange = radiusKm / 111.0
        val lngRange = radiusKm / (111.0 * Math.cos(Math.toRadians(latitude)))

        val cursor = db.rawQuery(
            """
            SELECT * FROM ${PropertyDatabaseHelper.TABLE_PROPERTIES}
            WHERE latitude BETWEEN ? AND ?
            AND longitude BETWEEN ? AND ?
            AND NOT (latitude = 0 AND longitude = 0)
            """.trimIndent(),
            arrayOf(
                (latitude - latRange).toString(),
                (latitude + latRange).toString(),
                (longitude - lngRange).toString(),
                (longitude + lngRange).toString()
            )
        )

        cursor.use {
            while (it.moveToNext()) {
                properties.add(cursorToProperty(it))
            }
        }

        val nearby = mutableListOf<Property>()
        val results = FloatArray(1)

        for (property in properties) {
            Location.distanceBetween(
                latitude, longitude,
                property.latitude, property.longitude,
                results
            )
            if (results[0] <= radiusKm * 1000) {
                nearby.add(property)
            }
        }

        return nearby
    }

    // READ: Retrieve properties belonging to one landlord.
    fun getPropertiesByLandlordId(
        landlordId: Int
    ): List<Property> {

        val properties = mutableListOf<Property>()
        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT * FROM ${PropertyDatabaseHelper.TABLE_PROPERTIES}
            WHERE landlordId = ?
            ORDER BY id DESC
            """.trimIndent(),
            arrayOf(landlordId.toString())
        )

        cursor.use {
            while (it.moveToNext()) {
                properties.add(cursorToProperty(it))
            }
        }

        return properties
    }

    // READ: Retrieve any property for public viewing.
    fun getPropertyById(propertyId: Int): Property? {
        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT * FROM ${PropertyDatabaseHelper.TABLE_PROPERTIES}
            WHERE id = ?
            """.trimIndent(),
            arrayOf(propertyId.toString())
        )

        cursor.use {
            if (it.moveToFirst()) {
                return cursorToProperty(it)
            }
        }

        return null
    }

    // READ: Retrieve a property only if the landlord owns it.
    fun getPropertyForEdit(
        propertyId: Int,
        currentUserId: Int
    ): Property? {

        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT * FROM ${PropertyDatabaseHelper.TABLE_PROPERTIES}
            WHERE id = ? AND landlordId = ?
            """.trimIndent(),
            arrayOf(
                propertyId.toString(),
                currentUserId.toString()
            )
        )

        cursor.use {
            if (it.moveToFirst()) {
                return cursorToProperty(it)
            }
        }

        return null
    }

    // UPDATE: Modify an owned property.
    fun updateProperty(
        property: Property,
        currentUserId: Int
    ): Int {

        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("name", property.name)
            put("monthlyRent", property.monthlyRent)
            put("city", property.city)
            put("description", property.description)
            put("imageUrl", property.imageUrl)
            put("latitude", property.latitude)
            put("longitude", property.longitude)
            put("imageData", property.imageData)
            put("streetAddress", property.streetAddress)
            put("postalCode", property.postalCode)
            put("videoPath", property.videoPath)
        }

        return db.update(
            PropertyDatabaseHelper.TABLE_PROPERTIES,
            values,
            "id = ? AND landlordId = ?",
            arrayOf(
                property.id.toString(),
                currentUserId.toString()
            )
        )
    }

    // DELETE: Remove an owned property.
    fun deleteProperty(
        propertyId: Int,
        currentUserId: Int
    ): Int {

        val db = dbHelper.writableDatabase

        return db.delete(
            PropertyDatabaseHelper.TABLE_PROPERTIES,
            "id = ? AND landlordId = ?",
            arrayOf(
                propertyId.toString(),
                currentUserId.toString()
            )
        )
    }
}
