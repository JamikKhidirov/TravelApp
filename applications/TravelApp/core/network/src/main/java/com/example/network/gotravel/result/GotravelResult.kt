package com.example.network.gotravel.result

import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Результат запроса без исключений: экрану не нужно ловить try/catch,
 * он просто рисует Success или Failure.
 */
sealed interface GotravelResult<out T> {

    data class Success<T>(val data: T) : GotravelResult<T>

    /**
     * @param message человекочитаемый текст для UI
     * @param code HTTP-код (если ответ вообще пришёл)
     * @param isNetwork true, если сервер недоступен (нет сети / неверный baseUrl)
     */
    data class Failure(
        val message: String,
        val code: Int? = null,
        val isNetwork: Boolean = false
    ) : GotravelResult<Nothing>
}

/**
 * Выполняет запрос, который должен вернуть объект, и раскладывает ответ
 * в [GotravelResult].
 *
 * GoTravel при ошибке отдаёт HTTP 200 с `success=false` (например `insufficient role`),
 * поэтому проверяем не только HTTP-код, но и флаг success.
 */
suspend fun <T : Any> gotravelCall(
    block: suspend () -> GotravelResponse<T>
): GotravelResult<T> = try {
    val response = block()
    val data = response.data
    when {
        response.success && data != null -> GotravelResult.Success(data)
        response.success -> GotravelResult.Failure("Сервер вернул пустой ответ")
        else -> GotravelResult.Failure(response.error ?: "Неизвестная ошибка сервера")
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    GotravelResult.Failure(messageOf(e), codeOf(e), e is IOException)
}

/**
 * Для ручек-действий (delete/update/cancel/clear): сервер возвращает
 * `data = {"message": "..."}`, а экрану важен только факт успеха.
 */
suspend fun gotravelAction(
    block: suspend () -> GotravelResponse<MessageDto>
): GotravelResult<Unit> = when (val result = gotravelCall(block)) {
    is GotravelResult.Success -> GotravelResult.Success(Unit)
    is GotravelResult.Failure -> result
}

/**
 * Для ручек, которые возвращают просто `{"success": true}` без data.
 */
suspend fun gotravelUnit(
    block: suspend () -> GotravelResponse<Unit>
): GotravelResult<Unit> = try {
    val response = block()
    if (response.success) {
        GotravelResult.Success(Unit)
    } else {
        GotravelResult.Failure(response.error ?: "Неизвестная ошибка сервера")
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    GotravelResult.Failure(messageOf(e), codeOf(e), e is IOException)
}

internal fun codeOf(e: Throwable): Int? = (e as? HttpException)?.code()

internal fun messageOf(e: Throwable): String = when (e) {
    is IOException -> "Нет связи с сервером. Проверьте, что он запущен и baseUrl верный."
    is HttpException -> when (e.code()) {
        400 -> "Некорректные данные запроса"
        401 -> "Нужно войти в аккаунт (токен недействителен)"
        403 -> "Недостаточно прав"
        404 -> "Ничего не найдено"
        409 -> "Операция уже выполняется"
        500 -> "Внутренняя ошибка сервера"
        502 -> "Источники данных недоступны"
        else -> "Ошибка сервера (${e.code()})"
    }
    else -> e.message ?: "Неизвестная ошибка"
}
