package com.pebble.icons.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        IconStyle::class,
        LayerEntity::class,
        PackEntity::class,
        AppliedState::class,
    ],
    version = 2,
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

        // Non-destructive migration preserving all existing user icons, layers, and packs.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE icon_styles ADD COLUMN shapeType TEXT NOT NULL DEFAULT 'PEBBLE'")
                db.execSQL("ALTER TABLE icon_styles ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE icon_styles ADD COLUMN category TEXT NOT NULL DEFAULT 'Custom'")
                db.execSQL("ALTER TABLE applied_state ADD COLUMN isApplied INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): PebbleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PebbleDatabase::class.java,
                    "pebble_icons.db",
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
