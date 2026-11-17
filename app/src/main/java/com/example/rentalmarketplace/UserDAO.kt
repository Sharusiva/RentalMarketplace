package com.example.rentalmarketplace

import android.content.ContentValues
import android.content.Context

class UserDAO(context: Context) {
    private val dbHelper = PropertyDatabaseHelper(context)

    fun loginUser(username: String, password: String): Int? {

        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            """
        SELECT id FROM ${PropertyDatabaseHelper.TABLE_USERS}
        WHERE username = ? AND password = ?
        """.trimIndent(),
            arrayOf(username, password)
        )

        cursor.use {
            if (it.moveToFirst()) {
                return it.getInt(
                    it.getColumnIndexOrThrow("id")
                )
            }
        }

        return null
    }

    fun registerUser(username: String, password: String): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("username", username)
            put("password", password)
        }
        return db.insert(PropertyDatabaseHelper.TABLE_USERS, null, values)
    }

    // Returns the username for a user id, or a placeholder if not found.
    fun getUsername(userId: Int): String {
        val db = dbHelper.readableDatabase

        db.rawQuery(
            "SELECT username FROM ${PropertyDatabaseHelper.TABLE_USERS} WHERE id = ?",
            arrayOf(userId.toString())
        ).use {
            if (it.moveToFirst()) {
                return it.getString(0)
            }
        }

        return "Unknown user"
    }
}
