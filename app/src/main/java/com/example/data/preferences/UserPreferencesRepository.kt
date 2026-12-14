package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.PhonixThemeMode
import com.example.domain.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.phonixPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "phonix_user_preferences",
)

interface UserPreferencesRepository {
    val userPreferences: Flow<UserPreferences>

    suspend fun setThemeMode(themeMode: PhonixThemeMode)

    suspend fun setCallPresentationStyle(style: CallPresentationStyle)

    suspend fun setHapticDialpadEnabled(enabled: Boolean)

    suspend fun setPreferredSimAccountId(accountId: String?)

    suspend fun setFavoriteContactIds(ids: List<Long>)

    suspend fun clearAllAppData()
}

class DataStoreUserPreferencesRepository(
    private val context: Context,
) : UserPreferencesRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CALL_PRESENTATION_STYLE = stringPreferencesKey("call_presentation_style")
        val HAPTIC_DIALPAD_ENABLED = booleanPreferencesKey("haptic_dialpad_enabled")
        val PREFERRED_SIM_ACCOUNT_ID = stringPreferencesKey("preferred_sim_account_id")
        val FAVORITE_CONTACT_IDS = stringPreferencesKey("favorite_contact_ids")
    }

    override val userPreferences: Flow<UserPreferences> =
        context.phonixPreferencesDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val favIds = prefs[Keys.FAVORITE_CONTACT_IDS]
                    ?.split(",")
                    ?.mapNotNull { it.trim().toLongOrNull() }
                    ?.distinct()
                    .orEmpty()

                UserPreferences(
                    themeMode = PhonixThemeMode.fromStorageKey(prefs[Keys.THEME_MODE]),
                    callPresentationStyle = CallPresentationStyle.fromStorageKey(
                        prefs[Keys.CALL_PRESENTATION_STYLE],
                    ),
                    hapticDialpadEnabled = prefs[Keys.HAPTIC_DIALPAD_ENABLED] ?: true,
                    preferredSimAccountId = prefs[Keys.PREFERRED_SIM_ACCOUNT_ID]?.takeIf { it.isNotBlank() },
                    favoriteContactIds = favIds,
                )
            }

    override suspend fun setThemeMode(themeMode: PhonixThemeMode) {
        context.phonixPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.storageKey
        }
    }

    override suspend fun setCallPresentationStyle(style: CallPresentationStyle) {
        context.phonixPreferencesDataStore.edit { prefs ->
            prefs[Keys.CALL_PRESENTATION_STYLE] = style.storageKey
        }
    }

    override suspend fun setHapticDialpadEnabled(enabled: Boolean) {
        context.phonixPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAPTIC_DIALPAD_ENABLED] = enabled
        }
    }

    override suspend fun setPreferredSimAccountId(accountId: String?) {
        context.phonixPreferencesDataStore.edit { prefs ->
            if (accountId.isNullOrBlank()) {
                prefs.remove(Keys.PREFERRED_SIM_ACCOUNT_ID)
            } else {
                prefs[Keys.PREFERRED_SIM_ACCOUNT_ID] = accountId
            }
        }
    }

    override suspend fun setFavoriteContactIds(ids: List<Long>) {
        context.phonixPreferencesDataStore.edit { prefs ->
            val serialized = ids.distinct().joinToString(",")
            if (serialized.isEmpty()) {
                prefs.remove(Keys.FAVORITE_CONTACT_IDS)
            } else {
                prefs[Keys.FAVORITE_CONTACT_IDS] = serialized
            }
        }
    }

    override suspend fun clearAllAppData() {
        context.phonixPreferencesDataStore.edit { it.clear() }
    }
}
