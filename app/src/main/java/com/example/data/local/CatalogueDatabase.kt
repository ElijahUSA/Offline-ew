package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WorkEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CatalogueDatabase : RoomDatabase() {
    abstract fun workEntryDao(): WorkEntryDao

    companion object {
        @Volatile
        private var instance: CatalogueDatabase? = null

        fun getInstance(context: Context): CatalogueDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CatalogueDatabase::class.java,
                    "weiss_catalogue.db",
                ).build().also { instance = it }
            }
    }
}
