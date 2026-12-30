package com.example.browser

import com.example.model.ApiRequestState
import com.example.model.ApiResponseState
import com.example.model.KeyValueInfo
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object ApiWorkbenchEngine {

    val supportedMethods: List<String> = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD")

    private const val MAX_RESPONSE_BYTES = 250 * 1024
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000

    fun parseHeaders(rawText: String): List<Pair<String, String>> {
        if (rawText.isBlank()) return emptyList()
        return rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains(':') }
            .mapNotNull { line ->
                val idx = line.indexOf(':')
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (key.isEmpty()) null else key to value
            }
            .toList()
    }

    fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun executeRequest(
        req: ApiRequestState,
        userAgent: String? = null,
        cookieHeader: String? = null,
    ): ApiResponseState {
        val targetUrl = normalizeUrl(req.url)
        if (targetUrl.isEmpty()) {
            return ApiResponseState(error = "Enter a valid HTTP or HTTPS URL.")
        }
        val method = req.method.uppercase().takeIf { it in supportedMethods } ?: "GET"
        val startMs = System.currentTimeMillis()
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(targetUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = method
                if (!userAgent.isNullOrBlank()) {
                    setRequestProperty("User-Agent", userAgent)
                }
            }
            val parsedHeaders = parseHeaders(req.headersText)
            var hasCookieHeader = false
            parsedHeaders.forEach { (k, v) ->
                if (k.equals("Cookie", ignoreCase = true)) hasCookieHeader = true
                // Skip Content-Type on GET/HEAD without a body to avoid picky servers rejecting requests.
                if (k.equals("Content-Type", ignoreCase = true) && (method == "GET" || method == "HEAD") && req.body.isBlank()) {
                    return@forEach
                }
                conn.setRequestProperty(k, v)
            }
            if (req.includeBrowserCookies && !hasCookieHeader && !cookieHeader.isNullOrBlank()) {
                conn.setRequestProperty("Cookie", cookieHeader)
            }
            val canSendBody = method == "POST" || method == "PUT" || method == "PATCH" || (method == "DELETE" && req.body.isNotBlank())
            if (canSendBody && req.body.isNotEmpty()) {
                conn.doOutput = true
                val bytes = req.body.toByteArray(Charsets.UTF_8)
                conn.outputStream.use { os -> os.write(bytes) }
            }

            val status = conn.responseCode
            val message = conn.responseMessage.orEmpty()
            val contentType = conn.contentType.orEmpty()
            val headerList = buildList {
                conn.headerFields?.forEach { (key, values) ->
                    if (key != null && !values.isNullOrEmpty()) {
                        add(KeyValueInfo(key, values.joinToString(", ")))
                    }
                }
            }.sortedBy { it.key.lowercase() }

            if (method == "HEAD") {
                val duration = System.currentTimeMillis() - startMs
                return ApiResponseState(
                    statusCode = status,
                    statusMessage = message,
                    durationMs = duration,
                    contentType = contentType,
                    byteSize = 0,
                    headers = headerList,
                    body = "(HEAD request — headers only)",
                )
            }

            val stream = if (status in 200..399) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val buffer = ByteArray(8192)
            val out = ByteArrayOutputStream()
            var totalRead = 0
            var truncated = false
            if (stream != null) {
                stream.use { input ->
                    while (true) {
                        val remaining = MAX_RESPONSE_BYTES - totalRead
                        if (remaining <= 0) {
                            truncated = input.read() != -1
                            break
                        }
                        val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        totalRead += read
                    }
                }
            }
            val rawBody = out.toString(Charsets.UTF_8.name())
            val isJson = contentType.contains("json", ignoreCase = true) ||
                rawBody.trimStart().startsWith("{") ||
                rawBody.trimStart().startsWith("[")
            val formattedBody = if (isJson && !truncated) {
                PageDbEditorJs.prettyPrintJsonIfValid(rawBody)
            } else {
                rawBody
            }
            val duration = System.currentTimeMillis() - startMs
            ApiResponseState(
                statusCode = status,
                statusMessage = message,
                durationMs = duration,
                contentType = contentType,
                byteSize = totalRead,
                headers = headerList,
                body = formattedBody,
                truncated = truncated,
            )
        } catch (t: Throwable) {
            ApiResponseState(
                durationMs = System.currentTimeMillis() - startMs,
                error = t.message ?: t.javaClass.simpleName,
            )
        } finally {
            conn?.disconnect()
        }
    }
}
