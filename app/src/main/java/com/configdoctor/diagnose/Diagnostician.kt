package com.configdoctor.diagnose

import android.content.Context
import com.configdoctor.data.SettingsManager
import com.configdoctor.model.VlessConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

enum class OverallStatus { HEALTHY, IP_DEAD, SNI_FILTERED, TLS_ERROR, DNS_FAILED, UNKNOWN }

data class FragmentRecommendation(val length: String, val interval: String, val packets: String)

data class DiagnosisResult(
    val config: VlessConfig,
    val serverType: ServerType,
    val resolvedIp: String?,
    val tcpOk: Boolean,
    val tcpLatencyMs: Long?,
    val realDelayMs: Long?,
    val outputIp: String?,
    val outputCountry: String?,
    val tlsOk: Boolean?,
    val tlsError: String?,
    val overallStatus: OverallStatus,
    val summary: String,
    val packetLoss: PacketLossResult? = null,
    val mtu: Int? = null,
    val bestDns: DnsResult? = null,
    val needsFragment: Boolean = false,
    val fragmentRecommendation: FragmentRecommendation? = null,
    val suggestedSni: String? = null,
    val uploadSpeedMbps: Float? = null
)

private data class HealCandidate(val config: VlessConfig, val realDelayMs: Long)

object Diagnostician {
    enum class HealMode { QUICK, DEEP }

    suspend fun diagnose(context: Context, config: VlessConfig): DiagnosisResult = withContext(Dispatchers.IO) {
        try {
            val (serverType, resolvedIp) = ServerTypeDetector.detect(config.address)
            val tcp = TcpTester.test(config.address, config.port)
            val dnsResults = DnsTester.testAllDns().take(1)

            if (!tcp.ok) {
                return@withContext DiagnosisResult(
                    config = config, serverType = serverType, resolvedIp = resolvedIp,
                    tcpOk = false, tcpLatencyMs = null, realDelayMs = null, outputIp = null,
                    outputCountry = null, tlsOk = null, tlsError = null,
                    overallStatus = if (resolvedIp == null) OverallStatus.DNS_FAILED else OverallStatus.IP_DEAD,
                    summary = "❌ سرور پاسخ نمی‌دهد.\nخطا: ${tcp.error}",
                    packetLoss = null, mtu = null, bestDns = dnsResults.firstOrNull()
                )
            }

            var tlsOk: Boolean? = null
            var tlsError: String? = null
            if (config.security.equals("tls", ignoreCase = true) || config.security.equals("reality", ignoreCase = true)) {
                val sniForTest = config.sni ?: config.host
                val tls = TlsTester.test(config.address, config.port, sniForTest)
                tlsOk = tls.ok
                tlsError = tls.error
            }

            val realDelay = XrayRealDelayTester.test(context, config)
            val packetLoss = if (realDelay.ok) PacketLossTester.test(config.address, config.port, count = 5, intervalMs = 150, timeoutMs = 1500) else null
            val mtu = MtuTester.test(config.address, config.port)

            // 🔴 تست آپلود واقعی
            val uploadTest = if (realDelay.ok) RealUploadTester.test() else null

            var needsFragment = false
            var fragmentRec: FragmentRecommendation? = null
            if (tcp.ok && !realDelay.ok) {
                if (tlsOk == false) {
                    needsFragment = true
                    fragmentRec = FragmentRecommendation("10-40", "10-20", "tlshello")
                } else {
                    needsFragment = true
                    fragmentRec = FragmentRecommendation("100-200", "10-20", "1-3")
                }
            }

            val status: OverallStatus
            val summary: String
            when {
                realDelay.ok && uploadTest?.isHealthy == true -> {
                    status = OverallStatus.HEALTHY
                    summary = buildString {
                        append("✅ سرور سالم است.\n")
                        append("نوع سرور: ${serverTypeLabel(serverType)}\n")
                        if (realDelay.delayMs != null) append("Real Delay: ${realDelay.delayMs}ms\n")
                        if (tcp.latencyMs != null) append("TCP RTT: ${tcp.latencyMs}ms\n")
                        if (tlsOk == true) append("TLS: موفق\n")
                        if (packetLoss != null && packetLoss.ok) append("پکت‌لاس: ${"%.0f".format(packetLoss.lossPercent)}%\n")
                        if (uploadTest.uploadSpeedMbps != null) append("سرعت آپلود: ${"%.1f".format(uploadTest.uploadSpeedMbps)} Mbps\n")
                        if (mtu != null) append("MTU بهینه: $mtu\n")
                        if (dnsResults.isNotEmpty()) append("بهترین DNS: ${dnsResults.first().name} (${dnsResults.first().latencyMs}ms)\n")
                        if (!realDelay.ip.isNullOrBlank()) append("IP خروجی: ${realDelay.ip}\n")
                        if (!realDelay.country.isNullOrBlank()) append("کشور خروجی: ${formatCountry(realDelay.country)}\n")
                    }
                }
                realDelay.ok && uploadTest?.isHealthy == false -> {
                    status = OverallStatus.UNKNOWN
                    summary = buildString {
                        append("⚠️ کانفیگ وصل می‌شود ولی سرعت آپلود پایین است (احتمالاً Throttle).\n")
                        if (uploadTest.uploadSpeedMbps != null) append("سرعت آپلود: ${"%.1f".format(uploadTest.uploadSpeedMbps)} Mbps\n")
                        if (uploadTest.error != null) append("خطا: ${uploadTest.error}\n")
                        append("نوع سرور: ${serverTypeLabel(serverType)}\n")
                    }
                }
                tlsOk == false -> {
                    status = OverallStatus.SNI_FILTERED
                    summary = "⚠️ TCP وصل شد ولی TLS شکست خورد.\nخطای TLS: $tlsError"
                }
                else -> {
                    status = OverallStatus.UNKNOWN
                    summary = "⚠️ وضعیت نامشخص.\nخطا: ${realDelay.error}"
                }
            }

            return@withContext DiagnosisResult(
                config = config, serverType = serverType, resolvedIp = resolvedIp,
                tcpOk = true, tcpLatencyMs = tcp.latencyMs, realDelayMs = realDelay.delayMs,
                outputIp = realDelay.ip, outputCountry = realDelay.country,
                tlsOk = tlsOk, tlsError = tlsError, overallStatus = status, summary = summary,
                packetLoss = packetLoss, mtu = mtu, bestDns = dnsResults.firstOrNull(),
                needsFragment = needsFragment, fragmentRecommendation = fragmentRec,
                suggestedSni = null, uploadSpeedMbps = uploadTest?.uploadSpeedMbps
            )
        } catch (e: Exception) {
            return@withContext DiagnosisResult(
                config = config, serverType = ServerType.UNKNOWN, resolvedIp = null,
                tcpOk = false, tcpLatencyMs = null, realDelayMs = null, outputIp = null,
                outputCountry = null, tlsOk = null, tlsError = null,
                overallStatus = OverallStatus.UNKNOWN,
                summary = "خطای سیستمی: ${e.message}",
                packetLoss = null, mtu = null, bestDns = null
            )
        }
    }

            suspend fun healConfig(context: Context, config: VlessConfig, mode: HealMode = HealMode.DEEP, onProgress: (String) -> Unit = {}): VlessConfig? = withContext(Dispatchers.IO) {
        try {
            var currentConfig = if (config.port <= 0) config.copy(port = 443) else config
            
            if (currentConfig.alpn.isNullOrBlank()) currentConfig = currentConfig.copy(alpn = null)
            if (currentConfig.fingerprint.isNullOrBlank() || currentConfig.fingerprint == "unsafe") currentConfig = currentConfig.copy(fingerprint = "chrome")

            // 🔴 چک کردن FinalMask اولیه: اگه کانفیگ از قبل fm داره، اول با همون تست کن
            if (!currentConfig.fm.isNullOrBlank()) {
                onProgress("کانفیگ از قبل FinalMask دارد. تست با FinalMask فعلی...")
                val initialFmTest = XrayRealDelayTester.test(context, currentConfig, timeoutMs = 5000)
                if (initialFmTest.ok && initialFmTest.delayMs != null) {
                    onProgress("✅ FinalMask فعلی کار کرد! نیازی به ترمیم نیست.")
                    return@withContext currentConfig
                } else {
                    onProgress("⚠️ FinalMask فعلی جواب نداد. ادامه ترمیم...")
                }
            }

            onProgress("تشخیص نوع سرور...")
            val (serverType, _) = ServerTypeDetector.detect(currentConfig.address)

            // ... (بقیه مراحل ترمیم مثل قبل)

            onProgress("مرحله ۱: تست پورت‌های جایگزین...")
            val bestPort = PortScanner.findBestPort(currentConfig.address, currentConfig.port)
            if (bestPort != currentConfig.port) {
                onProgress("✅ پورت بهتر پیدا شد: $bestPort")
                val advancedConfig = currentConfig.copy(port = bestPort)
                var testResult = XrayRealDelayTester.test(context, advancedConfig, timeoutMs = 5000)
                if (testResult.ok) {
                    onProgress("✅ با پورت جدید ($bestPort) کار کرد!")
                    return@withContext advancedConfig
                } else {
                    onProgress("⚠️ تنظیمات اصلی جواب نداد، تلاش برای نسخه سازگارتر...")
                    val compatibleConfig = currentConfig.copy(
                        port = bestPort,
                        alpn = if (bestPort == 2096 || bestPort == 2087 || bestPort == 8443) "h2" else null,
                        fingerprint = "chrome",
                        cs = null
                    )
                    testResult = XrayRealDelayTester.test(context, compatibleConfig, timeoutMs = 5000)
                    if (testResult.ok) {
                        onProgress("✅ با نسخه سازگارتر ($bestPort) کار کرد!")
                        return@withContext compatibleConfig
                    }
                }
            }

            if (serverType == ServerType.CLOUDFLARE) {
                onProgress("کلودفلر تشخیص داده شد. مرحله ۲: تولید IPهای جدید...")
                val randomIps = CloudflareCleanIps.generateRandomIpsFromStorage(context, 100)
                val allCandidates = randomIps.distinct()

                val tcpCounter = AtomicInteger(0)
                val tcpSemaphore = Semaphore(10)
                val tcpPassed = allCandidates.map { ip ->
                    async(Dispatchers.IO) {
                        tcpSemaphore.withPermit {
                            val done = tcpCounter.incrementAndGet()
                            if (done % 10 == 0) onProgress("مرحله ۲: تست $done از ${allCandidates.size}")
                            if (TcpTester.test(ip, currentConfig.port, timeoutMs = 1000).ok) ip else null
                        }
                    }
                }.awaitAll().filterNotNull()

                if (tcpPassed.isNotEmpty()) {
                    if (mode == HealMode.QUICK) {
                        onProgress("حالت سریع: اولین IP سالم پیدا شد.")
                        currentConfig = currentConfig.copy(address = tcpPassed.first())
                    } else {
                        val toTestRealDelay = tcpPassed.take(20)
                        val rdSemaphore = Semaphore(5)
                        val rdCounter = AtomicInteger(0)
                        val realDelayPassed = toTestRealDelay.map { ip ->
                            async(Dispatchers.IO) {
                                rdSemaphore.withPermit {
                                    val done = rdCounter.incrementAndGet()
                                    onProgress("مرحله ۳: تست $done از ${toTestRealDelay.size} ($ip)")
                                    var newConfig = currentConfig.copy(address = ip)
                                    var result = withTimeoutOrNull(7000) { XrayRealDelayTester.test(context, newConfig, timeoutMs = 5000) }
                                    if (result != null && result.ok && result.delayMs != null) {
                                        return@withPermit HealCandidate(newConfig, result.delayMs)
                                    }
                                    newConfig = currentConfig.copy(
                                        address = ip,
                                        alpn = if (currentConfig.port == 2096 || currentConfig.port == 2087 || currentConfig.port == 8443) "h2" else null,
                                        fingerprint = "chrome",
                                        cs = null
                                    )
                                    result = withTimeoutOrNull(7000) { XrayRealDelayTester.test(context, newConfig, timeoutMs = 5000) }
                                    if (result != null && result.ok && result.delayMs != null) HealCandidate(newConfig, result.delayMs) else null
                                }
                            }
                        }.awaitAll().filterNotNull()

                        if (realDelayPassed.isNotEmpty()) {
                            val topCandidates = realDelayPassed.sortedBy { it.realDelayMs }.take(3)
                            val stabilityResults = topCandidates.mapIndexed { index, candidate ->
                                async(Dispatchers.IO) {
                                    onProgress("مرحله ۴: تست پایداری ${index + 1} از ${topCandidates.size}")
                                    val delays = mutableListOf<Long>()
                                    var successCount = 0
                                    repeat(3) {
                                        val result = withTimeoutOrNull(7000) { XrayRealDelayTester.test(context, candidate.config, timeoutMs = 5000) }
                                        if (result != null && result.ok && result.delayMs != null) { delays.add(result.delayMs); successCount++ }
                                    }
                                    if (successCount >= 2) candidate.config to delays.average().toLong() else candidate.config to null
                                }
                            }.awaitAll()

                            val bestStable = stabilityResults.filter { it.second != null }.minByOrNull { it.second!! }
                            if (bestStable != null) {
                                currentConfig = bestStable.first
                                onProgress("✅ بهترین IP جدید پیدا شد: ${currentConfig.address}")
                            } else {
                                currentConfig = realDelayPassed.minByOrNull { it.realDelayMs }?.config ?: currentConfig
                            }
                        }
                    }
                }
            }

            onProgress("مرحله ۵: تست آپلود واقعی (۱۲ مگابایت)...")
            val uploadTest = RealUploadTester.test()
            if (uploadTest.isHealthy && uploadTest.uploadSpeedMbps != null) {
                onProgress("✅ سرعت آپلود: ${"%.1f".format(uploadTest.uploadSpeedMbps)} Mbps (سالم)")
            } else {
                onProgress("⚠️ سرعت آپلود پایین یا خطا: ${uploadTest.error ?: "throttled"}")
            }

                        // 🔴 مرحله ۵.۵: تست FinalMask (PattNG + پیشنهادی)
            onProgress("مرحله ۵.۵: تست FinalMask...")

            val finalMaskConfigs = listOf(
                // ۱. PattNG: tlshello 0 len
                currentConfig.copy(
                    fm = """{"tcp":[{"type":"fragment","settings":{"packets":"tlshello","lengths":["0","104","1"],"delays":["0"],"maxSplit":"0"}},{"type":"fragment","settings":{"packets":"1-1","lengths":["114","1"],"delays":["1"],"maxSplit":"11"}}]}"""
                ),
                // ۲. PattNG: tlshello 6-98
                currentConfig.copy(
                    fm = """{"tcp":[{"type":"fragment","settings":{"packets":"tlshello","lengths":["6","98","1"],"delays":["0"],"maxSplit":"0"}},{"type":"fragment","settings":{"packets":"1-1","lengths":["114","1"],"delays":["1"],"maxSplit":"11"}}]}"""
                ),
                // ۳. PattNG: udp noise
                currentConfig.copy(
                    fm = """{"udp":[{"type":"noise","settings":{"reset":"28","noise":[{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"},{"rand":"1200-1230","delay":"10"}]}}]}"""
                ),
                // ۴. PattNG: merge
                currentConfig.copy(
                    fm = """{"tcp":[{"type":"merge","settings":{"times":100,"delayMs":30,"maxBytes":16384}}]}"""
                ),
                // ۵. پیشنهادی: tlshello 10-40
                currentConfig.copy(
                    fm = """{"tcp":[{"type":"fragment","settings":{"packets":"tlshello","lengths":["10","40"],"delays":["10","20"],"maxSplit":"0"}}]}"""
                ),
                // ۶. پیشنهادی: 1-3 100-200
                currentConfig.copy(
                    fm = """{"tcp":[{"type":"fragment","settings":{"packets":"1-3","lengths":["100","200"],"delays":["10","20"],"maxSplit":"0"}}]}"""
                )
            )

            var fmApplied = false
            for ((index, fmConfig) in finalMaskConfigs.withIndex()) {
                onProgress("تست FinalMask ${index + 1} از ${finalMaskConfigs.size}...")
                val fmResult = XrayRealDelayTester.test(context, fmConfig, timeoutMs = 7000)
                if (fmResult.ok && fmResult.delayMs != null) {
                    onProgress("✅ FinalMask ${index + 1} کار کرد! تأخیر: ${fmResult.delayMs}ms")
                    currentConfig = fmConfig
                    fmApplied = true
                    break
                }
            }
            if (!fmApplied) {
                onProgress("⚠️ هیچ FinalMaskی جواب نداد. ادامه با تنظیمات فعلی...")
            }

            onProgress("مرحله نهایی: تست MTU...")
            val mtu = MtuTester.test(currentConfig.address, currentConfig.port)
            if (mtu != null) onProgress("MTU بهینه: $mtu")

            return@withContext currentConfig
        } catch (e: Exception) {
            onProgress("خطا در حین ترمیم: ${e.message}")
            return@withContext null
        }
    }
    suspend fun diagnoseBatch(context: Context, links: List<String>, onProgress: (String, Float) -> Unit = { _, _ -> }): List<Pair<String, DiagnosisResult?>> = withContext(Dispatchers.IO) {
        val total = links.size
        if (total == 0) return@withContext emptyList()
        val completed = AtomicInteger(0)
        val semaphore = Semaphore(5)
        coroutineScope {
            links.mapIndexed { index, link ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val parsed = com.configdoctor.parser.ConfigParserFactory.parse(link)
                        val ipText = parsed.getOrNull()?.address ?: "ناشناس"
                        onProgress("در حال تست کانفیگ $index از $total (آی‌پی: $ipText)", index.toFloat() / total)
                        val result = parsed.fold(onSuccess = { config -> try { diagnose(context, config) } catch (e: Exception) { null } }, onFailure = { null })
                        val done = completed.incrementAndGet()
                        onProgress("تست شد: $done از $total", done.toFloat() / total)
                        link to result
                    }
                }
            }.awaitAll()
        }.also { onProgress("تست کامل شد", 1f) }
    }

    suspend fun healBatch(context: Context, configs: List<VlessConfig>, mode: HealMode = HealMode.QUICK, onProgress: (String, Float) -> Unit = { _, _ -> }): List<Pair<VlessConfig, VlessConfig?>> = withContext(Dispatchers.IO) {
        val total = configs.size
        if (total == 0) return@withContext emptyList()
        val completed = AtomicInteger(0)
        val semaphore = Semaphore(3)
        coroutineScope {
            configs.mapIndexed { index, config ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        onProgress("در حال ترمیم کانفیگ ${index + 1} از $total (${config.address})", index.toFloat() / total)
                        val healed = healConfig(context, config, mode) { progressMsg ->
                            onProgress("ترمیم ${index + 1} از $total: $progressMsg", index.toFloat() / total)
                        }
                        val done = completed.incrementAndGet()
                        onProgress("ترمیم شد: $done از $total", done.toFloat() / total)
                        config to healed
                    }
                }
            }.awaitAll()
        }.also { onProgress("ترمیم کامل شد", 1f) }
    }

    private fun serverTypeLabel(type: ServerType): String = when (type) {
        ServerType.CLOUDFLARE -> "کلودفلر (Cloudflare)"
        ServerType.DATACENTER -> "دیتاسنتر / VPS"
        ServerType.DIRECT -> "سرور مستقیم"
        ServerType.UNKNOWN -> "نامشخص"
    }
}

fun formatCountry(code: String?): String {
    if (code.isNullOrBlank()) return "-"
    val name = when (code.uppercase()) {
        "US" -> "آمریکا"; "DE" -> "آلمان"; "NL" -> "هلند"; "FR" -> "فرانسه"; "GB" -> "انگلستان"
        "TR" -> "ترکیه"; "AE" -> "امارات"; "CA" -> "کانادا"; "FI" -> "فنلاند"; "SE" -> "سوئد"
        "RU" -> "روسیه"; "IR" -> "ایران"; "SG" -> "سنگاپور"; "JP" -> "ژاپن"; "IN" -> "هند"
        "PL" -> "لهستان"; "AT" -> "اتریش"; "CH" -> "سوئیس"; "IT" -> "ایتالیا"; "ES" -> "اسپانیا"
        else -> code.uppercase()
    }
    return "${getFlagEmoji(code)} $name ($code)".trim()
}

fun getFlagEmoji(countryCode: String): String {
    if (countryCode.length != 2) return ""
    val firstLetter = Character.codePointAt(countryCode, 0) - 0x41 + 0x1F1E6
    val secondLetter = Character.codePointAt(countryCode, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(firstLetter)) + String(Character.toChars(secondLetter))
}