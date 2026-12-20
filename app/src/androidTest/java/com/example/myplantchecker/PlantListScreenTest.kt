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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.example.myplantchecker.data.Plant
import com.example.myplantchecker.data.PlantDatabase
import com.example.myplantchecker.data.PlantRepository
import com.example.myplantchecker.ui.theme.MyPlantCheckerTheme
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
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
                    PlantListScreen(viewModel { PlantViewModel(repository) }, {}, {})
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
                    PlantFormScreen(viewModel { PlantViewModel(repository) }) { closed = true }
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

    @Test
    fun tappingPlantOpensItsDetailsAndBackReturnsToCollection() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            val fern = Plant(name = "Fern", location = "Study", notes = "Rotate weekly")
            val id = runBlocking {
                repository.add(Plant(name = "Fern", location = "Kitchen"))
                repository.add(fern)
            }
            compose.setContent {
                MyPlantCheckerTheme {
                    PlantCheckNavigation { PlantViewModel(repository) }
                }
            }

            compose.onNodeWithText("My Plants").performClick()
            waitForText("Study")
            compose.onNodeWithText("Study").performClick()
            waitForText("Rotate weekly")
            compose.onNodeWithText("Plant details").assertIsDisplayed()
            compose.onNodeWithText("Water every 7 days").assertIsDisplayed()
            compose.onNodeWithText("Kitchen").assertDoesNotExist()
            compose.onNodeWithContentDescription("Back").performClick()
            waitForText("Kitchen")

            compose.onNodeWithText("Study").performClick()
            waitForText("Rotate weekly")
            runBlocking { repository.delete(fern.copy(id = id)) }
            waitForText("This plant is no longer in your collection.")
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
            waitForText("Kitchen")
            compose.onNodeWithText("Study").assertDoesNotExist()
        } finally {
            database.close()
        }
    }

    @Test
    fun editPlantCancelsOrUpdatesTheSameRecord() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            val fern = Plant(name = "Fern", species = "Boston fern", location = "Study",
                wateringIntervalDays = 4, notes = "Mist leaves")
            val id = runBlocking { repository.add(fern) }
            compose.setContent {
                MyPlantCheckerTheme { PlantCheckNavigation { PlantViewModel(repository) } }
            }
            compose.onNodeWithText("My Plants").performClick()
            waitForText("Fern")
            compose.onNodeWithText("Fern").performClick()
            waitForText("Mist leaves")
            val edit = compose.onNodeWithText("Edit plant")
            edit.performScrollTo().performClick()
            waitForText("4")
            val fields = compose.onAllNodes(hasSetTextAction())
            fields[0].performTextReplacement("Discard")
            compose.onNodeWithText("Cancel").performScrollTo().performClick()
            waitForText("Plant details")
            compose.onNodeWithText("Fern").assertIsDisplayed()

            edit.performScrollTo().performClick()
            waitForText("4")
            fields[0].performTextReplacement("Green fern")
            fields[3].performTextReplacement("0")
            val save = compose.onNodeWithText("Save changes")
            save.performScrollTo().performClick()
            assertEquals(fern.copy(id = id), runBlocking { repository.plants.first().single() })
            fields[3].performTextReplacement("6")
            save.performScrollTo().performClick()
            waitForText("Plant details")
            waitForText("Water every 6 days")
            assertEquals(fern.copy(id = id, name = "Green fern", wateringIntervalDays = 6),
                runBlocking { repository.plants.first().single() })
            compose.onNodeWithContentDescription("Back").performClick()
            waitForText("Green fern")
            compose.onNodeWithText("Green fern").performClick()
            waitForText("Mist leaves")
            compose.onNodeWithText("Water every 6 days").assertIsDisplayed()
        } finally {
            database.close()
        }
    }

    @Test
    fun deleteRequiresConfirmationAndRemovesOnlySelectedPlant() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            val first = Plant(name = "Fern", location = "Study")
            val firstId = runBlocking {
                val id = repository.add(first)
                repository.add(Plant(name = "Fern", location = "Kitchen"))
                id
            }
            compose.setContent {
                MyPlantCheckerTheme { PlantCheckNavigation { PlantViewModel(repository) } }
            }
            compose.onNodeWithText("My Plants").performClick()
            waitForText("Kitchen")
            compose.onNodeWithText("Kitchen").performClick()
            waitForText("Plant details")
            val delete = compose.onNodeWithText("Delete plant")
            delete.performScrollTo().performClick()
            waitForText("Delete Fern from your collection? This cannot be undone.")
            compose.onNodeWithText("Cancel").performClick()
            compose.onNodeWithText("Delete").assertDoesNotExist()
            assertEquals(2, runBlocking { repository.plants.first().size })

            delete.performScrollTo().performClick()
            compose.onNodeWithText("Delete").performClick()
            waitForText("Study")
            compose.onNodeWithText("Kitchen").assertDoesNotExist()
            assertEquals(first.copy(id = firstId), runBlocking { repository.plants.first().single() })

            compose.onNodeWithText("Study").performClick()
            waitForText("Plant details")
            delete.performScrollTo().performClick()
            compose.onNodeWithText("Delete").performClick()
            waitForText("Your collection is empty.")
            assertTrue(runBlocking { repository.plants.first().isEmpty() })
        } finally {
            database.close()
        }
    }

    @Test
    fun loggingWateringDisplaysTimestamp() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            val id = runBlocking { repository.add(Plant(name = "Fern")) }
            compose.setContent {
                MyPlantCheckerTheme { PlantCheckNavigation { PlantViewModel(repository) } }
            }
            compose.onNodeWithText("My Plants").performClick()
            waitForText("Fern")
            compose.onNodeWithText("Fern").performClick()
            waitForText("Plant details")
            val empty = compose.onNodeWithText("No watering recorded yet.")
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("No watering recorded yet.").fetchSemanticsNodes().isNotEmpty()
            }
            empty.performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Log watering").performScrollTo().performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("No watering recorded yet.").fetchSemanticsNodes().isEmpty()
            }
            val entry = runBlocking { repository.observeWaterings(id).first().single() }
            val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            compose.onNodeWithText(format.format(Date(entry.wateredAt))).performScrollTo().assertIsDisplayed()
        } finally {
            database.close()
        }
    }

    @Test
    fun wateringDateUsesLatestEntryAndCurrentInterval() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            val fern = Plant(name = "Fern", wateringIntervalDays = 1)
            val today = Calendar.getInstance()
            val format = DateFormat.getDateInstance(DateFormat.MEDIUM)
            fun daysFromToday(days: Int) = (today.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, days)
            }.time

            val id = runBlocking {
                val id = repository.add(fern)
                repository.logWatering(id, daysFromToday(-2).time)
                repository.logWatering(id, daysFromToday(-5).time)
                id
            }
            compose.setContent {
                MyPlantCheckerTheme { PlantCheckNavigation { PlantViewModel(repository) } }
            }
            compose.onNodeWithText("My Plants").performClick()
            waitForText("Fern")
            compose.onNodeWithText("Fern").performClick()
            waitForText("Watering overdue since " + format.format(daysFromToday(-1)))
            runBlocking { repository.update(fern.copy(id = id, wateringIntervalDays = 2)) }
            waitForText("Water today (" + format.format(today.time) + ")")
            compose.onNodeWithText("Log watering").performScrollTo().performClick()
            waitForText("Next watering: " + format.format(daysFromToday(2)))
        } finally {
            database.close()
        }
    }

    @Test
    fun dashboardUpdatesAfterWatering() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            compose.setContent {
                MyPlantCheckerTheme { PlantCheckNavigation { PlantViewModel(repository) } }
            }
            waitForText("Your collection is empty.")
            fun daysAgo(days: Int) = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -days)
            }.timeInMillis
            runBlocking {
                val fern = repository.add(Plant(name = "Fern", wateringIntervalDays = 1))
                repository.logWatering(fern, daysAgo(4))
                repository.logWatering(fern, daysAgo(1))
                repository.logWatering(repository.add(Plant(name = "Aloe")), daysAgo(10))
                repository.logWatering(repository.add(Plant(name = "Rose")), daysAgo(8))
                repository.add(Plant(name = "Ivy"))
            }
            waitForText("4")
            waitForText("1")
            waitForText("2")
            compose.onNodeWithText("Fern").performScrollTo().performClick()
            waitForText("Plant details")
            compose.onNodeWithText("Log watering").performScrollTo().performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Next watering:", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription("Back").performClick()
            waitForText("0")
            compose.onNodeWithText("Fern").assertDoesNotExist()
            compose.onNodeWithText("Ivy").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("First watering").assertIsDisplayed()
        } finally {
            database.close()
        }
    }

    @Test
    fun lightCheckOpensAndReturnsToPlant() {
        val database = Room.inMemoryDatabaseBuilder(compose.activity, PlantDatabase::class.java).build()
        try {
            val repository = PlantRepository(database.plantDao())
            runBlocking { repository.add(Plant(name = "Fern")) }
            compose.setContent {
                MyPlantCheckerTheme { PlantCheckNavigation { PlantViewModel(repository) } }
            }
            waitForText("Fern")
            compose.onNodeWithText("Fern").performClick()
            waitForText("Plant details")
            compose.onNodeWithText("Check light").performScrollTo().performClick()
            waitForText("Light check")
            val manager = compose.activity.getSystemService(android.hardware.SensorManager::class.java)
            if (manager?.getDefaultSensor(android.hardware.Sensor.TYPE_LIGHT) == null) {
                waitForText("The light sensor is unavailable on this device.")
            } else {
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithText(" lux", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            }
            compose.onNodeWithContentDescription("Back").performClick()
            waitForText("Plant details")
            compose.onNodeWithText("Fern").assertExists()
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
