package com.example.weather.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.weather.ui.cities.CitiesScreen
import com.example.weather.ui.detail.DetailScreen
import com.example.weather.ui.districts.DistrictsScreen
import com.example.weather.ui.search.SearchScreen
import com.example.weather.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

/**
 * Маршруты навигации — типизированные (type-safe navigation, Navigation Compose 2.8+).
 *
 * Вместо строк "detail/{cityId}" используются @Serializable-классы:
 * компилятор проверяет типы аргументов, а город передаётся как Long, а не как текст.
 */
@Serializable
data object CitiesRoute

@Serializable
data object SearchRoute

@Serializable
data class DetailRoute(val cityId: Long)

@Serializable
data class DistrictsRoute(val cityId: Long)

@Serializable
data object SettingsRoute

/**
 * Единственное место, где описана вся навигация приложения.
 * Экраны ничего не знают друг о друге — они лишь вызывают колбэки.
 */
@Composable
fun WeatherNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = CitiesRoute) {

        composable<CitiesRoute> {
            CitiesScreen(
                onCityClick = { cityId -> navController.navigate(DetailRoute(cityId)) },
                onAddCityClick = { navController.navigate(SearchRoute) },
                onSettingsClick = { navController.navigate(SettingsRoute) },
            )
        }

        composable<SearchRoute> {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onCityAdded = { cityId ->
                    navController.navigate(DetailRoute(cityId)) {
                        // Поиск закрываем, чтобы кнопка «Назад» вела сразу к списку городов
                        popUpTo<SearchRoute> { inclusive = true }
                    }
                },
            )
        }

        composable<DetailRoute> { entry ->
            val route = entry.toRoute<DetailRoute>()
            DetailScreen(
                cityId = route.cityId,
                onBack = { navController.popBackStack() },
                onOpenDistricts = { navController.navigate(DistrictsRoute(route.cityId)) },
            )
        }

        composable<DistrictsRoute> { entry ->
            val route = entry.toRoute<DistrictsRoute>()
            DistrictsScreen(
                cityId = route.cityId,
                onBack = { navController.popBackStack() },
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
