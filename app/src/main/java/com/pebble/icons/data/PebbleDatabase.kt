package com.pebble.icons.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        IconStyle::class,
        LayerEntity::class,
        PackEntity::class,
        AppliedState::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class PebbleDatabase : RoomDatabase() {
    abstract fun iconStyleDao(): IconStyleDao
    abstract fun layerDao(): LayerDao
    abstract fun packDao(): PackDao
    abstract fun appliedStateDao(): AppliedStateDao

    companion object {
        @Volatile
        private var instance: PebbleDatabase? = null

        fun getInstance(context: Context): PebbleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PebbleDatabase::class.java,
                    "pebble_icons.db",
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
