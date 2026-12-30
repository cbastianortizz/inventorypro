package com.cbastianortizz.iventorybox

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cbastianortizz.iventorybox.data.BoxSize
import com.cbastianortizz.iventorybox.data.InventoryItem
import com.cbastianortizz.iventorybox.data.StorageBox
import com.cbastianortizz.iventorybox.ui.InventoryViewModel
import com.cbastianortizz.iventorybox.ui.components.BoxFormDialog
import com.cbastianortizz.iventorybox.ui.components.HistoryModalDialog
import com.cbastianortizz.iventorybox.ui.components.ItemFormDialog
import com.cbastianortizz.iventorybox.ui.components.QrLabelPreviewDialog
import com.cbastianortizz.iventorybox.ui.components.QrLabelRequest
import com.cbastianortizz.iventorybox.ui.components.ScannedQrBottomSheet
import com.cbastianortizz.iventorybox.ui.screens.HomeScreen
import com.cbastianortizz.iventorybox.ui.screens.InventoryScreen
import com.cbastianortizz.iventorybox.ui.screens.ReportsScreen
import com.cbastianortizz.iventorybox.ui.screens.ScanScreen
import com.cbastianortizz.iventorybox.ui.screens.SettingsScreen
import com.cbastianortizz.iventorybox.ui.theme.IventoryBoxTheme
import com.cbastianortizz.iventorybox.ui.theme.Sky600
import com.cbastianortizz.iventorybox.ui.theme.Slate200
import com.cbastianortizz.iventorybox.ui.theme.Slate50
import com.cbastianortizz.iventorybox.ui.theme.Slate500
import com.cbastianortizz.iventorybox.ui.theme.Slate900
import com.cbastianortizz.iventorybox.ui.theme.Teal200
import com.cbastianortizz.iventorybox.ui.theme.Teal50
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import com.cbastianortizz.iventorybox.ui.theme.Teal700
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppTab(val route: String, val label: String) {
    HOME("home", "Home"),
    INVENTORY("inventory", "Inventario"),
    SCAN("scan", "Scan"),
    REPORTS("reports", "Reportes"),
    SETTINGS("settings", "Ajustes")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        val app = application as IventoryBoxApp

        setContent {
            IventoryBoxTheme {
                val viewModel: InventoryViewModel = viewModel(
                    factory = InventoryViewModel.Factory(app.repository)
                )
                IventoryBoxRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun IventoryBoxRoot(viewModel: InventoryViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppTab.HOME.route

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val selectedBox by viewModel.selectedBox.collectAsStateWithLifecycle()
    val lowStockOnly by viewModel.lowStockOnly.collectAsStateWithLifecycle()
    val allItems by viewModel.allItems.collectAsStateWithLifecycle()
    val storageBoxes by viewModel.storageBoxes.collectAsStateWithLifecycle()
    val filteredItems by viewModel.filteredItems.collectAsStateWithLifecycle()
    val lowStockItems by viewModel.lowStockItems.collectAsStateWithLifecycle()
    val availableBoxes by viewModel.locationBoxes.collectAsStateWithLifecycle()
    val recentMovements by viewModel.recentMovements.collectAsStateWithLifecycle()
    val lastScan by viewModel.lastScan.collectAsStateWithLifecycle()
    val scannedSheet by viewModel.scannedSheet.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val undoPrompt by viewModel.undoPrompt.collectAsStateWithLifecycle()
    val quickScanFeedback by viewModel.quickScanFeedback.collectAsStateWithLifecycle()

    val availableTags = remember(allItems) {
        allItems.flatMap { it.parsedTags() }.distinct().sorted()
    }
    val itemsCountByBox = remember(allItems) {
        allItems.filter { it.locationBox.isNotBlank() }
            .groupingBy { it.locationBox }
            .eachCount()
    }

    var showItemDialog by remember { mutableStateOf(false) }
    var showBoxDialog by remember { mutableStateOf(false) }
    var editingBox by remember { mutableStateOf<StorageBox?>(null) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var prefilledQr by remember { mutableStateOf<String?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var activeQrLabel by remember { mutableStateOf<QrLabelRequest?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    LaunchedEffect(undoPrompt?.id) {
        val prompt = undoPrompt ?: return@LaunchedEffect
        val result = withTimeoutOrNull(4000L) {
            snackbarHostState.showSnackbar(
                message = prompt.message,
                actionLabel = "Deshacer",
                duration = SnackbarDuration.Indefinite
            )
        }
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.performUndo(prompt)
        } else {
            snackbarHostState.currentSnackbarData?.dismiss()
            viewModel.clearUndo()
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val os = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("No se pudo abrir destino")
                    os.use { stream ->
                        viewModel.exportBackupZip(stream)
                    }
                }.onSuccess { (itemsCount, boxesCount, photosCount) ->
                    viewModel.showStatus("Respaldo .zip exportado: $itemsCount art., $boxesCount cajas y $photosCount fotos")
                }.onFailure { err ->
                    viewModel.showStatus("Error al exportar: ${err.message}")
                }
            }
        }
    }

    fun triggerExport() {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        exportZipLauncher.launch("iventorybox-backup-$dateStr.zip")
    }

    fun navigateTab(tab: AppTab) {
        navController.navigate(tab.route) {
            popUpTo(AppTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val scannerPaused = scannedSheet != null || showItemDialog || showBoxDialog || showHistoryDialog || activeQrLabel != null

    Scaffold(
        containerColor = Slate50,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (currentRoute != AppTab.SCAN.route) {
                CompactBrandHeader(onQuickBackupClick = ::triggerExport)
            }
        },
        bottomBar = {
            BottomNavigationBar(
                currentRoute = currentRoute,
                onSelectTab = ::navigateTab
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppTab.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(AppTab.HOME.route) {
                HomeScreen(
                    searchQuery = searchQuery,
                    selectedTag = selectedTag,
                    selectedBox = selectedBox,
                    lowStockOnly = lowStockOnly,
                    availableBoxes = availableBoxes,
                    availableTags = availableTags,
                    filteredItems = filteredItems,
                    lastScan = lastScan,
                    scannerPaused = scannerPaused,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSelectTag = viewModel::onSelectTag,
                    onSelectBox = viewModel::onSelectBox,
                    onSetLowStockOnly = viewModel::setLowStockOnly,
                    onClearFilters = viewModel::clearFilters,
                    onQrDetected = viewModel::handleQrDetected,
                    onAdjustStock = { item, delta -> viewModel.adjustStock(item, delta) },
                    onEditItem = { item ->
                        editingItem = item
                        prefilledQr = null
                        showItemDialog = true
                    },
                    onOpenAddItem = {
                        editingItem = null
                        prefilledQr = null
                        showItemDialog = true
                    },
                    onOpenAllStock = { navigateTab(AppTab.INVENTORY) },
                    onOpenHistory = { showHistoryDialog = true }
                )
            }

            composable(AppTab.INVENTORY.route) {
                InventoryScreen(
                    items = filteredItems,
                    allItemsCountByBox = itemsCountByBox,
                    storageBoxes = storageBoxes,
                    searchQuery = searchQuery,
                    selectedBox = selectedBox,
                    selectedTag = selectedTag,
                    lowStockOnly = lowStockOnly,
                    availableTags = availableTags,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSelectBox = viewModel::onSelectBox,
                    onSelectTag = viewModel::onSelectTag,
                    onSetLowStockOnly = viewModel::setLowStockOnly,
                    onAddNewBox = {
                        editingBox = null
                        showBoxDialog = true
                    },
                    onEditBox = { box ->
                        editingBox = box
                        showBoxDialog = true
                    },
                    onDeleteBox = viewModel::deleteStorageBox,
                    onPrintBoxQr = { box ->
                        val sub = if (box.size == BoxSize.PERSONALIZADA && box.customDimensions.isNotBlank()) {
                            "${box.size.label} (${box.customDimensions})"
                        } else {
                            box.size.label
                        }
                        activeQrLabel = QrLabelRequest(
                            title = box.name,
                            subtitle = if (box.notes.isNotBlank()) "$sub · ${box.notes}" else sub,
                            qrCode = box.qrCode.ifBlank { "inv://c/${box.id}" }
                        )
                    },
                    onAddNewItem = {
                        editingItem = null
                        prefilledQr = null
                        showItemDialog = true
                    },
                    onEditItem = { item ->
                        editingItem = item
                        prefilledQr = null
                        showItemDialog = true
                    },
                    onPrintItemQr = { item ->
                        val sub = listOfNotNull(
                            item.locationBox.takeIf { it.isNotBlank() },
                            item.tags.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        activeQrLabel = QrLabelRequest(
                            title = item.name,
                            subtitle = sub.ifBlank { "Artículo de inventario" },
                            qrCode = item.qrCode
                        )
                    },
                    onDeleteItem = viewModel::deleteItem,
                    onAdjustStock = { item, delta -> viewModel.adjustStock(item, delta) }
                )
            }

            composable(AppTab.SCAN.route) {
                ScanScreen(
                    scannerPaused = scannerPaused,
                    quickScanFeedback = quickScanFeedback,
                    onClearQuickFeedback = viewModel::clearQuickScanFeedback,
                    onQrDetected = viewModel::handleQrDetected,
                    onQuickScan = viewModel::handleQuickScan
                )
            }

            composable(AppTab.REPORTS.route) {
                ReportsScreen(
                    allItems = allItems,
                    lowStockItems = lowStockItems,
                    movements = recentMovements,
                    onRestockOne = { item ->
                        viewModel.adjustStock(item, 1, "Reposición rápida desde Reportes")
                    }
                )
            }

            composable(AppTab.SETTINGS.route) {
                SettingsScreen(
                    onRequestExportZip = ::triggerExport,
                    onImportBackupBytes = { bytes, replace -> viewModel.importBackupBytes(bytes, replace) },
                    onShowMessage = viewModel::showStatus
                )
            }
        }
    }

    scannedSheet?.let { sheetState ->
        ScannedQrBottomSheet(
            state = sheetState,
            onAdjustStock = { item, delta -> viewModel.adjustStock(item, delta) },
            onEditItem = { item ->
                editingItem = item
                prefilledQr = null
                showItemDialog = true
            },
            onCreateWithQr = { code ->
                editingItem = null
                prefilledQr = code
                showItemDialog = true
            },
            onDismiss = viewModel::dismissScannedSheet
        )
    }

    if (showItemDialog) {
        ItemFormDialog(
            initialItem = editingItem,
            prefilledQr = prefilledQr,
            storageBoxes = storageBoxes,
            onCreateBox = { boxName, boxSize, dims, colorHex, boxNotes, onCreated ->
                viewModel.saveBox(
                    name = boxName,
                    size = boxSize,
                    customDimensions = dims,
                    colorHex = colorHex,
                    notes = boxNotes,
                    onComplete = onCreated
                )
            },
            onPrintQrLabel = { req -> activeQrLabel = req },
            onDismiss = {
                showItemDialog = false
                editingItem = null
                prefilledQr = null
            },
            onSave = { id, name, qr, tags, qty, minStock, box, notes, photoUri ->
                viewModel.saveItem(
                    id = id,
                    name = name,
                    qrCode = qr,
                    tags = tags,
                    quantity = qty,
                    minStock = minStock,
                    locationBox = box,
                    notes = notes,
                    photoUri = photoUri
                ) {
                    showItemDialog = false
                    editingItem = null
                    prefilledQr = null
                }
            }
        )
    }

    if (showBoxDialog) {
        val currentEditing = editingBox
        BoxFormDialog(
            initialBox = currentEditing,
            onDismiss = {
                showBoxDialog = false
                editingBox = null
            },
            onSave = { boxName, boxSize, dims, colorHex, boxNotes ->
                if (currentEditing == null) {
                    viewModel.saveBox(
                        name = boxName,
                        size = boxSize,
                        customDimensions = dims,
                        colorHex = colorHex,
                        notes = boxNotes
                    ) {
                        showBoxDialog = false
                    }
                } else {
                    viewModel.updateStorageBox(
                        oldName = currentEditing.name,
                        updatedBox = currentEditing.copy(
                            name = boxName.trim(),
                            size = boxSize,
                            customDimensions = if (boxSize == BoxSize.PERSONALIZADA) dims.trim() else "",
                            colorHex = colorHex,
                            notes = boxNotes.trim()
                        )
                    ) {
                        showBoxDialog = false
                        editingBox = null
                    }
                }
            }
        )
    }

    if (showHistoryDialog) {
        HistoryModalDialog(
            movements = recentMovements,
            onDismiss = { showHistoryDialog = false }
        )
    }

    activeQrLabel?.let { req ->
        QrLabelPreviewDialog(
            request = req,
            onMessage = viewModel::showStatus,
            onDismiss = { activeQrLabel = null }
        )
    }
}

@Composable
private fun CompactBrandHeader(onQuickBackupClick: () -> Unit) {
    Surface(color = Color.White) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "IventoryBOX",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "IventoryBOX",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verificado offline",
                                tint = Teal600,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "100% Offline · Local | V${BuildConfig.VERSION_NAME} · Nativa",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Teal700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = onQuickBackupClick,
                    shape = RoundedCornerShape(12.dp),
                    color = Teal50,
                    border = BorderStroke(1.dp, Teal200),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = "Respaldo JSON rápido",
                            tint = Teal700,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = Slate200.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun BottomNavigationBar(
    currentRoute: String,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(color = Color.White) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = Slate200)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BottomNavItem(
                    label = AppTab.HOME.label,
                    icon = Icons.Rounded.Home,
                    selected = currentRoute == AppTab.HOME.route,
                    onClick = { onSelectTab(AppTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = AppTab.INVENTORY.label,
                    icon = Icons.Rounded.Inventory2,
                    selected = currentRoute == AppTab.INVENTORY.route,
                    onClick = { onSelectTab(AppTab.INVENTORY) },
                    modifier = Modifier.weight(1f)
                )

                // Center highlighted Scan button
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectTab(AppTab.SCAN) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (currentRoute == AppTab.SCAN.route) Sky600 else Teal600,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = AppTab.SCAN.label,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = AppTab.SCAN.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (currentRoute == AppTab.SCAN.route) Sky600 else Teal700
                    )
                }

                BottomNavItem(
                    label = AppTab.REPORTS.label,
                    icon = Icons.Rounded.BarChart,
                    selected = currentRoute == AppTab.REPORTS.route,
                    onClick = { onSelectTab(AppTab.REPORTS) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = AppTab.SETTINGS.label,
                    icon = Icons.Rounded.Settings,
                    selected = currentRoute == AppTab.SETTINGS.route,
                    onClick = { onSelectTab(AppTab.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Teal700 else Slate500,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Teal700 else Slate500,
            maxLines = 1
        )
    }
}
