package com.cbastianortizz.iventorybox.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cbastianortizz.iventorybox.data.BoxSize
import com.cbastianortizz.iventorybox.data.InventoryItem
import com.cbastianortizz.iventorybox.data.InventoryRepository
import com.cbastianortizz.iventorybox.data.StockMovement
import com.cbastianortizz.iventorybox.data.StorageBox
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LastScanInfo(
    val title: String,
    val subtitle: String,
    val badge: String? = null,
    val qrCode: String? = null
)

data class ScannedQrSheetState(
    val code: String,
    val matchedItems: List<InventoryItem>,
    val matchedBox: StorageBox? = null
)

sealed interface UndoPayload {
    data class ItemDeleted(val item: InventoryItem) : UndoPayload
    data class BoxDeleted(val box: StorageBox, val affectedItems: List<InventoryItem>) : UndoPayload
}

data class UndoPrompt(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val payload: UndoPayload
)

class InventoryViewModel(private val repository: InventoryRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _selectedBox = MutableStateFlow<String?>(null)
    val selectedBox: StateFlow<String?> = _selectedBox.asStateFlow()

    private val _lowStockOnly = MutableStateFlow(false)
    val lowStockOnly: StateFlow<Boolean> = _lowStockOnly.asStateFlow()

    private val _lastScan = MutableStateFlow<LastScanInfo?>(null)
    val lastScan: StateFlow<LastScanInfo?> = _lastScan.asStateFlow()

    private val _scannedSheet = MutableStateFlow<ScannedQrSheetState?>(null)
    val scannedSheet: StateFlow<ScannedQrSheetState?> = _scannedSheet.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _undoPrompt = MutableStateFlow<UndoPrompt?>(null)
    val undoPrompt: StateFlow<UndoPrompt?> = _undoPrompt.asStateFlow()

    private val _quickScanFeedback = MutableStateFlow<String?>(null)
    val quickScanFeedback: StateFlow<String?> = _quickScanFeedback.asStateFlow()

    val allItems: StateFlow<List<InventoryItem>> = repository.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageBoxes: StateFlow<List<StorageBox>> = repository.observeAllBoxes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockItems: StateFlow<List<InventoryItem>> = repository.observeLowStockItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val locationBoxes: StateFlow<List<String>> = combine(
        repository.observeLocationBoxes(),
        storageBoxes
    ) { itemBoxes, boxes ->
        (boxes.map { it.name } + itemBoxes)
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMovements: StateFlow<List<StockMovement>> = repository.observeRecentMovements(100)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredItems: StateFlow<List<InventoryItem>> = combine(
        allItems,
        _searchQuery,
        _selectedTag,
        _selectedBox,
        _lowStockOnly
    ) { items, query, tag, box, lowOnly ->
        val q = query.trim().lowercase()
        val cleanQ = q.removePrefix("#")
        items.filter { item ->
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                item.name.lowercase().contains(q) ||
                    item.tags.lowercase().contains(cleanQ) ||
                    item.locationBox.lowercase().contains(q) ||
                    item.qrCode.lowercase().contains(q) ||
                    item.id.lowercase().contains(q) ||
                    item.notes.lowercase().contains(q)
            }
            val matchesTag = tag == null || item.parsedTags().contains(tag.lowercase())
            val matchesBox = box == null || item.locationBox.equals(box, ignoreCase = true)
            val matchesStock = !lowOnly || item.isLowStock
            matchesQuery && matchesTag && matchesBox && matchesStock
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onSelectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun onSelectBox(box: String?) {
        _selectedBox.value = if (_selectedBox.value == box) null else box
    }

    fun setLowStockOnly(enabled: Boolean) {
        _lowStockOnly.value = enabled
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedTag.value = null
        _selectedBox.value = null
        _lowStockOnly.value = false
    }

    fun handleQrDetected(rawCode: String) {
        val code = rawCode.trim()
        if (code.isEmpty()) return

        viewModelScope.launch {
            val matchedBox = repository.findBoxByQrOrId(code)
            val byQr = repository.findAllByQr(code)
            val matched = when {
                byQr.isNotEmpty() -> byQr
                matchedBox != null -> repository.findItemsInBox(matchedBox.name)
                else -> listOfNotNull(repository.findByQrOrId(code))
            }

            if (matched.isNotEmpty() || matchedBox != null) {
                val boxName = matchedBox?.name ?: matched.firstOrNull()?.locationBox?.takeIf { it.isNotBlank() }
                val totalUnits = matched.sumOf { it.quantity }
                _lastScan.value = LastScanInfo(
                    title = boxName ?: matched.first().name,
                    subtitle = "${matched.size} artículo(s) · $code",
                    badge = "$totalUnits uds",
                    qrCode = code
                )
            } else {
                _lastScan.value = LastScanInfo(
                    title = "QR no registrado",
                    subtitle = code,
                    badge = "Nuevo",
                    qrCode = code
                )
            }
            _scannedSheet.value = ScannedQrSheetState(
                code = code,
                matchedItems = matched,
                matchedBox = matchedBox
            )
        }
    }

    fun handleQuickScan(rawCode: String, delta: Int) {
        val code = rawCode.trim()
        if (code.isEmpty()) return

        viewModelScope.launch {
            val matchedBox = repository.findBoxByQrOrId(code)
            val byQr = repository.findAllByQr(code)
            val matched = when {
                byQr.isNotEmpty() -> byQr
                matchedBox != null -> repository.findItemsInBox(matchedBox.name)
                else -> listOfNotNull(repository.findByQrOrId(code))
            }

            if (matched.size == 1) {
                val target = matched.first()
                val note = if (delta > 0) "Escaneo rápido (+1)" else "Escaneo rápido (-1)"
                val updated = repository.adjustStock(target, delta, note)
                if (updated != null) {
                    val sign = if (delta > 0) "+$delta" else "$delta"
                    _quickScanFeedback.value = "$sign ${updated.name} (Stock: ${updated.quantity})"
                    _lastScan.value = LastScanInfo(
                        title = updated.name,
                        subtitle = "$sign rápido · $code",
                        badge = "${updated.quantity} uds",
                        qrCode = code
                    )
                }
            } else if (matched.size > 1) {
                _quickScanFeedback.value = "Múltiples artículos en este QR — selecciona en detalle"
                _scannedSheet.value = ScannedQrSheetState(
                    code = code,
                    matchedItems = matched,
                    matchedBox = matchedBox
                )
            } else {
                _quickScanFeedback.value = "QR no registrado ($code)"
                _scannedSheet.value = ScannedQrSheetState(
                    code = code,
                    matchedItems = emptyList(),
                    matchedBox = matchedBox
                )
            }
        }
    }

    fun clearQuickScanFeedback() {
        _quickScanFeedback.value = null
    }

    fun dismissScannedSheet() {
        _scannedSheet.value = null
    }

    fun refreshScannedSheet(code: String) {
        viewModelScope.launch {
            val matchedBox = repository.findBoxByQrOrId(code)
            val byQr = repository.findAllByQr(code)
            val matched = when {
                byQr.isNotEmpty() -> byQr
                matchedBox != null -> repository.findItemsInBox(matchedBox.name)
                else -> listOfNotNull(repository.findByQrOrId(code))
            }
            _scannedSheet.value = ScannedQrSheetState(
                code = code,
                matchedItems = matched,
                matchedBox = matchedBox
            )
        }
    }

    fun adjustStock(item: InventoryItem, delta: Int, note: String = "") {
        viewModelScope.launch {
            val updated = repository.adjustStock(item, delta, note)
            if (updated != null && _scannedSheet.value != null) {
                val current = _scannedSheet.value!!
                _scannedSheet.value = current.copy(
                    matchedItems = current.matchedItems.map { if (it.id == updated.id) updated else it }
                )
            }
        }
    }

    fun saveBox(
        id: String? = null,
        name: String,
        size: BoxSize,
        customDimensions: String = "",
        colorHex: String = "#0D9488",
        notes: String = "",
        onComplete: (StorageBox) -> Unit = {}
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val saved = repository.saveBox(
                id = id,
                name = name,
                size = size,
                customDimensions = customDimensions,
                colorHex = colorHex,
                notes = notes
            )
            _statusMessage.value = "Caja \"${saved.name}\" guardada"
            onComplete(saved)
        }
    }

    fun updateStorageBox(oldName: String, updatedBox: StorageBox, onComplete: () -> Unit = {}) {
        if (updatedBox.name.isBlank()) return
        viewModelScope.launch {
            val saved = repository.updateStorageBox(oldName, updatedBox)
            if (_selectedBox.value == oldName) {
                _selectedBox.value = saved.name
            }
            _statusMessage.value = "Caja \"${saved.name}\" actualizada"
            onComplete()
        }
    }

    fun deleteStorageBox(box: StorageBox) {
        viewModelScope.launch {
            val affected = repository.deleteStorageBox(box)
            if (_selectedBox.value == box.name) {
                _selectedBox.value = null
            }
            _undoPrompt.value = UndoPrompt(
                message = "Caja \"${box.name}\" eliminada",
                payload = UndoPayload.BoxDeleted(box, affected)
            )
        }
    }

    fun deleteBox(box: StorageBox) {
        deleteStorageBox(box)
    }

    fun saveItem(
        id: String? = null,
        name: String,
        qrCode: String,
        tags: String,
        quantity: Int,
        minStock: Int,
        locationBox: String,
        notes: String,
        photoUri: String? = null,
        onComplete: (InventoryItem) -> Unit = {}
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val saved = repository.saveItem(
                id = id,
                name = name,
                qrCode = qrCode,
                tags = tags,
                quantity = quantity,
                minStock = minStock,
                locationBox = locationBox,
                notes = notes,
                photoUri = photoUri
            )
            _scannedSheet.value?.let { sheet ->
                if (sheet.code == saved.qrCode) {
                    refreshScannedSheet(sheet.code)
                }
            }
            _statusMessage.value = if (id == null) {
                "Artículo \"${saved.name}\" guardado"
            } else {
                "Artículo \"${saved.name}\" actualizado"
            }
            onComplete(saved)
        }
    }

    fun deleteItem(item: InventoryItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
            _scannedSheet.value?.let { sheet ->
                _scannedSheet.value = sheet.copy(
                    matchedItems = sheet.matchedItems.filterNot { it.id == item.id }
                )
            }
            _undoPrompt.value = UndoPrompt(
                message = "Artículo \"${item.name}\" eliminado",
                payload = UndoPayload.ItemDeleted(item)
            )
        }
    }

    fun performUndo(prompt: UndoPrompt) {
        viewModelScope.launch {
            when (val p = prompt.payload) {
                is UndoPayload.ItemDeleted -> {
                    repository.restoreItem(p.item)
                    _statusMessage.value = "Artículo \"${p.item.name}\" restaurado"
                }
                is UndoPayload.BoxDeleted -> {
                    repository.restoreStorageBox(p.box, p.affectedItems)
                    _statusMessage.value = "Caja \"${p.box.name}\" restaurada"
                }
            }
            _undoPrompt.value = null
        }
    }

    fun clearUndo() {
        _undoPrompt.value = null
    }

    suspend fun exportBackupZip(outputStream: java.io.OutputStream): Triple<Int, Int, Int> {
        return repository.exportBackupZip(outputStream)
    }

    fun importBackupBytes(rawBytes: ByteArray, replaceExisting: Boolean) {
        viewModelScope.launch {
            runCatching {
                repository.importBackupBytes(rawBytes, replaceExisting)
            }.onSuccess { (itemsCount, movementsCount) ->
                val modeText = if (replaceExisting) "sobrescrito" else "fusionado"
                _statusMessage.value =
                    "Respaldo $modeText: $itemsCount artículos y $movementsCount movimientos."
            }.onFailure { err ->
                _statusMessage.value =
                    "Error al importar respaldo: ${err.message ?: "formato inválido"}"
            }
        }
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    class Factory(private val repository: InventoryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) {
                return InventoryViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
