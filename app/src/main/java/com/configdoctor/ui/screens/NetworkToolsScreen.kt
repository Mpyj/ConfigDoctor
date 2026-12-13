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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.configdoctor.R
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
                title = { Text(stringResource(R.string.network_tools_title), fontWeight = FontWeight.Bold) },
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
            // ─── فرم ورودی ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.network_tools_info), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text(stringResource(R.string.network_tools_target)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.network_tools_port)) },
                        placeholder = { Text(stringResource(R.string.network_tools_port_placeholder)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (target.isBlank()) {
                                errorText = "Address is empty" // این خط با stringResource تو UI مدیریت میشه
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
                                                    Pair(resCode, resCode)
                                                } catch (e: Exception) {
                                                    Pair(-1, -1)
                                                }
                                            }
                                            httpCode = code
                                        }
                                    } else {
                                        errorText = "DNS failed" // مدیریت در UI
                                    }
                                } catch (e: Exception) {
                                    errorText = "Error" // مدیریت در UI
                                }
                                isLoading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF))
                    ) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(stringResource(R.string.network_tools_test), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            errorText?.let {
                // برای پیام‌های خطا از stringResource استفاده می‌کنیم
                val errorMsg = when(it) {
                    "Address is empty" -> stringResource(R.string.network_tools_error_empty)
                    "DNS failed" -> stringResource(R.string.network_tools_error_dns)
                    else -> it
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMsg, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
                }
                Spacer(Modifier.height(16.dp))
            }

            resolvedIp?.let {
                ResultCard(stringResource(R.string.network_tools_resolved_ip), it, Icons.Rounded.Public, Color(0xFF2196F3))
                Spacer(Modifier.height(8.dp))
            }
            pingResult?.let {
                ResultCard(stringResource(R.string.network_tools_rtt), "$it ms", Icons.Rounded.Speed, Color(0xFF4CAF50))
                Spacer(Modifier.height(8.dp))
            }
            portResult?.let {
                ResultCard(
                    stringResource(R.string.network_tools_port_status),
                    if (it) stringResource(R.string.network_tools_port_open) else stringResource(R.string.network_tools_port_closed),
                    Icons.Rounded.Lan,
                    if (it) Color(0xFF4CAF50) else Color(0xFFF44336)
                )
                Spacer(Modifier.height(8.dp))
            }
            httpCode?.let { code ->
                val statusColor = when {
                    code in 200..299 -> Color(0xFF4CAF50)
                    code in 300..399 -> Color(0xFF2196F3)
                    code in 400..499 -> Color(0xFFFFC107)
                    code >= 500 -> Color(0xFFF44336)
                    else -> Color.Gray
                }
                ResultCard(stringResource(R.string.network_tools_http_code), "$code", Icons.Rounded.Http, statusColor)
                Spacer(Modifier.height(8.dp))
                
                val descRes = when {
                    code in 200..299 -> R.string.http_200
                    code in 300..399 -> R.string.http_300
                    code == 400 -> R.string.http_400
                    code == 401 -> R.string.http_401
                    code == 403 -> R.string.http_403
                    code == 404 -> R.string.http_404
                    code == 429 -> R.string.http_429
                    code in 500..599 -> R.string.http_500
                    code == -1 -> R.string.http_minus_1
                    else -> null
                }
                if (descRes != null) {
                    Text(stringResource(descRes), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontWeight = FontWeight.Medium)
                } else {
                    Text(stringResource(R.string.http_unknown, code), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ResultCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, modifier = Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Text(value, fontWeight = FontWeight.Bold, color = color, fontSize = 16.sp)
        }
    }
}