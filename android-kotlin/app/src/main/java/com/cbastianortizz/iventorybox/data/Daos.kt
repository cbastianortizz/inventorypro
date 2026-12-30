package com.cbastianortizz.iventorybox.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StorageBoxDao {

    @Query("SELECT * FROM storage_boxes ORDER BY name ASC")
    fun observeAll(): Flow<List<StorageBox>>

    @Query("SELECT * FROM storage_boxes WHERE qrCode = :code OR id = :code LIMIT 1")
    suspend fun findByQrOrId(code: String): StorageBox?

    @Query("SELECT * FROM storage_boxes WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): StorageBox?

    @Query("SELECT * FROM storage_boxes ORDER BY name ASC")
    suspend fun getAllOnce(): List<StorageBox>

    @Query("SELECT COUNT(*) FROM storage_boxes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(box: StorageBox)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(boxes: List<StorageBox>)

    @Delete
    suspend fun delete(box: StorageBox)

    @Query("DELETE FROM storage_boxes")
    suspend fun deleteAll()
}

@Dao
interface InventoryItemDao {

    @Query("SELECT * FROM inventory_items ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<InventoryItem>>

    @Query(
        """
        SELECT * FROM inventory_items
        WHERE name LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
           OR locationBox LIKE '%' || :query || '%'
           OR qrCode LIKE '%' || :query || '%'
           OR id LIKE '%' || :query || '%'
           OR notes LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
        """
    )
    fun search(query: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE locationBox = :box ORDER BY name ASC")
    fun observeByLocationBox(box: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE quantity <= minStock ORDER BY quantity ASC, name ASC")
    fun observeLowStock(): Flow<List<InventoryItem>>

    @Query("SELECT DISTINCT locationBox FROM inventory_items WHERE locationBox != '' ORDER BY locationBox ASC")
    fun observeLocationBoxes(): Flow<List<String>>

    @Query("SELECT * FROM inventory_items WHERE qrCode = :code OR id = :code LIMIT 1")
    suspend fun findByQrOrId(code: String): InventoryItem?

    @Query("SELECT * FROM inventory_items WHERE qrCode = :code")
    suspend fun findAllByQr(code: String): List<InventoryItem>

    @Query("SELECT * FROM inventory_items WHERE locationBox = :boxName ORDER BY name ASC")
    suspend fun findByLocationBox(boxName: String): List<InventoryItem>

    @Query("SELECT * FROM inventory_items ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<InventoryItem>

    @Query("SELECT COUNT(*) FROM inventory_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InventoryItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<InventoryItem>)

    @Delete
    suspend fun delete(item: InventoryItem)

    @Query("UPDATE inventory_items SET locationBox = :newName WHERE locationBox = :oldName")
    suspend fun renameLocationBox(oldName: String, newName: String)

    @Query("UPDATE inventory_items SET locationBox = '' WHERE locationBox = :boxName")
    suspend fun clearLocationBox(boxName: String)

    @Query("DELETE FROM inventory_items")
    suspend fun deleteAll()
}

@Dao
interface StockMovementDao {

    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements WHERE itemId = :itemId ORDER BY createdAt DESC")
    fun observeByItem(itemId: String): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<StockMovement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: StockMovement)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movements: List<StockMovement>)

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAll()
}
