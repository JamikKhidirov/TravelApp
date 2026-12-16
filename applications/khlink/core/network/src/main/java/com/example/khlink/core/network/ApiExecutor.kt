package com.example.khlink.core.network

import com.example.khlink.core.common.KhResult
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Выполняет запрос, разворачивает конверт Jeogram-Go и превращает любые
 * ошибки (включая тело HTTP-ошибки `{ "success": false, "error": {...} }`)
 * в человекочитаемый [KhResult.Failure].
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
                message = translateBackendError(envelope.error?.message) ?: DEFAULT_ERROR,
                code = envelope.error?.code
            )
        } else {
            val data = envelope.data.normalized()
            val value = transform(data)
            if (value != null) {
                KhResult.Success(value)
            } else {
                KhResult.Failure(
                    message = translateBackendError(envelope.error?.message)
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
                message = translateBackendError(envelope.error?.message) ?: DEFAULT_ERROR,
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
        is HttpException -> {
            val parsedMessage = translateBackendError(parseHttpError(throwable)?.first).orEmpty()
            if (parsedMessage.isNotBlank()) {
                parsedMessage
            } else when (throwable.code()) {
                401 -> "Сессия истекла. Войдите снова."
                403 -> "Нет доступа к этому разделу."
                404 -> "Сервер не нашёл запрошенные данные."
                422 -> "Проверьте введённые данные."
                429 -> "Слишком много запросов. Подождите немного."
                in 500..599 -> "Сервер временно недоступен."
                else -> "Ошибка сервера (${throwable.code()})."
            }
        }

        is IOException -> "Нет соединения с интернетом."
        else -> throwable.message?.takeIf { it.isNotBlank() } ?: DEFAULT_ERROR
    }

    /**
     * Переводит типовые английские ошибки Jeogram-Go на русский.
     * Если совпадения нет — возвращает исходный текст (или null для пустого).
     */
    fun translateBackendError(raw: String?): String? {
        val message = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val lower = message.lowercase()
        return when {
            lower.contains("cannot add yourself") || lower.contains("add yourself to contacts") ->
                "Нельзя добавить самого себя в контакты"
            lower.contains("cannot block yourself") || lower.contains("block yourself") ->
                "Нельзя заблокировать самого себя"
            lower.contains("cannot create chat with yourself") || lower.contains("chat with yourself") ->
                "Нельзя создать чат с самим собой"
            lower.contains("already in contacts") || lower.contains("already contacts") ||
                lower.contains("contact already exists") || lower.contains("already friends") ->
                "Пользователь уже в контактах"
            lower.contains("request already sent") || lower.contains("already requested") ->
                "Заявка уже отправлена"
            lower.contains("user not found") -> "Пользователь не найден"
            lower.contains("chat not found") -> "Чат не найден"
            lower.contains("message not found") -> "Сообщение не найдено"
            lower.contains("call not found") -> "Звонок не найден"
            lower.contains("notification not found") -> "Уведомление не найдено"
            lower.contains("not a participant") || lower.contains("not a member") ->
                "Вы не участник этого чата"
            lower.contains("invalid credentials") || lower.contains("invalid email or password") ||
                lower.contains("wrong password") || lower.contains("invalid password") ->
                "Неверный email или пароль"
            lower.contains("user already exists") || lower.contains("email already exists") ||
                lower.contains("email already registered") || lower.contains("email already in use") ->
                "Пользователь с таким email уже существует"
            lower.contains("username already") || lower.contains("username is taken") ||
                lower.contains("username taken") ->
                "Этот username уже занят"
            lower.contains("invalid verification code") || lower.contains("invalid code") ||
                lower.contains("invalid otp") || lower.contains("invalid token code") ||
                lower.contains("invalid two-factor") || lower.contains("invalid 2fa") ->
                "Неверный код подтверждения"
            lower.contains("token expired") || lower.contains("expired token") ||
                lower.contains("invalid token") || lower.contains("unauthorized") ->
                "Сессия истекла. Войдите снова."
            lower.contains("email not verified") -> "Сначала подтвердите email"
            lower.contains("phone not verified") -> "Сначала подтвердите телефон"
            lower.contains("user blocked") || lower.contains("blocked you") ->
                "Пользователь ограничил переписку"
            lower.contains("you are blocked") || lower.contains("you have been blocked") ->
                "Вы заблокированы"
            lower.contains("two_factor") || lower.contains("two-factor") ||
                lower.contains("2fa required") -> "Требуется код двухфакторной аутентификации"
            lower.contains("validator") || lower.contains("validation failed") ||
                lower.contains("required") && lower.contains("field") ->
                "Проверьте введённые данные"
            lower.contains("text is required") -> "Введите текст сообщения"
            lower.contains("media_url is required") -> "Сначала прикрепите файл"
            lower.contains("too many requests") || lower.contains("rate limit") ->
                "Слишком много запросов. Подождите немного"
            lower.contains("forbidden") || lower.contains("permission denied") ||
                lower.contains("access denied") -> "Нет доступа к этому действию"
            lower.contains("bad request") -> "Некорректный запрос"
            else -> message
        }
    }

    private fun parseHttpError(exception: HttpException): Pair<String?, String?>? = runCatching {
        val raw = exception.response()?.errorBody()?.string().orEmpty()
        if (raw.isBlank()) return@runCatching null
        val root = JsonParser.parseString(raw).asJsonObject
        val error = root.get("error")
        if (error != null && error.isJsonObject) {
            val obj = error.asJsonObject
            obj.stringAny("message") to obj.stringAny("code")
        } else if (error != null && error.isJsonPrimitive) {
            error.asString to root.stringAny("code")
        } else {
            root.stringAny("message") to root.stringAny("code")
        }
    }.getOrNull()

    private companion object {
        const val DEFAULT_ERROR = "Не удалось загрузить данные"
    }
}
