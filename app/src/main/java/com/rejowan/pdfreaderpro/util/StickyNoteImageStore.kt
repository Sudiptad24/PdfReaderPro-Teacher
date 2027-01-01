package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies user-selected images from Android's zero-permission Photo Picker into app-private
 * internal storage (`filesDir/sticky_note_images`) so note images survive restarts and
 * never require storage permissions. Applies EXIF orientation and gentle downscaling to
 * preserve crisp quality while keeping storage compact.
 */
object StickyNoteImageStore {
    private const val DIR_NAME = "sticky_note_images"
    private const val MAX_DIMENSION_PX = 2048
    private const val JPEG_QUALITY = 90

    private fun storageDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun importFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val dir = storageDir(context)
        val outFile = File(dir, "note_${UUID.randomUUID()}.jpg")
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                // Fallback: copy raw stream if bounds could not be decoded.
                val rawExt = guessExtension(context.contentResolver.getType(uri))
                val rawFile = File(dir, "note_${UUID.randomUUID()}.$rawExt")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(rawFile).use { output -> input.copyTo(output) }
                } ?: return@withContext null
                return@withContext if (rawFile.exists() && rawFile.length() > 0L) rawFile.absolutePath else null
            }

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotationDeg = readExifRotation(context, uri)
            val oriented = rotateIfNeeded(decoded, rotationDeg)
            val scaled = scaleDownIfNeeded(oriented, MAX_DIMENSION_PX)

            val isPng = context.contentResolver.getType(uri)?.lowercase()?.contains("png") == true
            val finalFile = if (isPng && scaled.hasAlpha()) {
                File(dir, "note_${UUID.randomUUID()}.png")
            } else {
                outFile
            }
            val format = if (finalFile.extension == "png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val quality = if (format == Bitmap.CompressFormat.PNG) 100 else JPEG_QUALITY

            FileOutputStream(finalFile).use { out ->
                scaled.compress(format, quality, out)
            }

            if (scaled !== oriented && !scaled.isRecycled) scaled.recycle()
            if (oriented !== decoded && !oriented.isRecycled) oriented.recycle()
            if (!decoded.isRecycled) decoded.recycle()

            if (finalFile.exists() && finalFile.length() > 0L) finalFile.absolutePath else null
        } catch (_: Throwable) {
            if (outFile.exists()) outFile.delete()
            null
        }
    }

    /** Safely deletes an image file only if it belongs to the app-managed sticky note folder. */
    fun deleteIfManaged(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            val managedRoot = storageDir(context).canonicalPath + File.separator
            if (file.exists() && file.canonicalPath.startsWith(managedRoot)) {
                file.delete()
            }
        } catch (_: Throwable) {
            // Best-effort cleanup; never crash on delete.
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Throwable) {
            0f
        }
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val longest = maxOf(width, height)
        while ((longest / sample) > (maxDim * 2)) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    private fun guessExtension(mimeType: String?): String = when (mimeType?.lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        else -> "jpg"
    }
}
