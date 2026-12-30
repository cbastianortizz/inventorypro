package com.cbastianortizz.iventorybox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cbastianortizz.iventorybox.data.BoxSize
import com.cbastianortizz.iventorybox.data.InventoryItem
import com.cbastianortizz.iventorybox.data.StorageBox
import com.cbastianortizz.iventorybox.ui.components.BoxSizeVisualPlaceholder
import com.cbastianortizz.iventorybox.ui.components.ItemPhotoThumbnail
import com.cbastianortizz.iventorybox.ui.components.parseBoxColor
import com.cbastianortizz.iventorybox.ui.theme.Amber50
import com.cbastianortizz.iventorybox.ui.theme.Amber800
import com.cbastianortizz.iventorybox.ui.theme.Red600
import com.cbastianortizz.iventorybox.ui.theme.Sky50
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate400
import com.cbastianortizz.iventorybox.ui.theme.Slate500
import com.cbastianortizz.iventorybox.ui.theme.Slate700
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal50
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import com.cbastianortizz.iventorybox.ui.theme.Teal700

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InventoryScreen(
    items: List<InventoryItem>,
    allItemsCountByBox: Map<String, Int>,
    storageBoxes: List<StorageBox>,
    searchQuery: String,
    selectedBox: String?,
    selectedTag: String?,
    lowStockOnly: Boolean,
    availableTags: List<String>,
    onSearchQueryChange: (String) -> Unit,
    onSelectBox: (String?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSetLowStockOnly: (Boolean) -> Unit,
    onAddNewBox: () -> Unit,
    onEditBox: (StorageBox) -> Unit,
    onDeleteBox: (StorageBox) -> Unit,
    onPrintBoxQr: (StorageBox) -> Unit,
    onAddNewItem: () -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onPrintItemQr: (InventoryItem) -> Unit,
    onDeleteItem: (InventoryItem) -> Unit,
    onAdjustStock: (InventoryItem, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<InventoryItem?>(null) }
    var activeBoxMenu by remember { mutableStateOf<StorageBox?>(null) }
    var pendingDeleteBox by remember { mutableStateOf<StorageBox?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Add Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Inventario y Stock",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "${storageBoxes.size} cajas · ${items.size} artículos · ${items.sumOf { it.quantity }} uds",
                    fontSize = 12.sp,
                    color = Slate500
                )
            }
            Button(
                onClick = onAddNewItem,
                colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nuevo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Real-time search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Filtrar por nombre, #etiqueta, caja o QR...", fontSize = 12.sp, color = Slate400) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = Slate400, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Teal600,
                unfocusedBorderColor = Slate200
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Visual StorageBoxes strip + "+ Crear caja"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onAddNewBox,
                shape = RoundedCornerShape(14.dp),
                color = Teal50,
                border = BorderStroke(1.dp, Teal600),
                modifier = Modifier.width(88.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.AddCircleOutline,
                        contentDescription = "Nueva caja",
                        tint = Teal700,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+ Caja",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Teal700,
                        textAlign = TextAlign.Center
                    )
                }
            }

            storageBoxes.forEach { box ->
                val selected = selectedBox.equals(box.name, ignoreCase = true)
                val accent = parseBoxColor(box.colorHex)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) Teal50 else Color.White,
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Teal600 else Slate200),
                    modifier = Modifier
                        .width(184.dp)
                        .combinedClickable(
                            onClick = { onSelectBox(box.name) },
                            onLongClick = { activeBoxMenu = box }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BoxSizeVisualPlaceholder(
                            boxSize = box.size,
                            accentColor = accent,
                            containerSize = 36.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = box.name,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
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
                        IconButton(
                            onClick = { activeBoxMenu = box },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Opciones de caja",
                                tint = Slate500,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Stock & Tag Filter Chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = lowStockOnly,
                onClick = { onSetLowStockOnly(!lowStockOnly) },
                label = { Text("Stock bajo", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Amber50,
                    selectedLabelColor = Amber800
                )
            )
            availableTags.forEach { tag ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { onSelectTag(tag) },
                    label = { Text("#$tag", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Sky50,
                        selectedLabelColor = Sky600
                    )
                )
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No hay artículos que coincidan.",
                        fontSize = 13.sp,
                        color = Slate500
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ItemPhotoThumbnail(
                                    photoUri = item.photoUri,
                                    contentDescription = item.name,
                                    size = 56.dp,
                                    cornerRadius = 14.dp
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate900
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.locationBox.isNotBlank()) {
                                            Text(
                                                text = item.locationBox,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Teal700
                                            )
                                        }
                                        if (item.isLowStock) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Amber50
                                            ) {
                                                Text(
                                                    text = "Bajo stock",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Amber800,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (item.tags.isNotBlank()) {
                                        Text(
                                            text = item.tags,
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = item.qrCode,
                                        fontSize = 10.sp,
                                        color = Slate400,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onPrintItemQr(item) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.QrCode2,
                                            contentDescription = "Ver / Imprimir etiqueta QR",
                                            tint = Teal700,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditItem(item) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Editar",
                                            tint = Slate500,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDelete = item },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = Red600,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (item.notes.isNotBlank()) item.notes else "Mín. ${item.minStock} uds",
                                    fontSize = 11.sp,
                                    color = Slate500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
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
                                        modifier = Modifier.width(28.dp),
                                        textAlign = TextAlign.Center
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar artículo", fontWeight = FontWeight.Bold) },
            text = { Text("¿Seguro que deseas eliminar \"${item.name}\"? Se eliminará también su historial asociado.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(item)
                        pendingDelete = null
                    }
                ) {
                    Text("Eliminar", color = Red600, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancelar", color = Slate700)
                }
            }
        )
    }

    activeBoxMenu?.let { box ->
        AlertDialog(
            onDismissRequest = { activeBoxMenu = null },
            title = { Text(box.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            activeBoxMenu = null
                            onEditBox(box)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = Slate700, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar caja", color = Slate900)
                    }
                    OutlinedButton(
                        onClick = {
                            activeBoxMenu = null
                            onPrintBoxQr(box)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Teal700, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ver / Imprimir etiqueta QR", color = Teal700)
                    }
                    OutlinedButton(
                        onClick = {
                            activeBoxMenu = null
                            pendingDeleteBox = box
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Red600.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Red600, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Eliminar caja", color = Red600)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeBoxMenu = null }) {
                    Text("Cerrar", color = Slate700)
                }
            }
        )
    }

    pendingDeleteBox?.let { box ->
        val assignedCount = allItemsCountByBox[box.name] ?: 0
        AlertDialog(
            onDismissRequest = { pendingDeleteBox = null },
            title = { Text("Eliminar caja", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (assignedCount > 0) {
                        "\"${box.name}\" tiene $assignedCount artículo(s) asignados. Si la eliminas, los artículos NO se borrarán y quedarán como \"Sin caja\"."
                    } else {
                        "¿Seguro que deseas eliminar la caja \"${box.name}\"?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBox(box)
                        pendingDeleteBox = null
                    }
                ) {
                    Text("Eliminar", color = Red600, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBox = null }) {
                    Text("Cancelar", color = Slate700)
                }
            }
        )
    }
}
