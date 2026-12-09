package com.example.weather.domain.util

/**
 * Обёртка над результатом любой операции (сеть, парсинг).
 *
 * Зачем: вместо того чтобы ловить исключения во ViewModel,
 * репозиторий возвращает либо Success, либо Failure с понятной причиной.
 * Это и есть «обработка успешных ответов и ошибок через sealed class».
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val kind: ErrorKind, val cause: Throwable? = null) : ApiResult<Nothing>
}

/** Типы ошибок: от них зависит текст в UI и то, имеет ли смысл кнопка «Повторить» */
enum class ErrorKind(val userMessage: String) {
    NETWORK("Нет соединения с интернетом. Показаны сохранённые данные."),
    TIMEOUT("Сервер не ответил вовремя. Попробуйте ещё раз."),
    SERVER("Сервер вернул ошибку. Попробуйте позже."),
    PARSING("Не удалось прочитать ответ сервера."),
    UNKNOWN("Что-то пошло не так."),
}

/** Удобное расширение: результат без данных (например, при обновлении) */
fun ApiResult<*>.errorOrNull(): ErrorKind? = (this as? ApiResult.Failure)?.kind
