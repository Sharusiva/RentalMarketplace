
package com.example.rentalmarketplace

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

// Lists every conversation the current user is part of.
class InboxActivity : AppCompatActivity() {

    private var currentUserId = -1

    private lateinit var messageDAO: MessageDAO
    private lateinit var inboxListView: ListView
    private lateinit var inboxCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inbox)


        currentUserId = intent.getIntExtra("USER_ID", -1)

        // Never fall back to another user's inbox.
        if (currentUserId == -1) {
            Toast.makeText(
                this,
                "Unable to open inbox",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        messageDAO = MessageDAO(this)

        inboxListView = findViewById(R.id.inboxListView)
        inboxCount = findViewById(R.id.inboxCount)

        val backButton = findViewById<Button>(R.id.btnBack)

        backButton.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        loadInbox()
    }

    // READ: Show only conversations the current user sent or received.
    private fun loadInbox() {

        val items = messageDAO.getInbox(currentUserId)
        val unreadThreads = items.count { it.unreadCount > 0 }

        inboxCount.text =
            if (unreadThreads > 0) "${items.size} conversations · $unreadThreads unread"
            else "${items.size} conversations"

        val adapter = ConversationAdapter(
            context = this,
            items = items,
            currentUserId = currentUserId
        )

        inboxListView.adapter = adapter

        inboxListView.setOnItemClickListener {
                _, _, position, _ ->

            val message = adapter.getItem(position)?.latestMessage
                ?: return@setOnItemClickListener

            // The other person is whoever is not the current user.
            val otherUserId =
                if (message.senderId == currentUserId) message.receiverId
                else message.senderId

            val intent = Intent(
                this,
                ConversationActivity::class.java
            ).apply {
                putExtra("PROPERTY_ID", message.propertyId)
                putExtra("USER_ID", currentUserId)
                putExtra("OTHER_USER_ID", otherUserId)
            }
            startActivity(intent)
        }
    }
}
