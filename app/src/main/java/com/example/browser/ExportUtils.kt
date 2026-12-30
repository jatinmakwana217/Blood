package com.example.browser

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ExportUtils {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share via").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareExportFile(
        context: Context,
        title: String,
        extension: String,
        mimeType: String,
        content: String,
    ): Boolean {
        return runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = sanitizeFileName(title)
            val file = File(exportsDir, "${safeName}.$extension")
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Export $title").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun captureAndShareScreenshot(context: Context, webView: WebView, title: String): Boolean {
        val width = webView.width
        val height = webView.height
        if (width <= 0 || height <= 0) return false
        return runCatching {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            webView.draw(canvas)
            shareBitmap(context, bitmap, title, "shot")
        }.getOrDefault(false)
    }

    fun captureAndShareFullPageScreenshot(context: Context, webView: WebView, title: String): Boolean {
        val width = webView.width
        val viewportHeight = webView.height
        if (width <= 0 || viewportHeight <= 0) return false
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val rawFullHeight = (webView.contentHeight * density).toInt()
        val targetHeight = if (rawFullHeight > viewportHeight) {
            rawFullHeight.coerceAtMost(8000)
        } else {
            viewportHeight
        }
        return runCatching {
            val bitmap = Bitmap.createBitmap(width, targetHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val prevScrollY = webView.scrollY
            webView.scrollTo(0, 0)
            webView.draw(canvas)
            webView.scrollTo(0, prevScrollY)
            shareBitmap(context, bitmap, title, "full_shot")
        }.getOrElse {
            captureAndShareScreenshot(context, webView, title)
        }
    }

    private fun shareBitmap(context: Context, bitmap: Bitmap, title: String, suffix: String): Boolean {
        return try {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = sanitizeFileName(title)
            val file = File(exportsDir, "${safeName}_$suffix.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_SUBJECT, "$title Screenshot")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share screenshot").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } finally {
            bitmap.recycle()
        }
    }

    fun exportToPdf(context: Context, webView: WebView, title: String): Boolean {
        return runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = "BloodBrowser_${sanitizeFileName(title)}"
            val adapter = webView.createPrintDocumentAdapter(jobName)
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            printManager.print(jobName, adapter, attributes)
            true
        }.getOrDefault(false)
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
        return cleaned.ifEmpty { "blood_page" }
    }
}
