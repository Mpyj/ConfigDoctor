package com.configdoctor.parser

import android.net.Uri
import com.configdoctor.model.VlessConfig

object TrojanParser : ConfigParser {
    override fun canParse(link: String): Boolean = link.startsWith("trojan://")

    override fun parse(link: String): Result<VlessConfig> {
        return try {
            val uri = Uri.parse(link)
            val password = uri.userInfo ?: throw IllegalArgumentException("Password یافت نشد")
            val address = uri.host ?: throw IllegalArgumentException("آدرس یافت نشد")
            val port = if (uri.port > 0) uri.port else 443
            
            val params = uri.queryParameterNames
            fun getParam(name: String): String? = if (params.contains(name)) uri.getQueryParameter(name) else null

            val config = VlessConfig(
                rawLink = link,
                protocol = "trojan",
                uuid = password, // در تروجان، پسورد جای UUID استفاده می‌شه
                address = address,
                port = port,
                sni = getParam("sni") ?: getParam("peer"),
                host = getParam("host"),
                path = getParam("path"),
                networkType = getParam("type") ?: "tcp",
                security = getParam("security") ?: "tls",
                fingerprint = getParam("fp"),
                flow = getParam("flow"),
                publicKey = getParam("pbk"),
                shortId = getParam("sid"),
                fm = getParam("fm") // ← اضافه شد
            )
            Result.success(config)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        val builder = Uri.Builder()
            .scheme("trojan")
            .authority("${config.uuid}@${config.address}:${config.port}")
            .appendQueryParameter("type", config.networkType)
            .appendQueryParameter("security", config.security)

        config.sni?.let { builder.appendQueryParameter("sni", it) }
        config.host?.let { builder.appendQueryParameter("host", it) }
        config.path?.let { builder.appendQueryParameter("path", it) }
        config.fingerprint?.let { builder.appendQueryParameter("fp", it) }
        config.flow?.let { builder.appendQueryParameter("flow", it) }
        config.publicKey?.let { builder.appendQueryParameter("pbk", it) }
        config.shortId?.let { builder.appendQueryParameter("sid", it) }
        config.fm?.let { builder.appendQueryParameter("fm", it) }

        return builder.build().toString()
    }
}