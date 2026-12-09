# Генератор отчёта по семестровой работе (Word через COM).
# Запуск: powershell -ExecutionPolicy Bypass -File report\build-report.ps1
# Скриншоты кладутся в report\images\ с именами:
#   01-goroda.png, 02-pogoda-goroda.png, 03-rayony.png
# Если файла нет — вставляется заметная заглушка.

param(
    [string]$OutFile = (Join-Path $PSScriptRoot 'Otchet_Pogoda_Kiselev.docx')
)

$ErrorActionPreference = 'Stop'
$imagesDir = Join-Path $PSScriptRoot 'images'
$repo = 'https://github.com/LoliIRL/pogoda/blob/main'

$word = New-Object -ComObject Word.Application
$word.Visible = $false
$doc = $word.Documents.Add()

# --- параметры страницы: A4, поля как в методичке ---
$ps = $doc.PageSetup
$ps.PageWidth = $word.CentimetersToPoints(21)
$ps.PageHeight = $word.CentimetersToPoints(29.7)
$ps.TopMargin = $word.CentimetersToPoints(2)
$ps.BottomMargin = $word.CentimetersToPoints(2)
$ps.LeftMargin = $word.CentimetersToPoints(3)
$ps.RightMargin = $word.CentimetersToPoints(1.5)

$sel = $word.Selection

function Set-Font {
    param([int]$size = 14, [bool]$bold = $false, [bool]$italic = $false)
    $sel.Font.Name = 'Times New Roman'
    $sel.Font.Size = $size
    $sel.Font.Bold = if ($bold) { 1 } else { 0 }
    $sel.Font.Italic = if ($italic) { 1 } else { 0 }
}

# align: 0 - по левому краю, 1 - по центру, 3 - по ширине
function Add-P {
    param(
        [string]$text,
        [int]$align = 3,
        [int]$size = 14,
        [bool]$bold = $false,
        [bool]$italic = $false,
        [double]$spaceBefore = 0,
        [double]$spaceAfter = 0,
        [double]$firstLineIndent = 0
    )
    Set-Font -size $size -bold $bold -italic $italic
    $sel.ParagraphFormat.Alignment = $align
    $sel.ParagraphFormat.LineSpacingRule = 1
    $sel.ParagraphFormat.SpaceBefore = $spaceBefore
    $sel.ParagraphFormat.SpaceAfter = $spaceAfter
    $sel.ParagraphFormat.FirstLineIndent = $word.CentimetersToPoints($firstLineIndent)
    $sel.ParagraphFormat.LeftIndent = 0
    $sel.TypeText($text)
    $sel.TypeParagraph()
}

function Add-Heading {
    param([string]$text, [int]$size = 16)
    Add-P -text $text -align 0 -size $size -bold $true -spaceBefore 18 -spaceAfter 8
}

function Add-Bullet {
    param([string]$text)
    Set-Font -size 14
    $sel.ParagraphFormat.Alignment = 0
    $sel.ParagraphFormat.LineSpacingRule = 1
    $sel.ParagraphFormat.FirstLineIndent = 0
    $sel.ParagraphFormat.SpaceBefore = 0
    $sel.ParagraphFormat.SpaceAfter = 0
    $sel.ParagraphFormat.LeftIndent = $word.CentimetersToPoints(1)
    $sel.Range.ListFormat.ApplyBulletDefault()
    $sel.TypeText($text)
    $sel.TypeParagraph()
    $sel.Range.ListFormat.RemoveNumbers()
    $sel.ParagraphFormat.LeftIndent = 0
}

function Add-Link {
    param([string]$url)
    Set-Font -size 12
    $sel.ParagraphFormat.Alignment = 0
    $sel.ParagraphFormat.LineSpacingRule = 1
    $sel.ParagraphFormat.FirstLineIndent = 0
    $sel.TypeText($url)
    $sel.TypeParagraph()
}

function Add-Image {
    param([string]$fileName, [string]$caption)
    $path = Join-Path $imagesDir $fileName
    if (Test-Path $path) {
        $sel.ParagraphFormat.Alignment = 1
        $sel.ParagraphFormat.FirstLineIndent = 0
        $shape = $sel.InlineShapes.AddPicture($path, $false, $true)
        $shape.LockAspectRatio = -1
        $shape.Width = $word.CentimetersToPoints(7.2)
        $sel.TypeParagraph()
        Add-P -text $caption -align 1 -size 12 -italic $true -spaceAfter 12
    } else {
        Add-P -text ('[ МЕСТО ДЛЯ СКРИНШОТА: ' + $caption + ' — положите файл ' + $fileName + ' в report\images\ ]') -align 1 -size 12 -italic $true -spaceAfter 12
    }
}

function Add-PageBreak {
function Add-Mono {
    param([string]$text)
    $sel.Font.Name = 'Consolas'
    $sel.Font.Size = 10
    $sel.Font.Bold = 0
    $sel.Font.Italic = 0
    $sel.ParagraphFormat.Alignment = 0
    $sel.ParagraphFormat.LineSpacingRule = 0
    $sel.ParagraphFormat.SpaceBefore = 0
    $sel.ParagraphFormat.SpaceAfter = 0
    $sel.ParagraphFormat.FirstLineIndent = 0
    $sel.ParagraphFormat.LeftIndent = $word.CentimetersToPoints(0.8)
    $sel.TypeText($text)
    $sel.TypeParagraph()
    $sel.ParagraphFormat.LeftIndent = 0
}

# ===================== ТИТУЛЬНЫЙ ЛИСТ =====================
Add-P -text 'РОССИЙСКАЯ ФЕДЕРАЦИЯ' -align 1 -bold $true
Add-P -text 'Федеральное государственное бюджетное образовательное учреждение высшего образования «Кемеровский государственный университет»' -align 1
Add-P -text 'Институт цифры' -align 1
Add-P -text 'кафедра цифровых технологий' -align 1
Add-P -text ' '
Add-P -text ' '
Add-P -text ' '
Add-P -text 'ОТЧЁТ' -align 1 -size 20 -bold $true -spaceAfter 6
Add-P -text 'о выполнении семестровой работы' -align 1
Add-P -text '«Разработка мобильного приложения "Погода" на Jetpack Compose»' -align 1 -bold $true
Add-P -text 'по курсу «Разработка мобильных приложений»' -align 1
Add-P -text ' '
Add-P -text ' '
Add-P -text 'студента 3 курса' -align 2
Add-P -text 'Киселев Максим Сергеевич' -align 2
Add-P -text '(ФИО полностью)' -align 2 -size 12
Add-P -text ' '
Add-P -text 'направление подготовки 02.03.02 Фундаментальная информатика и информационные технологии, направленность (профиль) подготовки «Информатика и компьютерные науки»' -align 2 -size 12
Add-P -text ' '
Add-P -text 'Преподаватель:' -align 2
Add-P -text 'Пасютин Александр Сергеевич' -align 2
Add-P -text ' '
Add-P -text ' '
Add-P -text ' '
Add-P -text 'Кемерово 2026' -align 1
Add-PageBreak

# ===================== ВВОДНАЯ ЧАСТЬ =====================
Add-Heading -text 'Цель работы'
Add-P -text 'Разработать сетевое мобильное приложение «Погода» на Jetpack Compose с архитектурой MVVM: с обращением к внешнему REST API, локальным кэшированием данных, поддержкой офлайн-режима и навигацией между несколькими экранами.' -firstLineIndent 1.25

Add-Heading -text 'Задачи'
Add-Bullet -text 'изучить REST API Open-Meteo (прогноз погоды и геокодинг) и подключить его через Retrofit;'
Add-Bullet -text 'реализовать архитектуру MVVM с разделением на слои данных, логики и представления;'
Add-Bullet -text 'выделить Repository как единственный источник правды, абстрагирующий сеть и базу данных;'
Add-Bullet -text 'освоить корутины, Flow и StateFlow, а также обработку ошибок через sealed-класс ApiResult;'
Add-Bullet -text 'реализовать локальный кэш на Room и хранение настроек на DataStore;'
Add-Bullet -text 'реализовать стратегию «сначала кэш, потом сеть» с временем жизни кэша;'
Add-Bullet -text 'освоить Navigation Compose с типизированными (type-safe) маршрутами;'
Add-Bullet -text 'разработать экраны «Мои города», «Поиск города», «Погода города», «Погода по районам», «Настройки»;'
Add-Bullet -text 'собрать APK-файл, проверить работу приложения и оформить отчёт.'

Add-Heading -text 'Инструменты'
Add-Bullet -text 'Android Studio (Ladybug | 2024.2.1);'
Add-Bullet -text 'язык программирования Kotlin 2.0.21;'
Add-Bullet -text 'UI-фреймворк Jetpack Compose (Material 3), Compose BOM 2024.12.01;'
Add-Bullet -text 'сборка: Gradle 8.12 (Kotlin DSL), Android Gradle Plugin 8.7.3;'
Add-Bullet -text 'Minimum SDK: API 26 (Android 8.0), Target SDK: API 35;'
Add-Bullet -text 'сеть: Retrofit 2.11.0, OkHttp 4.12.0, kotlinx.serialization 1.7.3;'
Add-Bullet -text 'локальные данные: Room 2.6.1 (KSP), DataStore 1.1.1;'
Add-Bullet -text 'навигация: Navigation Compose 2.8.5 (типизированные маршруты);'
Add-Bullet -text 'устройство: смартфон на Android (проверка на реальном устройстве).'

Add-Heading -text 'Ссылка на репозиторий'
Add-P -text 'Весь исходный код проекта размещён в репозитории:' -firstLineIndent 1.25
Add-Link -url 'https://github.com/LoliIRL/pogoda'

# ===================== 1. ПОСТАНОВКА ЗАДАЧИ =====================
Add-Heading -text '1. Постановка задачи'
Add-P -text 'Требования к семестровой работе: приложение должно быть сетевым (запросы к API), иметь несколько экранов, использовать локальную базу данных или кэш и демонстрировать понимание архитектурных концепций, пройденных на курсе.' -firstLineIndent 1.25
Add-P -text 'В качестве источника данных выбран открытый сервис Open-Meteo: он не требует API-ключа, отдаёт прогноз погоды по координатам и умеет искать города по названию. Приложение должно:' -firstLineIndent 1.25
Add-Bullet -text 'показывать список сохранённых городов с текущей температурой;'
Add-Bullet -text 'позволять искать город через API и добавлять его в список;'
Add-Bullet -text 'показывать подробную погоду: текущую, почасовую и на 7 дней;'
Add-Bullet -text 'показывать погоду по районам города;'
Add-Bullet -text 'сохранять данные локально, чтобы они открывались без интернета;'
Add-Bullet -text 'позволять переключать единицы измерения (°C/°F, м/с или км/ч).'

# ===================== 2. АРХИТЕКТУРА =====================
Add-Heading -text '2. Архитектура проекта (MVVM)'
Add-P -text 'Проект разделён на три слоя. Слой данных (data) отвечает за сеть и базу, слой логики (domain) содержит модели и интерфейсы репозиториев, слой представления (ui) — экраны и ViewModel. Такое разделение позволяет менять источник данных, не затрагивая экраны.' -firstLineIndent 1.25
Add-Mono -text 'com.example.weather'
Add-Mono -text '├── data'
Add-Mono -text '│   ├── remote      Retrofit-интерфейсы, DTO, NetworkModule, safeApiCall'
Add-Mono -text '│   ├── local       Room (сущности, DAO, база), DataStore'
Add-Mono -text '│   ├── mapper      DTO -> Entity -> Domain'
Add-Mono -text '│   └── repository  WeatherRepositoryImpl (сеть + кэш)'
Add-Mono -text '├── domain'
Add-Mono -text '│   ├── model       City, CurrentWeather, HourlyForecast, DistrictWeather...'
Add-Mono -text '│   ├── repository  WeatherRepository, SettingsRepository (интерфейсы)'
Add-Mono -text '│   └── util        ApiResult, ErrorKind'
Add-Mono -text '└── ui'
Add-Mono -text '    ├── navigation  типизированные маршруты и NavHost'
Add-Mono -text '    ├── components  переиспользуемые компоненты и форматирование'
Add-Mono -text '    ├── cities, search, detail, districts, settings'
Add-Mono -text '    └── theme       цвета, типографика, скругления'
Add-P -text ' '
Add-P -text 'Поток данных: событие пользователя попадает в метод onEvent() ViewModel, ViewModel вызывает репозиторий, репозиторий решает — отдать данные из Room или обновить их из сети, после чего Room отправляет новое значение в Flow, а UI перерисовывается по новому UiState. ViewModel при этом не знает ни про Retrofit, ни про Room: она работает только с интерфейсом репозитория.' -firstLineIndent 1.25
Add-P -text 'Внедрение зависимостей сделано вручную: класс AppContainer создаёт базу, сетевые клиенты и репозитории один раз на всё приложение, а ViewModel получают их через фабрики viewModelFactory. Это проще, чем Hilt, и полностью прозрачно.' -firstLineIndent 1.25
Add-P -text 'Исходный код:'
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/WeatherApplication.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/repository/WeatherRepositoryImpl.kt')

# ===================== 3. СЕТЕВОЙ СЛОЙ =====================
Add-Heading -text '3. Сетевой слой (Retrofit и обработка ошибок)'
Add-P -text 'Используются два эндпоинта Open-Meteo. Первый — прогноз погоды: GET https://api.open-meteo.com/v1/forecast с параметрами latitude, longitude, current, hourly, daily, timezone=auto, forecast_days=7. Второй — геокодер: GET https://geocoding-api.open-meteo.com/v1/search с параметрами name, count, language=ru.' -firstLineIndent 1.25
Add-P -text 'API описан двумя Retrofit-интерфейсами. Метод getForecast получает прогноз для одной точки, метод getForecastForPoints — сразу для списка координат (они передаются через запятую, а сервер возвращает JSON-массив). Это позволяет загрузить погоду по девяти районам одним запросом вместо девяти.' -firstLineIndent 1.25
Add-P -text 'Исходный код:'
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/remote/OpenMeteoApi.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/remote/dto/Dtos.kt')
Add-P -text ' ' -spaceAfter 0
Add-P -text 'JSON разбирается библиотекой kotlinx.serialization. В настройках Json включены ignoreUnknownKeys (новые поля от API не ломают приложение) и coerceInputValues. Почти все поля DTO объявлены nullable, потому что API может не вернуть часть данных: например, блок results в ответе геокодера отсутствует, если ничего не найдено.' -firstLineIndent 1.25
Add-P -text 'Все сетевые вызовы проходят через функцию safeApiCall, которая превращает исключения в результат типа ApiResult: Success с данными либо Failure с типом ошибки (NETWORK, TIMEOUT, SERVER, PARSING, UNKNOWN). Благодаря этому ViewModel не ловит исключения, а UI показывает разные сообщения для «нет интернета» и «сервер вернул ошибку». Исключение CancellationException в safeApiCall пробрасывается дальше — иначе отмена корутины проглатывалась бы.' -firstLineIndent 1.25
Add-P -text 'Исходный код:'
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/remote/SafeApiCall.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/domain/util/ApiResult.kt')

# ===================== 4. ЛОКАЛЬНЫЕ ДАННЫЕ =====================
Add-Heading -text '4. Локальные данные и офлайн-режим (Room, DataStore)'
Add-P -text 'Для кэширования используется Room. Схема нормализована и состоит из пяти таблиц: cities (сохранённые города), current_weather (текущая погода, одна строка на город), hourly_forecast (до 24 строк), daily_forecast (7 строк) и district_weather (9 районов). Между таблицами заданы внешние ключи с onDelete = CASCADE, поэтому при удалении города его кэш удаляется автоматически.' -firstLineIndent 1.25
Add-P -text 'Запись прогноза выполняется методом replaceForecast, помеченным аннотацией @Transaction: если запись прервётся, база не останется с частично обновлёнными данными. Методы DAO, возвращающие Flow, работают как «живые» запросы — Room сам присылает новые данные при изменении таблиц, на этом построена реактивность интерфейса.' -firstLineIndent 1.25
Add-P -text 'Исходный код:'
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/local/Entities.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/local/Daos.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/local/AppDatabase.kt')
Add-P -text ' ' -spaceAfter 0
Add-P -text 'Настройки (единицы измерения) хранятся в DataStore — это второе локальное хранилище проекта. Экраны подписаны на Flow из DataStore, поэтому при смене °C на °F все температуры пересчитываются без перезагрузки данных.' -firstLineIndent 1.25
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/data/local/SettingsRepositoryImpl.kt')
Add-P -text ' ' -spaceAfter 0
Add-P -text 'Стратегия обновления реализована в репозитории по принципу «сначала кэш, потом сеть». Данные считаются свежими 15 минут (константа CACHE_TTL_MS). Если кэш свежий, запрос в сеть не выполняется вообще; если данные устарели, они сначала показываются пользователю из базы, а затем обновляются из сети. При ошибке сети кэш не удаляется — вместо этого интерфейс показывает сохранённые данные и плашку «Нет сети». Именно поэтому приложение работает без интернета: при повторном запуске в авиарежиме список городов и прогноз отображаются из Room.' -firstLineIndent 1.25

# ===================== 5. СОСТОЯНИЕ =====================
Add-Heading -text '5. Управление состоянием и жизненным циклом'
Add-P -text 'Для каждого экрана объявлен отдельный data-класс состояния (CitiesUiState, SearchUiState, DetailUiState, DistrictsUiState, SettingsUiState). Интерфейс не хранит собственную логику: он только читает состояние и вызывает onEvent() у ViewModel. События описаны sealed-интерфейсами (CitiesEvent, SearchEvent, DetailEvent, DistrictsEvent, SettingsEvent).' -firstLineIndent 1.25
Add-P -text 'Состояние отдаётся из ViewModel через StateFlow, а на экране собирается функцией collectAsStateWithLifecycle() — подписка автоматически приостанавливается, когда экран не виден. В настройках используется stateIn с SharingStarted.WhileSubscribed(5000), чтобы Flow из DataStore не работал в фоне бесконечно.' -firstLineIndent 1.25
Add-P -text 'Простые UI-состояния сохраняются через rememberSaveable: например, текст в поле поиска не теряется при повороте экрана. Более сложные данные (список городов, прогноз) хранятся во ViewModel, поэтому поворот экрана их не сбрасывает.' -firstLineIndent 1.25
Add-P -text 'Все длительные операции выполняются в корутинах: viewModelScope.launch во ViewModel и Dispatchers.IO в репозитории. При очистке ViewModel корутины отменяются автоматически, отдельного кода для этого не требуется. В поиске реализован debounce на 400 мс через Job: предыдущий запрос отменяется, поэтому API не получает запрос на каждую введённую букву.' -firstLineIndent 1.25
Add-P -text 'Исходный код:'
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/ui/cities/CitiesViewModel.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/ui/search/SearchViewModel.kt')
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/ui/detail/DetailViewModel.kt')

# ===================== 6. НАВИГАЦИЯ =====================
Add-Heading -text '6. Навигация'
Add-P -text 'Навигация построена на Navigation Compose с типизированными маршрутами. Вместо строк вида "detail/{cityId}" объявлены @Serializable-классы: CitiesRoute, SearchRoute, DetailRoute(cityId: Long), DistrictsRoute(cityId: Long), SettingsRoute. Компилятор проверяет типы аргументов, а идентификатор города передаётся как Long, а не как текст.' -firstLineIndent 1.25
Add-P -text 'После добавления города экран поиска закрывается через popUpTo<SearchRoute> { inclusive = true }, поэтому кнопка «Назад» возвращает сразу к списку городов, а не к поиску.' -firstLineIndent 1.25
Add-P -text 'Исходный код:'
Add-Link -url ($repo + '/app/src/main/java/com/example/weather/ui/navigation/AppNavigation.kt')

# ===================== 7. ЭКРАНЫ =====================
Add-Heading -text '7. Экраны приложения и результаты работы'
Add-P -text 'Приложение состоит из пяти экранов. Ниже описано, что делает каждый из них, и приведены скриншоты работающего приложения.' -firstLineIndent 1.25

Add-Heading -text '7.1. Экран «Мои города»' -size 14
Add-P -text 'Главный экран: список сохранённых городов. Для каждого города показываются иконка состояния погоды, название, страна и регион, температура и время последнего обновления. Список обновляется свайпом вниз (pull-to-refresh), город удаляется кнопкой-корзиной, новый добавляется кнопкой «Город». Если городов нет, показывается пустое состояние с подсказкой; если пропал интернет — плашка «Нет сети — показаны сохранённые данные».' -firstLineIndent 1.25
Add-Image -fileName '01-goroda.png' -caption 'Рисунок 1 — Экран «Мои города»'

Add-Heading -text '7.2. Экран «Поиск города»' -size 14
Add-P -text 'Поиск выполняется через геокодер Open-Meteo. Запрос отправляется с задержкой 400 мс после последнего нажатия клавиши; пока идёт загрузка, под полем ввода показывается индикатор прогресса. Если символов меньше двух, выводится подсказка (геокодер не ищет по одному символу). Если ничего не найдено — пустое состояние с советом уточнить запрос. При ошибке сети появляется Snackbar с текстом ошибки.' -firstLineIndent 1.25

Add-Heading -text '7.3. Экран «Погода города»' -size 14
Add-P -text 'Экран подробной погоды: крупная карточка с текущей температурой, состоянием, ощущаемой температурой и временем обновления; строка показателей (влажность, ветер, осадки); почасовой прогноз в горизонтальном списке; прогноз на 7 дней с минимальной и максимальной температурой и вероятностью осадков; время восхода и заката. Экран поддерживает обновление свайпом вниз и кнопкой в верхней панели.' -firstLineIndent 1.25
Add-Image -fileName '02-pogoda-goroda.png' -caption 'Рисунок 2 — Экран «Погода города»'

Add-Heading -text '7.4. Экран «Погода по районам»' -size 14
Add-P -text 'Экран показывает погоду в девяти районах города: северо-западный, северный, северо-восточный, западный, центр, восточный, юго-западный, южный и юго-восточный. Для каждого района выводятся название, состояние погоды и текущая температура, центральный район выделен цветом. Данные получены одним запросом к API: координаты девяти точек передаются списком, а ответ приходит в виде массива. Районы определяются как узлы сетки 3×3 вокруг центра города с шагом примерно 3 км, поэтому картографический SDK и API-ключ не требуются.' -firstLineIndent 1.25
Add-Image -fileName '03-rayony.png' -caption 'Рисунок 3 — Экран «Погода по районам»'

Add-Heading -text '7.5. Экран «Настройки»' -size 14
Add-P -text 'Позволяет переключать единицы измерения температуры (°C или °F) и скорости ветра (м/с или км/ч). Выбор сохраняется в DataStore и применяется на всех экранах: значения пересчитываются без повторной загрузки данных. Там же приведена краткая справка об источнике данных и времени жизни кэша.' -firstLineIndent 1.25

Add-Heading -text '7.6. Проверка офлайн-режима' -size 14
Add-P -text 'Офлайн-режим проверялся так: город добавлялся при включённом интернете (погода загружалась и сохранялась в Room), затем включался авиарежим, приложение полностью закрывалось и открывалось снова. Список городов, текущая погода, прогноз и погода по районам отображаются из локальной базы, сверху появляется плашка о том, что показаны сохранённые данные. При возвращении сети данные обновляются автоматически по свайпу.' -firstLineIndent 1.25

# ===================== 8. СБОРКА =====================
Add-Heading -text '8. Сборка и запуск приложения'
Add-P -text 'Проект собирается стандартной командой Gradle:' -firstLineIndent 1.25
Add-Mono -text 'gradlew.bat :app:assembleDebug'
Add-P -text ' ' -spaceAfter 0
Add-P -text 'Готовый файл появляется по пути app/build/outputs/apk/debug/app-debug.apk (около 11 МБ). Для установки на телефон достаточно открыть APK на устройстве или выполнить команду adb install -r app-debug.apk. Приложение работает на Android 8.0 и выше (Minimum SDK 26).' -firstLineIndent 1.25

# ===================== ВЫВОД =====================
Add-Heading -text 'Вывод'
Add-P -text 'В ходе работы разработано сетевое мобильное приложение «Погода» на Jetpack Compose с архитектурой MVVM, локальным кэшированием и офлайн-режимом. Полученные навыки:' -firstLineIndent 1.25
Add-Bullet -text 'разделение проекта на слои data, domain и ui и выделение репозитория как единственного источника правды;'
Add-Bullet -text 'описание REST API через Retrofit-интерфейсы и разбор JSON библиотекой kotlinx.serialization;'
Add-Bullet -text 'обработка сетевых ошибок через sealed-класс ApiResult и разные сообщения для разных типов ошибок;'
Add-Bullet -text 'асинхронная работа с корутинами: viewModelScope, Dispatchers.IO, отмена корутин при очистке ViewModel;'
Add-Bullet -text 'реактивный UI на StateFlow и Flow из Room, сбор состояния через collectAsStateWithLifecycle;'
Add-Bullet -text 'состояние экрана в виде data-класса UiState и обработка событий через onEvent();'
Add-Bullet -text 'локальный кэш на Room со стратегией «сначала кэш, потом сеть» и временем жизни данных;'
Add-Bullet -text 'хранение настроек в DataStore;'
Add-Bullet -text 'навигация между экранами с типизированными маршрутами и передачей аргументов;'
Add-Bullet -text 'отображение состояний загрузки, ошибки и пустых списков, сохранение простого UI-состояния через rememberSaveable;'
Add-Bullet -text 'сборка APK и проверка приложения на реальном устройстве.'
Add-P -text 'Все требования семестровой работы выполнены: приложение сетевое, содержит пять экранов, использует локальную базу данных и кэш, демонстрирует архитектуру MVVM, корутины, реактивный UI и навигацию.' -firstLineIndent 1.25

# ===================== ИСТОЧНИКИ =====================
Add-Heading -text 'Список использованных источников'
Add-P -text '1. Open-Meteo. Weather Forecast API. — URL: https://open-meteo.com/en/docs' -align 0 -size 12
Add-P -text '2. Open-Meteo. Geocoding API. — URL: https://open-meteo.com/en/docs/geocoding-api' -align 0 -size 12
Add-P -text '3. Guide to app architecture. — URL: https://developer.android.com/topic/architecture' -align 0 -size 12
Add-P -text '4. Jetpack Compose. Документация. — URL: https://developer.android.com/jetpack/compose' -align 0 -size 12
Add-P -text '5. Lists in Compose. — URL: https://developer.android.com/develop/ui/compose/lists' -align 0 -size 12
Add-P -text '6. Save UI state in Compose. — URL: https://developer.android.com/develop/ui/compose/state-saving' -align 0 -size 12
Add-P -text '7. Room. Сохранение данных локально. — URL: https://developer.android.com/training/data-storage/room' -align 0 -size 12
Add-P -text '8. DataStore. — URL: https://developer.android.com/topic/libraries/architecture/datastore' -align 0 -size 12
Add-P -text '9. Navigation Compose. Type safety. — URL: https://developer.android.com/guide/navigation/design/type-safety' -align 0 -size 12
Add-P -text '10. Kotlin Coroutines и Flow. — URL: https://developer.android.com/kotlin/coroutines' -align 0 -size 12
Add-P -text '11. Retrofit. Документация. — URL: https://square.github.io/retrofit/' -align 0 -size 12
Add-P -text '12. kotlinx.serialization. — URL: https://github.com/Kotlin/kotlinx.serialization' -align 0 -size 12

# ===================== СОХРАНЕНИЕ =====================
try {
    $doc.SaveAs2($OutFile, 16)
    Write-Output ('OK: ' + $OutFile)
} finally {
    $doc.Close(0)
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($doc) | Out-Null
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}





    $sel.InsertBreak(7)
}
