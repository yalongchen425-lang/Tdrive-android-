package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.DesignLanguage
import com.example.data.model.SortField
import com.example.data.model.TelegramConfig
import com.example.data.model.ThemeMode
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "teledrive_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val BOT_TOKEN = stringPreferencesKey("bot_token")
        val CHAT_ID = stringPreferencesKey("chat_id")
        val CUSTOM_API_URL = stringPreferencesKey("custom_api_url")
        val BOT_USERNAME = stringPreferencesKey("bot_username")
        val CHAT_TITLE = stringPreferencesKey("chat_title")
        val QUOTA_GB = longPreferencesKey("quota_gb")
        val UNLIMITED_QUOTA = booleanPreferencesKey("unlimited_quota")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_ASC = booleanPreferencesKey("sort_asc")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DESIGN_LANGUAGE = stringPreferencesKey("design_language")
    }

    val configFlow: Flow<TelegramConfig> = context.dataStore.data.map { prefs ->
        TelegramConfig(
            botToken = prefs[Keys.BOT_TOKEN].orEmpty(),
            chatId = prefs[Keys.CHAT_ID].orEmpty(),
            customApiBaseUrl = prefs[Keys.CUSTOM_API_URL].orEmpty(),
            botUsername = prefs[Keys.BOT_USERNAME].orEmpty(),
            chatTitle = prefs[Keys.CHAT_TITLE].orEmpty(),
            quotaGb = prefs[Keys.QUOTA_GB] ?: 100L,
            unlimitedQuota = prefs[Keys.UNLIMITED_QUOTA] ?: true,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            viewMode = runCatching {
                ViewMode.valueOf(prefs[Keys.VIEW_MODE] ?: ViewMode.GRID.name)
            }.getOrDefault(ViewMode.GRID),
            sortField = runCatching {
                SortField.valueOf(prefs[Keys.SORT_FIELD] ?: SortField.DATE.name)
            }.getOrDefault(SortField.DATE),
            sortAscending = prefs[Keys.SORT_ASC] ?: false,
            appLanguage = runCatching {
                AppLanguage.valueOf(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.ZH_TW.name)
            }.getOrDefault(AppLanguage.ZH_TW),
            designLanguage = runCatching {
                DesignLanguage.valueOf(prefs[Keys.DESIGN_LANGUAGE] ?: DesignLanguage.AUTO.name)
            }.getOrDefault(DesignLanguage.AUTO)
        )
    }

    suspend fun getConfigOnce(): TelegramConfig = configFlow.first()

    suspend fun saveTelegramConnection(
        botToken: String,
        chatId: String,
        customApiBaseUrl: String,
        botUsername: String,
        chatTitle: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BOT_TOKEN] = botToken.trim()
            prefs[Keys.CHAT_ID] = chatId.trim()
            prefs[Keys.CUSTOM_API_URL] = customApiBaseUrl.trim()
            prefs[Keys.BOT_USERNAME] = botUsername.trim()
            prefs[Keys.CHAT_TITLE] = chatTitle.trim()
        }
    }

    suspend fun clearTelegramConnection() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.BOT_TOKEN)
            prefs.remove(Keys.CHAT_ID)
            prefs.remove(Keys.CUSTOM_API_URL)
            prefs.remove(Keys.BOT_USERNAME)
            prefs.remove(Keys.CHAT_TITLE)
        }
    }

    suspend fun updateQuotaGb(gb: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUOTA_GB] = gb.coerceIn(1L, 10240L)
            prefs[Keys.UNLIMITED_QUOTA] = false
        }
    }

    suspend fun updateUnlimitedQuota(unlimited: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.UNLIMITED_QUOTA] = unlimited
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateViewMode(mode: ViewMode) {
        context.dataStore.edit { prefs -> prefs[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun updateSort(field: SortField, ascending: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SORT_FIELD] = field.name
            prefs[Keys.SORT_ASC] = ascending
        }
    }

    suspend fun updateAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs -> prefs[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun updateDesignLanguage(design: DesignLanguage) {
        context.dataStore.edit { prefs -> prefs[Keys.DESIGN_LANGUAGE] = design.name }
    }
}
