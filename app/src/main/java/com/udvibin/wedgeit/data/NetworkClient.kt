package com.udvibin.wedgeit.data

import android.os.SystemClock
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory
import com.udvibin.wedgeit.diagnostics.DiagnosticLevel
import com.udvibin.wedgeit.diagnostics.DiagnosticsRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class HttpTextResult(
    val ok: Boolean,
    val statusCode: Int,
    val body: String,
    val latencyMs: Long,
    val error: String? = null
)

class NetworkClient(private val diagnostics: DiagnosticsRecorder) {

    suspend fun getText(
        tag: String,
        urlString: String,
        extraHeaders: Map<String, String> = emptyMap(),
        maxBytes: Int = 750_000
    ): HttpTextResult = withContext(Dispatchers.IO) {
        val start = SystemClock.elapsedRealtime()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android; WedgeIt/1.0)")
                setRequestProperty("Accept", "application/json, application/xml, text/xml, text/html, */*")
                extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { readCappedString(it, maxBytes) }.orEmpty()
            val latency = SystemClock.elapsedRealtime() - start
            val ok = code in 200..299
            diagnostics.record(
                category = DiagnosticCategory.NETWORK,
                event = if (ok) "http_ok_$tag" else "http_err_$tag",
                detail = "code=$code latency=${latency}ms bytes=${body.length}",
                level = if (ok) DiagnosticLevel.INFO else DiagnosticLevel.WARN
            )
            HttpTextResult(ok = ok, statusCode = code, body = body, latencyMs = latency, error = if (ok) null else "HTTP $code")
        } catch (t: Throwable) {
            val latency = SystemClock.elapsedRealtime() - start
            val msg = "${t.javaClass.simpleName}: ${t.message.orEmpty()}"
            diagnostics.record(
                category = DiagnosticCategory.NETWORK,
                event = "http_fail_$tag",
                detail = "latency=${latency}ms $msg",
                level = DiagnosticLevel.WARN
            )
            HttpTextResult(ok = false, statusCode = -1, body = "", latencyMs = latency, error = msg)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun getBytes(
        tag: String,
        urlString: String,
        maxBytes: Int = 600_000
    ): ByteArray? = withContext(Dispatchers.IO) {
        val start = SystemClock.elapsedRealtime()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "WedgeIt/1.0 (Android)")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                diagnostics.record(
                    category = DiagnosticCategory.NETWORK,
                    event = "img_err_$tag",
                    detail = "code=$code",
                    level = DiagnosticLevel.WARN
                )
                return@withContext null
            }
            val out = ByteArrayOutputStream()
            BufferedInputStream(conn.inputStream).use { input ->
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) break
                    out.write(buf, 0, read)
                }
            }
            val bytes = out.toByteArray()
            val latency = SystemClock.elapsedRealtime() - start
            diagnostics.record(
                category = DiagnosticCategory.NETWORK,
                event = "img_ok_$tag",
                detail = "bytes=${bytes.size} latency=${latency}ms"
            )
            bytes
        } catch (t: Throwable) {
            diagnostics.record(
                category = DiagnosticCategory.NETWORK,
                event = "img_fail_$tag",
                detail = "${t.javaClass.simpleName}: ${t.message.orEmpty()}",
                level = DiagnosticLevel.WARN
            )
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun readCappedString(input: java.io.InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        BufferedInputStream(input).use { buf ->
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
                val n = buf.read(chunk)
                if (n <= 0) break
                val allowed = minOf(n, maxBytes - total)
                if (allowed <= 0) break
                out.write(chunk, 0, allowed)
                total += allowed
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
