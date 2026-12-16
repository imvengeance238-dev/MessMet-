package com.messmate.ai.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ImageHelper {
    /**
     * Copies and downscales a gallery-picked image URI into internal storage
     * so it persists reliably without requiring storage permissions or URLs.
     */
    suspend fun saveProfilePhotoLocally(
        context: Context,
        sourceUri: Uri,
        uid: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(dir, "avatar_${uid}_${System.currentTimeMillis()}.jpg")

            val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return@runCatching null
            val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null

            val maxDim = 512
            val scale = minOf(
                maxDim.toFloat() / original.width,
                maxDim.toFloat() / original.height,
                1f
            )
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }

            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()

            Uri.fromFile(outFile).toString()
        }.getOrNull()
    }
}
