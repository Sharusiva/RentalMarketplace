
package com.example.rentalmarketplace

import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.format.DateFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

// Shows the messages of one conversation as chat bubbles.
class MessageAdapter(
    context: Context,
    messages: List<Message>,
    private val currentUserId: Int,
    private val messageDAO: MessageDAO
) : ArrayAdapter<Message>(context, 0, messages) {

    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_message, parent, false)

        val message = getItem(position) ?: return view

        val row = view.findViewById<LinearLayout>(
            R.id.itemMessageRow
        )

        val bubble = view.findViewById<LinearLayout>(
            R.id.itemMessageBubble
        )

        val image = view.findViewById<ImageView>(
            R.id.itemMessageImage
        )

        val body = view.findViewById<TextView>(
            R.id.itemMessageBody
        )

        val time = view.findViewById<TextView>(
            R.id.itemMessageTime
        )

        // Photo, if this message has one. Rows are recycled,
        // so always reset the image view either way.
        val bitmap =
            if (message.hasImage) {
                MessageImageHelper.getBitmap(messageDAO, message.id)
            } else {
                null
            }

        if (bitmap != null) {
            image.visibility = View.VISIBLE
            image.setImageBitmap(bitmap)
            image.setOnClickListener { showFullImage(bitmap) }
        } else {
            image.visibility = View.GONE
            image.setImageDrawable(null)
            image.setOnClickListener(null)
        }

        // A photo-only message has no text to show.
        body.visibility =
            if (message.body.isBlank()) View.GONE else View.VISIBLE
        body.text = message.body

        val sentTime = DateFormat.format("d MMM, h:mm a", message.sentAt)

        // On your own messages, show whether the other person has read them.
        time.text =
            if (message.senderId != currentUserId) sentTime
            else if (message.readAt != null) "$sentTime · ✓✓ Read"
            else "$sentTime · ✓ Sent"

        // Messages the current user sent sit on the right in blue.
        // Messages they received sit on the left in a white card.
        if (message.senderId == currentUserId) {
            row.gravity = Gravity.END
            bubble.setBackgroundResource(R.drawable.bg_message_sent)
            body.setTextColor(Color.parseColor("#FFFFFF"))
            time.setTextColor(Color.parseColor("#DBEAFE"))
        } else {
            row.gravity = Gravity.START
            bubble.setBackgroundResource(R.drawable.bg_property_card)
            body.setTextColor(Color.parseColor("#14253D"))
            time.setTextColor(Color.parseColor("#64748B"))
        }

        return view
    }

    // Shows a photo full screen on a dark background. Tap to close.
    private fun showFullImage(bitmap: Bitmap) {
        val dialog = Dialog(
            context,
            android.R.style.Theme_Black_NoTitleBar_Fullscreen
        )

        val fullImage = ImageView(context).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.BLACK)
            contentDescription = "Photo sent in chat, full screen"
            setOnClickListener { dialog.dismiss() }
        }

        dialog.setContentView(fullImage)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        dialog.show()
    }
}
