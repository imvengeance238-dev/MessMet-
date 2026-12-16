package com.messmate.ai.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.domain.model.AppSettings
import com.messmate.ai.domain.model.NavbarThemeMode
import com.messmate.ai.domain.model.RefreshThemeMode
import com.messmate.ai.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "messmate_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val languageKey = stringPreferencesKey("app_language")
    private val reducedMotionKey = booleanPreferencesKey("reduced_motion")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val activeMonthKey = stringPreferencesKey("active_month_key")
    private val hasSeenTourKey = booleanPreferencesKey("has_seen_app_tour")
    private val refreshThemeKey = stringPreferencesKey("refresh_theme")
    private val navbarThemeKey = stringPreferencesKey("navbar_theme")
    private val lastSignedInUidKey = stringPreferencesKey("last_signed_in_uid")
    private val mealCutoffHourKey = intPreferencesKey("meal_cutoff_hour")
    private val breakfastCutoffMinutesKey = intPreferencesKey("breakfast_cutoff_minutes")
    private val lunchCutoffMinutesKey = intPreferencesKey("lunch_cutoff_minutes")
    private val dinnerCutoffMinutesKey = intPreferencesKey("dinner_cutoff_minutes")
    private val hasSeenAiSwipeHintKey = booleanPreferencesKey("has_seen_ai_swipe_hint")
    private val adminPaymentNumberKey = stringPreferencesKey("admin_payment_number")

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val currentMonth = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        AppSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            language = runCatching {
                AppLanguage.valueOf(prefs[languageKey] ?: AppLanguage.BANGLA.name)
            }.getOrDefault(AppLanguage.BANGLA),
            reducedMotion = prefs[reducedMotionKey] ?: false,
            notificationsEnabled = prefs[notificationsKey] ?: true,
            currencySymbol = "৳",
            activeMonthKey = prefs[activeMonthKey]?.takeIf { it.isNotBlank() } ?: currentMonth,
            hasSeenAppTour = prefs[hasSeenTourKey] ?: false,
            refreshTheme = runCatching {
                RefreshThemeMode.valueOf(prefs[refreshThemeKey] ?: RefreshThemeMode.SHIMMER_WAVE.name)
            }.getOrDefault(RefreshThemeMode.SHIMMER_WAVE),
            navbarTheme = runCatching {
                NavbarThemeMode.valueOf(prefs[navbarThemeKey] ?: NavbarThemeMode.SPOTLIGHT_PILL.name)
            }.getOrDefault(NavbarThemeMode.SPOTLIGHT_PILL),
            mealCutoffHour = (prefs[mealCutoffHourKey] ?: 10).coerceIn(5, 22),
            breakfastCutoffMinutes = (prefs[breakfastCutoffMinutesKey] ?: (7 * 60)).coerceIn(0, 23 * 60 + 59),
            lunchCutoffMinutes = (prefs[lunchCutoffMinutesKey] ?: (7 * 60)).coerceIn(0, 23 * 60 + 59),
            dinnerCutoffMinutes = (prefs[dinnerCutoffMinutesKey] ?: (17 * 60)).coerceIn(0, 23 * 60 + 59),
            hasSeenAiSwipeHint = prefs[hasSeenAiSwipeHintKey] ?: false,
            adminPaymentNumber = prefs[adminPaymentNumberKey].orEmpty()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[languageKey] = language.name }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[reducedMotionKey] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[notificationsKey] = enabled }
    }

    suspend fun setActiveMonthKey(monthKey: String) {
        context.dataStore.edit { it[activeMonthKey] = monthKey }
    }

    suspend fun setHasSeenAppTour(seen: Boolean) {
        context.dataStore.edit { it[hasSeenTourKey] = seen }
    }

    suspend fun setRefreshTheme(mode: RefreshThemeMode) {
        context.dataStore.edit { it[refreshThemeKey] = mode.name }
    }

    suspend fun setNavbarTheme(mode: NavbarThemeMode) {
        context.dataStore.edit { it[navbarThemeKey] = mode.name }
    }

    val lastSignedInUidFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[lastSignedInUidKey]?.takeIf { it.isNotBlank() }
    }

    suspend fun setMealCutoffHour(hour: Int) {
        context.dataStore.edit { it[mealCutoffHourKey] = hour.coerceIn(5, 22) }
    }

    suspend fun setMealCutoffs(breakfastMin: Int, lunchMin: Int, dinnerMin: Int) {
        context.dataStore.edit {
            it[breakfastCutoffMinutesKey] = breakfastMin.coerceIn(0, 23 * 60 + 59)
            it[lunchCutoffMinutesKey] = lunchMin.coerceIn(0, 23 * 60 + 59)
            it[dinnerCutoffMinutesKey] = dinnerMin.coerceIn(0, 23 * 60 + 59)
        }
    }

    suspend fun setHasSeenAiSwipeHint(seen: Boolean) {
        context.dataStore.edit { it[hasSeenAiSwipeHintKey] = seen }
    }

    suspend fun setAdminPaymentNumber(number: String) {
        context.dataStore.edit { it[adminPaymentNumberKey] = number.trim() }
    }

    suspend fun setLastSignedInUid(uid: String?) {
        context.dataStore.edit { prefs ->
            if (uid.isNullOrBlank()) prefs.remove(lastSignedInUidKey)
            else prefs[lastSignedInUidKey] = uid
        }
    }
}
