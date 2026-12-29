package com.cbastianortizz.iventorybox.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

object PhotoProcessor {

    private const val TARGET_SIZE = 800
    private const val INNER_MARGIN = 40
    private const val NEUTRAL_BG_COLOR = 0xFFF1F5F9.toInt()

    fun createTempCameraUri(context: Context): Uri {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(cameraDir, "capture_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun processAndSaveItemPhoto(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val decoded = decodeSampledBitmap(context, sourceUri, TARGET_SIZE)
                    ?: return@withContext null
                val rotated = applyExifOrientation(context, sourceUri, decoded)
                if (rotated !== decoded) decoded.recycle()

                val side = min(rotated.width, rotated.height)
                val cropLeft = (rotated.width - side) / 2
                val cropTop = (rotated.height - side) / 2
                val square = Bitmap.createBitmap(rotated, cropLeft, cropTop, side, side)
                if (square !== rotated) rotated.recycle()

                val innerSize = TARGET_SIZE - (INNER_MARGIN * 2)
                val scaledInner = Bitmap.createScaledBitmap(square, innerSize, innerSize, true)
                if (scaledInner !== square) square.recycle()

                val roundedInner = roundBitmapCorners(scaledInner, 36f)
                scaledInner.recycle()

                val finalBitmap = Bitmap.createBitmap(
                    TARGET_SIZE,
                    TARGET_SIZE,
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(finalBitmap)
                canvas.drawColor(NEUTRAL_BG_COLOR)
                canvas.drawBitmap(
                    roundedInner,
                    INNER_MARGIN.toFloat(),
                    INNER_MARGIN.toFloat(),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
                roundedInner.recycle()

                val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
                val outFile = File(photosDir, "item_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                }
                finalBitmap.recycle()

                outFile.absolutePath
            }.getOrNull()
        }

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqSize: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (rawW / (sampleSize * 2) >= reqSize && rawH / (sampleSize * 2) >= reqSize) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun roundBitmapCorners(source: Bitmap, radius: Float): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, source.width, source.height)
        val rectF = RectF(rect)

        canvas.drawARGB(0, 0, 0, 0)
        paint.color = Color.WHITE
        canvas.drawRoundRect(rectF, radius, radius, paint)

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, rect, rect, paint)
        return output
    }
}
