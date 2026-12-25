package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ReceiptImageHelper {
    private const val MAX_DIM_PX = 1080
    private const val JPEG_QUALITY = 72

    fun compressAndSave(context: Context, sourceUri: Uri): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > MAX_DIM_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return null

            val scale = max(decoded.width, decoded.height).toFloat() / MAX_DIM_PX.toFloat()
            val finalBmp = if (scale > 1f) {
                val nw = (decoded.width / scale).toInt().coerceAtLeast(1)
                val nh = (decoded.height / scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, nw, nh, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val outFile = File(dir, "nota_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            finalBmp.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun compressBitmapAndSave(context: Context, bitmap: Bitmap): String? {
        return try {
            val scale = max(bitmap.width, bitmap.height).toFloat() / MAX_DIM_PX.toFloat()
            val finalBmp = if (scale > 1f) {
                val nw = (bitmap.width / scale).toInt().coerceAtLeast(1)
                val nh = (bitmap.height / scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, nw, nh, true)
            } else {
                bitmap
            }
            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val outFile = File(dir, "nota_cam_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
