package com.example.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.model.FileKind
import com.example.model.OpenedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

object FileInspector {
    private const val MAX_TEXT_BYTES = 256 * 1024 // 256 KB preview limit for responsive UI
    private const val HEX_PREVIEW_BYTES = 256

    private val videoExtensions = setOf("mp4", "webm", "mkv", "mov", "3gp", "avi", "m4v", "ts", "m3u8")
    private val audioExtensions = setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus", "amr")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif")
    private val apkExtensions = setOf("apk", "xapk", "apks")
    private val archiveExtensions = setOf("zip", "jar", "aar", "tar", "gz", "tgz", "7z", "rar")
    private val htmlExtensions = setOf("html", "htm", "xhtml")
    private val markdownExtensions = setOf("md", "markdown", "mdx")
    private val jsonExtensions = setOf("json", "jsonl", "geojson")
    private val textExtensions = setOf(
        "txt", "log", "csv", "tsv", "xml", "svg", "css", "js", "mjs", "ts", "tsx", "jsx",
        "kt", "kts", "java", "py", "rs", "go", "c", "cpp", "h", "sh", "bash", "yaml", "yml",
        "toml", "ini", "cfg", "conf", "gradle", "properties", "sql", "blood", "env",
    )

    suspend fun inspectUri(context: Context, uri: Uri): OpenedFile = withContext(Dispatchers.IO) {
        val isRemote = uri.scheme.equals("http", true) || uri.scheme.equals("https", true)
        var displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Untitled" } ?: "Untitled"
        var sizeBytes = -1L

        if (!isRemote) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
            }
        }

        val resolverMime = if (!isRemote) {
            runCatching { context.contentResolver.getType(uri) }.getOrNull()
        } else {
            null
        }
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mimeType = resolverMime?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"

        val kind = classifyKind(mimeType, ext)
        var textContent: String? = null
        var hexPreview: String? = null
        var errorMessage: String? = null
        var integrity = com.example.model.FileIntegrityInfo()
        var apkMetadata: com.example.model.ApkMetadata? = null
        var archiveEntries: List<com.example.model.ArchiveEntryInfo> = emptyList()
        var totalArchiveEntries = 0

        if (!isRemote) {
            // Compute real magic-byte signature & MD5/SHA-1/SHA-256 hashes for any local file
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    integrity = FileIntegrityAndApkInspector.computeIntegrity(stream, ext)
                }
            }

            if (kind == FileKind.APK || kind == FileKind.ARCHIVE) {
                val temp = FileIntegrityAndApkInspector.copyToTempFile(context, uri, ext)
                if (temp != null) {
                    try {
                        val scan = FileIntegrityAndApkInspector.scanZipArchive(temp)
                        archiveEntries = scan.entries
                        totalArchiveEntries = scan.totalCount
                        if (kind == FileKind.APK) {
                            apkMetadata = FileIntegrityAndApkInspector.parseApkMetadata(context, temp, scan)
                        }
                    } finally {
                        temp.delete()
                    }
                }
            }
        }

        if (!isRemote && (kind == FileKind.TEXT || kind == FileKind.HTML || kind == FileKind.JSON || kind == FileKind.MARKDOWN || kind == FileKind.BINARY)) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    if (kind == FileKind.BINARY) {
                        val buffer = ByteArray(HEX_PREVIEW_BYTES)
                        val read = stream.read(buffer)
                        if (read > 0) {
                            val slice = buffer.copyOf(read)
                            if (looksLikeUtf8Text(slice)) {
                                textContent = readBoundedText(slice, stream)
                            } else {
                                hexPreview = formatHexDump(slice)
                            }
                        }
                    } else {
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (total < MAX_TEXT_BYTES) {
                            val read = stream.read(buf, 0, minOf(buf.size, MAX_TEXT_BYTES - total))
                            if (read <= 0) break
                            out.write(buf, 0, read)
                            total += read
                        }
                        val suffix = if (total >= MAX_TEXT_BYTES && stream.read() != -1) {
                            "\n\n/* … preview capped at 256 KB … */"
                        } else {
                            ""
                        }
                        textContent = out.toString(Charsets.UTF_8.name()) + suffix
                    }
                } ?: run {
                    errorMessage = "Could not open file stream."
                }
            }.onFailure { err ->
                errorMessage = err.message ?: "Unable to read file contents."
            }
        }

        val resolvedKind = if (kind == FileKind.BINARY && textContent != null) FileKind.TEXT else kind

        OpenedFile(
            uriString = uri.toString(),
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            kind = resolvedKind,
            isRemote = isRemote,
            textContent = textContent,
            hexPreview = hexPreview,
            errorMessage = errorMessage,
            isLoading = false,
            integrity = integrity,
            apkMetadata = apkMetadata,
            archiveEntries = archiveEntries,
            totalArchiveEntries = totalArchiveEntries,
        )
    }

    fun classifyKind(mimeType: String, extension: String): FileKind {
        val m = mimeType.lowercase(Locale.ROOT)
        val ext = extension.lowercase(Locale.ROOT)
        return when {
            ext in apkExtensions || m == "application/vnd.android.package-archive" -> FileKind.APK
            ext in archiveExtensions || m == "application/zip" || m == "application/java-archive" ||
                m == "application/x-7z-compressed" || m == "application/x-rar-compressed" ||
                m == "application/gzip" -> FileKind.ARCHIVE
            m.startsWith("video/") || ext in videoExtensions -> FileKind.VIDEO
            m.startsWith("image/") && ext != "svg" && m != "image/svg+xml" || ext in imageExtensions -> FileKind.IMAGE
            m.startsWith("audio/") || ext in audioExtensions -> FileKind.AUDIO
            m == "application/pdf" || ext == "pdf" -> FileKind.PDF
            m == "text/html" || ext in htmlExtensions -> FileKind.HTML
            m == "application/json" || m.endsWith("+json") || ext in jsonExtensions -> FileKind.JSON
            m == "text/markdown" || ext in markdownExtensions -> FileKind.MARKDOWN
            m.startsWith("text/") || ext in textExtensions || m.endsWith("+xml") -> FileKind.TEXT
            else -> FileKind.BINARY
        }
    }

    fun isDirectMediaOrPdfUrl(url: String): Boolean {
        val path = runCatching { Uri.parse(url).path.orEmpty() }.getOrDefault(url)
        val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in videoExtensions || ext in audioExtensions || ext in imageExtensions || ext == "pdf"
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 0) return "Unknown size"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
            else -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
        }
    }

    fun openExternally(context: Context, file: OpenedFile): Boolean {
        return runCatching {
            val uri = Uri.parse(file.uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, file.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with"))
            true
        }.getOrDefault(false)
    }

    fun shareFile(context: Context, file: OpenedFile): Boolean {
        return runCatching {
            val uri = Uri.parse(file.uriString)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = file.mimeType
                putExtra(Intent.EXTRA_SUBJECT, file.displayName)
                if (file.isRemote) {
                    putExtra(Intent.EXTRA_TEXT, file.uriString)
                } else {
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${file.displayName}"))
            true
        }.getOrDefault(false)
    }

    private fun looksLikeUtf8Text(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        var controlCount = 0
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            if (v == 0) return false
            if (v < 0x20 && v != 9 && v != 10 && v != 13) controlCount++
        }
        return controlCount * 10 < bytes.size
    }

    private fun readBoundedText(firstChunk: ByteArray, stream: java.io.InputStream): String {
        val out = ByteArrayOutputStream()
        out.write(firstChunk)
        val buf = ByteArray(8192)
        var total = firstChunk.size
        while (total < MAX_TEXT_BYTES) {
            val read = stream.read(buf, 0, minOf(buf.size, MAX_TEXT_BYTES - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun formatHexDump(bytes: ByteArray): String {
        val sb = StringBuilder()
        var offset = 0
        while (offset < bytes.size) {
            val lineEnd = minOf(offset + 8, bytes.size)
            sb.append(String.format(Locale.US, "%04X  ", offset))
            for (i in offset until lineEnd) {
                sb.append(String.format(Locale.US, "%02X ", bytes[i].toInt() and 0xFF))
            }
            repeat(8 - (lineEnd - offset)) { sb.append("   ") }
            sb.append(" ")
            for (i in offset until lineEnd) {
                val c = bytes[i].toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            sb.append('\n')
            offset += 8
        }
        return sb.toString().trimEnd()
    }
}
