package com.example.files

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.model.ApkMetadata
import com.example.model.ArchiveEntryInfo
import com.example.model.FileIntegrityInfo
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream

object FileIntegrityAndApkInspector {

    private const val MAX_HASH_BYTES = 80L * 1024L * 1024L // 80 MB cap for snappy mobile checks
    private const val MAX_ARCHIVE_COPY_BYTES = 120L * 1024L * 1024L // 120 MB temp copy cap
    private const val MAX_ARCHIVE_ENTRIES = 350

    fun detectMagicSignature(header: ByteArray): String {
        if (header.size < 2) return "Unknown"
        fun u(i: Int) = header[i].toInt() and 0xFF
        val s4 = if (header.size >= 4) listOf(u(0), u(1), u(2), u(3)) else emptyList()
        return when {
            s4 == listOf(0x50, 0x4B, 0x03, 0x04) || s4 == listOf(0x50, 0x4B, 0x05, 0x06) -> "ZIP / APK / JAR Archive"
            s4 == listOf(0x25, 0x50, 0x44, 0x46) -> "PDF Document"
            s4 == listOf(0x89, 0x50, 0x4E, 0x47) -> "PNG Image"
            header.size >= 3 && u(0) == 0xFF && u(1) == 0xD8 && u(2) == 0xFF -> "JPEG Image"
            s4 == listOf(0x47, 0x49, 0x46, 0x38) -> "GIF Image"
            header.size >= 12 && u(0) == 0x52 && u(1) == 0x49 && u(2) == 0x46 && u(3) == 0x46 &&
                u(8) == 0x57 && u(9) == 0x45 && u(10) == 0x42 && u(11) == 0x50 -> "WEBP Image"
            header.size >= 8 && u(4) == 0x66 && u(5) == 0x74 && u(6) == 0x79 && u(7) == 0x70 -> "MP4 / MOV Media"
            header.size >= 3 && u(0) == 0x49 && u(1) == 0x44 && u(2) == 0x33 -> "MP3 Audio (ID3)"
            s4 == listOf(0x4F, 0x67, 0x67, 0x53) -> "OGG Media"
            s4 == listOf(0x7F, 0x45, 0x4C, 0x46) -> "ELF Native Executable"
            u(0) == 0x4D && u(1) == 0x5A -> "Windows PE / EXE (MZ)"
            s4 == listOf(0x64, 0x65, 0x78, 0x0A) -> "Android DEX Bytecode"
            header.size >= 2 && u(0) == 0x1F && u(1) == 0x8B -> "GZIP Archive"
            s4 == listOf(0x52, 0x61, 0x72, 0x21) -> "RAR Archive"
            header.size >= 6 && u(0) == 0x37 && u(1) == 0x7A && u(2) == 0xBC && u(3) == 0xAF -> "7-Zip Archive"
            s4 == listOf(0x53, 0x51, 0x4C, 0x69) -> "SQLite Database"
            else -> {
                val sample = header.take(64)
                val looksText = sample.all { b ->
                    val v = b.toInt() and 0xFF
                    v == 9 || v == 10 || v == 13 || v in 32..126
                }
                if (looksText) "UTF-8 / ASCII Text" else "Binary / Unknown"
            }
        }
    }

    fun checkSignatureMismatch(extension: String, detectedSignature: String): String {
        val ext = extension.lowercase(Locale.ROOT)
        if (detectedSignature.startsWith("Windows PE") && ext !in setOf("exe", "dll", "sys")) {
            return "Warning: file extension .$ext does not match Windows executable header (MZ)."
        }
        if (detectedSignature.startsWith("ELF") && ext !in setOf("so", "elf", "bin", "")) {
            return "Warning: file extension .$ext contains a native ELF executable."
        }
        if (ext in setOf("jpg", "jpeg", "png", "gif", "webp") &&
            (detectedSignature.contains("Archive") || detectedSignature.contains("Executable"))
        ) {
            return "Warning: image extension .$ext actually starts with $detectedSignature."
        }
        if (ext == "pdf" && !detectedSignature.startsWith("PDF")) {
            return "Warning: .pdf extension does not match detected signature ($detectedSignature)."
        }
        if (ext == "apk" && !detectedSignature.startsWith("ZIP")) {
            return "Warning: .apk file is missing a valid ZIP/APK archive header."
        }
        return ""
    }

    fun computeIntegrity(stream: InputStream, extension: String): FileIntegrityInfo {
        val md5 = MessageDigest.getInstance("MD5")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        var header: ByteArray? = null
        var total = 0L
        var truncated = false

        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            if (header == null) {
                header = buffer.copyOf(minOf(read, 64))
            }
            val remaining = MAX_HASH_BYTES - total
            if (read > remaining) {
                val slice = remaining.toInt()
                md5.update(buffer, 0, slice)
                sha1.update(buffer, 0, slice)
                sha256.update(buffer, 0, slice)
                total += slice
                truncated = true
                break
            }
            md5.update(buffer, 0, read)
            sha1.update(buffer, 0, read)
            sha256.update(buffer, 0, read)
            total += read
        }

        val sig = detectMagicSignature(header ?: ByteArray(0))
        val warning = checkSignatureMismatch(extension, sig)
        return FileIntegrityInfo(
            detectedSignature = sig,
            signatureWarning = warning,
            md5 = md5.digest().toHex(),
            sha1 = sha1.digest().toHex(),
            sha256 = sha256.digest().toHex(),
            hashTruncated = truncated,
        )
    }

    fun copyToTempFile(context: Context, uri: Uri, extension: String): File? {
        val suffix = if (extension.isNotBlank()) ".$extension" else ".bin"
        val temp = File.createTempFile("blood_inspect_", suffix, context.cacheDir)
        return runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { src ->
                FileOutputStream(temp).use { dst ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (total < MAX_ARCHIVE_COPY_BYTES) {
                        val read = src.read(buf)
                        if (read <= 0) break
                        dst.write(buf, 0, read)
                        total += read
                    }
                }
            }
            temp
        }.getOrElse {
            temp.delete()
            null
        }
    }

    data class ArchiveScanResult(
        val entries: List<ArchiveEntryInfo>,
        val totalCount: Int,
        val dexCount: Int,
        val nativeLibs: List<String>,
    )

    fun scanZipArchive(file: File): ArchiveScanResult {
        val entries = mutableListOf<ArchiveEntryInfo>()
        var total = 0
        var dexCount = 0
        val nativeLibs = mutableListOf<String>()

        runCatching {
            ZipInputStream(FileInputStream(file)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    total++
                    val name = entry.name
                    if (name.endsWith(".dex", ignoreCase = true)) dexCount++
                    if (name.startsWith("lib/") && name.endsWith(".so", ignoreCase = true) && nativeLibs.size < 40) {
                        nativeLibs.add(name.removePrefix("lib/"))
                    }
                    if (entries.size < MAX_ARCHIVE_ENTRIES) {
                        entries.add(
                            ArchiveEntryInfo(
                                path = name,
                                sizeBytes = entry.size.coerceAtLeast(0L),
                                isDirectory = entry.isDirectory,
                            ),
                        )
                    }
                    zip.closeEntry()
                }
            }
        }

        return ArchiveScanResult(
            entries = entries,
            totalCount = total,
            dexCount = dexCount,
            nativeLibs = nativeLibs,
        )
    }

    @Suppress("DEPRECATION")
    fun parseApkMetadata(context: Context, tempApkFile: File, archive: ArchiveScanResult): ApkMetadata? {
        return runCatching {
            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS
            val info: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(tempApkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageArchiveInfo(tempApkFile.absolutePath, flags)
            } ?: return null

            val appInfo = info.applicationInfo?.apply {
                sourceDir = tempApkFile.absolutePath
                publicSourceDir = tempApkFile.absolutePath
            }
            val label = runCatching { appInfo?.loadLabel(pm)?.toString().orEmpty() }.getOrDefault("")
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            ApkMetadata(
                packageName = info.packageName.orEmpty(),
                appLabel = label.ifBlank { info.packageName.orEmpty() },
                versionName = info.versionName.orEmpty(),
                versionCode = versionCode,
                minSdk = appInfo?.minSdkVersion ?: 0,
                targetSdk = appInfo?.targetSdkVersion ?: 0,
                permissions = info.requestedPermissions?.toList().orEmpty(),
                activitiesCount = info.activities?.size ?: 0,
                servicesCount = info.services?.size ?: 0,
                receiversCount = info.receivers?.size ?: 0,
                providersCount = info.providers?.size ?: 0,
                dexCount = archive.dexCount,
                nativeLibs = archive.nativeLibs,
            )
        }.getOrNull()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
