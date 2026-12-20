package com.example.myplantchecker.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plants")
data class Plant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val species: String = "",
    val location: String = "",
    val wateringIntervalDays: Int = 7,
    val notes: String = "",
    @Embedded val lightCheck: LightComparison? = null
)

data class LightComparison(
    val spotALux: Int,
    val spotBLux: Int,
    val measuredAt: Long
)
