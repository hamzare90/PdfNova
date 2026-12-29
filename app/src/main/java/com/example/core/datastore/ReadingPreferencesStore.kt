package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pdf_nova_prefs")

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class ScrollDirection { VERTICAL, HORIZONTAL }
enum class PageLayoutMode { CONTINUOUS, SINGLE_PAGE }
enum class SortOption { DATE, NAME, SIZE }

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val aiLanguage: AppLanguage = AppLanguage.ENGLISH,
    val scrollDirection: ScrollDirection = ScrollDirection.VERTICAL,
    val pageLayoutMode: PageLayoutMode = PageLayoutMode.CONTINUOUS,
    val defaultNightMode: Boolean = false,
    val keepScreenOn: Boolean = true,
    val defaultBrightness: Float = 1f,
    val defaultSort: SortOption = SortOption.DATE,
    val sampleGuideSeeded: Boolean = false
)

class ReadingPreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val AI_LANGUAGE = stringPreferencesKey("ai_language")
        val SCROLL_DIRECTION = stringPreferencesKey("scroll_direction")
        val PAGE_LAYOUT_MODE = stringPreferencesKey("page_layout_mode")
        val DEFAULT_NIGHT_MODE = booleanPreferencesKey("default_night_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val DEFAULT_BRIGHTNESS = floatPreferencesKey("default_brightness")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val SAMPLE_GUIDE_SEEDED = booleanPreferencesKey("sample_guide_seeded")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.ENGLISH.code),
            aiLanguage = AppLanguage.fromCode(prefs[Keys.AI_LANGUAGE] ?: AppLanguage.ENGLISH.code),
            scrollDirection = prefs[Keys.SCROLL_DIRECTION]?.let { runCatching { ScrollDirection.valueOf(it) }.getOrNull() } ?: ScrollDirection.VERTICAL,
            pageLayoutMode = prefs[Keys.PAGE_LAYOUT_MODE]?.let { runCatching { PageLayoutMode.valueOf(it) }.getOrNull() } ?: PageLayoutMode.CONTINUOUS,
            defaultNightMode = prefs[Keys.DEFAULT_NIGHT_MODE] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            defaultBrightness = prefs[Keys.DEFAULT_BRIGHTNESS] ?: 1f,
            defaultSort = prefs[Keys.DEFAULT_SORT]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() } ?: SortOption.DATE,
            sampleGuideSeeded = prefs[Keys.SAMPLE_GUIDE_SEEDED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setAiLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.AI_LANGUAGE] = language.code }
    }

    suspend fun setScrollDirection(direction: ScrollDirection) {
        context.dataStore.edit { it[Keys.SCROLL_DIRECTION] = direction.name }
    }

    suspend fun setPageLayoutMode(mode: PageLayoutMode) {
        context.dataStore.edit { it[Keys.PAGE_LAYOUT_MODE] = mode.name }
    }

    suspend fun setDefaultNightMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_NIGHT_MODE] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setDefaultSort(sort: SortOption) {
        context.dataStore.edit { it[Keys.DEFAULT_SORT] = sort.name }
    }

    suspend fun markSampleGuideSeeded() {
        context.dataStore.edit { it[Keys.SAMPLE_GUIDE_SEEDED] = true }
    }
}
