package com.example.rentalmarketplace

import android.content.ContentValues
import android.content.Context

class UserDAO(context: Context) {
    private val dbHelper = PropertyDatabaseHelper(context)

    fun validateUser(username: String, password: String): Boolean {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM ${PropertyDatabaseHelper.TABLE_USERS} WHERE username = ? AND password = ?",
            arrayOf(username, password)
        )
        cursor.use {
            return it.moveToFirst()
        }
    }

    fun registerUser(username: String, password: String): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("username", username)
            put("password", password)
        }
        return db.insert(PropertyDatabaseHelper.TABLE_USERS, null, values)
    }

    fun getUserId(username: String): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM ${PropertyDatabaseHelper.TABLE_USERS} WHERE username = ?",
            arrayOf(username)
        )
        cursor.use {
            if (it.moveToFirst()) {
                return it.getInt(it.getColumnIndexOrThrow("id"))
            }
        }
        return 1
    }
}
