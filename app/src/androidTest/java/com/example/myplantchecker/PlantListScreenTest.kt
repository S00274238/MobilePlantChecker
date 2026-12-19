package com.example.myplantchecker

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.example.myplantchecker.data.Plant
import com.example.myplantchecker.data.PlantDatabase
import com.example.myplantchecker.data.PlantRepository
import com.example.myplantchecker.ui.theme.MyPlantCheckerTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlantListScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun listReflectsRoomChanges() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            compose.setContent {
                MyPlantCheckerTheme {
                    PlantListScreen(viewModel { PlantViewModel(repository) }) {}
                }
            }

            val empty = compose.activity.getString(R.string.no_plants)
            waitForText(empty)
            val plant = Plant(name = "Aloe", location = "Kitchen")
            val id = runBlocking { repository.add(plant) }
            waitForText("Aloe")
            compose.onNodeWithText("Kitchen").assertIsDisplayed()
            compose.onNodeWithText("Water every 7 days").assertIsDisplayed()
            compose.onNodeWithText(empty).assertDoesNotExist()

            val edited = plant.copy(id = id, wateringIntervalDays = 1)
            runBlocking { repository.update(edited) }
            waitForText("Water daily")
            runBlocking { repository.delete(edited) }
            waitForText(empty)
        } finally {
            database.close()
        }
    }

    @Test
    fun addPlantValidatesAndSavesOnce() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            var closed = false
            compose.setContent {
                MyPlantCheckerTheme {
                    AddPlantScreen(viewModel { PlantViewModel(repository) }) { closed = true }
                }
            }

            val save = compose.onNodeWithText("Save plant")
            save.performScrollTo().performClick()
            compose.onNodeWithText("Enter a plant name").performScrollTo().assertIsDisplayed()

            val fields = compose.onAllNodes(hasSetTextAction())
            fields[0].performTextInput("  Fern  ")
            fields[1].performTextInput("Boston fern")
            fields[2].performTextInput("Kitchen")
            fields[3].performTextReplacement("0")
            save.performScrollTo().performClick()
            compose.runOnIdle { check(!closed) }
            assertTrue(runBlocking { repository.plants.first().isEmpty() })

            fields[3].performTextReplacement("5")
            fields[4].performTextInput("Near window")
            save.performScrollTo().performClick()
            compose.waitUntil(5_000) { closed }
            val saved = runBlocking { repository.plants.first().single() }
            assertEquals("Fern", saved.name)
            assertEquals("Boston fern", saved.species)
            assertEquals("Kitchen", saved.location)
            assertEquals(5, saved.wateringIntervalDays)
            assertEquals("Near window", saved.notes)
        } finally {
            database.close()
        }
    }

    private fun waitForText(text: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(text).assertIsDisplayed()
    }
}
