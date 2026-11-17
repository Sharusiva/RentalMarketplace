
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    // Set once login is confirmed; -1 means not logged in.
    private var currentUserId = -1

    // Refresh the unread count each time the user comes back here,
    // e.g. after reading messages in the inbox.
    override fun onResume() {
        super.onResume()

        if (currentUserId <= 0) return

        val unread = MessageDAO(this).getUnreadCount(currentUserId)

        findViewById<Button>(R.id.btnInbox).text =
            if (unread > 0) "Open Inbox ($unread unread)"
            else "Open Inbox"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        val sharedPreferences = getSharedPreferences("UserSession", MODE_PRIVATE)

        //retrieve stored userID
        val userId = sharedPreferences.getInt("USER_ID", -1)

        //check whether user logged in
        if (userId <= 0){
            Toast.makeText(
                this,
                "Please log in to continue",
                Toast.LENGTH_SHORT
            ).show()
            startActivity(Intent(this, Login::class.java))
            finish()
            return
        }

        currentUserId = userId

        val searchButton =
            findViewById<Button>(R.id.btnSearchListings)

        val myListingsButton =
            findViewById<Button>(R.id.btnMyListings)

        searchButton.setOnClickListener {
            val intent = Intent(
                this,
                SearchListingsActivity::class.java
            )
            startActivity(intent)
        }

        val nearbyButton =
            findViewById<Button>(R.id.btnNearbyListings)

        nearbyButton.setOnClickListener {
            val intent = Intent(
                this,
                NearbyListingsActivity::class.java
            )
            startActivity(intent)
        }

        myListingsButton.setOnClickListener {
            val intent = Intent(
                this,
                MyListingsActivity::class.java
            ).apply {
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnInbox).setOnClickListener {
            val intent = Intent(
                this,
                InboxActivity::class.java
            ).apply {
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }

        val logoutButton = findViewById<Button>(R.id.btnLogout)

        //retrieve the same preferences used during login
        logoutButton.setOnClickListener {
            //remove the saved userID for session
            sharedPreferences.edit().remove("USER_ID").apply()
            //go back to login screen
            startActivity(Intent(this, Login::class.java))
            finish()
        }
    }
}
