package com.cbastianortizz.iventorybox.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object QrLabelGenerator {

    private const val LABEL_WIDTH = 840
    private const val LABEL_HEIGHT = 1060
    private const val QR_SIZE = 540

    suspend fun generateLabelBitmap(
        title: String,
        subtitle: String,
        qrCode: String
    ): Bitmap = withContext(Dispatchers.Default) {
        val bitmap = Bitmap.createBitmap(LABEL_WIDTH, LABEL_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        // Outer border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(
            RectF(16f, 16f, LABEL_WIDTH - 16f, LABEL_HEIGHT - 16f),
            32f,
            32f,
            borderPaint
        )

        // Top teal accent bar
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0D9488.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(48f, 44f, LABEL_WIDTH - 48f, 58f),
            8f,
            8f,
            accentPaint
        )

        // Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val contentWidth = LABEL_WIDTH - 96
        val titleLayout = StaticLayout.Builder
            .obtain(title.ifBlank { "IventoryBOX" }, 0, title.ifBlank { "IventoryBOX" }.length, titlePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()

        canvas.save()
        canvas.translate(48f, 86f)
        titleLayout.draw(canvas)
        canvas.restore()

        // Subtitle
        val subtitleY = 86f + titleLayout.height + 16f
        val subText = subtitle.ifBlank { "Etiqueta de inventario" }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF475569.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val subLayout = StaticLayout.Builder
            .obtain(subText, 0, subText.length, subtitlePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()

        canvas.save()
        canvas.translate(48f, subtitleY)
        subLayout.draw(canvas)
        canvas.restore()

        // Crisp QR Code
        val qrBitmap = createQrBitmap(qrCode, QR_SIZE)
        val qrLeft = (LABEL_WIDTH - QR_SIZE) / 2f
        val qrTop = (subtitleY + subLayout.height + 36f).coerceAtLeast(280f)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
        qrBitmap.recycle()

        // Raw QR text
        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF334155.toInt()
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
        val displayCode = if (qrCode.length > 44) qrCode.take(41) + "..." else qrCode
        canvas.drawText(
            displayCode,
            LABEL_WIDTH / 2f,
            qrTop + QR_SIZE + 36f,
            codePaint
        )

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F766E.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "IventoryBOX · 100% Offline",
            LABEL_WIDTH / 2f,
            LABEL_HEIGHT - 48f,
            footerPaint
        )

        bitmap
    }

    private fun createQrBitmap(content: String, size: Int): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        val darkColor = 0xFF0F172A.toInt()
        for (y in 0 until size) {
            val offset = y * size
            for (x in 0 until size) {
                pixels[offset + x] = if (bitMatrix[x, y]) darkColor else Color.WHITE
            }
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    suspend fun saveLabelToGallery(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = fileNamePrefix
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(40)
                .ifBlank { "etiqueta_qr" }
            val displayName = "${safeName}_${System.currentTimeMillis()}.png"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/IventoryBOX"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun shareLabel(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String
    ) = withContext(Dispatchers.IO) {
        val labelsDir = File(context.cacheDir, "labels").apply { mkdirs() }
        val safeName = fileNamePrefix
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
            .ifBlank { "etiqueta_qr" }
        val outFile = File(labelsDir, "${safeName}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )

        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Etiqueta QR · $fileNamePrefix")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir o imprimir etiqueta QR"))
        }
    }
}
