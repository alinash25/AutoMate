package com.example.automate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DiagnosticRecordEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AutoMateDatabase : RoomDatabase() {

    abstract fun diagnosticRecordDao(): DiagnosticRecordDao

    companion object {
        private const val DATABASE_NAME = "automate.db"

        fun build(context: Context): AutoMateDatabase =
            Room.databaseBuilder(context, AutoMateDatabase::class.java, DATABASE_NAME)
                .build()
    }
}
