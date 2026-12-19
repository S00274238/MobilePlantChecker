package com.example.myplantchecker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Plant::class], version = 1, exportSchema = false)
abstract class PlantDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao

    companion object {
        fun open(context: Context, name: String = "plantcheck.db"): PlantDatabase {
            return Room.databaseBuilder(context.applicationContext, PlantDatabase::class.java, name)
                .build()
        }
    }
}
