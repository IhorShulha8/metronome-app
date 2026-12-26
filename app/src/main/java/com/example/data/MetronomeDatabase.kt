package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SinglePreset::class, ChainPreset::class], version = 1, exportSchema = false)
abstract class MetronomeDatabase : RoomDatabase() {
    abstract fun metronomeDao(): MetronomeDao

    companion object {
        @Volatile
        private var INSTANCE: MetronomeDatabase? = null

        fun getDatabase(context: Context): MetronomeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MetronomeDatabase::class.java,
                    "metronome_database"
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
