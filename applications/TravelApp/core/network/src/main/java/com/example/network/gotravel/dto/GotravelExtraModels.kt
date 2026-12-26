package com.example.network.gotravel.dto

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/*
 * Модели для «редких» разделов Swagger: события каталога, passkeys (WebAuthn),
 * OAuth2/OIDC, push-уведомления и журнал рассылок.
 */

// ---------------------------------------------------------------------------
// События каталога (/api/v1/events)
// ---------------------------------------------------------------------------

data class EventDto(
    val id: String? = null,
    /** destination_created | tour_updated | price_changed ... */
    val type: String? = null,
    val aggregate: String? = null,
    @SerializedName("aggregate_id") val aggregateId: String? = null,
    /** JSON-строка с телом события. */
    val payload: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

// ---------------------------------------------------------------------------
// Passkeys / WebAuthn (/api/v1/auth/passkeys...)
// ---------------------------------------------------------------------------

data class PasskeyDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("credential_id") val credentialId: String? = null,
    val transports: String? = null,
    @SerializedName("sign_count") val signCount: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("last_used_at") val lastUsedAt: String? = null
)

data class PasskeyRegistrationBeginDto(
    val attestation: String? = null,
    val challenge: String? = null,
    @SerializedName("challenge_token") val challengeToken: String? = null,
    @SerializedName("excludeCredentials") val excludeCredentials: List<JsonObject>? = null,
    @SerializedName("pubKeyCredParams") val pubKeyCredParams: List<JsonObject>? = null,
    val rp: JsonObject? = null,
    val user: JsonObject? = null,
    val timeout: Int? = null
)

data class PasskeyLoginBeginDto(
    val challenge: String? = null,
    @SerializedName("challenge_token") val challengeToken: String? = null,
    @SerializedName("allowCredentials") val allowCredentials: List<JsonObject>? = null,
    val rpId: String? = null,
    val timeout: Int? = null,
    val userVerification: String? = null
)

data class PasskeyRegisterFinishRequest(
    @SerializedName("credential_id") val credentialId: String,
    @SerializedName("client_data_json") val clientDataJson: String? = null,
    @SerializedName("attestation_object") val attestationObject: String? = null,
    val transports: String? = null,
    @SerializedName("challenge_token") val challengeToken: String
)

data class PasskeyLoginBeginRequest(
    val email: String
)

data class PasskeyLoginFinishRequest(
    @SerializedName("credential_id") val credentialId: String,
    @SerializedName("client_data_json") val clientDataJson: String? = null,
    @SerializedName("challenge_token") val challengeToken: String
)

// ---------------------------------------------------------------------------
// OAuth2 / OIDC (/api/v1/oauth/*, /.well-known/openid-configuration)
// ---------------------------------------------------------------------------

data class OAuthAuthorizeRequest(
    @SerializedName("response_type") val responseType: String = "code",
    @SerializedName("client_id") val clientId: String,
    @SerializedName("redirect_uri") val redirectUri: String,
    val scope: String? = null,
    val state: String? = null,
    @SerializedName("code_challenge") val codeChallenge: String,
    @SerializedName("code_challenge_method") val codeChallengeMethod: String = "S256",
    val nonce: String? = null,
    val email: String? = null,
    val password: String? = null
)

data class OAuthAuthorizeResponseDto(
    val code: String? = null,
    val state: String? = null,
    @SerializedName("redirect_uri") val redirectUri: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
    @SerializedName("token_endpoint") val tokenEndpoint: String? = null
)

data class OAuthTokenRequest(
    @SerializedName("grant_type") val grantType: String,
    val code: String? = null,
    @SerializedName("redirect_uri") val redirectUri: String? = null,
    @SerializedName("client_id") val clientId: String? = null,
    @SerializedName("code_verifier") val codeVerifier: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null
)

data class OAuthRevokeRequest(
    val token: String,
    @SerializedName("token_type_hint") val tokenTypeHint: String? = null
)

/** OIDC discovery / JWKS приходят без конверта Response — как есть. */
typealias OAuthJson = JsonObject

/** OIDC userinfo приходит без конверта Response. */
typealias OAuthUserInfo = Map<String, JsonElement>

// ---------------------------------------------------------------------------
// Push-рассылки (админский контур)
// ---------------------------------------------------------------------------

data class PushNotificationDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val title: String? = null,
    val body: String? = null,
    /** JSON-строка с data-полями. */
    val data: String? = null,
    val platform: String? = null,
    val status: String? = null,
    @SerializedName("sent_count") val sentCount: Int? = null,
    @SerializedName("failed_count") val failedCount: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
