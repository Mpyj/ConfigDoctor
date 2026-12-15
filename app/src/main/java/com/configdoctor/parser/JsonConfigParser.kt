package com.configdoctor.parser

import com.configdoctor.model.VlessConfig
import org.json.JSONObject

object JsonConfigParser : ConfigParser {
    override fun canParse(link: String): Boolean {
        return link.trim().startsWith("{")
    }

    override fun parse(link: String): Result<VlessConfig> {
        return try {
            val root = JSONObject(link)
            val outbounds = root.optJSONArray("outbounds")
                ?: return Result.failure(IllegalArgumentException("No outbounds found"))

            // اولین outbound که protocol داره رو پیدا کن
            var targetOutbound: JSONObject? = null
            for (i in 0 until outbounds.length()) {
                val outbound = outbounds.getJSONObject(i)
                val protocol = outbound.optString("protocol", "")
                if (protocol in listOf("vless", "vmess", "trojan", "shadowsocks")) {
                    targetOutbound = outbound
                    break
                }
            }

            if (targetOutbound == null) {
                return Result.failure(IllegalArgumentException("No valid outbound found"))
            }

            val protocol = targetOutbound.optString("protocol", "vless")
            val settings = targetOutbound.optJSONObject("settings")
            val streamSettings = targetOutbound.optJSONObject("streamSettings")

            // استخراج آدرس و پورت
            var address = ""
            var port = 443
            var uuid = ""
            var flow: String? = null

            when (protocol) {
                "vless", "vmess" -> {
                    val vnext = settings?.optJSONArray("vnext")
                    if (vnext != null && vnext.length() > 0) {
                        val server = vnext.getJSONObject(0)
                        address = server.optString("address", "")
                        port = server.optInt("port", 443)
                        val users = server.optJSONArray("users")
                        if (users != null && users.length() > 0) {
                            val user = users.getJSONObject(0)
                            uuid = user.optString("id", "")
                            flow = user.optString("flow", null)
                        }
                    }
                }
                "trojan" -> {
                    val servers = settings?.optJSONArray("servers")
                    if (servers != null && servers.length() > 0) {
                        val server = servers.getJSONObject(0)
                        address = server.optString("address", "")
                        port = server.optInt("port", 443)
                        val users = server.optJSONArray("users")
                        if (users != null && users.length() > 0) {
                            uuid = users.getJSONObject(0).optString("password", "")
                        }
                    }
                }
                "shadowsocks" -> {
                    val servers = settings?.optJSONArray("servers")
                    if (servers != null && servers.length() > 0) {
                        val server = servers.getJSONObject(0)
                        address = server.optString("address", "")
                        port = server.optInt("port", 443)
                        uuid = server.optString("password", "")
                    }
                }
            }

            if (address.isBlank() || uuid.isBlank()) {
                return Result.failure(IllegalArgumentException("Incomplete outbound config"))
            }

            // استخراج streamSettings
            val networkType = streamSettings?.optString("network", "tcp") ?: "tcp"
            val security = streamSettings?.optString("security", "none") ?: "none"

            val tlsSettings = streamSettings?.optJSONObject("tlsSettings")
            val realitySettings = streamSettings?.optJSONObject("realitySettings")
            val wsSettings = streamSettings?.optJSONObject("wsSettings")
            val grpcSettings = streamSettings?.optJSONObject("grpcSettings")

            val sni = tlsSettings?.optString("serverName", null)
                ?: realitySettings?.optString("serverName", null)
            val fingerprint = tlsSettings?.optString("fingerprint", null)
                ?: realitySettings?.optString("fingerprint", null)

            val host = wsSettings?.optJSONObject("headers")?.optString("Host", null)
                ?: grpcSettings?.optString("authority", null)
            val path = wsSettings?.optString("path", null)
                ?: grpcSettings?.optString("serviceName", null)

            val publicKey = realitySettings?.optString("publicKey", null)
            val shortId = realitySettings?.optString("shortId", null)

            val config = VlessConfig(
                rawLink = link,
                protocol = protocol,
                uuid = uuid,
                address = address,
                port = port,
                sni = sni,
                host = host,
                path = path,
                networkType = networkType,
                security = security,
                fingerprint = fingerprint,
                flow = flow,
                publicKey = publicKey,
                shortId = shortId,
                fm = null,
                alpn = null,
                cs = null,
                remark = targetOutbound.optString("tag", null),
                method = null
            )

            Result.success(config)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        // برای ساخت لینک از JSON، از VlessParser استفاده می‌کنیم
        return VlessParser.buildLink(config)
    }
}