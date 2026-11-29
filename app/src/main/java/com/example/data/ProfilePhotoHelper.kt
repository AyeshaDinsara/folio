package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ProfilePhotoHelper {
    private const val TARGET_SIZE_PX = 256
    private const val WEBP_QUALITY = 82

    suspend fun savePickedPhotoAsWebP(
        context: Context,
        userId: String,
        sourceUri: Uri,
        previousPath: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return@withContext null

        var sampleSize = 1
        while (origW / sampleSize > TARGET_SIZE_PX * 2 && origH / sampleSize > TARGET_SIZE_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val squareSize = minOf(decoded.width, decoded.height)
        val xOffset = ((decoded.width - squareSize) / 2).coerceAtLeast(0)
        val yOffset = ((decoded.height - squareSize) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(decoded, xOffset, yOffset, squareSize, squareSize)
        if (cropped !== decoded) decoded.recycle()

        val scaled = if (cropped.width != TARGET_SIZE_PX || cropped.height != TARGET_SIZE_PX) {
            Bitmap.createScaledBitmap(cropped, TARGET_SIZE_PX, TARGET_SIZE_PX, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        val safeUid = userId.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "user" }
        val outDir = context.applicationContext.filesDir
        val outFile = File(outDir, "profile_avatar_${safeUid}_${System.currentTimeMillis()}.webp")

        FileOutputStream(outFile).use { fos ->
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            scaled.compress(format, WEBP_QUALITY, fos)
        }
        scaled.recycle()

        if (!previousPath.isNullOrBlank() && previousPath != outFile.absolutePath) {
            runCatching { File(previousPath).delete() }
        }
        outFile.absolutePath
    }

    suspend fun deleteSavedPhoto(path: String?) = withContext(Dispatchers.IO) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
    }

    suspend fun loadProfileImageBitmap(path: String?): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }
}
