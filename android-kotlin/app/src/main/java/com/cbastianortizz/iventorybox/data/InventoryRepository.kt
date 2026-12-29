package com.cbastianortizz.iventorybox.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class InventoryBackupPayload(
    val version: Int = 2,
    val app: String = "IventoryBOX",
    val exportedAt: Long = System.currentTimeMillis(),
    val boxes: List<StorageBox> = emptyList(),
    val items: List<InventoryItem>,
    val movements: List<StockMovement> = emptyList()
)

class InventoryRepository(private val db: IventoryDatabase) {
    private val itemDao = db.itemDao()
    private val movementDao = db.movementDao()
    private val boxDao = db.boxDao()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeAllItems(): Flow<List<InventoryItem>> = itemDao.observeAll()

    fun observeAllBoxes(): Flow<List<StorageBox>> = boxDao.observeAll()

    fun searchItems(query: String): Flow<List<InventoryItem>> {
        val cleaned = query.trim().removePrefix("#")
        return if (cleaned.isEmpty()) itemDao.observeAll() else itemDao.search(cleaned)
    }

    fun observeLowStockItems(): Flow<List<InventoryItem>> = itemDao.observeLowStock()

    fun observeLocationBoxes(): Flow<List<String>> = itemDao.observeLocationBoxes()

    fun observeRecentMovements(limit: Int = 100): Flow<List<StockMovement>> =
        movementDao.observeRecent(limit)

    suspend fun findByQrOrId(code: String): InventoryItem? {
        val normalized = code.trim()
        if (normalized.isEmpty()) return null
        return itemDao.findByQrOrId(normalized)
    }

    suspend fun findAllByQr(code: String): List<InventoryItem> {
        val normalized = code.trim()
        if (normalized.isEmpty()) return emptyList()
        return itemDao.findAllByQr(normalized)
    }

    suspend fun findBoxByQrOrId(code: String): StorageBox? {
        val normalized = code.trim()
        if (normalized.isEmpty()) return null
        return boxDao.findByQrOrId(normalized)
    }

    suspend fun findItemsInBox(boxName: String): List<InventoryItem> {
        if (boxName.isBlank()) return emptyList()
        return itemDao.findByLocationBox(boxName.trim())
    }

    suspend fun saveBox(
        id: String? = null,
        name: String,
        size: BoxSize,
        customDimensions: String = "",
        qrCode: String = "",
        colorHex: String = "#0D9488",
        notes: String = ""
    ): StorageBox {
        val boxId = id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val resolvedQr = qrCode.trim().ifEmpty { "inv://c/$boxId" }
        val box = StorageBox(
            id = boxId,
            name = name.trim(),
            size = size,
            customDimensions = if (size == BoxSize.PERSONALIZADA) customDimensions.trim() else "",
            qrCode = resolvedQr,
            colorHex = colorHex.ifBlank { "#0D9488" },
            notes = notes.trim(),
            createdAt = System.currentTimeMillis()
        )
        boxDao.upsert(box)
        return box
    }

    suspend fun deleteBox(box: StorageBox) {
        boxDao.delete(box)
    }

    suspend fun saveItem(
        id: String? = null,
        name: String,
        qrCode: String,
        tags: String,
        quantity: Int,
        minStock: Int,
        locationBox: String,
        notes: String,
        photoUri: String? = null
    ): InventoryItem {
        val now = System.currentTimeMillis()
        val itemId = id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existing = id?.let { itemDao.findByQrOrId(it) }
        val resolvedQr = qrCode.trim().ifEmpty { "inv://c/$itemId" }
        val safeQty = quantity.coerceAtLeast(0)
        val safeMin = minStock.coerceAtLeast(0)

        val item = InventoryItem(
            id = itemId,
            name = name.trim(),
            qrCode = resolvedQr,
            tags = normalizeTags(tags),
            quantity = safeQty,
            minStock = safeMin,
            locationBox = locationBox.trim(),
            notes = notes.trim(),
            photoUri = photoUri ?: existing?.photoUri,
            updatedAt = now
        )

        db.withTransaction {
            itemDao.upsert(item)
            val delta = if (existing != null) safeQty - existing.quantity else safeQty
            val type = when {
                existing == null -> MovementType.IN
                delta > 0 -> MovementType.IN
                delta < 0 -> MovementType.OUT
                else -> MovementType.ADJUST
            }
            movementDao.insert(
                StockMovement(
                    id = UUID.randomUUID().toString(),
                    itemId = item.id,
                    itemName = item.name,
                    type = type,
                    delta = delta,
                    note = if (existing == null) {
                        "Artículo creado (${item.locationBox.ifEmpty { "Sin caja" }})"
                    } else {
                        "Artículo actualizado (stock: $safeQty)"
                    },
                    createdAt = now
                )
            )
        }
        return item
    }

    suspend fun adjustStock(item: InventoryItem, delta: Int, note: String = ""): InventoryItem? {
        val nextQty = (item.quantity + delta).coerceAtLeast(0)
        val actualDelta = nextQty - item.quantity
        if (actualDelta == 0) return item

        val now = System.currentTimeMillis()
        val updated = item.copy(quantity = nextQty, updatedAt = now)
        val type = if (actualDelta > 0) MovementType.IN else MovementType.OUT

        db.withTransaction {
            itemDao.upsert(updated)
            movementDao.insert(
                StockMovement(
                    id = UUID.randomUUID().toString(),
                    itemId = updated.id,
                    itemName = updated.name,
                    type = type,
                    delta = actualDelta,
                    note = note.ifEmpty {
                        if (actualDelta > 0) "Entrada rápida (+$actualDelta)" else "Salida rápida ($actualDelta)"
                    },
                    createdAt = now
                )
            )
        }
        return updated
    }

    suspend fun deleteItem(item: InventoryItem) {
        itemDao.delete(item)
    }

    suspend fun exportBackupJson(): String {
        val payload = InventoryBackupPayload(
            version = 2,
            app = "IventoryBOX",
            exportedAt = System.currentTimeMillis(),
            boxes = boxDao.getAllOnce(),
            items = itemDao.getAllOnce(),
            movements = movementDao.getAllOnce()
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String, replaceExisting: Boolean): Pair<Int, Int> {
        val payload = json.decodeFromString<InventoryBackupPayload>(rawJson)
        val validItemIds = payload.items.map { it.id }.toSet()
        val validMovements = payload.movements.filter { it.itemId in validItemIds }

        db.withTransaction {
            if (replaceExisting) {
                movementDao.deleteAll()
                itemDao.deleteAll()
                boxDao.deleteAll()
            }
            if (payload.boxes.isNotEmpty()) {
                boxDao.upsertAll(payload.boxes)
            }
            itemDao.upsertAll(payload.items)
            if (validMovements.isNotEmpty()) {
                movementDao.insertAll(validMovements)
            }
        }
        return payload.items.size to validMovements.size
    }

    suspend fun seedIfEmpty() {
        val hasItems = itemDao.count() > 0
        val hasBoxes = boxDao.count() > 0
        if (hasItems && hasBoxes) return

        val now = System.currentTimeMillis()
        val cajaHerramientasId = "11111111-1111-4111-8111-111111111101"
        val baldeElectricidadId = "11111111-1111-4111-8111-111111111102"
        val cajaHerramientasQr = "inv://c/$cajaHerramientasId"
        val baldeElectricidadQr = "inv://c/$baldeElectricidadId"

        val initialBoxes = listOf(
            StorageBox(
                id = cajaHerramientasId,
                name = "Caja Roja Herramientas",
                size = BoxSize.MEDIANA,
                qrCode = cajaHerramientasQr,
                colorHex = "#DC2626",
                notes = "Estante superior del garaje",
                createdAt = now - 6000
            ),
            StorageBox(
                id = baldeElectricidadId,
                name = "Balde Azul Electricidad",
                size = BoxSize.GRANDE,
                qrCode = baldeElectricidadQr,
                colorHex = "#0284C7",
                notes = "Bajo la mesa de trabajo",
                createdAt = now - 5500
            )
        )

        if (!hasBoxes) {
            boxDao.upsertAll(initialBoxes)
        }

        if (hasItems) return

        val initialItems = listOf(
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111101",
                name = "Destornillador Phillips #2",
                qrCode = cajaHerramientasQr,
                tags = "#herramienta #manual #taller",
                quantity = 2,
                minStock = 1,
                locationBox = "Caja Roja Herramientas",
                notes = "Estante superior del garaje · Acero",
                updatedAt = now - 5000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111102",
                name = "Llave Inglesa Ajustable 10\"",
                qrCode = cajaHerramientasQr,
                tags = "#herramienta #plomeria #tuercas",
                quantity = 1,
                minStock = 1,
                locationBox = "Caja Roja Herramientas",
                notes = "Estante superior del garaje · Plateado",
                updatedAt = now - 4000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111103",
                name = "Cinta Métrica 5m",
                qrCode = cajaHerramientasQr,
                tags = "#medicion #carpinteria",
                quantity = 1,
                minStock = 1,
                locationBox = "Caja Roja Herramientas",
                notes = "Amarillo · Carpintería",
                updatedAt = now - 3000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111104",
                name = "Cinta Aislante Negra",
                qrCode = baldeElectricidadQr,
                tags = "#electricidad #aislamiento #cables",
                quantity = 4,
                minStock = 2,
                locationBox = "Balde Azul Electricidad",
                notes = "Bajo la mesa de trabajo · PVC",
                updatedAt = now - 2000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111105",
                name = "Multímetro Digital",
                qrCode = baldeElectricidadQr,
                tags = "#electricidad #diagnostico #voltaje",
                quantity = 1,
                minStock = 1,
                locationBox = "Balde Azul Electricidad",
                notes = "Bajo la mesa de trabajo",
                updatedAt = now - 1000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111106",
                name = "Cable HDMI Trenzado 2m",
                qrCode = baldeElectricidadQr,
                tags = "#cables #video #oficina",
                quantity = 0,
                minStock = 1,
                locationBox = "Balde Azul Electricidad",
                notes = "Reponer pronto",
                updatedAt = now
            )
        )

        val initialMovements = initialItems.map { item ->
            StockMovement(
                id = UUID.randomUUID().toString(),
                itemId = item.id,
                itemName = item.name,
                type = MovementType.IN,
                delta = item.quantity,
                note = "Stock inicial en ${item.locationBox}",
                createdAt = item.updatedAt
            )
        }

        db.withTransaction {
            itemDao.upsertAll(initialItems)
            movementDao.insertAll(initialMovements)
        }
    }

    private fun normalizeTags(raw: String): String {
        return raw.split(',', ' ')
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" ") { "#$it" }
    }
}
