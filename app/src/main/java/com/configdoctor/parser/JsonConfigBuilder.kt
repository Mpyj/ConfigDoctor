package com.configdoctor.parser

import com.configdoctor.model.VlessConfig
import org.json.JSONArray
import org.json.JSONObject

object JsonConfigBuilder {
    fun buildJsonFromConfig(config: VlessConfig): String {
        val root = JSONObject()

        // ساخت outbound
        val outbound = JSONObject()
        outbound.put("protocol", config.protocol)
        outbound.put("tag", config.remark ?: "proxy")

        val settings = JSONObject()
        settings.put("address", config.address)
        settings.put("port", config.port)
        settings.put("id", config.uuid)
        settings.put("encryption", "none")

        // اضافه کردن flow اگه بود
        if (!config.flow.isNullOrBlank()) {
            settings.put("flow", config.flow)
        }

        outbound.put("settings", settings)

        val streamSettings = JSONObject()
        streamSettings.put("network", config.networkType)
        streamSettings.put("security", config.security)

        // TLS settings
        if (config.security == "tls" || config.security == "reality") {
            val tlsSettings = JSONObject()
            config.sni?.let { tlsSettings.put("serverName", it) }
            config.fingerprint?.let { tlsSettings.put("fingerprint", it) }
            tlsSettings.put("allowInsecure", false)
            streamSettings.put("tlsSettings", tlsSettings)
        }

        // WS settings
        if (config.networkType == "ws") {
            val wsSettings = JSONObject()
            config.path?.let { wsSettings.put("path", it) }
            config.host?.let { wsSettings.put("host", it) }
            streamSettings.put("wsSettings", wsSettings)
        }

        // gRPC settings
        if (config.networkType == "grpc") {
            val grpcSettings = JSONObject()
            config.host?.let { grpcSettings.put("authority", it) }
            config.path?.let { grpcSettings.put("serviceName", it) }
            streamSettings.put("grpcSettings", grpcSettings)
        }

        outbound.put("streamSettings", streamSettings)

        // ساخت آرایه outbounds
        val outbounds = JSONArray()
        outbounds.put(outbound)
        root.put("outbounds", outbounds)

        return root.toString(2)
    }
}