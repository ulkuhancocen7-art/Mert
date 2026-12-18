package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DownloadedTrackEntity::class,
        PlayHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DalgaDatabase : RoomDatabase() {
    abstract fun dalgaDao(): DalgaDao

    companion object {
        @Volatile
        private var INSTANCE: DalgaDatabase? = null

        fun getInstance(context: Context): DalgaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DalgaDatabase::class.java,
                    "dalga_music.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
