package com.configdoctor.diagnose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

data class SpeedResult(
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val serverUsed: String?,
    val error: String? = null
)

object SpeedTester {
    // لیست سرورها (اولویت از اول به آخر)
    private val downloadServers = listOf(
        "https://speed.cloudflare.com/__down?bytes=5000000",
        "https://testmy.net/dl?size=5000000",
        "https://proof.ovh.net/files/5Mb.dat"
    )
    private val uploadServers = listOf(
        "https://speed.cloudflare.com/__up",
        "https://testmy.net/upload"
    )

    suspend fun testSpeed(): SpeedResult = withContext(Dispatchers.IO) {
        var downloadMbps: Float? = null
        var uploadMbps: Float? = null
        var serverUsed: String? = null
        var lastError: String? = null

        // ─── تست دانلود (۵ مگابایت) ───
        for (urlStr in downloadServers) {
            try {
                val url = URL(urlStr)
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val start = System.currentTimeMillis()
                    val input = BufferedInputStream(conn.inputStream)
                    val buffer = ByteArray(8192)
                    var totalBytes = 0L
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        totalBytes += bytesRead
                    }
                    input.close()
                    val timeMs = System.currentTimeMillis() - start
                    conn.disconnect()

                    if (timeMs > 0) {
                        downloadMbps = (totalBytes * 8f / 1_000_000f) / (timeMs / 1000f)
                        serverUsed = urlStr
                        break // موفق شد، از بقیه صرف‌نظر کن
                    }
                } else {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                lastError = e.message
            }
        }

        // ─── تست آپلود (۵ مگابایت) ───
        for (urlStr in uploadServers) {
            try {
                val url = URL(urlStr)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                conn.setFixedLengthStreamingMode(5_000_000)
                conn.setRequestProperty("Content-Type", "application/octet-stream")

                val start = System.currentTimeMillis()
                val output: OutputStream = conn.outputStream
                val buffer = ByteArray(8192)
                var remaining = 5_000_000
                while (remaining > 0) {
                    val toWrite = minOf(buffer.size, remaining)
                    output.write(buffer, 0, toWrite)
                    remaining -= toWrite
                }
                output.flush()
                output.close()

                if (conn.responseCode in 200..299) {
                    val timeMs = System.currentTimeMillis() - start
                    conn.disconnect()
                    if (timeMs > 0) {
                        uploadMbps = (5_000_000L * 8f / 1_000_000f) / (timeMs / 1000f)
                        break
                    }
                } else {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                lastError = e.message
            }
        }

        return@withContext SpeedResult(downloadMbps, uploadMbps, serverUsed, lastError)
    }
}