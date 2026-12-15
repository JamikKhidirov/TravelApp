package com.example.khlink.core.network

import com.example.khlink.core.common.KhResult
import com.google.gson.Gson
import com.google.gson.JsonElement
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Выполняет запрос, разворачивает конверт и превращает любые ошибки
 * в человекочитаемый [KhResult.Failure].
 *
 * Все репозитории ходят в сеть только через этот класс — так обработка
 * ошибок и парсинг неожиданных форм ответа живут в одном месте.
 */
@Singleton
class ApiExecutor @Inject constructor(
    private val gson: Gson
) {

    suspend fun <T> call(
        block: suspend () -> ApiEnvelope<JsonElement>,
        transform: (JsonElement?) -> T?
    ): KhResult<T> = try {
        val envelope = block()
        if (!envelope.success) {
            KhResult.Failure(
                message = envelope.error?.message?.takeIf { it.isNotBlank() } ?: DEFAULT_ERROR,
                code = envelope.error?.code
            )
        } else {
            val data = envelope.data.normalized()
            val value = transform(data)
            if (value != null) {
                KhResult.Success(value)
            } else {
                KhResult.Failure(
                    message = envelope.error?.message?.takeIf { it.isNotBlank() }
                        ?: "Сервер вернул пустой ответ",
                    code = envelope.error?.code
                )
            }
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        KhResult.Failure(friendlyMessage(throwable), throwable = throwable)
    }

    suspend fun <T> objectCall(
        block: suspend () -> ApiEnvelope<JsonElement>,
        clazz: Class<T>,
        vararg keys: String
    ): KhResult<T> = call(block) { data ->
        decode(data?.extractObject(*keys), clazz)
    }

    suspend fun <T> listCall(
        block: suspend () -> ApiEnvelope<JsonElement>,
        clazz: Class<T>,
        vararg keys: String
    ): KhResult<List<T>> = call(block) { data ->
        data.extractList(*keys)
            .mapNotNull { element -> decode(element, clazz) }
    }

    suspend fun unitCall(
        block: suspend () -> ApiEnvelope<JsonElement>
    ): KhResult<Unit> = try {
        val envelope = block()
        if (envelope.success) {
            KhResult.Success(Unit)
        } else {
            KhResult.Failure(
                message = envelope.error?.message?.takeIf { it.isNotBlank() } ?: DEFAULT_ERROR,
                code = envelope.error?.code
            )
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        KhResult.Failure(friendlyMessage(throwable), throwable = throwable)
    }

    fun <T> decode(element: JsonElement?, clazz: Class<T>): T? {
        val normalized = element.normalized() ?: return null
        return runCatching { gson.fromJson(normalized, clazz) }.getOrNull()
    }

    fun friendlyMessage(throwable: Throwable): String = when (throwable) {
        is UnknownHostException -> "Сервер недоступен. Проверьте адрес и Wi-Fi."
        is SocketTimeoutException -> "Сервер не отвечает. Попробуйте ещё раз."
        is HttpException -> when (throwable.code()) {
            401 -> "Сессия истекла. Войдите снова."
            403 -> "Нет доступа к этому разделу."
            404 -> "Сервер не нашёл запрошенные данные."
            429 -> "Слишком много запросов. Подождите немного."
            in 500..599 -> "Сервер временно недоступен."
            else -> "Ошибка сервера (${throwable.code()})."
        }

        is IOException -> "Нет соединения с интернетом."
        else -> throwable.message?.takeIf { it.isNotBlank() } ?: DEFAULT_ERROR
    }

    private companion object {
        const val DEFAULT_ERROR = "Не удалось загрузить данные"
    }
}
