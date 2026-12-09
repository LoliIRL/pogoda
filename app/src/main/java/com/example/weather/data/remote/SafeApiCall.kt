package com.example.weather.data.remote

import com.example.weather.domain.util.ApiResult
import com.example.weather.domain.util.ErrorKind
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Безопасный вызов сети: любые исключения превращаются в ApiResult.Failure.
 *
 * Почему не оборачивать каждый запрос в try/catch в репозитории:
 *  - правило описано в одном месте;
 *  - различаем «нет интернета» и «сервер ответил 500» — в UI это разные сообщения.
 *
 * Обратите внимание: CancellationException пробрасывается дальше.
 * Если этого не делать, отмена корутины (например, экран закрыли) будет проглочена
 * и корутина продолжит работу — классическая ошибка при работе с корутинами.
 */
suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: UnknownHostException) {
    ApiResult.Failure(ErrorKind.NETWORK, e)
} catch (e: SocketTimeoutException) {
    ApiResult.Failure(ErrorKind.TIMEOUT, e)
} catch (e: HttpException) {
    ApiResult.Failure(ErrorKind.SERVER, e)
} catch (e: SerializationException) {
    ApiResult.Failure(ErrorKind.PARSING, e)
} catch (e: IOException) {
    ApiResult.Failure(ErrorKind.NETWORK, e)
} catch (e: Exception) {
    ApiResult.Failure(ErrorKind.UNKNOWN, e)
}
