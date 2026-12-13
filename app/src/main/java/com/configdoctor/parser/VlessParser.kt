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
                fm = getParam("fm") // ← حفظ فیلد Fragment
            )
            Result.success(config)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        val builder = Uri.Builder()
            .scheme("vless")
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
        
        // ← حفظ فیلد Fragment در لینک خروجی
        config.fm?.let { builder.appendQueryParameter("fm", it) }

        return builder.build().toString()
    }
}