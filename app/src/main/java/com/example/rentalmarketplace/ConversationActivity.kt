
package com.example.rentalmarketplace

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import java.io.File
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
    private lateinit var recordButton: ImageButton
    private lateinit var voicePlayer: VoiceMessagePlayer

    // AUDIO: voice message recording with MediaRecorder (microphone).
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartedAt = 0L
    private val timerHandler = Handler(Looper.getMainLooper())

    // Updates the "Recording 0:05" hint every half second.
    private val recordingTimer = object : Runnable {
        override fun run() {
            val seconds = (SystemClock.elapsedRealtime() - recordingStartedAt) / 1000
            messageInput.hint = "● Recording %d:%02d · tap mic to send".format(
                seconds / 60,
                seconds % 60
            )
            timerHandler.postDelayed(this, 500)
        }
    }

    // Asks for the microphone the first time; starts recording if granted.
    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            Toast.makeText(
                this,
                "Microphone permission is needed for voice messages",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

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

        // Redraw the bubbles when a voice message starts or stops playing.
        voicePlayer = VoiceMessagePlayer(this, messageDAO) {
            (messageListView.adapter as? MessageAdapter)?.notifyDataSetChanged()
        }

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

        // Tap to start recording, tap again to stop and send.
        recordButton = findViewById(R.id.btnRecordVoice)

        recordButton.setOnClickListener {
            if (recorder != null) {
                stopRecording(send = true)
            } else if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                startRecording()
            } else {
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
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
            messageDAO = messageDAO,
            voicePlayer = voicePlayer
        )

        messageListView.adapter = adapter
    }

    // Starts recording from the microphone into an AAC (.m4a) cache file.
    private fun startRecording() {
        voicePlayer.stop()

        val file = File(cacheDir, "voice_recording.m4a")

        val newRecorder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this)
            else @Suppress("DEPRECATION") MediaRecorder()

        try {
            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(64000)
                setMaxDuration(MAX_VOICE_MS)
                setOutputFile(file.absolutePath)

                // Stop and send automatically at the time limit.
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        stopRecording(send = true)
                    }
                }

                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e("VoiceMessage", "Unable to start recording", e)
            newRecorder.release()
            Toast.makeText(
                this,
                "Unable to use the microphone",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        recorder = newRecorder
        recordingFile = file
        recordingStartedAt = SystemClock.elapsedRealtime()

        // Show that recording is on: red mic, live timer, no typing.
        recordButton.setColorFilter(Color.parseColor("#DC2626"))
        recordButton.contentDescription = "Stop recording and send"
        messageInput.isEnabled = false
        attachButton.isEnabled = false
        timerHandler.post(recordingTimer)
    }

    // Stops recording. When send is true, the clip is saved as a message.
    private fun stopRecording(send: Boolean) {
        val activeRecorder = recorder ?: return
        val durationMs = SystemClock.elapsedRealtime() - recordingStartedAt

        // stop() throws if almost nothing was recorded.
        val stopped = try {
            activeRecorder.stop()
            true
        } catch (e: RuntimeException) {
            Log.w("VoiceMessage", "Recording too short", e)
            false
        } finally {
            activeRecorder.release()
            recorder = null
        }

        timerHandler.removeCallbacks(recordingTimer)
        recordButton.setColorFilter(Color.parseColor("#2563EB"))
        recordButton.contentDescription = "Record a voice message"
        messageInput.isEnabled = true
        messageInput.hint = "Type a message"
        attachButton.isEnabled = true

        val file = recordingFile
        recordingFile = null

        if (send && stopped && file != null && durationMs >= MIN_VOICE_MS) {
            sendMessage(
                audioData = file.readBytes(),
                audioDurationMs = durationMs,
                useTypedText = false
            )
        } else if (send) {
            Toast.makeText(
                this,
                "Voice message too short",
                Toast.LENGTH_SHORT
            ).show()
        }

        file?.delete()
    }

    // Leaving the screen: stop playback and drop an unfinished recording.
    override fun onPause() {
        super.onPause()
        stopRecording(send = false)
        voicePlayer.stop()
    }

    // CREATE: Save the typed message (plus a photo or voice clip, if any),
    // then refresh the conversation.
    private fun sendMessage(
        imageData: ByteArray? = null,
        audioData: ByteArray? = null,
        audioDurationMs: Long = 0,
        // A voice message is sent on its own; typed text stays in the box.
        useTypedText: Boolean = true
    ) {

        val rowId = messageDAO.sendMessage(
            propertyId,
            currentUserId,
            otherUserId,
            if (useTypedText) messageInput.text.toString().trim() else "",
            imageData,
            audioData,
            audioDurationMs
        )

        if (rowId == -1L) {
            Toast.makeText(
                this,
                "Please enter a message",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            if (useTypedText) messageInput.text.clear()
            loadMessages()
        }
    }

    companion object {
        private const val MIN_VOICE_MS = 700L
        private const val MAX_VOICE_MS = 60_000
    }
}
