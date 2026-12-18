package com.example.network.gotravel.result

import com.example.network.gotravel.dto.GotravelMeta
import com.example.network.gotravel.dto.GotravelResponse
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Одна страница списка + метаданные пагинации.
 * Сервер отдаёт `{"data":[...], "meta":{"page":1,"total":621}}`.
 */
data class GotravelPage<T>(
    val items: List<T> = emptyList(),
    val meta: GotravelMeta? = null
) {
    val total: Int? get() = meta?.total
    val totalPages: Int? get() = meta?.totalPages
}

/**
 * Списочные ручки. Отдельно от [gotravelCall], потому что пустой список
 * сервер присылает как `"data": null` — это НЕ ошибка, а пустая страница.
 */
suspend fun <T : Any> gotravelList(
    block: suspend () -> GotravelResponse<List<T>>
): GotravelResult<GotravelPage<T>> = try {
    val response = block()
    when {
        response.success -> GotravelResult.Success(
            GotravelPage(items = response.data.orEmpty(), meta = response.meta)
        )
        else -> GotravelResult.Failure(response.error ?: "Неизвестная ошибка сервера")
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    GotravelResult.Failure(messageOf(e), codeOf(e), e is IOException)
}
