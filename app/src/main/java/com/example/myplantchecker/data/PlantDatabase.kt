package com.example.myplantchecker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Plant::class, Watering::class], version = 2, exportSchema = false)
abstract class PlantDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao

    companion object {
        private val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE waterings (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        plantId INTEGER NOT NULL,
                        wateredAt INTEGER NOT NULL,
                        FOREIGN KEY(plantId) REFERENCES plants(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX index_waterings_plantId ON waterings(plantId)")
            }
        }

        fun open(context: Context, name: String = "plantcheck.db"): PlantDatabase {
            return Room.databaseBuilder(context.applicationContext, PlantDatabase::class.java, name)
                .addMigrations(migration1To2)
                .build()
        }
    }
}
