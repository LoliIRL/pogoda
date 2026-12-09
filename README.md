# Погода (Open-Meteo) — семестровый проект по мобильной разработке

Приложение на Jetpack Compose: сетевые запросы к Open-Meteo, кэш в Room, офлайн-режим,
погода по районам города. API-ключ **не требуется**.

## Экраны

| Экран | Что делает |
|---|---|
| **Мои города** | сохранённые города с текущей температурой, pull-to-refresh, удаление, пустое состояние, плашка «нет сети» |
| **Поиск города** | поиск через геокодер Open-Meteo, debounce 400 мс, добавление в список |
| **Погода города** | текущая погода, почасовой прогноз, 7 дней, восход/закат, кнопка перехода к районам |
| **Погода по районам** | список из 9 районов (Северный, Центр, Юго-восточный...) с температурой; данные — сетка точек вокруг центра города, один запрос к API |
| **Настройки** | °C/°F и м/с / км/ч, хранятся в DataStore |

## Архитектура (MVVM, три слоя)

```
data/     remote (Retrofit + DTO), local (Room + DataStore), mapper, repository
domain/   model (City, CurrentWeather, ...), repository (интерфейсы), util (ApiResult)
ui/       navigation, theme, components, cities / search / detail / map / settings
```

* **Repository** — единственный источник правды: `WeatherRepositoryImpl` объединяет сеть и Room.
  ViewModel зависит только от интерфейсов `WeatherRepository` / `SettingsRepository`.
* **UiState** — отдельный `data class` на каждый экран; UI рисуется только по нему.
* **События** — `sealed interface ...Event` + `ViewModel.onEvent(...)`.
* **DI** — ручной контейнер `AppContainer` (без Hilt), фабрики `viewModelFactory`.

## Что показывает каждый критерий

| Критерий | Файлы |
|---|---|
| Разделение на слои | пакеты `data/domain/ui`, мапперы между тремя моделями |
| ViewModel и State | `ui/*/…ViewModel.kt` (UiState + Event + StateFlow) |
| Repository | `data/repository/WeatherRepositoryImpl.kt` |
| Retrofit + обработка ошибок | `data/remote/OpenMeteoApi.kt`, `SafeApiCall.kt`, `ApiResult` |
| Корутины | `viewModelScope`, `Dispatchers.IO`, `Flow`, `stateIn`, отмена через `CancellationException` |
| Загрузка/ошибки в UI | `LoadingSkeleton`, `ErrorState`, Snackbar с «Повторить», `CacheBanner` |
| Реактивный UI | `collectAsStateWithLifecycle`, Flow из Room |
| Поворот экрана | ViewModel + `rememberSaveable` (текст поиска) |
| Навигация | `ui/navigation/AppNavigation.kt`, типизированные `@Serializable` маршруты |
| Кэш/офлайн | Room, стратегия cache-first, `CACHE_TTL_MS = 15 мин` |
| Качество кода | комментарии к нетривиальным местам, константы, переиспользуемые компоненты |

## Как проверить офлайн-режим

1. Добавить город при включённом интернете (погода загрузится и сохранится в Room).
2. Включить авиарежим.
3. Полностью закрыть приложение и открыть снова — города и погода отображаются,
   сверху появляется плашка «Нет сети — показаны сохранённые данные».

## Сборка

Требования: JDK 17, Android SDK (platform 35).

```bash
# Windows
set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.17.10-hotspot
gradlew.bat :app:assembleDebug
```

Готовый APK уже собран и лежит здесь:

* `dist/pogoda-debug.apk` (копия для телефона)
* `app/build/outputs/apk/debug/app-debug.apk` (оригинал после сборки)

Установка на телефон: перекинуть APK на устройство и открыть (разрешить установку
из неизвестных источников) либо `adb install -r dist/pogoda-debug.apk`.

Или просто открыть папку проекта в Android Studio и нажать Run.


## Источник данных

Open-Meteo — <https://open-meteo.com> (бесплатно для некоммерческого использования,
ключ не нужен), геокодер — GeoNames. Данные кэшируются на 15 минут, чтобы не тратить лимиты API.

## Отчёт по работе

Готовый отчёт: `report/Otchet_Pogoda_Kiselev.docx` (формат Word, A4, Times New Roman 14, интервал 1.5).
Текст отчёта — `report/build-report.ps1`, генератор `.docx` — `report/make-docx.ps1`
(собирает файл напрямую в формате OOXML, Word для этого не требуется).

Чтобы вставить скриншоты, положите их в `report/images/` с именами
`01-goroda.png`, `02-pogoda-goroda.png`, `03-rayony.png` и запустите:

```powershell
powershell -ExecutionPolicy Bypass -File report\make-docx.ps1
```

