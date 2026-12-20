package com.example.myplantchecker

import android.app.Application
import com.example.myplantchecker.data.PlantDatabase
import com.example.myplantchecker.data.PlantRepository

class PlantCheckApplication : Application() {
    val plantRepository by lazy {
        PlantRepository(PlantDatabase.open(this).plantDao(), filesDir)
    }
}
