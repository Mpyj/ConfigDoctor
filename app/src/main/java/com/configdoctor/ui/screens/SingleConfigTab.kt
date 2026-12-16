package com.configdoctor.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.configdoctor.MainActivity
import com.configdoctor.R
import com.configdoctor.data.AppDatabase
import com.configdoctor.data.HistoryEntity
import com.configdoctor.diagnose.DiagnosisResult
import com.configdoctor.diagnose.Diagnostician
import com.configdoctor.diagnose.OverallStatus
import com.configdoctor.parser.ConfigParserFactory
import com.configdoctor.parser.JsonConfigBuilder
import com.configdoctor.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleConfigTab(activity: MainActivity, isDarkTheme: Boolean) {
    var link by remember { mutableStateOf("") }
    var diagnosisResult by remember { mutableStateOf<DiagnosisResult?>(null) }
    var healedOutput by remember { mutableStateOf<String?>(null) } // ← خروجی نهایی (VLESS یا JSON)
    var outputFormat by remember { mutableStateOf("VLESS") } // ← فرمت خروجی
    var errorText by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isHealing by remember { mutableStateOf(false) }
    var healingProgressList by remember { mutableStateOf<List<String>>(emptyList()) }
    var showHealDialog by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showHealedQr by remember { mutableStateOf(false) }
    var isJsonInput by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val context = activity.applicationContext
    val scrollState = rememberScrollState()

    val db = remember { AppDatabase.getDatabase(context) }
    val historyDao = db.historyDao()
    val historyList by historyDao.getAll().collectAsState(initial = emptyList())

    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1500, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "rotation"
    )

    val textColor = if (isDarkTheme) Color.White else Color.Black
    val subTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color.Gray

    fun addProgress(msg: String) {
        scope.launch(Dispatchers.Main) {
            healingProgressList = (healingProgressList + msg).takeLast(5)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.config_link), fontSize = 14.sp, color = subTextColor, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        placeholder = { Text("vless://... یا JSON", color = subTextColor) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(onClick = { showQrScanner = true }) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "QR", tint = Color(0xFF6C63FF))
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6C63FF),
                            unfocusedBorderColor = subTextColor.copy(alpha = 0.3f),
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            cursorColor = Color(0xFF6C63FF)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (link.isBlank()) {
                        errorText = "Link is empty"
                        return@Button
                    }
                    // تشخیص JSON بودن ورودی
                    isJsonInput = link.trim().startsWith("{")
                    
                    isLoading = true
                    diagnosisResult = null
                    healedOutput = null
                    errorText = null
                    healingProgressList = emptyList()
                    scope.launch {
                        val parsed = ConfigParserFactory.parse(link)
                        parsed.fold(
                            onSuccess = { config ->
                                try {
                                    val diag = Diagnostician.diagnose(activity, config)
                                    diagnosisResult = diag
                                    historyDao.insert(HistoryEntity(
                                        link = link, timestamp = System.currentTimeMillis(), status = diag.overallStatus.name,
                                        outputIp = diag.outputIp, outputCountry = diag.outputCountry, realDelayMs = diag.realDelayMs,
                                        packetLossPercent = diag.packetLoss?.lossPercent, jitterMs = diag.packetLoss?.jitterMs, avgPingMs = diag.packetLoss?.avgLatencyMs
                                    ))
                                } catch (e: Exception) { errorText = "Error: ${e.message}" }
                            },
                            onFailure = { errorText = "Parse error: ${it.message}" }
                        )
                        isLoading = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isLoading && !isHealing && link.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF))
            ) {
                if (isLoading) {
                    Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(24.dp).rotate(rotation))
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (isLoading) stringResource(R.string.diagnosing) else stringResource(R.string.start_diagnose), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            if (historyList.isNotEmpty()) {
                OutlinedButton(
                    onClick = { showHistory = !showHistory },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subTextColor.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = textColor)
                    Spacer(Modifier.width(8.dp))
                    Text(if (showHistory) stringResource(R.string.hide_history) else stringResource(R.string.show_history, historyList.size), color = textColor)
                }
            }

            AnimatedVisibility(visible = showHistory) {
                HistorySection(historyList = historyList, onClear = { scope.launch { historyDao.clearAll() } }, isDarkTheme = isDarkTheme)
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedVisibility(visible = errorText != null) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFD32F2F)), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Error, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(errorText ?: "", color = Color.White, fontSize = 14.sp)
                    }
                }
            }

            AnimatedVisibility(visible = diagnosisResult == null && !isLoading && errorText == null) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Troubleshoot, contentDescription = null, modifier = Modifier.size(100.dp), tint = subTextColor.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(stringResource(R.string.ready_to_diagnose), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = subTextColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(R.string.ready_desc), textAlign = TextAlign.Center, fontSize = 14.sp, color = subTextColor.copy(alpha = 0.7f))
                }
            }

            AnimatedVisibility(visible = diagnosisResult != null) {
                Column {
                    val res = diagnosisResult!!
                    StatusCard(res = res, isDarkTheme = isDarkTheme)
                    Spacer(modifier = Modifier.height(16.dp))
                    DetailGrid(res, isDarkTheme)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("result", res.summary))
                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF6C63FF))
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF6C63FF))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.copy), color = Color(0xFF6C63FF))
                        }

                        if (res.overallStatus != OverallStatus.HEALTHY) {
                            Button(
                                onClick = { showHealDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !isHealing
                            ) {
                                if (isHealing) {
                                    Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp).rotate(rotation))
                                } else {
                                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.heal))
                                }
                            }
                        }
                    }

                    // کارت ترمیم حرفه‌ای
                    AnimatedVisibility(visible = isHealing) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDarkTheme) Color(0xFF16213E) else Color.White),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(40.dp).background(Color(0xFF6C63FF).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Build, contentDescription = null, tint = Color(0xFF6C63FF), modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("ترمیم هوشمند در حال اجراست", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = textColor)
                                        Text("لطفاً صبر کنید...", fontSize = 12.sp, color = subTextColor)
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFF6C63FF), strokeWidth = 2.dp)
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Gray.copy(alpha = 0.2f))
                                Spacer(modifier = Modifier.height(12.dp))
                                healingProgressList.takeLast(5).forEachIndexed { index, msg ->
                                    val isLast = index == healingProgressList.takeLast(5).lastIndex
                                    val icon = when {
                                        msg.contains("پورت") -> Icons.Rounded.SettingsEthernet
                                        msg.contains("IP") || msg.contains("کلودفلر") -> Icons.Rounded.Public
                                        msg.contains("MTU") -> Icons.Rounded.NetworkCheck
                                        msg.contains("آپلود") -> Icons.Rounded.Upload
                                        msg.contains("پایداری") || msg.contains("Real Delay") -> Icons.Rounded.Speed
                                        msg.contains("✅") || msg.contains("بهتر") -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.ChevronLeft
                                    }
                                    val color = if (isLast) Color(0xFF6C63FF) else subTextColor
                                    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = msg, fontSize = 12.sp,
                                            color = if (isLast) textColor else subTextColor,
                                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // لینک ترمیم شده (با نمایش فرمت انتخابی)
            AnimatedVisibility(visible = healedOutput != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.heal_success), fontWeight = FontWeight.Bold, color = Color.White)
                            Spacer(modifier = Modifier.weight(1f))
                            // نمایش فرمت خروجی
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    outputFormat,
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(color = Color.White.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            SelectionContainer { Text(text = healedOutput ?: "", fontSize = 12.sp, color = Color.White, modifier = Modifier.padding(8.dp)) }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("healed_output", healedOutput))
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "لینک کپی شد!",
                                            actionLabel = "مشاهده QR",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) showHealedQr = true
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("کپی", color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
                            }
                            
                            OutlinedButton(
                                onClick = { showHealedQr = true },
                                modifier = Modifier.weight(1f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White)
                            ) {
                                Icon(Icons.Rounded.QrCode, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // دیالوگ ترمیم
    if (showHealDialog && diagnosisResult != null) {
        HealModeDialog(
            onDismiss = { showHealDialog = false },
            onQuick = {
                // ترمیم سریع با خروجی VLESS
                showHealDialog = false
                isHealing = true
                healingProgressList = emptyList()
                outputFormat = "VLESS"
                addProgress("شروع ترمیم سریع...")
                scope.launch {
                    val res = diagnosisResult!!
                    val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.QUICK) { p -> addProgress(p) }
                    if (healedConfig != null) {
                        healedOutput = ConfigParserFactory.buildLink(healedConfig)
                        historyDao.insert(HistoryEntity(link = healedOutput!!, timestamp = System.currentTimeMillis(), status = "HEALED", outputIp = res.outputIp, outputCountry = res.outputCountry, realDelayMs = res.realDelayMs, packetLossPercent = res.packetLoss?.lossPercent, jitterMs = res.packetLoss?.jitterMs, avgPingMs = res.packetLoss?.avgLatencyMs))
                    } else { errorText = "No healthy path found." }
                    isHealing = false
                }
            },
            onDeep = {
                // ترمیم کامل با خروجی VLESS
                showHealDialog = false
                isHealing = true
                healingProgressList = emptyList()
                outputFormat = "VLESS"
                addProgress("شروع ترمیم کامل...")
                scope.launch {
                    val res = diagnosisResult!!
                    val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.DEEP) { p -> addProgress(p) }
                    if (healedConfig != null) {
                        healedOutput = ConfigParserFactory.buildLink(healedConfig)
                        historyDao.insert(HistoryEntity(link = healedOutput!!, timestamp = System.currentTimeMillis(), status = "HEALED", outputIp = res.outputIp, outputCountry = res.outputCountry, realDelayMs = res.realDelayMs, packetLossPercent = res.packetLoss?.lossPercent, jitterMs = res.packetLoss?.jitterMs, avgPingMs = res.packetLoss?.avgLatencyMs))
                    } else { errorText = "No healthy path found." }
                    isHealing = false
                }
            },
            isJsonInput = isJsonInput,
            onQuickJson = {
                // ترمیم سریع با خروجی JSON
                showHealDialog = false
                isHealing = true
                healingProgressList = emptyList()
                outputFormat = "JSON"
                addProgress("شروع ترمیم سریع (JSON)...")
                scope.launch {
                    val res = diagnosisResult!!
                    val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.QUICK) { p -> addProgress(p) }
                    if (healedConfig != null) {
                        healedOutput = JsonConfigBuilder.buildJsonFromConfig(healedConfig)
                        historyDao.insert(HistoryEntity(link = healedOutput!!, timestamp = System.currentTimeMillis(), status = "HEALED", outputIp = res.outputIp, outputCountry = res.outputCountry, realDelayMs = res.realDelayMs, packetLossPercent = res.packetLoss?.lossPercent, jitterMs = res.packetLoss?.jitterMs, avgPingMs = res.packetLoss?.avgLatencyMs))
                    } else { errorText = "No healthy path found." }
                    isHealing = false
                }
            },
            onDeepJson = {
                // ترمیم کامل با خروجی JSON
                showHealDialog = false
                isHealing = true
                healingProgressList = emptyList()
                outputFormat = "JSON"
                addProgress("شروع ترمیم کامل (JSON)...")
                scope.launch {
                    val res = diagnosisResult!!
                    val healedConfig = Diagnostician.healConfig(activity, res.config, Diagnostician.HealMode.DEEP) { p -> addProgress(p) }
                    if (healedConfig != null) {
                        healedOutput = JsonConfigBuilder.buildJsonFromConfig(healedConfig)
                        historyDao.insert(HistoryEntity(link = healedOutput!!, timestamp = System.currentTimeMillis(), status = "HEALED", outputIp = res.outputIp, outputCountry = res.outputCountry, realDelayMs = res.realDelayMs, packetLossPercent = res.packetLoss?.lossPercent, jitterMs = res.packetLoss?.jitterMs, avgPingMs = res.packetLoss?.avgLatencyMs))
                    } else { errorText = "No healthy path found." }
                    isHealing = false
                }
            }
        )
    }

    if (showQrScanner) {
        QrScannerDialog(onDismiss = { showQrScanner = false }, onResult = { scannedLink ->
            link = scannedLink
            Toast.makeText(context, "Config scanned", Toast.LENGTH_SHORT).show()
        })
    }

    if (showHealedQr && healedOutput != null) {
        QrCodeGeneratorDialog(
            link = healedOutput!!,
            onDismiss = { showHealedQr = false }
        )
    }
}