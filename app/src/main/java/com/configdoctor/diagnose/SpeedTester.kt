package com.configdoctor.diagnose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

data class SpeedResult(
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val latencyMs: Long?,
    val jitterMs: Long?,
    val error: String? = null
)

object SpeedTester {
    private const val BASE_URL = "https://speed.cloudflare.com"
    private const val ESTIMATED_SERVER_TIME_MS = 10L // از کد Cloudflare [citation:4]

    suspend fun testSpeed(onProgress: (Float, String) -> Unit = { _, _ -> }): SpeedResult =
        withContext(Dispatchers.IO) {
            var downloadMbps: Float? = null
            var uploadMbps: Float? = null
            var latencyMs: Long? = null
            var jitterMs: Long? = null
            var error: String? = null

            try {
                // ─── ۱. تست تأخیر (Latency) — ۱۰٪ ───
                onProgress(0.05f, "تست تأخیر...")
                val latencyPoints = mutableListOf<Long>()
                repeat(5) {
                    val start = System.currentTimeMillis()
                    val conn = URL("$BASE_URL/__down?bytes=0").openConnection() as HttpURLConnection
                    conn.connectTimeout = 10000
                    conn.readTimeout = 10000
                    conn.requestMethod = "GET"
                    if (conn.responseCode in 200..399) {
                        // 🔴 کم کردن زمان پردازش سرور (مثل Cloudflare)
                        val serverTime = conn.getHeaderField("Server-Timing")
                            ?.let { parseServerTiming(it) } ?: ESTIMATED_SERVER_TIME_MS
                        val rtt = System.currentTimeMillis() - start - serverTime
                        latencyPoints.add(rtt.coerceAtLeast(1))
                    }
                    conn.disconnect()
                }
                latencyMs = latencyPoints.sorted().getOrNull(latencyPoints.size / 2)
                jitterMs = if (latencyPoints.size >= 2) {
                    latencyPoints.zipWithNext { a, b -> kotlin.math.abs(a - b) }.average().toLong()
                } else null

                // ─── ۲. تست دانلود (Ramp-up) — ۱۰٪ تا ۶۰٪ ───
                onProgress(0.1f, "تست دانلود...")
                val downloadSizes = listOf(1_000_000, 5_000_000, 10_000_000) // Ramp-up
                val downloadPoints = mutableListOf<Pair<Long, Long>>() // (bytes, timeMs)

                for ((idx, size) in downloadSizes.withIndex()) {
                    val conn = URL("$BASE_URL/__down?bytes=$size").openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000
                    conn.readTimeout = 30000
                    conn.requestMethod = "GET"
                    conn.setRequestProperty("Accept-Encoding", "identity") // جلوگیری از gzip [citation:9]
                    conn.setRequestProperty("Cache-Control", "no-cache")

                    if (conn.responseCode == 200) {
                        val start = System.currentTimeMillis()
                        val input = BufferedInputStream(conn.inputStream)
                        val buffer = ByteArray(8192)
                        var totalBytes = 0L
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            totalBytes += bytesRead
                            val progress = 0.1f + (idx.toFloat() / downloadSizes.size) * 0.5f
                            onProgress(progress.coerceIn(0.1f, 0.6f), "دانلود ${size / 1_000_000}MB...")
                        }
                        input.close()
                        val timeMs = System.currentTimeMillis() - start
                        conn.disconnect()

                        if (timeMs > 10) { // min-duration filter [citation:4]
                            downloadPoints.add(totalBytes to timeMs)
                        }
                    } else {
                        conn.disconnect()
                    }
                }

                // محاسبه p90 (مثل Cloudflare) [citation:4]
                if (downloadPoints.isNotEmpty()) {
                    val bpsPoints = downloadPoints.map { (bytes, time) ->
                        (bytes * 8f / 1_000_000f) / (time / 1000f)
                    }.sorted()
                    val p90Index = (bpsPoints.size * 0.9).toInt().coerceIn(0, bpsPoints.size - 1)
                    downloadMbps = bpsPoints[p90Index]
                }

                // ─── ۳. تست آپلود — ۶۰٪ تا ۹۵٪ ───
                onProgress(0.6f, "تست آپلود...")
                val uploadSize = 2_000_000
                val ulConn = URL("$BASE_URL/__up").openConnection() as HttpURLConnection
                ulConn.requestMethod = "POST"
                ulConn.doOutput = true
                ulConn.connectTimeout = 15000
                ulConn.readTimeout = 30000
                ulConn.setFixedLengthStreamingMode(uploadSize)
                ulConn.setRequestProperty("Content-Type", "application/octet-stream")
                ulConn.setRequestProperty("Accept-Encoding", "identity")

                val uploadStart = System.currentTimeMillis()
                val output: OutputStream = ulConn.outputStream
                val buffer = ByteArray(8192)
                var sent = 0
                while (sent < uploadSize) {
                    val chunkSize = minOf(buffer.size, uploadSize - sent)
                    Random.nextBytes(buffer)
                    output.write(buffer, 0, chunkSize)
                    sent += chunkSize
                    val progress = 0.6f + (sent.toFloat() / uploadSize) * 0.35f
                    onProgress(progress.coerceIn(0.6f, 0.95f), "آپلود...")
                }
                output.flush()
                output.close()

                if (ulConn.responseCode in 200..299) {
                    val timeMs = System.currentTimeMillis() - uploadStart
                    if (timeMs > 10) {
                        uploadMbps = (uploadSize * 8f / 1_000_000f) / (timeMs / 1000f)
                    }
                }
                ulConn.disconnect()

                onProgress(1.0f, "تمام شد")
            } catch (e: Exception) {
                error = e.message
                onProgress(1.0f, "خطا")
            }

            return@withContext SpeedResult(downloadMbps, uploadMbps, latencyMs, jitterMs, error)
        }

    private fun parseServerTiming(header: String): Long {
        // نمونە: "cfRequestDuration;dur=12"
        val match = Regex("cfRequestDuration;dur=(\\d+)").find(header)
        return match?.groupValues?.get(1)?.toLongOrNull() ?: ESTIMATED_SERVER_TIME_MS
    }
}