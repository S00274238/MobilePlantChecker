package com.example.myplantchecker

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.example.myplantchecker.data.PlantDatabase
import com.example.myplantchecker.data.PlantRepository

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class PlantCheckApplication : Application() {
    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    override fun onCreate() {
        super.onCreate()
        val saved = getSharedPreferences("settings", MODE_PRIVATE).getString("theme", null)
        themeMode = ThemeMode.entries.find { it.name == saved } ?: ThemeMode.SYSTEM
    }

    fun selectTheme(mode: ThemeMode) {
        themeMode = mode
        getSharedPreferences("settings", MODE_PRIVATE).edit { putString("theme", mode.name) }
    }

    val plantRepository by lazy {
        PlantRepository(PlantDatabase.open(this).plantDao(), filesDir)
    }
}
