package br.edu.uea.passanorte.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.passaNorteDataStore by preferencesDataStore(name = "passanorte_session")

class TokenStore(private val context: Context) {
    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")
    private val sessionIdKey = stringPreferencesKey("session_id")

    data class Session(val accessToken: String?, val refreshToken: String?, val id: String?)

    private val sessions = context.passaNorteDataStore.data.map { prefs ->
        val refresh = prefs[refreshTokenKey]
        val id = if (refresh == null) null else prefs[sessionIdKey] ?: "legacy-session"
        Session(prefs[accessTokenKey], refresh, id)
    }

    val sessionIds = sessions.map { it.id }

    suspend fun load(): Session = sessions.first()

    suspend fun start(tokens: TokenResponse) {
        context.passaNorteDataStore.edit {
            it.clear()
            it[sessionIdKey] = UUID.randomUUID().toString()
            it[accessTokenKey] = tokens.accessToken
            it[refreshTokenKey] = tokens.refreshToken
        }
    }

    suspend fun rotate(previous: Session, tokens: TokenResponse): Boolean {
        var rotated = false
        context.passaNorteDataStore.edit {
            if (previous.refreshToken != null && it[refreshTokenKey] == previous.refreshToken) {
                it.clear()
                it[sessionIdKey] = checkNotNull(previous.id)
                it[accessTokenKey] = tokens.accessToken
                it[refreshTokenKey] = tokens.refreshToken
                rotated = true
            }
        }
        return rotated
    }

    suspend fun clear(previous: Session) {
        context.passaNorteDataStore.edit {
            if (previous.refreshToken != null && it[refreshTokenKey] == previous.refreshToken) it.clear()
        }
    }
}
