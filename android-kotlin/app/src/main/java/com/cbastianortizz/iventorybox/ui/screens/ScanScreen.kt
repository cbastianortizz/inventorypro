package com.cbastianortizz.iventorybox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cbastianortizz.iventorybox.ui.components.QrScannerBox
import com.cbastianortizz.iventorybox.ui.theme.Amber600
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate400
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import kotlinx.coroutines.delay

enum class ScanMode(val label: String) {
    DETAIL("Detalle"),
    QUICK_ADD("+1 Rápido"),
    QUICK_SUBTRACT("-1 Rápido")
}

@Composable
fun ScanScreen(
    scannerPaused: Boolean,
    quickScanFeedback: String?,
    onClearQuickFeedback: () -> Unit,
    onQrDetected: (String) -> Unit,
    onQuickScan: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var manualCode by remember { mutableStateOf("") }
    var scanMode by remember { mutableStateOf(ScanMode.DETAIL) }

    LaunchedEffect(quickScanFeedback) {
        if (quickScanFeedback != null) {
            delay(2500L)
            onClearQuickFeedback()
        }
    }

    val handleCode: (String) -> Unit = { code ->
        when (scanMode) {
            ScanMode.DETAIL -> onQrDetected(code)
            ScanMode.QUICK_ADD -> onQuickScan(code, 1)
            ScanMode.QUICK_SUBTRACT -> onQuickScan(code, -1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF020617))
    ) {
        QrScannerBox(
            paused = scannerPaused,
            onQrScanned = handleCode,
            modifier = Modifier.fillMaxSize(),
            torchBottomPadding = 96.dp
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Scan mode selector: Detalle | +1 Rápido | -1 Rápido
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Slate900.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScanMode.entries.forEach { mode ->
                        val selected = scanMode == mode
                        val pillColor = when {
                            !selected -> Color.Transparent
                            mode == ScanMode.QUICK_ADD -> Teal600
                            mode == ScanMode.QUICK_SUBTRACT -> Amber600
                            else -> Sky600
                        }
                        Surface(
                            onClick = { scanMode = mode },
                            shape = RoundedCornerShape(999.dp),
                            color = pillColor
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) Color.White else Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (quickScanFeedback != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Teal600.copy(alpha = 0.94f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = quickScanFeedback,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Surface(
            color = Color.White.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it },
                        placeholder = {
                            Text(
                                "O ingresa código QR (ej. inv://c/...)",
                                fontSize = 12.sp,
                                color = Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Teal600,
                            unfocusedBorderColor = Slate200
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val code = manualCode.trim()
                            if (code.isNotEmpty()) {
                                handleCode(code)
                                manualCode = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Sky600),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text("Abrir", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
