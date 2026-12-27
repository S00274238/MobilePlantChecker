package com.example.myplantchecker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlantSummary(
    val id: Long,
    val name: String,
    val species: String,
    val location: String,
    val wateringIntervalDays: Int,
    val lastWatered: Long?
)

@Dao
interface PlantDao {
    @Query("SELECT * FROM plants ORDER BY name COLLATE NOCASE, id")
    fun observePlants(): Flow<List<Plant>>

    @Query("""
        SELECT p.id, p.name, p.species, p.location, p.wateringIntervalDays, MAX(w.wateredAt) AS lastWatered
        FROM plants p LEFT JOIN waterings w ON p.id = w.plantId
        GROUP BY p.id
        ORDER BY p.name COLLATE NOCASE, p.id
    """)
    fun observeDashboard(): Flow<List<PlantSummary>>

    @Query("SELECT * FROM plants WHERE id = :id")
    fun observePlant(id: Long): Flow<Plant?>

    @Insert
    suspend fun insert(plant: Plant): Long

    @Insert
    suspend fun insertWatering(watering: Watering)

    @Query("SELECT * FROM waterings WHERE plantId = :plantId ORDER BY wateredAt DESC, id DESC")
    fun observeWaterings(plantId: Long): Flow<List<Watering>>

    @Update
    suspend fun update(plant: Plant): Int

    @Delete
    suspend fun delete(plant: Plant): Int
}
