package com.cbastianortizz.iventorybox.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.cbastianortizz.iventorybox.data.BoxSize
import com.cbastianortizz.iventorybox.data.InventoryItem
import com.cbastianortizz.iventorybox.data.MovementType
import com.cbastianortizz.iventorybox.data.PhotoProcessor
import com.cbastianortizz.iventorybox.data.StockMovement
import com.cbastianortizz.iventorybox.data.StorageBox
import com.cbastianortizz.iventorybox.ui.ScannedQrSheetState
import com.cbastianortizz.iventorybox.ui.theme.Amber800
import com.cbastianortizz.iventorybox.ui.theme.Red50
import com.cbastianortizz.iventorybox.ui.theme.Red600
import com.cbastianortizz.iventorybox.ui.theme.Sky50
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate100
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate400
import com.cbastianortizz.iventorybox.ui.theme.Slate50
import com.cbastianortizz.iventorybox.ui.theme.Slate500
import com.cbastianortizz.iventorybox.ui.theme.Slate700
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal50
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import com.cbastianortizz.iventorybox.ui.theme.Teal700
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun ItemFormDialog(
    initialItem: InventoryItem? = null,
    prefilledQr: String? = null,
    storageBoxes: List<StorageBox>,
    onCreateBox: (
        name: String,
        size: BoxSize,
        customDimensions: String,
        colorHex: String,
        notes: String,
        onCreated: (StorageBox) -> Unit
    ) -> Unit,
    onPrintQrLabel: ((QrLabelRequest) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        qrCode: String,
        tags: String,
        quantity: Int,
        minStock: Int,
        locationBox: String,
        notes: String,
        photoUri: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(initialItem) { mutableStateOf(initialItem?.name ?: "") }
    var qrCode by remember(initialItem, prefilledQr) {
        mutableStateOf(
            initialItem?.qrCode
                ?: prefilledQr
                ?: "inv://c/${UUID.randomUUID()}"
        )
    }
    var locationBox by remember(initialItem) { mutableStateOf(initialItem?.locationBox ?: "") }
    var customQrEdited by remember(initialItem, prefilledQr) { mutableStateOf(false) }
    var tags by remember(initialItem) { mutableStateOf(initialItem?.tags ?: "") }
    var quantityText by remember(initialItem) { mutableStateOf((initialItem?.quantity ?: 1).toString()) }
    var minStockText by remember(initialItem) { mutableStateOf((initialItem?.minStock ?: 1).toString()) }
    var notes by remember(initialItem) { mutableStateOf(initialItem?.notes ?: "") }
    var photoUri by remember(initialItem) { mutableStateOf(initialItem?.photoUri) }
    var processingPhoto by remember { mutableStateOf(false) }
    var showCreateBoxDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            processingPhoto = true
            scope.launch {
                val savedPath = PhotoProcessor.processAndSaveItemPhoto(context, captured)
                if (savedPath != null) photoUri = savedPath
                processingPhoto = false
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = PhotoProcessor.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            processingPhoto = true
            scope.launch {
                val savedPath = PhotoProcessor.processAndSaveItemPhoto(context, uri)
                if (savedPath != null) photoUri = savedPath
                processingPhoto = false
            }
        }
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = PhotoProcessor.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialItem == null) "Nuevo artículo" else "Editar artículo",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Slate500)
                    }
                }

                // Photo capture / gallery section (1:1 uniform #F1F5F9)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ItemPhotoThumbnail(
                                photoUri = photoUri,
                                contentDescription = "Foto del artículo",
                                size = 76.dp,
                                cornerRadius = 14.dp,
                                showCameraHint = true
                            )
                            if (processingPhoto) {
                                CircularProgressIndicator(
                                    color = Teal600,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Foto del artículo (1:1)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate900
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { launchCamera() },
                                    enabled = !processingPhoto,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        tint = Teal700,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cámara", fontSize = 11.sp, color = Teal700)
                                }
                                OutlinedButton(
                                    onClick = { galleryLauncher.launch("image/*") },
                                    enabled = !processingPhoto,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Sky600,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Galería", fontSize = 11.sp, color = Sky600)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del artículo *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Visual StorageBox selector + "+ Crear caja"
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Caja / Recipiente",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700
                        )
                        if (locationBox.isNotBlank()) {
                            Text(
                                text = "Quitar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate500,
                                modifier = Modifier.clickable {
                                    locationBox = ""
                                    if (!customQrEdited && prefilledQr == null) {
                                        qrCode = "inv://c/${UUID.randomUUID()}"
                                    }
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quick "+ Crear caja" card
                        Surface(
                            onClick = { showCreateBoxDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            color = Teal50,
                            border = BorderStroke(1.dp, Teal600),
                            modifier = Modifier.width(96.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AddCircleOutline,
                                    contentDescription = "Crear caja",
                                    tint = Teal700,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "+ Crear caja",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Teal700,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }

                        storageBoxes.forEach { box ->
                            val selected = locationBox.equals(box.name, ignoreCase = true)
                            val accent = parseBoxColor(box.colorHex)
                            Surface(
                                onClick = {
                                    if (selected) {
                                        locationBox = ""
                                        if (!customQrEdited && prefilledQr == null) {
                                            qrCode = "inv://c/${UUID.randomUUID()}"
                                        }
                                    } else {
                                        locationBox = box.name
                                        if (!customQrEdited && box.qrCode.isNotBlank()) {
                                            qrCode = box.qrCode
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Teal50 else Color.White,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) Teal600 else Slate200
                                ),
                                modifier = Modifier.width(126.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BoxSizeVisualPlaceholder(
                                        boxSize = box.size,
                                        accentColor = accent,
                                        containerSize = 36.dp
                                    )
                                    Text(
                                        text = box.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate900,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (box.size == BoxSize.PERSONALIZADA && box.customDimensions.isNotBlank()) {
                                            box.customDimensions
                                        } else {
                                            box.size.label
                                        },
                                        fontSize = 10.sp,
                                        color = Slate500,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = qrCode,
                    onValueChange = {
                        qrCode = it
                        customQrEdited = true
                    },
                    label = { Text("Código QR") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (onPrintQrLabel != null && qrCode.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val sub = listOfNotNull(
                                locationBox.takeIf { it.isNotBlank() },
                                tags.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            onPrintQrLabel(
                                QrLabelRequest(
                                    title = name.ifBlank { "Artículo IventoryBOX" },
                                    subtitle = sub.ifBlank { "Artículo de inventario" },
                                    qrCode = qrCode
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Teal600),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = Teal700,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ver / Imprimir etiqueta QR",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Teal700
                        )
                    }
                }

                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Etiquetas (#)") },
                    placeholder = { Text("#herramienta #taller") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.filter(Char::isDigit) },
                        label = { Text("Cantidad") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStockText,
                        onValueChange = { minStockText = it.filter(Char::isDigit) },
                        label = { Text("Stock mín.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar", color = Slate700)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && !processingPhoto) {
                                onSave(
                                    initialItem?.id,
                                    name,
                                    qrCode,
                                    tags,
                                    quantityText.toIntOrNull() ?: 0,
                                    minStockText.toIntOrNull() ?: 1,
                                    locationBox,
                                    notes,
                                    photoUri
                                )
                            }
                        },
                        enabled = name.isNotBlank() && !processingPhoto,
                        colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showCreateBoxDialog) {
        BoxFormDialog(
            onDismiss = { showCreateBoxDialog = false },
            onSave = { boxName, boxSize, dims, colorHex, boxNotes ->
                onCreateBox(boxName, boxSize, dims, colorHex, boxNotes) { created ->
                    locationBox = created.name
                    if (!customQrEdited && created.qrCode.isNotBlank()) {
                        qrCode = created.qrCode
                    }
                    showCreateBoxDialog = false
                }
            }
        )
    }
}

@Composable
fun BoxFormDialog(
    initialBox: StorageBox? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        size: BoxSize,
        customDimensions: String,
        colorHex: String,
        notes: String
    ) -> Unit
) {
    var name by remember(initialBox) { mutableStateOf(initialBox?.name ?: "") }
    var selectedSize by remember(initialBox) { mutableStateOf(initialBox?.size ?: BoxSize.MEDIANA) }
    var customDimensions by remember(initialBox) { mutableStateOf(initialBox?.customDimensions ?: "") }
    var colorHex by remember(initialBox) { mutableStateOf(initialBox?.colorHex ?: "#0D9488") }
    var notes by remember(initialBox) { mutableStateOf(initialBox?.notes ?: "") }

    val palette = listOf("#0D9488", "#0284C7", "#DC2626", "#D97706", "#7C3AED", "#334155")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialBox == null) "Nueva caja / recipiente" else "Editar caja",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Slate500)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la caja *") },
                    placeholder = { Text("Ej. Caja Herramientas") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Tamaño (placeholder visual)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate700
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoxSize.entries.forEach { sizeOption ->
                        val selected = selectedSize == sizeOption
                        Surface(
                            onClick = { selectedSize = sizeOption },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Teal50 else Slate50,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) Teal600 else Slate200
                            ),
                            modifier = Modifier.width(96.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BoxSizeVisualPlaceholder(
                                    boxSize = sizeOption,
                                    accentColor = parseBoxColor(colorHex),
                                    containerSize = 38.dp
                                )
                                Text(
                                    text = sizeOption.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Teal700 else Slate900,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (selectedSize == BoxSize.PERSONALIZADA) {
                    OutlinedTextField(
                        value = customDimensions,
                        onValueChange = { customDimensions = it },
                        label = { Text("Dimensiones personalizadas") },
                        placeholder = { Text("Ej. 40x30x25 cm") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "Color identificador",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate700
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val isChosen = colorHex.equals(hex, ignoreCase = true)
                        Surface(
                            onClick = { colorHex = hex },
                            shape = CircleShape,
                            color = parseBoxColor(hex),
                            border = if (isChosen) BorderStroke(2.5.dp, Slate900) else null,
                            modifier = Modifier.size(30.dp)
                        ) {
                            if (isChosen) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Ubicación / Notas") },
                    placeholder = { Text("Ej. Estante superior del garaje") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar", color = Slate700)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(name, selectedSize, customDimensions, colorHex, notes)
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannedQrBottomSheet(
    state: ScannedQrSheetState,
    onAdjustStock: (InventoryItem, Int) -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onCreateWithQr: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.matchedBox != null) {
                    BoxSizeVisualPlaceholder(
                        boxSize = state.matchedBox.size,
                        accentColor = parseBoxColor(state.matchedBox.colorHex),
                        containerSize = 42.dp
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Teal50,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = Teal600
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            state.matchedBox != null -> state.matchedBox.name
                            state.matchedItems.isEmpty() -> "QR no registrado"
                            else -> state.matchedItems.first().locationBox.ifBlank { "Código encontrado" }
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = state.code,
                        fontSize = 12.sp,
                        color = Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.matchedItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Este código QR aún no está asociado a ningún artículo en tu base de datos local.",
                            fontSize = 13.sp,
                            color = Slate700
                        )
                        Button(
                            onClick = { onCreateWithQr(state.code) },
                            colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Crear artículo con este QR", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.matchedItems, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ItemPhotoThumbnail(
                                    photoUri = item.photoUri,
                                    contentDescription = item.name,
                                    size = 44.dp,
                                    cornerRadius = 10.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate900,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.tags.isNotBlank()) {
                                        Text(
                                            text = item.tags,
                                            fontSize = 11.sp,
                                            color = Teal700,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (item.isLowStock) {
                                        Text(
                                            text = "Stock bajo (mín. ${item.minStock})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Amber800
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        onClick = { onAdjustStock(item, -1) },
                                        enabled = item.quantity > 0,
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Slate200),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Remove,
                                                contentDescription = "Restar",
                                                tint = Slate700,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.quantity.toString(),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate900,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Surface(
                                        onClick = { onAdjustStock(item, 1) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Teal600,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = "Sumar",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onEditItem(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Slate200),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Editar", fontSize = 11.sp, color = Slate700)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onCreateWithQr(state.code) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Teal600),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Teal600, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Añadir otro artículo a este QR", color = Teal700, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun HistoryModalDialog(
    movements: List<StockMovement>,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = Teal600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Historial reciente",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Slate500)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (movements.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate50, RoundedCornerShape(16.dp))
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = Slate400)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aún no hay movimientos registrados",
                                fontSize = 12.sp,
                                color = Slate500
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(movements, key = { it.id }) { mov ->
                            val (badgeBg, badgeFg, deltaLabel) = when (mov.type) {
                                MovementType.IN -> Triple(Teal50, Teal700, "+${mov.delta}")
                                MovementType.OUT -> Triple(Red50, Red600, "${mov.delta}")
                                MovementType.ADJUST -> Triple(Sky50, Sky600, "Ajuste")
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate100)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mov.itemName.ifBlank { "Artículo" },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${mov.note} · ${dateFormat.format(Date(mov.createdAt))}",
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = badgeBg
                                    ) {
                                        Text(
                                            text = deltaLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
