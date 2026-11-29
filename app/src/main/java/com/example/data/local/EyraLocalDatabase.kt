package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CapturedNotificationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EyraLocalDatabase : RoomDatabase() {
    abstract fun capturedNotificationDao(): CapturedNotificationDao

    companion object {
        @Volatile
        private var INSTANCE: EyraLocalDatabase? = null

        fun getInstance(context: Context): EyraLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EyraLocalDatabase::class.java,
                    "eyra_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
