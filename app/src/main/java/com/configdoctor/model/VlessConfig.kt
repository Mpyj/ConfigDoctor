package com.configdoctor.model

data class VlessConfig(
    val rawLink: String,
    val protocol: String = "vless",
    val uuid: String,
    val address: String,
    val port: Int,
    val sni: String?,
    val host: String?,
    val path: String?,
    val networkType: String,
    val security: String,
    val fingerprint: String?,
    val flow: String?,
    val publicKey: String?,
    val shortId: String?,
    val fm: String?,
    val alpn: String? = null,
    val cs: String? = null,
    val remark: String? = null,
    val method: String? = null // ← جدید: برای Shadowsocks
)