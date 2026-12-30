package com.cbastianortizz.iventorybox.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cbastianortizz.iventorybox.BuildConfig
import com.cbastianortizz.iventorybox.R
import com.cbastianortizz.iventorybox.data.AppUpdateManager
import com.cbastianortizz.iventorybox.data.ReleaseInfo
import com.cbastianortizz.iventorybox.data.UpdateCheckResult
import com.cbastianortizz.iventorybox.ui.theme.Amber200
import com.cbastianortizz.iventorybox.ui.theme.Amber50
import com.cbastianortizz.iventorybox.ui.theme.Amber800
import com.cbastianortizz.iventorybox.ui.theme.Sky50
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate500
import com.cbastianortizz.iventorybox.ui.theme.Slate700
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal50
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import com.cbastianortizz.iventorybox.ui.theme.Teal700
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onRequestExportZip: () -> Unit,
    onImportBackupBytes: (ByteArray, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var replaceMode by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var checkingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                onImportBackupBytes(bytes, replaceMode)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // App Info & Existing Logo
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Logo IventoryBOX",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column {
                    Text(
                        text = "IventoryBOX",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = "Versión ${BuildConfig.VERSION_NAME} · 100% Nativa (Room + Compose)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Teal700
                    )
                    Text(
                        text = "Almacenamiento local SQLite 100% offline",
                        fontSize = 11.sp,
                        color = Slate500
                    )
                }
            }
        }

        // App Updates Card (GitHub Releases)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Teal600)
                    Text(
                        text = "Actualizaciones",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                }
                Text(
                    text = "Versión instalada: v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}). Verifica nuevas versiones en GitHub Releases sin desinstalar la app.",
                    fontSize = 12.sp,
                    color = Slate500
                )
                OutlinedButton(
                    onClick = {
                        checkingUpdate = true
                        scope.launch {
                            when (val result = AppUpdateManager.checkForUpdates()) {
                                is UpdateCheckResult.UpToDate ->
                                    onShowMessage("Ya tienes la última versión (v${BuildConfig.VERSION_NAME})")
                                is UpdateCheckResult.UpdateAvailable ->
                                    availableRelease = result.release
                                is UpdateCheckResult.Error ->
                                    onShowMessage("Error al buscar actualizaciones: ${result.message}")
                            }
                            checkingUpdate = false
                        }
                    },
                    enabled = !checkingUpdate,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Teal600),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (checkingUpdate) {
                        CircularProgressIndicator(
                            color = Teal600,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verificando...", fontSize = 13.sp, color = Teal700)
                    } else {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Teal700, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscar actualizaciones", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Teal700)
                    }
                }
            }
        }

        // Camera Permission Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Teal600)
                    Text(
                        text = "Permiso de cámara",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasCameraPermission) Teal50 else Amber50,
                    border = BorderStroke(1.dp, if (hasCameraPermission) Teal600.copy(alpha = 0.25f) else Amber200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasCameraPermission) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (hasCameraPermission) Teal700 else Amber800,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasCameraPermission) {
                                "Cámara autorizada para escaneo QR instantáneo"
                            } else {
                                "Permiso de cámara pendiente o denegado"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (hasCameraPermission) Teal700 else Amber800
                        )
                    }
                }

                if (!hasCameraPermission) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Solicitar permiso", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Abrir ajustes", fontSize = 12.sp, color = Slate700)
                        }
                    }
                }
            }
        }

        // Export ZIP Backup (JSON + Photos)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Exportar respaldo completo (.zip)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Incluye backup.json (artículos, cajas y movimientos) y la carpeta photos/ con todas tus imágenes offline.",
                    fontSize = 12.sp,
                    color = Slate500
                )
                Button(
                    onClick = onRequestExportZip,
                    colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar respaldo .zip", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Import ZIP or legacy JSON Backup
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Importar respaldo (.zip o .json)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Restaura un respaldo .zip (con fotos) o un .json anterior en tu base de datos Room.",
                    fontSize = 12.sp,
                    color = Slate500
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { replaceMode = false },
                        shape = RoundedCornerShape(12.dp),
                        color = if (!replaceMode) Sky50 else Color.White,
                        border = BorderStroke(1.dp, if (!replaceMode) Sky600 else Slate200),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Fusionar datos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!replaceMode) Sky600 else Slate700,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                        )
                    }
                    Surface(
                        onClick = { replaceMode = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (replaceMode) Amber50 else Color.White,
                        border = BorderStroke(1.dp, if (replaceMode) Amber800 else Slate200),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Sobrescribir todo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (replaceMode) Amber800 else Slate700,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/zip", "application/json", "*/*"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Sky600),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, tint = Sky600, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Seleccionar .zip o .json", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Sky600)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    availableRelease?.let { release ->
        AlertDialog(
            onDismissRequest = { if (!downloadingUpdate) availableRelease = null },
            title = {
                Text(
                    text = "Actualización disponible (${release.tagName})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = release.releaseNotes,
                        fontSize = 13.sp,
                        color = Slate700
                    )
                    if (downloadingUpdate) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            color = Teal600,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Descargando APK: ${(downloadProgress * 100).toInt()}%",
                            fontSize = 11.sp,
                            color = Slate500
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        downloadingUpdate = true
                        downloadProgress = 0f
                        scope.launch {
                            val res = AppUpdateManager.downloadAndInstallApk(context, release) { p ->
                                downloadProgress = p
                            }
                            downloadingUpdate = false
                            res.onSuccess { launched ->
                                availableRelease = null
                                if (!launched) {
                                    onShowMessage("Habilita 'Instalar aplicaciones desconocidas' y vuelve a intentar")
                                }
                            }.onFailure { err ->
                                onShowMessage("Error al descargar APK: ${err.message}")
                            }
                        }
                    },
                    enabled = !downloadingUpdate,
                    colors = ButtonDefaults.buttonColors(containerColor = Teal600)
                ) {
                    Text("Descargar e instalar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { availableRelease = null },
                    enabled = !downloadingUpdate
                ) {
                    Text("Más tarde", color = Slate700)
                }
            }
        )
    }
}
