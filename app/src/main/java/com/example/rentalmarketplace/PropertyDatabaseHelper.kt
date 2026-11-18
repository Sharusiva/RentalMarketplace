
package com.example.rentalmarketplace

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PropertyDatabaseHelper(context: Context, databaseName: String = DATABASE_NAME,) :
    SQLiteOpenHelper(context, databaseName, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "rental_marketplace.db"
        const val DATABASE_VERSION = 11
        const val TABLE_PROPERTIES = "properties"
        const val TABLE_USERS = "users"
        const val TABLE_MESSAGES = "messages"

        // Shared by onCreate and onUpgrade so both build the same table.
        private const val CREATE_MESSAGES_TABLE = """
            CREATE TABLE IF NOT EXISTS $TABLE_MESSAGES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                propertyId INTEGER NOT NULL,
                senderId INTEGER NOT NULL,
                receiverId INTEGER NOT NULL,
                body TEXT NOT NULL,
                sentAt INTEGER NOT NULL,
                imageData BLOB,
                readAt INTEGER,
                audioData BLOB,
                audioDurationMs INTEGER NOT NULL DEFAULT 0
            )
        """
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PROPERTIES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                landlordId INTEGER NOT NULL DEFAULT 1,
                name TEXT NOT NULL,
                streetAddress TEXT NOT NULL DEFAULT '',
                monthlyRent REAL NOT NULL,
                city TEXT NOT NULL,
                postalCode TEXT NOT NULL DEFAULT '',
                description TEXT NOT NULL,
                imageUrl TEXT NOT NULL,
                latitude REAL NOT NULL DEFAULT 0,
                longitude REAL NOT NULL DEFAULT 0,
                imageData BLOB,
                videoPath TEXT NOT NULL DEFAULT ''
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

        db.execSQL(CREATE_MESSAGES_TABLE)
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
        }

        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN latitude REAL NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN longitude REAL NOT NULL DEFAULT 0")
        }

        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN imageData BLOB")
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN streetAddress TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN postalCode TEXT NOT NULL DEFAULT ''")
        }

        if (oldVersion < 8) {
            db.execSQL(CREATE_MESSAGES_TABLE)
        }

        // A messages table created by the step above already has the
        // newer columns, so each one is only added when it is missing.

        // Photos in messages.
        if (oldVersion < 9 && !hasColumn(db, TABLE_MESSAGES, "imageData")) {
            db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN imageData BLOB")
        }

        // Read receipts: when the receiver opened the message, null if unread.
        if (oldVersion < 10 && !hasColumn(db, TABLE_MESSAGES, "readAt")) {
            db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN readAt INTEGER")
        }

        // Voice messages: recorded audio (AAC in an MP4 container) and its length.
        if (oldVersion < 11 && !hasColumn(db, TABLE_MESSAGES, "audioData")) {
            db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN audioData BLOB")
            db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN audioDurationMs INTEGER NOT NULL DEFAULT 0")
        }

        // Video tours: path of the listing's video file in app storage.
        if (oldVersion < 11 && !hasColumn(db, TABLE_PROPERTIES, "videoPath")) {
            db.execSQL("ALTER TABLE $TABLE_PROPERTIES ADD COLUMN videoPath TEXT NOT NULL DEFAULT ''")
        }
    }

    private fun hasColumn(
        db: SQLiteDatabase,
        table: String,
        column: String
    ): Boolean {
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == column) {
                    return true
                }
            }
        }
        return false
    }
}
