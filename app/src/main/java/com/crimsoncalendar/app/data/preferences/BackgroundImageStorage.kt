package com.crimsoncalendar.app.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Copies & compresses user-selected Photo Picker images into private app storage (context.filesDir)
 * so temporary system URI grants never expire across reboots.
 */
object BackgroundImageStorage {

    private const val CUSTOM_BG_FILE_NAME = "custom_theme_background.jpg"
    private const val MAX_EDGE_PX = 2160

    suspend fun importFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1. Read image bounds only
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

            // 2. Compute power-of-two subsampling to keep memory low
            var sampleSize = 1
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > MAX_EDGE_PX) {
                sampleSize *= 2
            }

            // 3. Decode subsampled bitmap
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            // 4. Respect EXIF orientation (portrait photos from Samsung camera!)
            val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val finalBitmap = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // 5. Atomic write to private filesDir
            val targetFile = File(context.filesDir, CUSTOM_BG_FILE_NAME)
            val tempFile = File(context.filesDir, "$CUSTOM_BG_FILE_NAME.tmp")
            FileOutputStream(tempFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }
            finalBitmap.recycle()

            if (targetFile.exists()) targetFile.delete()
            tempFile.renameTo(targetFile)
            targetFile.absolutePath
        }.getOrNull()
    }

    suspend fun deleteCustomBackground(context: Context) = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, CUSTOM_BG_FILE_NAME)
        if (file.exists()) {
            runCatching { file.delete() }
        }
    }
}
