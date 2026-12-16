package com.configdoctor.parser

import com.configdoctor.model.VlessConfig
import org.json.JSONObject

object JsonConfigParser : ConfigParser {
    override fun canParse(link: String): Boolean = link.trim().startsWith("{")

    override fun parse(link: String): Result<VlessConfig> {
        return try {
            val root = JSONObject(link)
            val outbounds = root.optJSONArray("outbounds")
                ?: return Result.failure(IllegalArgumentException("No outbounds found"))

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

            var address = ""
            var port = 443
            var uuid = ""
            var flow: String? = null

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

            if (address.isBlank()) {
                address = settings?.optString("address", "") ?: ""
                port = settings?.optInt("port", 443) ?: 443
                uuid = settings?.optString("id", "") ?: ""
                flow = settings?.optString("flow", null)
            }

            if (address.isBlank()) {
                val servers = settings?.optJSONArray("servers")
                if (servers != null && servers.length() > 0) {
                    val server = servers.getJSONObject(0)
                    address = server.optString("address", "")
                    port = server.optInt("port", 443)
                    uuid = server.optString("password", "")
                }
            }

            if (address.isBlank() || uuid.isBlank()) {
                return Result.failure(IllegalArgumentException("Incomplete outbound config"))
            }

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

            val host = wsSettings?.optString("host", null)
                ?: wsSettings?.optJSONObject("headers")?.optString("Host", null)
                ?: grpcSettings?.optString("authority", null)
            val path = wsSettings?.optString("path", null)
                ?: grpcSettings?.optString("serviceName", null)

            val publicKey = realitySettings?.optString("publicKey", null)
            val shortId = realitySettings?.optString("shortId", null)

            // 🔴 خواندن remark از ریشه JSON (اولویت اول)، اگه نبود از tag
            val remark = root.optString("remarks", null)?.takeIf { it.isNotBlank() }
                ?: targetOutbound.optString("tag", null)?.takeIf { it.isNotBlank() }
                ?: "Config_Doctor_Healed"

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
                remark = remark,
                method = null
            )

            Result.success(config)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        return VlessParser.buildLink(config)
    }
}