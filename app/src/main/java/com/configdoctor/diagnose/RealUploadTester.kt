package com.configdoctor.diagnose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UploadTestResult(
    val isHealthy: Boolean,
    val uploadSpeedMbps: Float?,
    val error: String? = null
)

object RealUploadTester {
    // آستانه‌ی حداقلی سرعت آپلود (Mbps) برای سالم بودن کانفیگ
    private const val MIN_UPLOAD_SPEED_MBPS = 1.0f
    private const val UPLOAD_SIZE_BYTES = 12 * 1024 * 1024 // 12 مگابایت

    suspend fun test(): UploadTestResult = withContext(Dispatchers.IO) {
        try {
            // URL تست آپلود (testmy.net)
            val uploadUrl = URL("https://testmy.net/upload")
            val connection = uploadUrl.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 60000
            connection.setFixedLengthStreamingMode(UPLOAD_SIZE_BYTES)
            connection.setRequestProperty("Content-Type", "application/octet-stream")

            val startTime = System.currentTimeMillis()
            val output: OutputStream = connection.outputStream
            val buffer = ByteArray(8192)
            var remaining = UPLOAD_SIZE_BYTES

            while (remaining > 0) {
                val toWrite = minOf(buffer.size, remaining)
                output.write(buffer, 0, toWrite)
                remaining -= toWrite
            }
            output.flush()
            output.close()

            val responseCode = connection.responseCode
            val endTime = System.currentTimeMillis()
            connection.disconnect()

            if (responseCode in 200..299) {
                val timeSeconds = (endTime - startTime) / 1000f
                val speedMbps = (UPLOAD_SIZE_BYTES * 8f / 1_000_000f) / timeSeconds
                return@withContext UploadTestResult(
                    isHealthy = speedMbps >= MIN_UPLOAD_SPEED_MBPS,
                    uploadSpeedMbps = speedMbps
                )
            } else {
                return@withContext UploadTestResult(
                    isHealthy = false,
                    uploadSpeedMbps = null,
                    error = "HTTP $responseCode"
                )
            }
        } catch (e: Exception) {
            return@withContext UploadTestResult(
                isHealthy = false,
                uploadSpeedMbps = null,
                error = e.message ?: "Upload test failed"
            )
        }
    }
}