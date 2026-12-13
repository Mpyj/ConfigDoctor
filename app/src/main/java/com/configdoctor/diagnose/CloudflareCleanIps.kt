package com.configdoctor.diagnose

import android.content.Context
import com.configdoctor.data.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

object CloudflareCleanIps {

    // لیست پیش‌فرض رنج‌های IPv4 کلادفلر
    private val DEFAULT_IPV4 = listOf(
        "104.16.0.0", "104.16.1.0", "104.16.2.0", "104.16.3.0",
        "104.17.0.0", "104.18.0.0", "104.19.0.0", "104.20.0.0",
        "104.21.0.0", "104.22.0.0", "104.23.0.0", "104.24.0.0",
        "172.64.0.0", "172.65.0.0", "172.66.0.0", "172.67.0.0",
        "188.114.96.0", "188.114.97.0", "188.114.98.0", "188.114.99.0",
        "162.159.192.0", "162.159.193.0", "162.159.195.0", "162.159.200.0",
        "103.21.244.0", "103.22.200.0", "103.31.4.0", "108.162.192.0",
        "131.0.72.0", "141.101.64.0", "190.93.240.0", "197.234.240.0", "198.41.128.0"
    )

    // لیست پیش‌فرض رنج‌های IPv6 کلادفلر (اضافه شدن برای تست بهتر)
    private val DEFAULT_IPV6 = listOf(
        "2606:4700::", "2606:4700:1::", "2606:4700:2::", "2606:4700:3::",
        "2606:4700:10::", "2606:4700:20::", "2606:4700:30::", "2606:4700:40::",
        "2606:4700:50::", "2606:4700:60::", "2606:4700:70::", "2606:4700:80::",
        "2a06:98c0::", "2a06:98c1::", "2a06:98c2::", 
        "2400:cb00::", "2405:8100::", "2405:b500::", "2803:f800::", "2c0f:f248::"
    )

    /**
     * تولید آی‌پی‌های تصادفی از لیست ذخیره شده یا لیست پیش‌فرض
     * با تضمین حضور هر دو نوع IPv4 و IPv6
     */
    suspend fun generateRandomIpsFromStorage(context: Context, count: Int = 100): List<String> {
        val savedIps = SettingsManager.getCloudflareIps(context).first()
        val cachedIps = SettingsManager.getCachedWorkingIps(context).first()
        
        // انتخاب لیست پایه (اولویت با لیست دستی کاربر، در غیر این صورت پیش‌فرض)
        val baseList = if (!savedIps.isNullOrBlank()) {
            savedIps.lines().filter { it.isNotBlank() }
        } else {
            DEFAULT_IPV4 + DEFAULT_IPV6
        }
        
        // آی‌پی‌های کش شده رو جدا می‌کنیم
        val cachedList = cachedIps?.lines()?.filter { it.isNotBlank() } ?: emptyList()
        
        val finalList = mutableListOf<String>()
        
        // ۱. اول آی‌پی‌های کش شده رو اضافه می‌کنیم (چون قبلاً جواب دادن)
        finalList.addAll(cachedList)
        
        // ۲. بقیه رو به صورت رندوم از لیست پایه تولید می‌کنیم
        val randomNeeded = count - finalList.size
        if (randomNeeded > 0) {
            finalList.addAll(generateFromBase(baseList, randomNeeded))
        }
        
        // حذف تکراری‌ها و برگردوندن لیست
        return finalList.distinct()
    }

    /**
     * نسخه قدیمی برای سازگاری
     */
    fun generateRandomIps(count: Int = 100): List<String> {
        return generateFromBase(DEFAULT_IPV4 + DEFAULT_IPV6, count)
    }

    /**
     * تولید رندوم از یک لیست پایه
     */
    private fun generateFromBase(baseList: List<String>, count: Int): List<String> {
        if (baseList.isEmpty()) return emptyList()
        
        val result = mutableSetOf<String>()
        var attempts = 0
        
        // جدا کردن IPv4 و IPv6 از لیست پایه برای تولید هوشمندانه‌تر
        val ipv4Bases = baseList.filter { it.contains(".") }
        val ipv6Bases = baseList.filter { it.contains(":") }

        while (result.size < count && attempts < count * 10) {
            // به صورت تصادفی یکی از رنج‌های IPv4 یا IPv6 رو انتخاب می‌کنیم
            val useIpv6 = if (ipv4Bases.isNotEmpty() && ipv6Bases.isNotEmpty()) {
                Random.nextBoolean()
            } else {
                ipv6Bases.isNotEmpty()
            }

            val selectedBase = if (useIpv6 && ipv6Bases.isNotEmpty()) {
                ipv6Bases.random()
            } else if (ipv4Bases.isNotEmpty()) {
                ipv4Bases.random()
            } else {
                baseList.random()
            }

            val newIp = if (selectedBase.contains(".")) {
                // تولید IPv4 تصادفی (تغییر اکتت آخر)
                val parts = selectedBase.split(".")
                "${parts[0]}.${parts[1]}.${parts[2]}.${Random.nextInt(1, 255)}"
            } else {
                // تولید IPv6 تصادفی (تغییر بخش آخر)
                if (selectedBase.endsWith("::")) {
                    "${selectedBase}${Random.nextInt(1, 999)}"
                } else {
                    selectedBase
                }
            }
            
            result.add(newIp)
            attempts++
        }
        return result.toList()
    }

    /**
     * دریافت لیست آی‌پی‌ها از یک منبع آنلاین (با پشتیبانی از Redirect)
     */
    suspend fun fetchFromSource(urlString: String): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = true
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) ConfigDoctor")

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext Result.failure(Exception("HTTP $responseCode"))
            }

            val content = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            val ips = content.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("#") && isValidIp(it) }

            if (ips.isEmpty()) {
                Result.failure(Exception("Empty list"))
            } else {
                Result.success(ips)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isValidIp(ip: String): Boolean {
        if (ip.contains(":")) return true // IPv6
        val parts = ip.split(".")
        if (parts.size != 4) return false
        return parts.all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }
    }
}