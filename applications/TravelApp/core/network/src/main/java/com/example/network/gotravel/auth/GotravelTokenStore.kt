package com.example.network.gotravel.auth

import android.content.Context
import android.content.SharedPreferences
import com.example.network.gotravel.dto.TokenPairDto
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Хранилище JWT-пары между запусками приложения.
 *
 * Зачем интерфейс: ViewModel/репозиторий зависят от абстракции, а не от
 * SharedPreferences — в тестах можно подставить фейк.
 */
interface GotravelTokenStore {
    fun accessToken(): String?
    fun refreshToken(): String?
    fun sessionId(): String?
    fun saveTokens(tokens: TokenPairDto)
    fun clear()
    fun isAuthorized(): Boolean = !accessToken().isNullOrBlank()
}

/**
 * Простая реализация на SharedPreferences.
 *
 * В проде токены лучше держать в EncryptedSharedPreferences / Keystore,
 * но для учебного проекта этого достаточно и не тянет новых зависимостей.
 */
@Singleton
class GotravelTokenStoreImpl @Inject constructor(
    @ApplicationContext context: Context
) : GotravelTokenStore {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Кэш в памяти: интерсептор обращается к токену на КАЖДЫЙ запрос,
     * а чтение с диска на каждом запросе — лишняя работа.
     */
    @Volatile
    private var cachedAccessToken: String? = prefs.getString(KEY_ACCESS, null)

    override fun accessToken(): String? = cachedAccessToken

    override fun refreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    override fun sessionId(): String? = prefs.getString(KEY_SESSION, null)


    
    override fun saveTokens(tokens: TokenPairDto) {
        // Сервер присылает и access_token, и legacy-поле token — берём первое непустое.
        val access = tokens.accessToken ?: tokens.token
        cachedAccessToken = access
        prefs.edit()
            .putString(KEY_ACCESS, access)
            .putString(KEY_REFRESH, tokens.refreshToken)
            .putString(KEY_SESSION, tokens.sessionId)
            .apply()
    }

    override fun clear() {
        cachedAccessToken = null
        prefs.edit()
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_SESSION)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "gotravel_auth"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_SESSION = "session_id"
    }
}
