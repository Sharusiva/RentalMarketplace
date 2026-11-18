package com.example.rentalmarketplace

import android.content.ContentValues
import android.content.Context
import android.database.Cursor

// Data Access Object: handles SQLite operations for messages.
// A thread is one property plus two users.
class MessageDAO(context: Context) {

    private val dbHelper = PropertyDatabaseHelper(context)

    // Every column except the photo bytes. A cursor window holds about 2 MB,
    // so loading every photo of a long chat at once would fail. Photos are
    // fetched one at a time with getMessageImage instead.
    private val listColumns = """
        id, propertyId, senderId, receiverId, body, sentAt, readAt,
        (imageData IS NOT NULL) AS hasImage,
        (audioData IS NOT NULL) AS hasAudio, audioDurationMs
    """.trimIndent()

    // Converts a database row into a Message object.
    private fun cursorToMessage(cursor: Cursor): Message {
        return Message(
            id = cursor.getInt(
                cursor.getColumnIndexOrThrow("id")
            ),
            propertyId = cursor.getInt(
                cursor.getColumnIndexOrThrow("propertyId")
            ),
            senderId = cursor.getInt(
                cursor.getColumnIndexOrThrow("senderId")
            ),
            receiverId = cursor.getInt(
                cursor.getColumnIndexOrThrow("receiverId")
            ),
            body = cursor.getString(
                cursor.getColumnIndexOrThrow("body")
            ),
            sentAt = cursor.getLong(
                cursor.getColumnIndexOrThrow("sentAt")
            ),
            hasImage = cursor.getInt(
                cursor.getColumnIndexOrThrow("hasImage")
            ) == 1,
            readAt = cursor.getColumnIndexOrThrow("readAt").let {
                if (cursor.isNull(it)) null else cursor.getLong(it)
            },
            hasAudio = cursor.getInt(
                cursor.getColumnIndexOrThrow("hasAudio")
            ) == 1,
            audioDurationMs = cursor.getLong(
                cursor.getColumnIndexOrThrow("audioDurationMs")
            )
        )
    }

    // UPDATE: Mark every message the other user sent to the current user
    // in this conversation as read. Called when the chat is opened.
    fun markConversationRead(
        propertyId: Int,
        currentUserId: Int,
        otherUserId: Int
    ) {
        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("readAt", System.currentTimeMillis())
        }

        db.update(
            PropertyDatabaseHelper.TABLE_MESSAGES,
            values,
            "propertyId = ? AND senderId = ? AND receiverId = ? AND readAt IS NULL",
            arrayOf(
                propertyId.toString(),
                otherUserId.toString(),
                currentUserId.toString()
            )
        )
    }

    // READ: Total unread messages for the user, across all conversations.
    fun getUnreadCount(currentUserId: Int): Int {
        val db = dbHelper.readableDatabase

        db.rawQuery(
            """
            SELECT COUNT(*) FROM ${PropertyDatabaseHelper.TABLE_MESSAGES}
            WHERE receiverId = ? AND readAt IS NULL
            """.trimIndent(),
            arrayOf(currentUserId.toString())
        ).use {
            return if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    // CREATE: Send a message: text, a photo, a voice recording, or a mix.
    // Returns the new row id, or -1 if rejected.
    fun sendMessage(
        propertyId: Int,
        senderId: Int,
        receiverId: Int,
        body: String,
        imageData: ByteArray? = null,
        audioData: ByteArray? = null,
        audioDurationMs: Long = 0
    ): Long {

        val hasImage = imageData != null && imageData.isNotEmpty()
        val hasAudio = audioData != null && audioData.isNotEmpty()

        if ((body.isBlank() && !hasImage && !hasAudio) || senderId == receiverId) {
            return -1L
        }

        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("propertyId", propertyId)
            put("senderId", senderId)
            put("receiverId", receiverId)
            put("body", body)
            put("sentAt", System.currentTimeMillis())
            if (hasImage) {
                put("imageData", imageData)
            }
            if (hasAudio) {
                put("audioData", audioData)
                put("audioDurationMs", audioDurationMs)
            }
        }

        return db.insert(
            PropertyDatabaseHelper.TABLE_MESSAGES,
            null,
            values
        )
    }

    // READ: The photo attached to one message, or null if it has none.
    fun getMessageImage(messageId: Int): ByteArray? {
        val db = dbHelper.readableDatabase

        db.rawQuery(
            """
            SELECT imageData FROM ${PropertyDatabaseHelper.TABLE_MESSAGES}
            WHERE id = ?
            """.trimIndent(),
            arrayOf(messageId.toString())
        ).use {
            if (it.moveToFirst() && !it.isNull(0)) {
                return it.getBlob(0)
            }
        }

        return null
    }

    // READ: The voice recording of one message, or null if it has none.
    fun getMessageAudio(messageId: Int): ByteArray? {
        val db = dbHelper.readableDatabase

        db.rawQuery(
            """
            SELECT audioData FROM ${PropertyDatabaseHelper.TABLE_MESSAGES}
            WHERE id = ?
            """.trimIndent(),
            arrayOf(messageId.toString())
        ).use {
            if (it.moveToFirst() && !it.isNull(0)) {
                return it.getBlob(0)
            }
        }

        return null
    }

    // READ: Messages between two users about one property, oldest first.
    fun getConversation(
        propertyId: Int,
        currentUserId: Int,
        otherUserId: Int
    ): List<Message> {

        val messages = mutableListOf<Message>()
        val db = dbHelper.readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT $listColumns FROM ${PropertyDatabaseHelper.TABLE_MESSAGES}
            WHERE propertyId = ?
            AND (
                (senderId = ? AND receiverId = ?)
                OR (senderId = ? AND receiverId = ?)
            )
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(
                propertyId.toString(),
                currentUserId.toString(),
                otherUserId.toString(),
                otherUserId.toString(),
                currentUserId.toString()
            )
        )

        cursor.use {
            while (it.moveToNext()) {
                messages.add(cursorToMessage(it))
            }
        }

        return messages
    }

    // READ: Latest message of each thread the user is part of, with how many
    // of that thread's messages are still unread, most recent thread first.
    fun getInbox(currentUserId: Int): List<InboxItem> {
        val items = mutableListOf<InboxItem>()
        val db = dbHelper.readableDatabase

        // unreadCount: messages in the same thread sent to the current user
        // by the other person that have not been read yet.
        val cursor = db.rawQuery(
            """
            SELECT $listColumns,
                (
                    SELECT COUNT(*) FROM ${PropertyDatabaseHelper.TABLE_MESSAGES} u
                    WHERE u.propertyId = m.propertyId
                    AND u.receiverId = ?
                    AND u.senderId = CASE
                        WHEN m.senderId = ? THEN m.receiverId
                        ELSE m.senderId
                    END
                    AND u.readAt IS NULL
                ) AS unreadCount
            FROM ${PropertyDatabaseHelper.TABLE_MESSAGES} m
            WHERE id IN (
                SELECT MAX(id) FROM ${PropertyDatabaseHelper.TABLE_MESSAGES}
                WHERE senderId = ? OR receiverId = ?
                GROUP BY
                    propertyId,
                    MIN(senderId, receiverId),
                    MAX(senderId, receiverId)
            )
            ORDER BY id DESC
            """.trimIndent(),
            arrayOf(
                currentUserId.toString(),
                currentUserId.toString(),
                currentUserId.toString(),
                currentUserId.toString()
            )
        )

        cursor.use {
            while (it.moveToNext()) {
                items.add(
                    InboxItem(
                        latestMessage = cursorToMessage(it),
                        unreadCount = it.getInt(
                            it.getColumnIndexOrThrow("unreadCount")
                        )
                    )
                )
            }
        }

        return items
    }
}
