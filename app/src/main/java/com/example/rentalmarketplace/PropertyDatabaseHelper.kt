package com.example.rentalmarketplace
/*
 The responsibility of the helper is to manage the database structure and lifecycle, knows how to create teh Db
 */

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PropertyDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "rental_marketplace.db"
        const val DATABASE_VERSION = 1
        const val TABLE_PROPERTIES = "properties"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_PROPERTIES (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                monthlyRent REAL NOT NULL,
                city TEXT NOT NULL,
                description TEXT NOT NULL,
                imageUrl TEXT NOT NULL
            )
        """.trimIndent()

        db.execSQL(createTable)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Add schema migration logic when needed.
    }
}
