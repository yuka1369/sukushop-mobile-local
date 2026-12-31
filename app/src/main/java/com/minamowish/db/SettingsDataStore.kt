package com.minamowish.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minamowish.schema.AppSettings
import com.minamowish.schema.LifestyleProfile
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.minamoDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "minamo_settings",
  // 設定ファイルが壊れても起動不能にせず、初期値に戻す
  corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** DataStore による設定・生活スタイル診断の保存 */
class SettingsDataStore(private val context: Context) {
  private object Keys {
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    val HIDE_PRICES = booleanPreferencesKey("hide_prices")
    val SCREEN_LOCK_PRIVACY = booleanPreferencesKey("screen_lock_privacy")
    val JUDGE_GUIDE_SEEN = booleanPreferencesKey("judge_guide_seen")
    val HELP_SEEN = booleanPreferencesKey("help_seen")

    val PAYDAY = stringPreferencesKey("lifestyle_payday")
    val SHOPS = stringSetPreferencesKey("lifestyle_shops")
    val TREAT_PRICE = stringPreferencesKey("lifestyle_treat_price")
    val HABIT = stringPreferencesKey("lifestyle_habit")
    val FAVORITE_GENRES = stringSetPreferencesKey("lifestyle_favorite_genres")
    val SHOPPING_STYLE = stringPreferencesKey("lifestyle_shopping_style")
    val BUDGET_TIMING = stringPreferencesKey("lifestyle_budget_timing")
    val REMINDER_TIME = stringPreferencesKey("lifestyle_reminder_time")
    val REMINDER_PACE = stringPreferencesKey("lifestyle_reminder_pace")
    val LIFESTYLE_COMPLETED = booleanPreferencesKey("lifestyle_completed")
  }

  // 初期値は共通スキーマ（schema/）の定義に合わせる
  private val defaults = AppSettings()

  val settings: Flow<AppSettings> =
    context.minamoDataStore.data.catch { e ->
      if (e is IOException) emit(emptyPreferences()) else throw e
    }.map { prefs ->
      AppSettings(
        remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: defaults.remindersEnabled,
        hidePrices = prefs[Keys.HIDE_PRICES] ?: defaults.hidePrices,
        screenLockPrivacy = prefs[Keys.SCREEN_LOCK_PRIVACY] ?: defaults.screenLockPrivacy,
        judgeGuideSeen = prefs[Keys.JUDGE_GUIDE_SEEN] ?: defaults.judgeGuideSeen,
        helpSeen = prefs[Keys.HELP_SEEN] ?: defaults.helpSeen,
        lifestyle = LifestyleProfile(
          payday = prefs[Keys.PAYDAY] ?: defaults.lifestyle.payday,
          shops = prefs[Keys.SHOPS]?.toList()?.sorted() ?: defaults.lifestyle.shops,
          treatPrice = prefs[Keys.TREAT_PRICE] ?: defaults.lifestyle.treatPrice,
          habit = prefs[Keys.HABIT] ?: defaults.lifestyle.habit,
          reminderTime = prefs[Keys.REMINDER_TIME] ?: defaults.lifestyle.reminderTime,
          reminderPace = prefs[Keys.REMINDER_PACE] ?: defaults.lifestyle.reminderPace,
          favoriteGenres = prefs[Keys.FAVORITE_GENRES]?.toList()?.sorted() ?: defaults.lifestyle.favoriteGenres,
          shoppingStyle = prefs[Keys.SHOPPING_STYLE] ?: defaults.lifestyle.shoppingStyle,
          budgetTiming = prefs[Keys.BUDGET_TIMING] ?: defaults.lifestyle.budgetTiming,
          isCompleted = prefs[Keys.LIFESTYLE_COMPLETED] ?: defaults.lifestyle.isCompleted,
        ),
      )
    }

  suspend fun setRemindersEnabled(enabled: Boolean) {
    context.minamoDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
  }

  suspend fun setHidePrices(hide: Boolean) {
    context.minamoDataStore.edit { it[Keys.HIDE_PRICES] = hide }
  }

  suspend fun setScreenLockPrivacy(enabled: Boolean) {
    context.minamoDataStore.edit { it[Keys.SCREEN_LOCK_PRIVACY] = enabled }
  }

  suspend fun markJudgeGuideSeen() {
    context.minamoDataStore.edit { it[Keys.JUDGE_GUIDE_SEEN] = true }
  }

  suspend fun markHelpSeen() {
    context.minamoDataStore.edit { it[Keys.HELP_SEEN] = true }
  }

  suspend fun clearAll() {
    context.minamoDataStore.edit { it.clear() }
  }

  suspend fun saveLifestyle(profile: LifestyleProfile) {
    context.minamoDataStore.edit {
      it[Keys.PAYDAY] = profile.payday
      it[Keys.SHOPS] = profile.shops.toSet()
      it[Keys.TREAT_PRICE] = profile.treatPrice
      it[Keys.HABIT] = profile.habit
      it[Keys.REMINDER_TIME] = profile.reminderTime
      it[Keys.REMINDER_PACE] = profile.reminderPace
      it[Keys.FAVORITE_GENRES] = profile.favoriteGenres.toSet()
      it[Keys.SHOPPING_STYLE] = profile.shoppingStyle
      it[Keys.BUDGET_TIMING] = profile.budgetTiming
      it[Keys.LIFESTYLE_COMPLETED] = true
    }
  }
}
