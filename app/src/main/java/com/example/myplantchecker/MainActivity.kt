package com.example.myplantchecker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.myplantchecker.ui.theme.MyPlantCheckerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PlantCheckApplication
        setContent {
            MyPlantCheckerTheme {
                PlantCheckNavigation { PlantViewModel(app.plantRepository) }
            }
        }
    }
}
