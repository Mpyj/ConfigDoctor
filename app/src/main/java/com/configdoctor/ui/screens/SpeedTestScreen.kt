package com.configdoctor.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.configdoctor.R
import com.configdoctor.diagnose.SpeedResult
import com.configdoctor.diagnose.SpeedTester
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedTestScreen(onBack: () -> Unit) {
    var isTesting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SpeedResult?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var testingPhase by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val animatedProgress by animateFloatAsState(targetValue = progress, label = "speed_progress")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.speed_test_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(24.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // دکمه تست گرد
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF6C63FF), Color(0xFF4A42B3))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (isTesting) testingPhase else stringResource(R.string.speed_test_start),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            if (isTesting) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF6C63FF),
                    trackColor = Color(0xFF6C63FF).copy(alpha = 0.2f)
                )
                Spacer(Modifier.height(8.dp))
                Text(testingPhase, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }

            Spacer(Modifier.height(32.dp))

            if (result != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ResultCard(
                        title = stringResource(R.string.speed_test_download),
                        value = result?.downloadMbps,
                        icon = Icons.Rounded.Download,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.weight(1f)
                    )
                    ResultCard(
                        title = stringResource(R.string.speed_test_upload),
                        value = result?.uploadMbps,
                        icon = Icons.Rounded.Upload,
                        color = Color(0xFF2196F3),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(16.dp))
                
                // نمایش پینگ
                result?.pingMs?.let { ping ->
                    ResultCard(
                        title = "پینگ",
                        value = ping.toFloat(),
                        icon = Icons.Rounded.NetworkCheck,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.fillMaxWidth(),
                        unit = "ms"
                    )
                }
                
                // 🔴 نمایش خطا (اگه بود)
                result?.error?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "خطا: $err",
                        fontSize = 12.sp,
                        color = Color(0xFFF44336),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = {
                    isTesting = true
                    result = null
                    progress = 0f
                    testingPhase = "در حال تست..."
                    scope.launch {
                        result = SpeedTester.testSpeed { p, phase ->
                            progress = p
                            testingPhase = phase
                        }
                        isTesting = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isTesting,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF))
            ) {
                Text(
                    if (isTesting) stringResource(R.string.speed_test_testing) else stringResource(R.string.speed_test_start),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ResultCard(
    title: String,
    value: Float?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    unit: String = "Mbps"
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (value != null) "%.1f".format(value) else "-",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(unit, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}