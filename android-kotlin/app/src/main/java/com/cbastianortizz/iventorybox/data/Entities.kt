package com.cbastianortizz.iventorybox.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class MovementType {
    IN,
    OUT,
    ADJUST
}

@Serializable
enum class BoxSize(val label: String, val hint: String) {
    PEQUENA("Pequeña", "Ej. 20x15x10 cm"),
    MEDIANA("Mediana", "Ej. 35x25x20 cm"),
    GRANDE("Grande", "Ej. 55x40x35 cm"),
    EXTRA_GRANDE("Extra grande", "Ej. 75x50x45 cm"),
    PERSONALIZADA("Personalizada", "Medidas propias")
}

@Serializable
@Entity(
    tableName = "storage_boxes",
    indices = [
        Index(value = ["qrCode"]),
        Index(value = ["name"])
    ]
)
data class StorageBox(
    @PrimaryKey
    val id: String,
    val name: String,
    val size: BoxSize = BoxSize.MEDIANA,
    val customDimensions: String = "",
    val qrCode: String = "",
    val colorHex: String = "#0D9488",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "inventory_items",
    indices = [
        Index(value = ["qrCode"]),
        Index(value = ["locationBox"]),
        Index(value = ["name"])
    ]
)
data class InventoryItem(
    @PrimaryKey
    val id: String,
    val name: String,
    val qrCode: String,
    val tags: String = "",
    val quantity: Int = 0,
    val minStock: Int = 1,
    val locationBox: String = "",
    val notes: String = "",
    val photoUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean
        get() = quantity <= minStock

    fun parsedTags(): List<String> =
        tags.split(',', ' ')
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
}

@Serializable
@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = InventoryItem::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["itemId"]),
        Index(value = ["createdAt"])
    ]
)
data class StockMovement(
    @PrimaryKey
    val id: String,
    val itemId: String,
    val itemName: String = "",
    val type: MovementType,
    val delta: Int,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
