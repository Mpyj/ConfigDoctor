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
    var httpStatus by remember { mutableStateOf<Int?>(null) }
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
                label = { Text("آدرس سایت یا آی‌پی (مثلاً google.com یا 1.1.1.1)") },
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
                    httpStatus = null
                    
                    scope.launch {
                        try {
                            // ۱. حل دامنه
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
                                
                                // ۲. تست Socket (برای چک کردن باز بودن پورت)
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
                                    
                                    // ۳. اگه پورت باز بود، تست HTTP
                                    val scheme = if (port == 443) "https" else "http"
                                    val testUrl = "$scheme://$target"
                                    val status = withContext(Dispatchers.IO) {
                                        try {
                                            val url = URL(testUrl)
                                            val conn = url.openConnection() as HttpURLConnection
                                            conn.connectTimeout = 5000
                                            conn.readTimeout = 5000
                                            conn.requestMethod = "HEAD"
                                            conn.instanceFollowRedirects = false
                                            val code = conn.responseCode
                                            conn.disconnect()
                                            code
                                        } catch (e: Exception) { null }
                                    }
                                    httpStatus = status
                                }
                            } else {
                                errorText = "آدرس قابل حل نیست (DNS شکست خورد)"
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
                Spacer(Modifier.height(16.dp))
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
            if (httpStatus != null) {
                val statusColor = when (httpStatus) {
                    in 200..399 -> Color(0xFF4CAF50)
                    in 400..499 -> Color(0xFFFFC107)
                    else -> Color(0xFFF44336)
                }
                ResultCard("وضعیت HTTP", "$httpStatus", Icons.Rounded.Http, statusColor)
            }
        }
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