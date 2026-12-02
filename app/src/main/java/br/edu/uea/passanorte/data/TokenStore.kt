package br.edu.uea.passanorte.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.passaNorteDataStore by preferencesDataStore(name = "passanorte_session")

/** Guarda o par de tokens + usuário básico. Sempre rotaciona o par ao renovar. */
class TokenStore(private val context: Context) {

    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")
    private val userIdKey = stringPreferencesKey("user_id")
    private val userNameKey = stringPreferencesKey("user_name")
    private val userSurnameKey = stringPreferencesKey("user_surname")
    private val userEmailKey = stringPreferencesKey("user_email")
    private val userCountryKey = stringPreferencesKey("user_country")

    data class Session(val accessToken: String?, val refreshToken: String?)

    suspend fun load(): Session = context.passaNorteDataStore.data.first().let { prefs ->
        Session(prefs[accessTokenKey], prefs[refreshTokenKey])
    }

    suspend fun save(tokens: TokenResponse) {
        context.passaNorteDataStore.edit {
            it[accessTokenKey] = tokens.accessToken
            it[refreshTokenKey] = tokens.refreshToken
        }
    }

    suspend fun loggedIn(): Boolean = load().refreshToken != null

    suspend fun clear() {
        context.passaNorteDataStore.edit { prefs ->
            prefs.remove(accessTokenKey)
            prefs.remove(refreshTokenKey)
        }
    }

    suspend fun saveUser(me: MeResponse) {
        context.passaNorteDataStore.edit {
            it[userIdKey] = me.id
            it[userNameKey] = me.name
            it[userSurnameKey] = me.surname
            it[userEmailKey] = me.email
            it[userCountryKey] = me.countryOfOrigin
        }
    }

    data class CachedUser(
        val id: String,
        val name: String,
        val surname: String,
        val email: String,
        val countryOfOrigin: String,
    )

    suspend fun cachedUser(): CachedUser? = context.passaNorteDataStore.data.first().let { p ->
        val id = p[userIdKey] ?: return@let null
        CachedUser(
            id = id,
            name = p[userNameKey] ?: "",
            surname = p[userSurnameKey] ?: "",
            email = p[userEmailKey] ?: "",
            countryOfOrigin = p[userCountryKey] ?: "",
        )
    }
}
