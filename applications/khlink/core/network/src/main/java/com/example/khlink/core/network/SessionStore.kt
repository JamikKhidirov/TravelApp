package com.example.khlink.core.network

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Сессия пользователя: токены + минимальный снимок профиля.
 * Снимок нужен, чтобы шапка чатов и профиль не мигали пустотой,
 * пока идёт запрос /user/me.
 */
interface SessionStore {
    val isAuthorized: kotlinx.coroutines.flow.StateFlow<Boolean>
    val currentUserId: kotlinx.coroutines.flow.StateFlow<String?>
    val currentUserName: kotlinx.coroutines.flow.StateFlow<String?>
    val currentUserAvatar: kotlinx.coroutines.flow.StateFlow<String?>

    fun accessToken(): String?
    fun refreshToken(): String?

    fun saveTokens(accessToken: String?, refreshToken: String?)
    fun saveUser(id: String?, name: String?, avatar: String?)
    fun clear()
}

@Singleton
class SessionStoreImpl @Inject constructor(
    @ApplicationContext context: Context
) : SessionStore {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _isAuthorized = MutableStateFlow(isTokenPresent())
    override val isAuthorized = _isAuthorized.asStateFlow()

    private val _currentUserId = MutableStateFlow(prefs.getString(KEY_USER_ID, null))
    override val currentUserId = _currentUserId.asStateFlow()

    private val _currentUserName = MutableStateFlow(prefs.getString(KEY_USER_NAME, null))
    override val currentUserName = _currentUserName.asStateFlow()

    private val _currentUserAvatar = MutableStateFlow(prefs.getString(KEY_USER_AVATAR, null))
    override val currentUserAvatar = _currentUserAvatar.asStateFlow()

    override fun accessToken(): String? = prefs.getString(KEY_ACCESS, null)

    override fun refreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    override fun saveTokens(accessToken: String?, refreshToken: String?) {
        prefs.edit()
            .putString(KEY_ACCESS, accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .apply()
        _isAuthorized.value = !accessToken.isNullOrBlank()
    }

    override fun saveUser(id: String?, name: String?, avatar: String?) {
        prefs.edit()
            .putString(KEY_USER_ID, id)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_AVATAR, avatar)
            .apply()
        _currentUserId.value = id
        _currentUserName.value = name
        _currentUserAvatar.value = avatar
    }

    override fun clear() {
        prefs.edit().clear().apply()
        _isAuthorized.value = false
        _currentUserId.value = null
        _currentUserName.value = null
        _currentUserAvatar.value = null
    }

    private fun isTokenPresent(): Boolean = !prefs.getString(KEY_ACCESS, null).isNullOrBlank()

    private companion object {
        const val PREFS = "khlink_session"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_AVATAR = "user_avatar"
    }
}
