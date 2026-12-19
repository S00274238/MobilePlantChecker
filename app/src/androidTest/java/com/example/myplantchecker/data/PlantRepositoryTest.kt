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
    fun plantSurvivesReopeningAndCanBeEditedAndDeleted() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val testFile = "plant-repository-test.db"
        context.deleteDatabase(testFile)
        var database = PlantDatabase.open(context, testFile)
        try {
            val plant = Plant(name = "Monstera", location = "Living room")
            val id = PlantRepository(database.plantDao()).add(plant)
            database.close()

            database = PlantDatabase.open(context, testFile)
            val repository = PlantRepository(database.plantDao())
            val saved = plant.copy(id = id)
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
