package com.example.khlink.core.network

/**
 * Результат сетевого вызова без исключений наружу.
 * Репозитории возвращают только Success/Failure, ViewModel не ловит throwable.
 */
sealed interface KhResult<out T> {

    data class Success<T>(val data: T) : KhResult<T>

    data class Failure(
        val message: String,
        val code: String? = null,
        val throwable: Throwable? = null
    ) : KhResult<Nothing>

    val isSuccess: Boolean
        get() = this is Success
}

fun <T> KhResult<T>.dataOrNull(): T? = (this as? KhResult.Success)?.data

fun <T> KhResult<T>.errorOrNull(): String? = (this as? KhResult.Failure)?.message
