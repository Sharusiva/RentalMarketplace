
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class Login : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.login)

        val sharedPreferences = getSharedPreferences("UserSession", MODE_PRIVATE)
        val savedUserId = sharedPreferences.getInt("USER_ID", -1)
        if (savedUserId > 0) {
            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra("USER_ID", savedUserId)
            }
            startActivity(intent)
            finish()
            return
        }

        val usernameInput = findViewById<EditText>(R.id.usernameInput)
        val passwordInput = findViewById<EditText>(R.id.passwordInput)
        val loginButton = findViewById<Button>(R.id.loginButton)
        val signUpButton = findViewById<Button>(R.id.signUpButton)
        val userDAO = UserDAO(this)

        loginButton.setOnClickListener {
            val username = usernameInput.text.toString().trim()
            val password = passwordInput.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter username and password", Toast.LENGTH_SHORT)
                    .show()
            } else {
                val userId = userDAO.loginUser(username, password)

                if (userId != null) {
                    Toast.makeText(
                        this,
                        "Login successful",
                        Toast.LENGTH_SHORT
                    ).show()

                    sharedPreferences.edit()
                        .putInt("USER_ID", userId)
                        .apply()

                    val intent = Intent(this, MainActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Invalid credentials",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        signUpButton.setOnClickListener {
            val username = usernameInput.text.toString().trim()
            val password = passwordInput.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter username and password to sign up",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val result = userDAO.registerUser(username, password)
                if (result != -1L) {
                    Toast.makeText(
                        this,
                        "Sign up successful! You can now login.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Username already exists. Choose another.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
