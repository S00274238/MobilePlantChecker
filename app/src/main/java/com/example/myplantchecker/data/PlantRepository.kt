package com.example.myplantchecker.data

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun File.photoDirectory(plantId: Long) = File(this, "plant-photos/$plantId")

class PlantRepository(private val dao: PlantDao, private val filesDir: File? = null) {
    val plants = dao.observePlants()
    val dashboard = dao.observeDashboard()

    fun observePlant(id: Long) = dao.observePlant(id)

    fun observeWaterings(plantId: Long) = dao.observeWaterings(plantId)

    suspend fun logWatering(plantId: Long, wateredAt: Long = System.currentTimeMillis()) {
        dao.insertWatering(Watering(plantId = plantId, wateredAt = wateredAt))
    }

    suspend fun add(plant: Plant): Long {
        require(plant.id == 0L) { "A new plant must have an automatically generated ID" }
        return dao.insert(plant.validated())
    }

    suspend fun update(plant: Plant): Boolean = dao.update(plant.validated()) == 1

    suspend fun delete(plant: Plant): Boolean {
        if (dao.delete(plant) != 1) return false
        withContext(Dispatchers.IO) {
            filesDir?.photoDirectory(plant.id)?.deleteRecursively()
        }
        return true
    }

    private fun Plant.validated(): Plant {
        require(name.isNotBlank()) { "Enter a plant name" }
        require(wateringIntervalDays in 1..365) { "Watering interval must be 1 to 365 days" }
        return copy(name = name.trim(), species = species.trim(), location = location.trim(), notes = notes.trim())
    }
}
