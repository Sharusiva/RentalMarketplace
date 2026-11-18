
package com.example.rentalmarketplace

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// One conversation: the current user and one other user, about one property.
class ConversationActivity : AppCompatActivity() {

    private var currentUserId = -1
    private var otherUserId = -1
    private var propertyId = -1

    private lateinit var messageDAO: MessageDAO
    private lateinit var messageListView: ListView
    private lateinit var messageInput: EditText
    private lateinit var attachButton: ImageButton

    // System photo picker: needs no storage permission.
    // The picked photo is sent straight away, with any typed text as caption.
    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@registerForActivityResult

        attachButton.isEnabled = false

        Thread {
            val imageBytes = try {
                MessageImageHelper.loadAndCompress(this, uri)
            } catch (e: Exception) {
                Log.e("MessageImage", "Unable to read picked photo", e)
                null
            }

            runOnUiThread {
                attachButton.isEnabled = true

                if (imageBytes == null) {
                    Toast.makeText(
                        this,
                        "Unable to load image",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    sendMessage(imageBytes)
                }
            }
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_conversation)

        // -1 means the value was not provided.
        currentUserId = intent.getIntExtra("USER_ID", -1)
        otherUserId = intent.getIntExtra("OTHER_USER_ID", -1)
        propertyId = intent.getIntExtra("PROPERTY_ID", -1)

        if (currentUserId == -1 || otherUserId == -1 || propertyId == -1) {
            Toast.makeText(
                this,
                "Unable to open conversation",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        messageDAO = MessageDAO(this)

        messageListView = findViewById(R.id.messageListView)
        messageInput = findViewById(R.id.messageInput)

        val title = findViewById<TextView>(
            R.id.conversationTitle
        )

        val subtitle = findViewById<TextView>(
            R.id.conversationSubtitle
        )

        val sendButton = findViewById<Button>(
            R.id.btnSendMessage
        )

        // The listing may have been deleted after the messages were sent.
        val property = PropertyDAO(this).getPropertyById(propertyId)

        title.text = property?.name ?: "Listing removed"

        subtitle.text =
            "Conversation with ${UserDAO(this).getUsername(otherUserId)}"

        sendButton.setOnClickListener {
            sendMessage()
        }

        attachButton = findViewById(R.id.btnAttachImage)

        attachButton.setOnClickListener {
            photoPicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        // Keep the compose row above the keyboard and navigation bar.
        val root = findViewById<View>(
            R.id.conversationRoot
        )

        val basePaddingTop = root.paddingTop
        val basePadding = root.paddingBottom

        // Keep the property title below the status bar / camera cutout too.
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                view.paddingLeft,
                basePaddingTop + systemInsets.top,
                view.paddingRight,
                basePadding + systemInsets.bottom
            )

            insets
        }

        loadMessages()

        val backButton = findViewById<Button>(R.id.btnBack)

        backButton.setOnClickListener {
            finish()
        }
    }

    // READ: Show only the messages between these two users.
    private fun loadMessages() {

        // Opening the chat means the current user has now seen
        // everything the other person sent here.
        messageDAO.markConversationRead(
            propertyId,
            currentUserId,
            otherUserId
        )

        val messages = messageDAO.getConversation(
            propertyId,
            currentUserId,
            otherUserId
        )

        val adapter = MessageAdapter(
            context = this,
            messages = messages,
            currentUserId = currentUserId,
            messageDAO = messageDAO
        )

        messageListView.adapter = adapter
    }

    // CREATE: Save the typed message (and photo, if any),
    // then refresh the conversation.
    private fun sendMessage(imageData: ByteArray? = null) {

        val rowId = messageDAO.sendMessage(
            propertyId,
            currentUserId,
            otherUserId,
            messageInput.text.toString().trim(),
            imageData
        )

        if (rowId == -1L) {
            Toast.makeText(
                this,
                "Please enter a message",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            messageInput.text.clear()
            loadMessages()
        }
    }
}
