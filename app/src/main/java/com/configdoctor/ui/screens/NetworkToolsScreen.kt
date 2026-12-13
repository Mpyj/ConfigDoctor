package com.configdoctor.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Socket
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkToolsScreen(onBack: () -> Unit) {
    var target by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("443") }
    var isLoading by remember { mutableStateOf(false) }
    
    var resolvedIp by remember { mutableStateOf<String?>(null) }
    var pingResult by remember { mutableStateOf<Long?>(null) }
    var portResult by remember { mutableStateOf<Boolean?>(null) }
    var httpCode by remember { mutableStateOf<Int?>(null) }
    var httpDesc by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ابزارهای شبکه", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = { Text("آدرس سایت یا آی‌پی") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            
            Spacer(Modifier.height(8.dp))
            
            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                label = { Text("پورت (اختیاری)") },
                placeholder = { Text("پیش‌فرض: 443") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    if (target.isBlank()) {
                        errorText = "لطفاً یک آدرس وارد کنید"
                        return@Button
                    }
                    
                    isLoading = true
                    errorText = null
                    resolvedIp = null
                    pingResult = null
                    portResult = null
                    httpCode = null
                    httpDesc = null
                    
                    scope.launch {
                        try {
                            val ip = withContext(Dispatchers.IO) {
                                try {
                                    val addresses = InetAddress.getAllByName(target)
                                    val ipv4 = addresses.firstOrNull { it is Inet4Address }
                                    (ipv4 ?: addresses.firstOrNull())?.hostAddress
                                } catch (e: Exception) { null }
                            }
                            
                            resolvedIp = ip
                            
                            if (ip != null) {
                                val port = if (portText.isBlank()) 443 else portText.toIntOrNull() ?: 443
                                
                                // ۱. تست باز بودن پورت با Socket
                                val start = System.currentTimeMillis()
                                val isPortOpen = withContext(Dispatchers.IO) {
                                    try {
                                        Socket().use { socket ->
                                            socket.connect(java.net.InetSocketAddress(ip, port), 3000)
                                            true
                                        }
                                    } catch (e: Exception) { false }
                                }
                                
                                portResult = isPortOpen
                                
                                if (isPortOpen) {
                                    pingResult = System.currentTimeMillis() - start
                                    
                                    // ۲. اگه پورت باز بود، وضعیت HTTP رو چک کن
                                    val scheme = if (port == 443) "https" else "http"
                                    val testUrl = "$scheme://$target"
                                    
                                    val (code, desc) = withContext(Dispatchers.IO) {
                                        try {
                                            val url = URL(testUrl)
                                            val conn = url.openConnection() as HttpURLConnection
                                            conn.connectTimeout = 5000
                                            conn.readTimeout = 5000
                                            conn.requestMethod = "HEAD"
                                            conn.instanceFollowRedirects = false
                                            val resCode = conn.responseCode
                                            conn.disconnect()
                                            Pair(resCode, getHttpDescription(resCode))
                                        } catch (e: Exception) {
                                            Pair(-1, "خطا در برقراری ارتباط HTTP (ممکن است سایت HTTP را مسدود کرده باشد)")
                                        }
                                    }
                                    httpCode = code
                                    httpDesc = desc
                                }
                            } else {
                                errorText = "آدرس قابل حل نیست"
                            }
                        } catch (e: Exception) {
                            errorText = "خطا: ${e.message}"
                        }
                        isLoading = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF))
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("تست کن", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(24.dp))

            errorText?.let {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFD32F2F)), modifier = Modifier.fillMaxWidth()) {
                    Text(it, color = Color.White, modifier = Modifier.padding(12.dp))
                }
            }

            if (resolvedIp != null) {
                ResultCard("آی‌پی حل‌شده", resolvedIp!!, Icons.Rounded.Public, Color(0xFF2196F3))
                Spacer(Modifier.height(8.dp))
            }
            if (pingResult != null) {
                ResultCard("تأخیر (TCP RTT)", "$pingResult ms", Icons.Rounded.Speed, Color(0xFF4CAF50))
                Spacer(Modifier.height(8.dp))
            }
            if (portResult != null) {
                ResultCard("وضعیت پورت", if (portResult!!) "باز" else "بسته", Icons.Rounded.Lan, if (portResult!!) Color(0xFF4CAF50) else Color(0xFFF44336))
                Spacer(Modifier.height(8.dp))
            }
            if (httpCode != null) {
                val statusColor = when {
                    httpCode in 200..299 -> Color(0xFF4CAF50)
                    httpCode in 300..399 -> Color(0xFF2196F3)
                    httpCode in 400..499 -> Color(0xFFFFC107)
                    httpCode >= 500 -> Color(0xFFF44336)
                    else -> Color.Gray
                }
                ResultCard("کد HTTP", "${httpCode}", Icons.Rounded.Http, statusColor)
                Spacer(Modifier.height(8.dp))
                Text(httpDesc ?: "", fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// تابع توضیح وضعیت HTTP
fun getHttpDescription(code: Int): String {
    return when {
        code in 200..299 -> "✅ موفق: سایت در دسترس است و به درخواست پاسخ داده است."
        code in 300..399 -> "↪️ تغییر مسیر (Redirect): سایت شما را به آدرس دیگری هدایت می‌کند."
        code == 400 -> "❌ درخواست بد (Bad Request): مشکل از ارسال درخواست شماست."
        code == 401 -> "🔒 غیرمجاز (Unauthorized): نیاز به احراز هویت دارد."
        code == 403 -> "🚫 فوربیدن (Forbidden): دسترسی شما به این محتوا مسدود شده است (احتمالاً فیلتر)."
        code == 404 -> "❓ پیدا نشد (Not Found): صفحه‌ای که خواستید وجود ندارد."
        code == 429 -> "⏳ درخواست بیش از حد: ربات تشخیص داده شد."
        code in 500..599 -> "🔥 خطای سرور (Server Error): سرور سایت دچار مشکل شده است."
        code == -1 -> "🔌 اتصال HTTP برقرار نشد (ممکن است سایت HTTP را مسدود کرده باشد)"
        else -> "کد ناشناخته: $code"
    }
}

@Composable
private fun ResultCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, modifier = Modifier.weight(1f), fontSize = 14.sp, color = Color.Gray)
            Text(value, fontWeight = FontWeight.Bold, color = color, fontSize = 16.sp)
        }
    }
}