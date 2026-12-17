# Собирает один текстовый файл со всем исходным кодом проекта и описанием.
# Запуск: powershell -ExecutionPolicy Bypass -File report\make-source-dump.ps1

param(
    [string]$OutFile = ''
)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
if ([string]::IsNullOrWhiteSpace($OutFile)) {
    $OutFile = Join-Path $root 'Ves_kod_proekta.txt'
}

$line = '=' * 78
$thin = '-' * 78

# --- собираем списки файлов ---
$configFiles = @(
    'settings.gradle.kts',
    'build.gradle.kts',
    'gradle.properties',
    'gradle/wrapper/gradle-wrapper.properties',
    'app/build.gradle.kts',
    'app/proguard-rules.pro'
)

$resFiles = @('app/src/main/AndroidManifest.xml')
$resDir = Join-Path $root 'app\src\main\res'
if (Test-Path $resDir) {
    $resFiles += Get-ChildItem $resDir -Recurse -File -Filter *.xml |
        Sort-Object FullName |
        ForEach-Object { $_.FullName.Substring($root.Length + 1) }
}

$ktFiles = @()
$ktDir = Join-Path $root 'app\src\main\java'
if (Test-Path $ktDir) {
    $ktFiles += Get-ChildItem $ktDir -Recurse -File -Filter *.kt |
        Sort-Object FullName |
        ForEach-Object { $_.FullName.Substring($root.Length + 1) }
}

# статистика
$ktLines = 0
foreach ($f in $ktFiles) {
    $ktLines += (Get-Content (Join-Path $root $f) -Encoding UTF8 | Measure-Object -Line).Lines
}

$sb = New-Object System.Text.StringBuilder
function Add-Line {
    param([string]$s = '')
    [void]$sb.AppendLine($s)
}

function Add-File {
    param([string]$relPath)
    $full = Join-Path $root $relPath
    if (-not (Test-Path $full)) { return }
    $lines = Get-Content $full -Encoding UTF8
    Add-Line $line
    Add-Line ('ФАЙЛ: ' + ($relPath -replace '\\', '/') + '    [строк: ' + $lines.Count + ']')
    Add-Line $line
    foreach ($l in $lines) { Add-Line $l }
    Add-Line ''
    Add-Line ''
}

# ===================== ШАПКА =====================
Add-Line $line
Add-Line ' МОБИЛЬНОЕ ПРИЛОЖЕНИЕ «ПОГОДА» — ВЕСЬ ИСХОДНЫЙ КОД ПРОЕКТА'
Add-Line $line
Add-Line ' Автор:       Киселев Максим Сергеевич, 3 курс, КемГУ (Институт цифры)'
Add-Line ' Дисциплина:  «Разработка мобильных приложений», семестровая работа'
Add-Line ' Репозиторий: https://github.com/LoliIRL/pogoda'
Add-Line ' Пакет:       com.example.weather'
Add-Line ''
Add-Line ' ЧТО ЭТО ЗА ПРОЕКТ'
Add-Line $thin
Add-Line ' «Погода» — сетевое мобильное приложение для Android. Пользователь сохраняет города,'
Add-Line ' приложение загружает прогноз из открытого сервиса Open-Meteo (API-ключ не нужен),'
Add-Line ' складывает данные в локальную базу Room и показывает их на экранах.'
Add-Line ' Благодаря кэшу приложение работает без интернета: показывает последние сохранённые'
Add-Line ' данные и помечает их плашкой «Нет сети».'
Add-Line ''
Add-Line ' ЭКРАНЫ'
Add-Line $thin
Add-Line ' 1. «Мои города»        — список сохранённых городов с температурой, свайп-обновление, удаление.'
Add-Line ' 2. «Поиск города»      — поиск через геокодер Open-Meteo, задержка ввода 400 мс, добавление города.'
Add-Line ' 3. «Погода города»     — текущая погода, влажность/ветер/осадки, почасовой прогноз, 7 дней, восход/закат.'
Add-Line ' 4. «Погода по районам» — 9 районов (северо-западный, северный, ..., центр) с температурой.'
Add-Line ' 5. «Настройки»         — переключение °C/°F и м/с / км/ч, значения сохраняются.'
Add-Line ''
Add-Line ' ЧТО ИСПОЛЬЗОВАЛОСЬ (технологии)'
Add-Line $thin
Add-Line ' Kotlin 2.0.21                              — язык программирования'
Add-Line ' Jetpack Compose + Material 3 (BOM 2024.12) — интерфейс, скругления, тема'
Add-Line ' ViewModel + StateFlow                      — состояние экрана (UiState) и события (Event)'
Add-Line ' Coroutines + Flow                          — асинхронность, «живые» данные из базы'
Add-Line ' Retrofit 2.11 + OkHttp 4.12                — запросы к API'
Add-Line ' kotlinx.serialization 1.7.3                — разбор JSON в объекты Kotlin'
Add-Line ' Room 2.6.1 (KSP)                           — локальная база данных (кэш)'
Add-Line ' DataStore 1.1.1                            — хранение настроек'
Add-Line ' Navigation Compose 2.8.5                   — навигация с типизированными маршрутами'
Add-Line ' Gradle 8.12 + AGP 8.7.3, JDK 17            — сборка проекта'
Add-Line ' minSdk 26 (Android 8.0), targetSdk 35'
Add-Line ''
Add-Line ' API: Open-Meteo (прогноз https://api.open-meteo.com, геокодер https://geocoding-api.open-meteo.com)'
Add-Line ''
Add-Line ' АРХИТЕКТУРА (MVVM, три слоя)'
Add-Line $thin
Add-Line ' data/    — работа с данными: сеть (Retrofit, DTO), база (Room), настройки (DataStore),'
Add-Line '            мапперы DTO -> Entity -> Domain и репозиторий (единственный источник правды).'
Add-Line ' domain/  — модели предметной области, интерфейсы репозиториев, ApiResult / ErrorKind.'
Add-Line ' ui/      — экраны Compose + ViewModel (UiState + Event), навигация, компоненты, тема.'
Add-Line ''
Add-Line ' Поток данных:'
Add-Line '   пользователь -> onEvent() -> ViewModel -> Repository -> (Room | Retrofit)'
Add-Line '                -> Flow -> UiState -> Compose перерисовывает экран'
Add-Line ''
Add-Line ' КАК РАБОТАЕТ КЭШ И ОФЛАЙН'
Add-Line $thin
Add-Line ' Стратегия «сначала кэш, потом сеть». Свежесть кэша — 15 минут (CACHE_TTL_MS):'
Add-Line '   - кэш свежий  -> сеть не трогаем, показываем данные из Room;'
Add-Line '   - кэш устарел -> показываем старое и обновляем из сети;'
Add-Line '   - ошибка сети -> кэш НЕ удаляется, показывается плашка «Нет сети».'
Add-Line ''
Add-Line ' СТРУКТУРА ПРОЕКТА'
Add-Line $thin
Add-Line ' weather-openmeteo/'
Add-Line ' ├── build.gradle.kts, settings.gradle.kts, gradle.properties'
Add-Line ' ├── app/'
Add-Line ' │   ├── build.gradle.kts'
Add-Line ' │   └── src/main/'
Add-Line ' │       ├── AndroidManifest.xml'
Add-Line ' │       ├── res/                        иконка, тема, цвета, строки'
Add-Line ' │       └── java/com/example/weather/'
Add-Line ' │           ├── WeatherApplication.kt   точка входа + контейнер зависимостей'
Add-Line ' │           ├── MainActivity.kt'
Add-Line ' │           ├── data/'
Add-Line ' │           │   ├── remote/             API, DTO, NetworkModule, safeApiCall'
Add-Line ' │           │   ├── local/              Room (сущности, DAO, база), DataStore'
Add-Line ' │           │   ├── mapper/             DTO -> Entity -> Domain'
Add-Line ' │           │   └── repository/         WeatherRepositoryImpl (сеть + кэш)'
Add-Line ' │           ├── domain/'
Add-Line ' │           │   ├── model/              City, CurrentWeather, WeatherCondition...'
Add-Line ' │           │   ├── repository/         WeatherRepository, SettingsRepository'
Add-Line ' │           │   └── util/               ApiResult, ErrorKind'
Add-Line ' │           └── ui/'
Add-Line ' │               ├── theme/  navigation/  components/'
Add-Line ' │               └── cities/ search/ detail/ districts/ settings/'
Add-Line ' └── report/                            отчёт и пояснение к защите'
Add-Line ''
Add-Line ' СТАТИСТИКА'
Add-Line $thin
Add-Line (' Файлов в документе: ' + ($configFiles.Count + $resFiles.Count + $ktFiles.Count) + ' (Kotlin: ' + $ktFiles.Count + ', XML: ' + $resFiles.Count + ', Gradle/прочее: ' + $configFiles.Count + ')')
Add-Line (' Строк Kotlin: ' + $ktLines)
Add-Line ''
Add-Line ' СОДЕРЖАНИЕ ДОКУМЕНТА'
Add-Line $thin
$n = 0
foreach ($f in $configFiles) { $n++; Add-Line ('  ' + $n + '. ' + ($f -replace '\\', '/')) }
foreach ($f in $resFiles) { $n++; Add-Line ('  ' + $n + '. ' + ($f -replace '\\', '/')) }
foreach ($f in $ktFiles) { $n++; Add-Line ('  ' + $n + '. ' + ($f -replace '\\', '/')) }
Add-Line ''
Add-Line ''

# ===================== ЧАСТЬ 1 =====================
Add-Line $line
Add-Line ' ЧАСТЬ 1. КОНФИГУРАЦИЯ СБОРКИ (Gradle)'
Add-Line $line
Add-Line ''
foreach ($f in $configFiles) { Add-File $f }

# ===================== ЧАСТЬ 2 =====================
Add-Line $line
Add-Line ' ЧАСТЬ 2. МАНИФЕСТ И РЕСУРСЫ (XML)'
Add-Line $line
Add-Line ''
foreach ($f in $resFiles) { Add-File $f }

# ===================== ЧАСТЬ 3 =====================
Add-Line $line
Add-Line ' ЧАСТЬ 3. KOTLIN-КОД'
Add-Line $line
Add-Line ''
foreach ($f in $ktFiles) { Add-File $f }

Add-Line $line
Add-Line ' КОНЕЦ ДОКУМЕНТА'
Add-Line $line

[System.IO.File]::WriteAllText($OutFile, $sb.ToString(), (New-Object System.Text.UTF8Encoding($true)))
Write-Output ('OK: ' + $OutFile)

