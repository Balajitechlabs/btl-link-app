package com.balajitechlabs.btllink.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.balajitechlabs.btllink.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.util.EnumMap
import kotlin.math.max

object QrCodeGenerator {

    fun generateQrBitmap(
        content: String,
        size: Int = 600,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
        logo: Bitmap? = null,
    ): Bitmap {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
            put(EncodeHintType.MARGIN, 2)
        }

        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val moduleCount = bitMatrix.width
        val moduleSize = size.toFloat() / moduleCount

        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foregroundColor
            style = Paint.Style.FILL
        }
        val rect = RectF()
        for (y in 0 until moduleCount) {
            for (x in 0 until moduleCount) {
                if (bitMatrix.get(x, y)) {
                    val left = x * moduleSize
                    val top = y * moduleSize
                    rect.set(left, top, left + moduleSize, top + moduleSize)
                    canvas.drawRect(rect, paint)
                }
            }
        }

        if (logo != null) {
            val logoSize = size * 0.20f
            val logoMargin = (size - logoSize) / 2f
            val badgeRect = RectF(logoMargin, logoMargin, logoMargin + logoSize, logoMargin + logoSize)
            val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = backgroundColor
                style = Paint.Style.FILL
            }
            val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = "#26000000".toColorInt()
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawOval(badgeRect, badgeBgPaint)
            canvas.drawOval(badgeRect, badgeStrokePaint)

            val innerPadding = logoSize * 0.14f
            val innerRect = RectF(
                badgeRect.left + innerPadding,
                badgeRect.top + innerPadding,
                badgeRect.right - innerPadding,
                badgeRect.bottom - innerPadding,
            )
            canvas.drawBitmap(logo, null, innerRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return bitmap
    }

    fun getAppLogoBitmap(context: Context): Bitmap? = try {
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return null
        val bitmap = createBitmap(max(1, drawable.intrinsicWidth), max(1, drawable.intrinsicHeight))
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    } catch (_: Exception) {
        null
    }

    fun getShareableQrUri(context: Context, bitmap: Bitmap): Uri? = try {
        val cachePath = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(cachePath, "qr_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }

    fun saveQrImage(context: Context, bitmap: Bitmap): Boolean = try {
        val fileName = "BTL_QR_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BTL-link")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "BTL-link").apply { mkdirs() }
            FileOutputStream(File(dir, fileName)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            true
        }
    } catch (_: Exception) {
        false
    }
}
