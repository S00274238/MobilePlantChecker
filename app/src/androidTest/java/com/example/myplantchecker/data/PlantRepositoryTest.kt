package com.example.myplantchecker.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlantRepositoryTest {
    @Test
    fun upgradeKeepsPlantsAndWateringsBelongToTheirPlant() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "watering-migration-test.db"
        context.deleteDatabase(file)
        context.openOrCreateDatabase(file, 0, null).use { db ->
            db.execSQL("""
                CREATE TABLE plants (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
                    species TEXT NOT NULL, location TEXT NOT NULL,
                    wateringIntervalDays INTEGER NOT NULL, notes TEXT NOT NULL
                )
            """.trimIndent())
            db.execSQL("INSERT INTO plants VALUES (1, ?, ?, ?, 7, ?)",
                arrayOf("Fern", "Boston fern", "Study", "Mist leaves"))
            db.version = 1
        }
        var db = PlantDatabase.open(context, file)
        try {
            val fern = Plant(1, "Fern", "Boston fern", "Study", 7, "Mist leaves")
            val repository = PlantRepository(db.plantDao())
            assertEquals(fern, repository.observePlant(1).first())
            assertTrue(repository.observeWaterings(1).first().isEmpty())
            val otherId = repository.add(Plant(name = "Aloe"))
            repository.logWatering(1, 200L)
            repository.logWatering(otherId, 300L)
            repository.logWatering(1, 100L)
            db.close()

            db = PlantDatabase.open(context, file)
            val reopened = PlantRepository(db.plantDao())
            val history = reopened.observeWaterings(1)
            assertEquals(listOf(200L, 100L), history.first().map { it.wateredAt })
            assertTrue(reopened.delete(fern))
            assertTrue(history.first().isEmpty())
            assertEquals(300L, reopened.observeWaterings(otherId).first().single().wateredAt)
        } finally {
            db.close()
            context.deleteDatabase(file)
        }
    }

    @Test
    fun plantSurvivesReopeningAndCanBeEditedAndDeleted() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val testFile = "plant-repository-test.db"
        context.deleteDatabase(testFile)
        var database = PlantDatabase.open(context, testFile)
        try {
            val plant = Plant(name = "Monstera", location = "Living room")
            val initial = PlantRepository(database.plantDao())
            val id = initial.add(plant)
            val saved = plant.copy(id = id, lightCheck = LightComparison(375, 950, 123456L))
            assertTrue(initial.update(saved))
            database.close()

            database = PlantDatabase.open(context, testFile)
            val repository = PlantRepository(database.plantDao())
            assertEquals(saved, repository.observePlant(id).first())

            val edited = saved.copy(wateringIntervalDays = 10)
            assertTrue(repository.update(edited))
            assertEquals(listOf(edited), repository.plants.first())

            assertTrue(repository.delete(edited))
            assertNull(repository.observePlant(id).first())
            assertTrue(repository.plants.first().isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(testFile)
        }
    }
}
