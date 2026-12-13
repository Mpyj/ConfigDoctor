package com.configdoctor.diagnose

import android.content.Context
import com.configdoctor.model.VlessConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

object SniTester {
    private val candidateSnies = listOf(
        "cdn.cloudflare.com",
        "www.microsoft.com",
        "www.bing.com",
        "www.apple.com",
        "www.amazon.com",
        "www.samsung.com",
        "cdn.jsdelivr.net",
        "www.speedtest.net"
    )

    suspend fun findBestSni(context: Context, config: VlessConfig): Pair<String, Long>? = withContext(Dispatchers.IO) {
        val currentSni = config.sni ?: config.host ?: ""
        val snisToTest = (candidateSnies + currentSni).distinct().filter { it.isNotBlank() }

        return@withContext coroutineScope {
            snisToTest.map { sni ->
                async(Dispatchers.IO) {
                    // یه کپی از کانفیگ با SNI جدید بساز
                    val newConfig = config.copy(sni = sni)
                    val result = XrayRealDelayTester.test(context, newConfig, timeoutMs = 5000)
                    if (result.ok && result.delayMs != null) {
                        sni to result.delayMs
                    } else {
                        null
                    }
                }
            }.awaitAll().filterNotNull().minByOrNull { it.second }
        }
    }
}