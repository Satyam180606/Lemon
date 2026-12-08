package com.example.lemon.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.lemon.data.local.dao.AppConfigDao
import com.example.lemon.data.local.dao.DailyUsageDao
import com.example.lemon.data.local.dao.SessionLogDao
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.DailyUsageEntity
import com.example.lemon.data.local.entity.SessionLogEntity

@Database(
    entities = [
        DailyUsageEntity::class,
        AppConfigEntity::class,
        SessionLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dailyUsageDao(): DailyUsageDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun sessionLogDao(): SessionLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lemon_focus_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
