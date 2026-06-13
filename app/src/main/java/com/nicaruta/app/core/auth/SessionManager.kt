package com.nicaruta.app.core.auth

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UserSession(
    val uid: String,
    val email: String,
    val role: String,
    val idToken: String
)

@Singleton
class SessionManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val KEY_UID = stringPreferencesKey("session_uid")
        private val KEY_EMAIL = stringPreferencesKey("session_email")
        private val KEY_ROLE = stringPreferencesKey("session_role")
        private val KEY_ID_TOKEN = stringPreferencesKey("session_id_token")
    }

    val userSessionFlow: Flow<UserSession?> = dataStore.data.map { preferences ->
        val uid = preferences[KEY_UID]
        val email = preferences[KEY_EMAIL]
        val role = preferences[KEY_ROLE]
        val idToken = preferences[KEY_ID_TOKEN]

        if (uid != null && email != null && role != null && idToken != null) {
            UserSession(uid, email, role, idToken)
        } else {
            null
        }
    }

    suspend fun saveSession(session: UserSession) {
        dataStore.edit { preferences ->
            preferences[KEY_UID] = session.uid
            preferences[KEY_EMAIL] = session.email
            preferences[KEY_ROLE] = session.role
            preferences[KEY_ID_TOKEN] = session.idToken
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_UID)
            preferences.remove(KEY_EMAIL)
            preferences.remove(KEY_ROLE)
            preferences.remove(KEY_ID_TOKEN)
        }
    }
}
