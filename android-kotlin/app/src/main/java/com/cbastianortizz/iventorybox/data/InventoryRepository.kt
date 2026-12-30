package com.cbastianortizz.iventorybox.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.File
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class InventoryBackupPayload(
    val version: Int = 2,
    val app: String = "IventoryBOX",
    val exportedAt: Long = System.currentTimeMillis(),
    val boxes: List<StorageBox> = emptyList(),
    val items: List<InventoryItem>,
    val movements: List<StockMovement> = emptyList()
)

class InventoryRepository(
    private val db: IventoryDatabase,
    private val filesDir: File? = null
) {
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

    suspend fun updateStorageBox(oldName: String, updatedBox: StorageBox): StorageBox {
        db.withTransaction {
            boxDao.upsert(updatedBox)
            if (oldName.isNotBlank() && oldName != updatedBox.name) {
                itemDao.renameLocationBox(oldName, updatedBox.name)
            }
        }
        return updatedBox
    }

    suspend fun deleteStorageBox(box: StorageBox): List<InventoryItem> {
        val affected = itemDao.findByLocationBox(box.name)
        db.withTransaction {
            if (affected.isNotEmpty()) {
                itemDao.clearLocationBox(box.name)
            }
            boxDao.delete(box)
        }
        return affected
    }

    suspend fun restoreStorageBox(box: StorageBox, affectedItems: List<InventoryItem>) {
        db.withTransaction {
            boxDao.upsert(box)
            if (affectedItems.isNotEmpty()) {
                itemDao.upsertAll(affectedItems.map { it.copy(locationBox = box.name) })
            }
        }
    }

    suspend fun restoreItem(item: InventoryItem) {
        itemDao.upsert(item)
    }

    suspend fun deleteBox(box: StorageBox) {
        deleteStorageBox(box)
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
        val resolvedPhoto = photoUri ?: existing?.photoUri

        val item = InventoryItem(
            id = itemId,
            name = name.trim(),
            qrCode = resolvedQr,
            tags = normalizeTags(tags),
            quantity = safeQty,
            minStock = safeMin,
            locationBox = locationBox.trim(),
            notes = notes.trim(),
            photoUri = resolvedPhoto,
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

        if (existing?.photoUri != null && existing.photoUri != resolvedPhoto) {
            cleanupOrphanPhotos()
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

    suspend fun cleanupOrphanPhotos() = withContext(Dispatchers.IO) {
        val baseDir = filesDir ?: return@withContext
        val photosDir = File(baseDir, "photos")
        if (!photosDir.exists() || !photosDir.isDirectory) return@withContext

        val referencedPaths = itemDao.getAllOnce()
            .mapNotNull { it.photoUri }
            .map { File(it).name }
            .toSet()

        photosDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in referencedPaths) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun exportBackupZip(outputStream: OutputStream): Triple<Int, Int, Int> =
        withContext(Dispatchers.IO) {
            val boxes = boxDao.getAllOnce()
            val items = itemDao.getAllOnce()
            val movements = movementDao.getAllOnce()

            val exportedPhotos = mutableMapOf<String, File>()
            val portableItems = items.map { item ->
                val rawPath = item.photoUri
                if (!rawPath.isNullOrBlank()) {
                    val file = File(rawPath)
                    if (file.exists() && file.isFile) {
                        val zipRelPath = "photos/${file.name}"
                        exportedPhotos[zipRelPath] = file
                        item.copy(photoUri = zipRelPath)
                    } else {
                        item.copy(photoUri = null)
                    }
                } else {
                    item
                }
            }

            val payload = InventoryBackupPayload(
                version = 2,
                app = "IventoryBOX",
                exportedAt = System.currentTimeMillis(),
                boxes = boxes,
                items = portableItems,
                movements = movements
            )
            val jsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)

            ZipOutputStream(outputStream.buffered()).use { zos ->
                zos.putNextEntry(ZipEntry("backup.json"))
                zos.write(jsonBytes)
                zos.closeEntry()

                exportedPhotos.forEach { (entryPath, file) ->
                    zos.putNextEntry(ZipEntry(entryPath))
                    file.inputStream().use { fis -> fis.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            Triple(items.size, boxes.size, exportedPhotos.size)
        }

    suspend fun importBackupBytes(rawBytes: ByteArray, replaceExisting: Boolean): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            val isZip = rawBytes.size >= 2 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
            if (!isZip) {
                return@withContext importBackupJson(rawBytes.toString(Charsets.UTF_8), replaceExisting)
            }

            val baseDir = filesDir ?: throw IllegalStateException("filesDir no disponible")
            val photosDir = File(baseDir, "photos").apply { mkdirs() }
            var jsonString: String? = null
            val restoredFiles = mutableMapOf<String, String>()

            ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name
                        if (name == "backup.json" || name.endsWith("/backup.json")) {
                            jsonString = zis.readBytes().toString(Charsets.UTF_8)
                        } else if (name.startsWith("photos/")) {
                            val fileName = File(name).name
                            if (fileName.isNotBlank() && !fileName.contains("..")) {
                                val outFile = File(photosDir, fileName)
                                outFile.outputStream().use { fos -> zis.copyTo(fos) }
                                restoredFiles[fileName] = outFile.absolutePath
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val rawJson = jsonString ?: throw IllegalArgumentException("El archivo ZIP no contiene backup.json")
            val payload = json.decodeFromString<InventoryBackupPayload>(rawJson)
            val remappedItems = payload.items.map { item ->
                val uri = item.photoUri
                if (!uri.isNullOrBlank()) {
                    val fileName = File(uri).name
                    val localPath = restoredFiles[fileName]
                    item.copy(photoUri = localPath)
                } else {
                    item
                }
            }

            val validItemIds = remappedItems.map { it.id }.toSet()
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
                itemDao.upsertAll(remappedItems)
                if (validMovements.isNotEmpty()) {
                    movementDao.insertAll(validMovements)
                }
            }

            if (replaceExisting) {
                cleanupOrphanPhotos()
            }
            remappedItems.size to validMovements.size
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
        cleanupOrphanPhotos()
        val hasItems = itemDao.count() > 0
        val hasBoxes = boxDao.count() > 0
        if (hasItems && hasBoxes) return

        val now = System.currentTimeMillis()
        val cajaPrincipalId = "11111111-1111-4111-8111-111111111101"
        val cajaPrincipalQr = "inv://c/$cajaPrincipalId"

        val initialBoxes = listOf(
            StorageBox(
                id = cajaPrincipalId,
                name = "Caja Principal",
                size = BoxSize.MEDIANA,
                qrCode = cajaPrincipalQr,
                colorHex = "#0D9488",
                notes = "Estante principal",
                createdAt = now - 6000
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
                qrCode = cajaPrincipalQr,
                tags = "#herramienta #manual #taller",
                quantity = 2,
                minStock = 1,
                locationBox = "Caja Principal",
                notes = "Estante principal · Acero",
                updatedAt = now - 5000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111102",
                name = "Cinta Métrica 5m",
                qrCode = cajaPrincipalQr,
                tags = "#medicion #carpinteria",
                quantity = 1,
                minStock = 1,
                locationBox = "Caja Principal",
                notes = "Amarillo · Carpintería",
                updatedAt = now - 3000
            ),
            InventoryItem(
                id = "21111111-1111-4111-8111-111111111103",
                name = "Cinta Aislante Negra",
                qrCode = cajaPrincipalQr,
                tags = "#electricidad #cables",
                quantity = 4,
                minStock = 2,
                locationBox = "Caja Principal",
                notes = "PVC aislante",
                updatedAt = now - 2000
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
