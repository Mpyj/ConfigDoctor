package com.configdoctor.diagnose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

data class SpeedResult(
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val pingMs: Long?,
    val serverUsed: String?,
    val error: String? = null
)

object SpeedTester {
    private const val DOWNLOAD_SIZE = 2_000_000 // 2MB
    private const val UPLOAD_SIZE = 1_000_000 // 1MB

    suspend fun testSpeed(): SpeedResult = withContext(Dispatchers.IO) {
        var downloadMbps: Float? = null
        var uploadMbps: Float? = null
        var pingMs: Long? = null
        var serverUsed: String? = null
        var error: String? = null

        try {
            // ─── ۱. تست پینگ با اتصال به یه سرور معتبر ───
            val pingStart = System.currentTimeMillis()
            val pingConn = URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection
            pingConn.connectTimeout = 5000
            pingConn.readTimeout = 5000
            pingConn.requestMethod = "GET"
            if (pingConn.responseCode in 200..399) {
                pingMs = System.currentTimeMillis() - pingStart
            }
            pingConn.disconnect()

            // ─── ۲. تست دانلود (از سرورهای معتبر) ───
            val downloadServers = listOf(
                "https://speed.cloudflare.com/__down?bytes=$DOWNLOAD_SIZE",
                "https://proof.ovh.net/files/${DOWNLOAD_SIZE/1_000_000}Mb.dat"
            )
            
            for (urlStr in downloadServers) {
                try {
                    val url = URL(urlStr)
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 10000
                    conn.readTimeout = 15000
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
                            break
                        }
                    } else {
                        conn.disconnect()
                    }
                } catch (e: Exception) {
                    error = e.message
                }
            }

            // ─── ۳. تست آپلود ───
            val uploadUrl = URL("https://speed.cloudflare.com/__up")
            val ulConn = uploadUrl.openConnection() as HttpURLConnection
            ulConn.requestMethod = "POST"
            ulConn.doOutput = true
            ulConn.connectTimeout = 10000
            ulConn.readTimeout = 15000
            ulConn.setFixedLengthStreamingMode(UPLOAD_SIZE)
            ulConn.setRequestProperty("Content-Type", "application/octet-stream")
            
            val uploadStart = System.currentTimeMillis()
            val output: OutputStream = ulConn.outputStream
            val buffer = ByteArray(8192)
            var remaining = UPLOAD_SIZE
            while (remaining > 0) {
                val toWrite = minOf(buffer.size, remaining)
                output.write(buffer, 0, toWrite)
                remaining -= toWrite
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
            
        } catch (e: Exception) {
            error = e.message
        }

        return@withContext SpeedResult(downloadMbps, uploadMbps, pingMs, serverUsed, error)
    }
}