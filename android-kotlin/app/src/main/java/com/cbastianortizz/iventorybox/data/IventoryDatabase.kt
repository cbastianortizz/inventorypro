package com.cbastianortizz.iventorybox.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    exportSchema = true
)
@TypeConverters(InventoryConverters::class)
abstract class IventoryDatabase : RoomDatabase() {
    abstract fun itemDao(): InventoryItemDao
    abstract fun movementDao(): StockMovementDao
    abstract fun boxDao(): StorageBoxDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inventory_items ADD COLUMN photoUri TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS storage_boxes (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        size TEXT NOT NULL,
                        customDimensions TEXT NOT NULL,
                        qrCode TEXT NOT NULL,
                        colorHex TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_storage_boxes_qrCode ON storage_boxes(qrCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_storage_boxes_name ON storage_boxes(name)")
            }
        }

        @Volatile
        private var INSTANCE: IventoryDatabase? = null

        fun getInstance(context: Context): IventoryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IventoryDatabase::class.java,
                    "iventorybox.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
