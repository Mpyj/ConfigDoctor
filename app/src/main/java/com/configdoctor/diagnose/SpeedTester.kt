package com.configdoctor.diagnose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL

data class SpeedResult(
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val serverUsed: String?,
    val error: String? = null
)

object SpeedTester {
    // لیست سرورهای دانلود (CDNهای معتبر که معمولاً در ایران باز هستن)
    private val downloadServers = listOf(
        "https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css", // ~200KB
        "https://cdn.jsdelivr.net/npm/jquery@3.7.1/dist/jquery.min.js", // ~90KB
        "https://raw.githubusercontent.com/twbs/bootstrap/main/dist/css/bootstrap.min.css" // ~200KB
    )

    suspend fun testSpeed(): SpeedResult = withContext(Dispatchers.IO) {
        var downloadMbps: Float? = null
        var serverUsed: String? = null
        var lastError: String? = null

        // ─── تست دانلود ───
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

                    if (timeMs > 0 && totalBytes > 0) {
                        downloadMbps = (totalBytes * 8f / 1_000_000f) / (timeMs / 1000f)
                        serverUsed = urlStr
                        break // موفق شد
                    }
                } else {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                lastError = e.message
            }
        }

        // ─── آپلود رو فعلاً غیرفعال می‌کنیم (چون سرور مطمئن و باز در ایران کمه) ───
        val uploadMbps: Float? = null

        return@withContext SpeedResult(downloadMbps, uploadMbps, serverUsed, lastError)
    }
}