package com.configdoctor.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HealModeDialog(
    onDismiss: () -> Unit,
    onQuick: () -> Unit,
    onDeep: () -> Unit,
    isJsonInput: Boolean = false,
    onQuickJson: (() -> Unit)? = null,
    onDeepJson: (() -> Unit)? = null
) {
    var selectedFormat by remember { mutableStateOf("VLESS") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب حالت ترمیم", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "• حالت سریع: فقط ۲-۳ ثانیه.\n• حالت کامل: دقیق‌ترین (تا ۳۰ ثانیه).",
                    fontSize = 13.sp
                )

                // انتخاب فرمت خروجی (فقط اگه ورودی JSON بود)
                if (isJsonInput && onQuickJson != null && onDeepJson != null) {
                    Spacer(Modifier.height(16.dp))
                    Text("فرمت خروجی:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedFormat == "VLESS",
                            onClick = { selectedFormat = "VLESS" }
                        )
                        Text("لینک VLESS (برای v2rayNG)")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedFormat == "JSON",
                            onClick = { selectedFormat = "JSON" }
                        )
                        Text("JSON (برای sing-box / Xray)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (isJsonInput && selectedFormat == "JSON" && onQuickJson != null) {
                    onQuickJson()
                } else {
                    onQuick()
                }
            }) { Text("ترمیم سریع") }
        },
        dismissButton = {
            Button(onClick = {
                if (isJsonInput && selectedFormat == "JSON" && onDeepJson != null) {
                    onDeepJson()
                } else {
                    onDeep()
                }
            }) { Text("ترمیم کامل") }
        }
    )
}