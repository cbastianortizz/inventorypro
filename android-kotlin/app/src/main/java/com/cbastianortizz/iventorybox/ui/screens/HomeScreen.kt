package com.cbastianortizz.iventorybox.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cbastianortizz.iventorybox.data.InventoryItem
import com.cbastianortizz.iventorybox.ui.LastScanInfo
import com.cbastianortizz.iventorybox.ui.components.ItemPhotoThumbnail
import com.cbastianortizz.iventorybox.ui.components.QrScannerBox
import com.cbastianortizz.iventorybox.ui.theme.Amber50
import com.cbastianortizz.iventorybox.ui.theme.Amber800
import com.cbastianortizz.iventorybox.ui.theme.Sky200
import com.cbastianortizz.iventorybox.ui.theme.Sky50
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate100
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate400
import com.cbastianortizz.iventorybox.ui.theme.Slate50
import com.cbastianortizz.iventorybox.ui.theme.Slate500
import com.cbastianortizz.iventorybox.ui.theme.Slate700
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal200
import com.cbastianortizz.iventorybox.ui.theme.Teal50
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import com.cbastianortizz.iventorybox.ui.theme.Teal700

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    searchQuery: String,
    selectedTag: String?,
    selectedBox: String?,
    lowStockOnly: Boolean,
    availableBoxes: List<String>,
    availableTags: List<String>,
    filteredItems: List<InventoryItem>,
    lastScan: LastScanInfo?,
    scannerPaused: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSelectBox: (String?) -> Unit,
    onSetLowStockOnly: (Boolean) -> Unit,
    onClearFilters: () -> Unit,
    onQrDetected: (String) -> Unit,
    onAdjustStock: (InventoryItem, Int) -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onOpenAddItem: () -> Unit,
    onOpenAllStock: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var manualCode by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }

    val hasFilterCriteria = selectedTag != null || selectedBox != null || lowStockOnly
    val hasActiveSearch = searchQuery.isNotBlank() || hasFilterCriteria

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search bar + real filter bottom sheet trigger
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        "Buscar objeto, #etiqueta o ID...",
                        fontSize = 13.sp,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = Slate400,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Teal600,
                    unfocusedBorderColor = Slate200
                ),
                modifier = Modifier.weight(1f)
            )

            Surface(
                onClick = { showFilterSheet = true },
                shape = RoundedCornerShape(16.dp),
                color = if (hasFilterCriteria) Teal50 else Color.White,
                border = BorderStroke(1.dp, if (hasFilterCriteria) Teal600 else Slate200),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Abrir filtros",
                        tint = if (hasFilterCriteria) Teal700 else Slate700
                    )
                }
            }
        }

        if (hasActiveSearch) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredItems.size} resultado(s)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate500
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Ver en Inventario",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Teal700,
                                modifier = Modifier.clickable { onOpenAllStock() }
                            )
                            Text(
                                text = "Limpiar",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Sky600,
                                modifier = Modifier.clickable { onClearFilters() }
                            )
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Slate50, RoundedCornerShape(12.dp))
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No se encontraron artículos con ese criterio.",
                                fontSize = 12.sp,
                                color = Slate500
                            )
                        }
                    } else {
                        filteredItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate100)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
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
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.locationBox.isNotBlank()) {
                                            Text(
                                                text = item.locationBox,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Teal700,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (item.tags.isNotBlank()) {
                                            Text(
                                                text = item.tags,
                                                fontSize = 10.sp,
                                                color = Slate400,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            onClick = { onAdjustStock(item, -1) },
                                            enabled = item.quantity > 0,
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, Slate200),
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.Remove,
                                                    contentDescription = "Restar",
                                                    tint = Slate700,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.quantity.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900,
                                            modifier = Modifier.width(24.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        Surface(
                                            onClick = { onAdjustStock(item, 1) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = Teal600,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.Add,
                                                    contentDescription = "Sumar",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onEditItem(item) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Editar",
                                                tint = Slate500,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Native CameraX QR Scanner
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Teal200),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                QrScannerBox(
                    paused = scannerPaused || showFilterSheet,
                    onQrScanned = onQrDetected,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Manual QR input row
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
                            onQrDetected(code)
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

            // Status / Last Scan card
            Surface(
                onClick = {
                    lastScan?.qrCode?.let { onQrDetected(it) }
                },
                enabled = lastScan?.qrCode != null,
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Teal200.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (lastScan != null) Teal50 else Slate100,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = if (lastScan != null) Teal600 else Slate400,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lastScan?.title ?: "Listo para escanear",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lastScan?.subtitle
                                    ?: "Apunta a la etiqueta QR de una caja o balde",
                                fontSize = 11.sp,
                                color = Slate500,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    lastScan?.badge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Sky50
                        ) {
                            Text(
                                text = badge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Sky600,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3 Quick Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionButton(
                label = "Añadir artículo",
                icon = Icons.Rounded.AddBox,
                containerColor = Teal600,
                contentColor = Color.White,
                borderColor = null,
                onClick = onOpenAddItem,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Ver todo el stock",
                icon = Icons.Rounded.Layers,
                containerColor = Sky50,
                contentColor = Sky600,
                borderColor = Sky200,
                onClick = onOpenAllStock,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Historial reciente",
                icon = Icons.Rounded.History,
                containerColor = Color.White,
                contentColor = Slate700,
                borderColor = Slate200,
                onClick = onOpenHistory,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filtrar inventario",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = "Limpiar filtros",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Sky600,
                        modifier = Modifier.clickable { onClearFilters() }
                    )
                }

                // Stock status
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Estado de stock",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate500
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !lowStockOnly,
                            onClick = { onSetLowStockOnly(false) },
                            label = { Text("Todos", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Teal50,
                                selectedLabelColor = Teal700
                            )
                        )
                        FilterChip(
                            selected = lowStockOnly,
                            onClick = { onSetLowStockOnly(true) },
                            label = { Text("Stock bajo", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber50,
                                selectedLabelColor = Amber800
                            )
                        )
                    }
                }

                // Boxes
                if (availableBoxes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Caja / Recipiente",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate500
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableBoxes.forEach { box ->
                                FilterChip(
                                    selected = selectedBox == box,
                                    onClick = { onSelectBox(box) },
                                    label = { Text(box, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Teal50,
                                        selectedLabelColor = Teal700
                                    )
                                )
                            }
                        }
                    }
                }

                // Tags
                if (availableTags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Etiquetas (#)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate500
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableTags.forEach { tag ->
                                FilterChip(
                                    selected = selectedTag == tag,
                                    onClick = { onSelectTag(tag) },
                                    label = { Text("#$tag", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Sky50,
                                        selectedLabelColor = Sky600
                                    )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showFilterSheet = false
                            onOpenAllStock()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Teal600),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ir a Inventario", color = Teal700, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { showFilterSheet = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Aplicar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        modifier = modifier.height(74.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
