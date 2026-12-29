package com.cbastianortizz.iventorybox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cbastianortizz.iventorybox.data.InventoryItem
import com.cbastianortizz.iventorybox.data.MovementType
import com.cbastianortizz.iventorybox.data.StockMovement
import com.cbastianortizz.iventorybox.ui.theme.Amber200
import com.cbastianortizz.iventorybox.ui.theme.Amber50
import com.cbastianortizz.iventorybox.ui.theme.Amber600
import com.cbastianortizz.iventorybox.ui.theme.Amber800
import com.cbastianortizz.iventorybox.ui.theme.Red50
import com.cbastianortizz.iventorybox.ui.theme.Red600
import com.cbastianortizz.iventorybox.ui.theme.Sky50
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate100
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate50
import com.cbastianortizz.iventorybox.ui.theme.Slate500
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal50
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import com.cbastianortizz.iventorybox.ui.theme.Teal700
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(
    allItems: List<InventoryItem>,
    lowStockItems: List<InventoryItem>,
    movements: List<StockMovement>,
    onRestockOne: (InventoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalUnits = remember(allItems) { allItems.sumOf { it.quantity } }
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Reportes",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Resumen en tiempo real de tu inventario offline",
                    fontSize = 12.sp,
                    color = Slate500
                )
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportKpiCard(
                        title = "Total artículos",
                        value = allItems.size.toString(),
                        icon = Icons.Rounded.Inventory2,
                        accentColor = Sky600,
                        containerColor = Color.White,
                        borderColor = Slate200,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = "Unidades en stock",
                        value = totalUnits.toString(),
                        icon = Icons.Rounded.Layers,
                        accentColor = Teal600,
                        containerColor = Color.White,
                        borderColor = Slate200,
                        modifier = Modifier.weight(1f)
                    )
                }

                ReportKpiCard(
                    title = "Alertas de bajo stock",
                    value = lowStockItems.size.toString(),
                    icon = Icons.Rounded.WarningAmber,
                    accentColor = Amber600,
                    containerColor = Amber50,
                    borderColor = Amber200,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Low stock section
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Artículos con stock bajo o agotado",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    if (lowStockItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Teal50, RoundedCornerShape(12.dp))
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Todo tu inventario tiene stock suficiente.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Teal700
                            )
                        }
                    } else {
                        lowStockItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate100)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Slate900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Actual: ${item.quantity} · Mín: ${item.minStock}",
                                            fontSize = 11.sp,
                                            color = Amber800
                                        )
                                    }
                                    Button(
                                        onClick = { onRestockOne(item) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reponer 1", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chronological movement history
        item {
            Text(
                text = "Historial cronológico de movimientos",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Slate900,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (movements.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sin movimientos registrados todavía.",
                        fontSize = 12.sp,
                        color = Slate500,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(movements, key = { it.id }) { mov ->
                val (badgeBg, badgeFg, deltaLabel) = when (mov.type) {
                    MovementType.IN -> Triple(Teal50, Teal700, "+${mov.delta}")
                    MovementType.OUT -> Triple(Red50, Red600, "${mov.delta}")
                    MovementType.ADJUST -> Triple(Sky50, Sky600, "Ajuste")
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200)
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

@Composable
private fun ReportKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate500
                )
            }
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
        }
    }
}
