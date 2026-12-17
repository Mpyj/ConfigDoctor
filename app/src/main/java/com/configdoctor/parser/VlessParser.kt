package com.configdoctor.parser

import android.net.Uri
import com.configdoctor.model.VlessConfig

object VlessParser : ConfigParser {
    override fun canParse(link: String): Boolean = link.startsWith("vless://")

    override fun parse(link: String): Result<VlessConfig> {
        return try {
            val uri = Uri.parse(link)
            val uuid = uri.userInfo ?: throw IllegalArgumentException("UUID یافت نشد")
            val address = uri.host ?: throw IllegalArgumentException("آدرس یافت نشد")
            val port = if (uri.port > 0) uri.port else 443
            
            val params = uri.queryParameterNames
            fun getParam(name: String): String? = if (params.contains(name)) uri.getQueryParameter(name) else null

            val config = VlessConfig(
                rawLink = link,
                protocol = "vless",
                uuid = uuid,
                address = address,
                port = port,
                sni = getParam("sni") ?: getParam("peer"),
                host = getParam("host"),
                path = getParam("path"),
                networkType = getParam("type") ?: "tcp",
                security = getParam("security") ?: "none",
                fingerprint = getParam("fp"),
                flow = getParam("flow"),
                publicKey = getParam("pbk"),
                shortId = getParam("sid"),
                fm = getParam("fm"),
                alpn = getParam("alpn"),
                cs = getParam("cs"),
                remark = uri.fragment,
                // 🔴 فقط این سه فیلد اضافه شد
                fragmentPackets = getParam("fragmentPackets"),
                fragmentLength = getParam("fragmentLength"),
                fragmentInterval = getParam("fragmentInterval")
            )
            Result.success(config)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        val sb = StringBuilder("vless://")
        sb.append(config.uuid).append("@").append(config.address).append(":").append(config.port)
        
        val params = mutableListOf<String>()
        
        params.add("type=${config.networkType}")
        params.add("security=${config.security}")
        params.add("encryption=none")
        params.add("insecure=0")
        params.add("allowInsecure=0")
        
        config.sni?.let { params.add("sni=${Uri.encode(it)}") }
        config.host?.let { params.add("host=${Uri.encode(it)}") }
        config.path?.let { params.add("path=${Uri.encode(it)}") }
        config.fingerprint?.let { params.add("fp=${Uri.encode(it)}") }
        config.flow?.let { params.add("flow=${Uri.encode(it)}") }
        config.publicKey?.let { params.add("pbk=${Uri.encode(it)}") }
        config.shortId?.let { params.add("sid=${Uri.encode(it)}") }
        config.fm?.let { params.add("fm=${Uri.encode(it)}") }
        
        if (!config.alpn.isNullOrBlank()) params.add("alpn=${Uri.encode(config.alpn)}")
        if (!config.cs.isNullOrBlank()) params.add("cs=${Uri.encode(config.cs)}")
        
        // 🔴 فقط این سه خط اضافه شد
        config.fragmentPackets?.let { params.add("fragmentPackets=${Uri.encode(it)}") }
        config.fragmentLength?.let { params.add("fragmentLength=${Uri.encode(it)}") }
        config.fragmentInterval?.let { params.add("fragmentInterval=${Uri.encode(it)}") }

        if (params.isNotEmpty()) {
            sb.append("?").append(params.joinToString("&"))
        }
        
        if (!config.remark.isNullOrBlank()) {
            sb.append("#").append(Uri.encode(config.remark))
        }
        
        return sb.toString()
    }
}