package com.cbastianortizz.iventorybox.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class InventoryConverters {
    @TypeConverter
    fun fromMovementType(type: MovementType): String = type.name

    @TypeConverter
    fun toMovementType(value: String): MovementType =
        runCatching { MovementType.valueOf(value) }.getOrDefault(MovementType.ADJUST)

    @TypeConverter
    fun fromBoxSize(size: BoxSize): String = size.name

    @TypeConverter
    fun toBoxSize(value: String): BoxSize =
        runCatching { BoxSize.valueOf(value) }.getOrDefault(BoxSize.MEDIANA)
}

@Database(
    entities = [InventoryItem::class, StockMovement::class, StorageBox::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(InventoryConverters::class)
abstract class IventoryDatabase : RoomDatabase() {
    abstract fun itemDao(): InventoryItemDao
    abstract fun movementDao(): StockMovementDao
    abstract fun boxDao(): StorageBoxDao

    companion object {
        @Volatile
        private var INSTANCE: IventoryDatabase? = null

        fun getInstance(context: Context): IventoryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IventoryDatabase::class.java,
                    "iventorybox.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
