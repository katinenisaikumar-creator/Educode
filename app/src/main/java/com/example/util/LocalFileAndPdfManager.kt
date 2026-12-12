package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LocalFileAndPdfManager {

    private val pdfRenderMutex = Mutex()

    private fun vaultDir(context: Context): File {
        val dir = File(context.filesDir, "app_vault")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun copyUriToInternalVault(
        context: Context,
        uri: Uri,
        prefix: String,
        extension: String
    ): Pair<String, Long> = withContext(Dispatchers.IO) {
        val fileName = "${prefix}_${System.currentTimeMillis()}.$extension"
        val destFile = File(vaultDir(context), fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        destFile.absolutePath to destFile.length()
    }

    fun getPdfPageCount(filePath: String): Int {
        val file = File(filePath)
        if (!file.exists()) return 1
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { renderer ->
                    renderer.pageCount.coerceAtLeast(1)
                }
            }
        }.getOrDefault(1)
    }

    suspend fun renderPdfPageBitmap(
        filePath: String,
        pageIndex: Int,
        targetWidthPx: Int = 1080
    ): Bitmap? = withContext(Dispatchers.IO) {
        pdfRenderMutex.withLock {
            val file = File(filePath)
            if (!file.exists()) return@withLock null
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        if (renderer.pageCount == 0) return@runCatching null
                        val safeIdx = pageIndex.coerceIn(0, renderer.pageCount - 1)
                        renderer.openPage(safeIdx).use { page ->
                            val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                            val w = targetWidthPx.coerceAtLeast(240)
                            val h = (w * aspect).toInt().coerceAtLeast(240)
                            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        }
                    }
                }
            }.getOrNull()
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "%.1f MB".format(bytes / (1024f * 1024f))
        }
    }

    fun createSamplePdf(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        pagesContent: List<Pair<String, List<String>>>,
        accentHex: Int = 0xFF2563EB.toInt()
    ): Triple<String, Int, String> {
        val file = File(vaultDir(context), fileName)
        if (!file.exists()) {
            val doc = PdfDocument()
            val pageW = 595
            val pageH = 842

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentHex
                style = Paint.Style.FILL
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFDBEAFE.toInt()
                textSize = 12f
            }
            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF334155.toInt()
                textSize = 13f
            }
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF1F5F9.toInt()
                style = Paint.Style.FILL
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF64748B.toInt()
                textSize = 11f
            }

            pagesContent.forEachIndexed { idx, (pageHeading, lines) ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                // Top banner
                canvas.drawRect(0f, 0f, pageW.toFloat(), 96f, headerPaint)
                canvas.drawText(title, 36f, 44f, titlePaint)
                canvas.drawText(subtitle, 36f, 68f, subPaint)

                // Content card
                canvas.drawRoundRect(32f, 124f, pageW - 32f, pageH - 72f, 14f, 14f, boxPaint)
                canvas.drawText(pageHeading, 52f, 162f, headingPaint)

                var y = 202f
                lines.forEach { line ->
                    val wrapped = wrapText(line, 66)
                    wrapped.forEach { wLine ->
                        if (y < pageH - 96f) {
                            canvas.drawText(wLine, 52f, y, bodyPaint)
                            y += 22f
                        }
                    }
                    y += 10f
                }

                canvas.drawText("STUDENT Offline Cache • Page ${idx + 1} of ${pagesContent.size}", 36f, pageH - 32f, footerPaint)
                doc.finishPage(page)
            }

            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
        }
        return Triple(file.absolutePath, pagesContent.size, formatFileSize(file.length()))
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = mutableListOf<String>()
        var current = StringBuilder()
        text.split(" ").forEach { word ->
            if (current.length + word.length + 1 > maxChars) {
                result.add(current.toString())
                current = StringBuilder(word)
            } else {
                if (current.isNotEmpty()) current.append(" ")
                current.append(word)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    fun shareFile(context: Context, filePath: String, mimeType: String, title: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $title"))
    }

    fun exportFileToUri(context: Context, sourcePath: String, destUri: Uri): Boolean {
        val src = File(sourcePath)
        if (!src.exists()) return false
        return runCatching {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out) }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun readBase64IfSmall(filePath: String, maxRawBytes: Int = 480_000): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(filePath)
                if (!file.exists() || file.length() > maxRawBytes) return@withContext null
                val bytes = file.readBytes()
                android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            }.getOrNull()
        }

    suspend fun writeBase64ToVault(
        context: Context,
        base64: String,
        fixedFileName: String
    ): String = withContext(Dispatchers.IO) {
        val destFile = File(vaultDir(context), fixedFileName)
        if (!destFile.exists()) {
            val bytes = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
            destFile.writeBytes(bytes)
        }
        destFile.absolutePath
    }
}
