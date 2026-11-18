package com.example.rentalmarketplace

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

// Video tours are too large for a SQLite BLOB (a cursor window holds about
// 2 MB), so each video is kept as a file in the app's private storage and the
// properties table stores only its path.
object PropertyVideoHelper {

    private const val VIDEO_FOLDER = "videos"

    private fun videoFolder(context: Context): File =
        File(context.filesDir, VIDEO_FOLDER).apply { mkdirs() }

    private fun newVideoFile(context: Context): File =
        File(videoFolder(context), "tour_${System.currentTimeMillis()}.mp4")

    // A new empty file plus a content:// Uri that the camera app can write
    // a recording into. The Uri is shared through the FileProvider declared
    // in AndroidManifest.xml.
    fun createRecordingTarget(context: Context): Pair<File, Uri> {
        val file = newVideoFile(context)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        return file to uri
    }

    // Copies a video picked from the gallery into app storage, so the listing
    // keeps working even if the original is deleted. Returns the new path.
    // Call off the main thread: videos can be tens of megabytes.
    fun copyIntoAppStorage(context: Context, uri: Uri): String {
        val file = newVideoFile(context)

        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Unable to read video")

        return file.absolutePath
    }

    // True when the path points at a saved, non-empty video file.
    fun exists(path: String): Boolean =
        path.isNotEmpty() && File(path).let { it.isFile && it.length() > 0 }

    // Removes a video file the app owns. Ignores anything outside the folder.
    fun delete(context: Context, path: String) {
        if (path.isEmpty()) return

        val file = File(path)

        if (file.parentFile?.canonicalPath == videoFolder(context).canonicalPath) {
            file.delete()
        }
    }
}
