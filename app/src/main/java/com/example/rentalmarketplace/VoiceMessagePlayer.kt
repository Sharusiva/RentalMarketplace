package com.example.rentalmarketplace

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import android.widget.Toast
import java.io.File

// AUDIO: plays voice messages with MediaPlayer, one at a time.
// The recording is stored in SQLite as a BLOB; MediaPlayer needs a file, so
// it is written to the cache folder the first time it is played.
class VoiceMessagePlayer(
    private val context: Context,
    private val messageDAO: MessageDAO,
    // Called when playback starts or stops, so the list can update its icons.
    private val onStateChanged: () -> Unit
) {

    private var player: MediaPlayer? = null

    // Id of the message being played, or -1 when nothing is playing.
    var playingMessageId = -1
        private set

    // Tap once to play, tap again to stop. Tapping another message
    // stops the current one and plays the new one.
    fun toggle(messageId: Int) {
        val wasPlaying = playingMessageId == messageId
        stop()
        if (!wasPlaying) play(messageId)
    }

    private fun play(messageId: Int) {
        val file = cachedFile(messageId)

        if (file == null) {
            Toast.makeText(
                context,
                "Unable to play voice message",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                // this@VoiceMessagePlayer: inside apply, a bare stop()
                // would be MediaPlayer.stop() and the UI would not reset.
                setOnCompletionListener { this@VoiceMessagePlayer.stop() }
                prepare()
                start()
            }

            playingMessageId = messageId
        } catch (e: Exception) {
            Log.e("VoiceMessage", "Playback failed", e)
            stop()
            Toast.makeText(
                context,
                "Unable to play voice message",
                Toast.LENGTH_SHORT
            ).show()
        }

        onStateChanged()
    }

    fun stop() {
        val wasPlaying = playingMessageId != -1

        player?.release()
        player = null
        playingMessageId = -1

        if (wasPlaying) onStateChanged()
    }

    private fun cachedFile(messageId: Int): File? {
        val folder = File(context.cacheDir, "voice").apply { mkdirs() }
        val file = File(folder, "voice_$messageId.m4a")

        if (file.length() > 0) return file

        val audio = messageDAO.getMessageAudio(messageId) ?: return null
        file.writeBytes(audio)
        return file
    }
}
