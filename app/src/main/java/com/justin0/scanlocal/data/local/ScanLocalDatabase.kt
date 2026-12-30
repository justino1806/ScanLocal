package com.justin0.scanlocal.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScanDocumentEntity::class], version = 1, exportSchema = false)
abstract class ScanLocalDatabase : RoomDatabase() {
    abstract fun scanDocumentDao(): ScanDocumentDao

    companion object {
        @Volatile
        private var instance: ScanLocalDatabase? = null

        fun getInstance(context: Context): ScanLocalDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScanLocalDatabase::class.java,
                    "scanlocal.db"
                ).build().also { instance = it }
            }
        }
    }
}