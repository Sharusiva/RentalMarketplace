
package com.example.rentalmarketplace

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PropertyDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "rental_marketplace.db"
        const val DATABASE_VERSION = 3
        const val TABLE_PROPERTIES = "properties"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PROPERTIES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                landlordId INTEGER NOT NULL DEFAULT 1,
                name TEXT NOT NULL,
                monthlyRent REAL NOT NULL,
                city TEXT NOT NULL,
                description TEXT NOT NULL,
                imageUrl TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {

            var hasLandlordId = false

            db.rawQuery(
                "PRAGMA table_info($TABLE_PROPERTIES)",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "landlordId") {
                        hasLandlordId = true
                        break
                    }
                }
            }

            if (!hasLandlordId) {
                db.execSQL(
                    """
                    ALTER TABLE $TABLE_PROPERTIES
                    ADD COLUMN landlordId INTEGER NOT NULL DEFAULT 1
                    """.trimIndent()
                )
            }
        }
    }

    override fun onDowngrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PROPERTIES")
        onCreate(db)
    }
}
