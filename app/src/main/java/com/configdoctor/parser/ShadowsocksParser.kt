package com.configdoctor.parser

import android.net.Uri
import android.util.Base64
import com.configdoctor.model.VlessConfig

object ShadowsocksParser : ConfigParser {
    override fun canParse(link: String): Boolean = link.startsWith("ss://")

    override fun parse(link: String): Result<VlessConfig> {
        return try {
            val trimmed = link.removePrefix("ss://")
            val fragment = trimmed.substringAfter("#", "")
            val mainPart = trimmed.substringBefore("#")

            // فرمت ۱: ss://base64(method:password)@address:port
            // فرمت ۲: ss://base64(method:password@address:port)
            val uri = Uri.parse("ss://$mainPart")
            val userInfo = uri.userInfo
            val host = uri.host
            val port = uri.port

            if (userInfo != null && host != null && port > 0) {
                // فرمت ۱
                val decoded = decodeBase64(userInfo) ?: userInfo
                val parts = decoded.split(":", limit = 2)
                val method = parts.getOrNull(0) ?: ""
                val password = parts.getOrNull(1) ?: ""

                return Result.success(
                    VlessConfig(
                        rawLink = link,
                        protocol = "ss",
                        uuid = password,
                        address = host,
                        port = port,
                        sni = null,
                        host = null,
                        path = null,
                        networkType = "tcp",
                        security = "none",
                        fingerprint = null,
                        flow = null,
                        publicKey = null,
                        shortId = null,
                        fm = null,
                        method = method,
                        remark = fragment
                    )
                )
            } else {
                // فرمت ۲: کل رشته Base64 شده
                val decoded = decodeBase64(mainPart) ?: throw IllegalArgumentException("Invalid SS link")
                val atIndex = decoded.lastIndexOf("@")
                if (atIndex == -1) throw IllegalArgumentException("Invalid SS format")
                
                val methodPass = decoded.substring(0, atIndex)
                val addressPort = decoded.substring(atIndex + 1)
                
                val methodPassParts = methodPass.split(":", limit = 2)
                val method = methodPassParts.getOrNull(0) ?: ""
                val password = methodPassParts.getOrNull(1) ?: ""
                
                val addressParts = addressPort.split(":", limit = 2)
                val address = addressParts.getOrNull(0) ?: ""
                val port = addressParts.getOrNull(1)?.toIntOrNull() ?: 443

                return Result.success(
                    VlessConfig(
                        rawLink = link,
                        protocol = "ss",
                        uuid = password,
                        address = address,
                        port = port,
                        sni = null,
                        host = null,
                        path = null,
                        networkType = "tcp",
                        security = "none",
                        fingerprint = null,
                        flow = null,
                        publicKey = null,
                        shortId = null,
                        fm = null,
                        method = method,
                        remark = fragment
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun buildLink(config: VlessConfig): String {
        val methodPassword = "${config.method ?: "aes-256-gcm"}:${config.uuid}"
        val encoded = Base64.encodeToString(methodPassword.toByteArray(), Base64.NO_WRAP)
        val sb = StringBuilder("ss://$encoded@${config.address}:${config.port}")
        if (!config.remark.isNullOrBlank()) {
            sb.append("#").append(Uri.encode(config.remark))
        }
        return sb.toString()
    }

    private fun decodeBase64(input: String): String? {
        return try {
            val normalized = input.replace('-', '+').replace('_', '/')
            val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
            String(Base64.decode(padded, Base64.DEFAULT))
        } catch (e: Exception) {
            null
        }
    }
}