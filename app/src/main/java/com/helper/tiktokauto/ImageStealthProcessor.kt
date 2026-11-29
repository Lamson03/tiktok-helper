package com.helper.tiktokauto

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.InputStream
import kotlin.random.Random

object ImageStealthProcessor {

    fun processAndSaveToGallery(context: Context, sourceUri: Uri): Boolean {
        return try {
            val inputStream: InputStream = context.contentResolver.openInputStream(sourceUri) ?: return false
            val original = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (original == null) return false

            val w = original.width
            val h = original.height
            val cropRatio = 0.015f + Random.nextFloat() * 0.015f
            val left = (w * cropRatio).toInt()
            val top = (h * cropRatio).toInt()
            val newW = (w - left * 2).coerceAtLeast(100)
            val newH = (h - top * 2).coerceAtLeast(100)

            val cropped = Bitmap.createBitmap(original, left, top, newW, newH)
            val output = Bitmap.createBitmap(newW, newH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            val brightness = -4f + Random.nextFloat() * 8f
            val contrast = 0.98f + Random.nextFloat() * 0.04f
            val cm = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, brightness,
                    0f, contrast, 0f, 0f, brightness,
                    0f, 0f, contrast, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(cropped, 0f, 0f, paint)

            val fileName = "TT_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TikTokReady")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(itemUri)?.use { out ->
                output.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }

            original.recycle()
            cropped.recycle()
            output.recycle()
            true
        } catch (e: Exception) {
            false
        }
    }
}