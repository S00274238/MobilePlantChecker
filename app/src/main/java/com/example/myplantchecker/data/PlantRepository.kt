package com.example.myplantchecker.data

class PlantRepository(private val dao: PlantDao) {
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

    suspend fun delete(plant: Plant): Boolean = dao.delete(plant) == 1

    private fun Plant.validated(): Plant {
        require(name.isNotBlank()) { "Enter a plant name" }
        require(wateringIntervalDays in 1..365) { "Watering interval must be 1 to 365 days" }
        return copy(name = name.trim(), species = species.trim(), location = location.trim(), notes = notes.trim())
    }
}
