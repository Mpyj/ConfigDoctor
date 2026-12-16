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
    val pingMs: Long?,
    val error: String? = null
)

object SpeedTester {
    private const val DOWNLOAD_SIZE = 5_000_000 // 5MB
    private const val UPLOAD_SIZE = 2_000_000 // 2MB

    // 🔴 کالبک برای گزارش پیشرفت (0.0 تا 1.0)
    suspend fun testSpeed(onProgress: (Float, String) -> Unit = { _, _ -> }): SpeedResult =
        withContext(Dispatchers.IO) {
            var downloadMbps: Float? = null
            var uploadMbps: Float? = null
            var pingMs: Long? = null
            var error: String? = null

            try {
                // ─── ۱. تست پینگ (۵٪) ───
                onProgress(0.05f, "تست پینگ...")
                val pingStart = System.currentTimeMillis()
                val pingConn = URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection
                pingConn.connectTimeout = 5000
                pingConn.readTimeout = 5000
                pingConn.requestMethod = "GET"
                if (pingConn.responseCode in 200..399) {
                    pingMs = System.currentTimeMillis() - pingStart
                }
                pingConn.disconnect()

                // ─── ۲. تست دانلود (۵MB) — ۵٪ تا ۶۰٪ ───
                onProgress(0.1f, "تست دانلود...")
                val downloadUrl = URL("https://proof.ovh.net/files/5Mb.dat")
                val dlConn = downloadUrl.openConnection() as HttpURLConnection
                dlConn.connectTimeout = 10000
                dlConn.readTimeout = 30000
                dlConn.requestMethod = "GET"
                dlConn.setRequestProperty("Cache-Control", "no-cache")

                if (dlConn.responseCode == 200) {
                    val start = System.currentTimeMillis()
                    val input = BufferedInputStream(dlConn.inputStream)
                    val buffer = ByteArray(8192)
                    var totalBytes = 0L
                    var bytesRead: Int
                    val totalSize = dlConn.contentLengthLong.takeIf { it > 0 } ?: DOWNLOAD_SIZE.toLong()

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        totalBytes += bytesRead
                        val progress = 0.1f + (totalBytes.toFloat() / totalSize) * 0.5f
                        onProgress(progress.coerceIn(0.1f, 0.6f), "دانلود: ${"%.1f".format(totalBytes * 100f / totalSize)}%")
                    }
                    input.close()
                    val timeMs = System.currentTimeMillis() - start
                    dlConn.disconnect()

                    if (timeMs > 0) {
                        downloadMbps = (totalBytes * 8f / 1_000_000f) / (timeMs / 1000f)
                    }
                } else {
                    dlConn.disconnect()
                }

                // ─── ۳. تست آپلود (۲MB) — ۶۰٪ تا ۹۵٪ ───
                onProgress(0.6f, "تست آپلود...")
                val uploadUrl = URL("https://speed.cloudflare.com/__up")
                val ulConn = uploadUrl.openConnection() as HttpURLConnection
                ulConn.requestMethod = "POST"
                ulConn.doOutput = true
                ulConn.connectTimeout = 10000
                ulConn.readTimeout = 30000
                ulConn.setFixedLengthStreamingMode(UPLOAD_SIZE)
                ulConn.setRequestProperty("Content-Type", "application/octet-stream")
                ulConn.setRequestProperty("Cache-Control", "no-cache")

                val uploadStart = System.currentTimeMillis()
                val output: OutputStream = ulConn.outputStream
                val buffer = ByteArray(8192)
                var sent = 0
                while (sent < UPLOAD_SIZE) {
                    // 🔴 داده‌های تصادفی (غیرقابل فشرده‌سازی)
                    val chunkSize = minOf(buffer.size, UPLOAD_SIZE - sent)
                    Random.nextBytes(buffer)
                    output.write(buffer, 0, chunkSize)
                    sent += chunkSize
                    val progress = 0.6f + (sent.toFloat() / UPLOAD_SIZE) * 0.35f
                    onProgress(progress.coerceIn(0.6f, 0.95f), "آپلود: ${"%.1f".format(sent * 100f / UPLOAD_SIZE)}%")
                }
                output.flush()
                output.close()

                if (ulConn.responseCode in 200..299) {
                    val timeMs = System.currentTimeMillis() - uploadStart
                    if (timeMs > 0) {
                        uploadMbps = (UPLOAD_SIZE * 8f / 1_000_000f) / (timeMs / 1000f)
                    }
                }
                ulConn.disconnect()

                // ─── ۴. پایان (۱۰۰٪) ───
                onProgress(1.0f, "تمام شد")
            } catch (e: Exception) {
                error = e.message
                onProgress(1.0f, "خطا")
            }

            return@withContext SpeedResult(downloadMbps, uploadMbps, pingMs, error)
        }
}