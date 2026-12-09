package com.example.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.weather.ui.navigation.WeatherNavHost
import com.example.weather.ui.theme.WeatherTheme

/**
 * Единственная Activity в проекте.
 * Весь интерфейс — Compose, навигация — Navigation Compose (см. ui/navigation).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Современный вид: контент рисуется под статус-баром и панелью навигации
        enableEdgeToEdge()

        setContent {
            WeatherTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    WeatherNavHost()
                }
            }
        }
    }
}
