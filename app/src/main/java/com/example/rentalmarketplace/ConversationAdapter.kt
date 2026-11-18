
package com.example.rentalmarketplace

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView

// Shows one inbox row per conversation, using its latest message.
class ConversationAdapter(
    context: Context,
    items: List<InboxItem>,
    private val currentUserId: Int
) : ArrayAdapter<InboxItem>(context, 0, items) {

    private val propertyDAO = PropertyDAO(context)
    private val userDAO = UserDAO(context)

    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_conversation, parent, false)

        val item = getItem(position) ?: return view
        val message = item.latestMessage

        val propertyName = view.findViewById<TextView>(
            R.id.itemConversationProperty
        )

        val otherUser = view.findViewById<TextView>(
            R.id.itemConversationUser
        )

        val preview = view.findViewById<TextView>(
            R.id.itemConversationPreview
        )

        val unreadBadge = view.findViewById<TextView>(
            R.id.itemConversationUnread
        )

        // The other person is whoever is not the current user.
        val otherUserId =
            if (message.senderId == currentUserId) message.receiverId
            else message.senderId

        // The listing may have been deleted after the messages were sent.
        propertyName.text =
            propertyDAO.getPropertyById(message.propertyId)?.name
                ?: "Listing removed"

        otherUser.text = "With ${userDAO.getUsername(otherUserId)}"

        // A photo-only message has no text, so describe it instead.
        val previewText =
            if (message.hasAudio) "🎤 Voice message"
            else if (message.hasImage && message.body.isBlank()) "📷 Photo"
            else if (message.hasImage) "📷 ${message.body}"
            else message.body

        preview.text =
            if (message.senderId == currentUserId) "You: $previewText"
            else previewText

        // Unread: show the count and make the preview stand out.
        // Rows are recycled, so always set both states.
        if (item.unreadCount > 0) {
            unreadBadge.visibility = View.VISIBLE
            unreadBadge.text =
                if (item.unreadCount > 99) "99+"
                else item.unreadCount.toString()

            preview.setTypeface(null, Typeface.BOLD)
            preview.setTextColor(Color.parseColor("#14253D"))
        } else {
            unreadBadge.visibility = View.GONE

            preview.setTypeface(null, Typeface.NORMAL)
            preview.setTextColor(Color.parseColor("#64748B"))
        }

        return view
    }
}
