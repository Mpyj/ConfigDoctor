package com.configdoctor.parser

import android.util.Base64
import com.configdoctor.model.VlessConfig
import org.json.JSONObject

object VmessParser : ConfigParser {
    override fun canParse(link: String): Boolean = link.startsWith("vmess://")

    override fun parse(link: String): Result<VlessConfig> {
        return try {
            val base64Part = link.removePrefix("vmess://")
            val decoded = String(Base64.decode(base64Part, Base64.DEFAULT))
            val json = JSONObject(decoded)

            val config = VlessConfig(
                rawLink = link,
                protocol = "vmess",
                uuid = json.getString("id"),
                address = json.getString("add"),
                port = json.getInt("port"),
                sni = json.optString("sni", null),
                host = json.optString("host", null),
                path = json.optString("path", null),
                networkType = json.optString("net", "tcp"),
                security = json.optString("tls", "none"),
                fingerprint = json.optString("fp", null),
                flow = null, // VMess معمولاً flow نداره
                publicKey = null,
                shortId = null,
                fm = null // ← اضافه شد
            )
            Result.success(config)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        val json = JSONObject().apply {
            put("v", "2")
            put("ps", "ConfigDoctor")
            put("add", config.address)
            put("port", config.port.toString())
            put("id", config.uuid)
            put("net", config.networkType)
            put("type", "none")
            put("host", config.host ?: "")
            put("path", config.path ?: "")
            put("tls", config.security)
            put("sni", config.sni ?: "")
        }
        val base64 = Base64.encodeToString(json.toString().toByteArray(), Base64.NO_WRAP)
        return "vmess://$base64"
    }
}