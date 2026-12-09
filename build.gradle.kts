// Корневой build-файл: здесь только объявляем версии плагинов (apply false),
// сами плагины подключаются в модуле app.
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    // Плагин Compose-компилятора (обязателен начиная с Kotlin 2.0)
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    // Нужен для type-safe навигации (@Serializable маршруты)
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
    // KSP генерирует код Room
    id("com.google.devtools.ksp") version "2.0.21-1.0.25" apply false
}
