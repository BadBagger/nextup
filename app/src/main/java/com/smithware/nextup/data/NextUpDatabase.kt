package com.smithware.nextup.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [MediaItem::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class NextUpDatabase : RoomDatabase() {
    abstract fun dao(): NextUpDao

    companion object {
        @Volatile private var instance: NextUpDatabase? = null

        fun get(context: Context): NextUpDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NextUpDatabase::class.java,
                    "nextup.db"
                )
                    .addMigrations(Migration1To2)
                    .build()
                    .also { instance = it }
            }
    }
}

private object Migration1To2 : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE media_items ADD COLUMN lastIgnoredAt INTEGER NOT NULL DEFAULT 0")
    }
}
