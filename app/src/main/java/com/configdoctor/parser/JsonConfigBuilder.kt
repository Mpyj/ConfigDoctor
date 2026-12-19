package com.configdoctor.parser

import com.configdoctor.model.VlessConfig
import org.json.JSONObject

object JsonConfigBuilder {
    fun buildJsonFromConfig(config: VlessConfig): String {
        val root = JSONObject()

        // ─── DNS (ساده) ───
        val dns = JSONObject()
        dns.put("tag", "dns-module")
        val dnsServers = org.json.JSONArray()
        dnsServers.put("https://8.8.8.8/dns-query")
        dns.put("servers", dnsServers)
        root.put("dns", dns)

        // ─── Inbounds ───
        val inbounds = org.json.JSONArray()

        val socksInbound = JSONObject()
        socksInbound.put("listen", "127.0.0.1")
        socksInbound.put("port", 10808)
        socksInbound.put("protocol", "socks")
        val socksSettings = JSONObject()
        socksSettings.put("auth", "noauth")
        socksSettings.put("udp", true)
        socksInbound.put("settings", socksSettings)
        socksInbound.put("tag", "socks")
        inbounds.put(socksInbound)

        val tunInbound = JSONObject()
        tunInbound.put("protocol", "tun")
        val tunSettings = JSONObject()
        tunSettings.put("mtu", 1500)
        tunSettings.put("name", "xray0")
        tunInbound.put("settings", tunSettings)
        tunInbound.put("tag", "tun")
        inbounds.put(tunInbound)

        root.put("inbounds", inbounds)

        // ─── Log ───
        val log = JSONObject()
        log.put("loglevel", "warning")
        root.put("log", log)

        // ─── Outbounds ───
        val outbounds = org.json.JSONArray()

        val proxyOutbound = JSONObject()
        proxyOutbound.put("protocol", config.protocol)
        proxyOutbound.put("tag", config.remark ?: "proxy")

        val settings = JSONObject()
        settings.put("address", config.address)
        settings.put("port", config.port)
        settings.put("id", config.uuid)
        settings.put("encryption", "none")
        if (!config.flow.isNullOrBlank()) settings.put("flow", config.flow)
        proxyOutbound.put("settings", settings)

        val streamSettings = JSONObject()
        streamSettings.put("network", config.networkType)
        streamSettings.put("security", config.security)

        if (config.security == "tls" || config.security == "reality") {
            val tlsSettings = JSONObject()
            config.sni?.let { tlsSettings.put("serverName", it) }
            config.fingerprint?.let { tlsSettings.put("fingerprint", it) }
            tlsSettings.put("allowInsecure", false)
            streamSettings.put("tlsSettings", tlsSettings)
        }

        if (config.networkType == "ws") {
            val wsSettings = JSONObject()
            config.path?.let { wsSettings.put("path", it) }
            config.host?.let { wsSettings.put("host", it) }
            streamSettings.put("wsSettings", wsSettings)
        }

        if (config.networkType == "grpc") {
            val grpcSettings = JSONObject()
            config.host?.let { grpcSettings.put("authority", it) }
            config.path?.let { grpcSettings.put("serviceName", it) }
            streamSettings.put("grpcSettings", grpcSettings)
        }

        // 🔴 اضافه کردن FinalMask (fm) به streamSettings
        if (!config.fm.isNullOrBlank()) {
            try {
                val fmJson = JSONObject(config.fm)
                streamSettings.put("fm", fmJson)
            } catch (e: Exception) {
                // اگه JSON نامعتبر بود، نادیده بگیر
            }
        }

        proxyOutbound.put("streamSettings", streamSettings)
        outbounds.put(proxyOutbound)

        val directOutbound = JSONObject()
        directOutbound.put("protocol", "freedom")
        directOutbound.put("tag", "direct")
        outbounds.put(directOutbound)

        val blockOutbound = JSONObject()
        blockOutbound.put("protocol", "blackhole")
        blockOutbound.put("tag", "block")
        outbounds.put(blockOutbound)

        val dnsOutbound = JSONObject()
        dnsOutbound.put("protocol", "dns")
        val dnsOutSettings = JSONObject()
        dnsOutSettings.put("userLevel", 12)
        dnsOutbound.put("settings", dnsOutSettings)
        dnsOutbound.put("tag", "dns-out")
        outbounds.put(dnsOutbound)

        root.put("outbounds", outbounds)

        // ─── Policy ───
        val policy = JSONObject()
        val levels = JSONObject()
        val level0 = JSONObject()
        level0.put("downlinkOnly", 0)
        level0.put("uplinkOnly", 0)
        levels.put("0", level0)
        val level12 = JSONObject()
        level12.put("connIdle", 12)
        level12.put("downlinkOnly", 0)
        level12.put("uplinkOnly", 0)
        levels.put("12", level12)
        policy.put("levels", levels)
        root.put("policy", policy)

        // ─── Routing ───
        val routing = JSONObject()
        routing.put("domainStrategy", "AsIs")
        val rules = org.json.JSONArray()

        val dnsRule = JSONObject()
        dnsRule.put("type", "field")
        dnsRule.put("inboundTag", org.json.JSONArray().put("tun"))
        dnsRule.put("outboundTag", "dns-out")
        dnsRule.put("port", "53")
        rules.put(dnsRule)

        val dnsRule2 = JSONObject()
        dnsRule2.put("type", "field")
        dnsRule2.put("inboundTag", org.json.JSONArray().put("socks"))
        dnsRule2.put("outboundTag", "dns-out")
        dnsRule2.put("port", "53")
        rules.put(dnsRule2)

        val privateRule = JSONObject()
        privateRule.put("type", "field")
        privateRule.put("ip", org.json.JSONArray().put("geoip:private"))
        privateRule.put("outboundTag", "direct")
        rules.put(privateRule)

        routing.put("rules", rules)
        root.put("routing", routing)

        // ─── Remark ───
        root.put("remarks", config.remark ?: "Config_Doctor_Healed")

        return root.toString(2)
    }
}