package com.example.weather.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.weather.domain.model.TemperatureUnit
import com.example.weather.domain.model.WeatherCondition
import com.example.weather.domain.model.WindSpeedUnit
import kotlin.math.roundToInt

/**
 * Переиспользуемые компоненты интерфейса.
 *
 * Все мелкие визуальные элементы собраны здесь, чтобы экраны оставались читаемыми.
 * Компоненты принимают Modifier и content-слоты — это принципы Slot API из лекций.
 */

// ---------- Форматирование (обычные функции, не Composable) ----------

/** Температура: округляем и добавляем выбранную единицу измерения */
fun formatTemperature(celsius: Double, unit: TemperatureUnit): String =
    "${unit.fromCelsius(celsius).roundToInt()}${unit.symbol}"

/** Скорость ветра */
fun formatWind(metersPerSecond: Double, unit: WindSpeedUnit): String =
    "${unit.fromMetersPerSecond(metersPerSecond).roundToInt()} ${unit.symbol}"

/** «обновлено 3 мин назад» — пользователю важно понимать, насколько данные свежие */
fun formatUpdatedAgo(updatedAt: Long?): String? {
    if (updatedAt == null) return null
    val minutes = ((System.currentTimeMillis() - updatedAt) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "только что"
        minutes < 60 -> "$minutes мин назад"
        else -> "${minutes / 60} ч назад"
    }
}

// ---------- Компоненты ----------

/** Иконка погоды — эмодзи, чтобы не тянуть картинки и лишние библиотеки */
@Composable
fun WeatherEmoji(condition: WeatherCondition, isDay: Boolean = true, size: Int = 44) {
    Text(text = condition.icon(isDay), fontSize = size.sp)
}

/**
 * Карточка-секция с заголовком.
 * content — слот, поэтому внутрь можно положить что угодно (Slot API).
 */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** Пустой экран: «нет городов», «ничего не найдено» и т.п. */
@Composable
fun EmptyState(
    icon: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = icon, fontSize = 56.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onAction) { Text(text = actionText) }
        }
    }
}

/** Экран ошибки с кнопкой повтора (когда показать пользователю вообще нечего) */
@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        icon = "📡",
        title = "Не удалось загрузить",
        message = message,
        modifier = modifier,
        actionText = "Повторить",
        onAction = onRetry,
    )
}

/** Плашка «данные из кэша»: пользователь видит, что показаны сохранённые данные */
@Composable
fun CacheBanner(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "📦", fontSize = 16.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Карточка с рядом показателей (влажность, ветер, осадки).
 * Все колонки одинаковой ширины, поэтому подписи и значения выровнены —
 * именно этого не хватало отдельным «пилюлям», где текст переносился по-разному.
 */
@Composable
fun StatsCard(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** Один показатель внутри [StatsCard]: иконка, подпись и значение по центру колонки */
@Composable
fun RowScope.StatItem(icon: String, label: String, value: String) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = icon, fontSize = 16.sp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Скелетон загрузки: пульсирующие блоки вместо пустого экрана.
 * Пока данные грузятся, пользователь видит структуру будущего экрана.
 */
@Composable
fun LoadingSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "skeletonPulse",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(height = 170.dp, alpha = pulse)
        SkeletonBox(height = 110.dp, alpha = pulse)
        SkeletonBox(height = 110.dp, alpha = pulse)
    }
}

@Composable
private fun SkeletonBox(height: Dp, alpha: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.medium)
            .alpha(alpha)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

