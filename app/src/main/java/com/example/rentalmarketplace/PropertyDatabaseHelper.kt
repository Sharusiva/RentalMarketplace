
package com.example.rentalmarketplace

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PropertyDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "rental_marketplace.db"
        const val DATABASE_VERSION = 5
        const val TABLE_PROPERTIES = "properties"
        const val TABLE_USERS = "users"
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
                imageUrl TEXT NOT NULL,
                latitude REAL NOT NULL DEFAULT 0,
                longitude REAL NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            "INSERT INTO $TABLE_USERS (username, password) VALUES ('admin', '1234')"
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

        if (oldVersion < 3) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_USERS (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "INSERT OR IGNORE INTO $TABLE_USERS (username, password) VALUES ('admin', '1234')"
            )
        }

        if (oldVersion < 4) {
            db.execSQL("DELETE FROM $TABLE_PROPERTIES")
        }

        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN latitude REAL NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN longitude REAL NOT NULL DEFAULT 0")
        }
    }
}
