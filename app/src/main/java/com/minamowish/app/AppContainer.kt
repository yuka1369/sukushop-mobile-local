package com.minamowish.app

import android.content.Context
import androidx.room.Room
import com.minamowish.backend.OnDeviceOcrAnalyzer
import com.minamowish.backend.ReminderAlarmScheduler
import com.minamowish.db.AppDatabase
import com.minamowish.db.ImageStorage
import com.minamowish.db.SettingsDataStore
import com.minamowish.db.SettingsRepository
import com.minamowish.db.WishRepository

/**
 * 手動 DI コンテナ（シンプルで読みやすい 1モジュール構成）。
 * DB・DataStore・画像保存・OCR・アラームをここ1か所で組み立てる。
 */
class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  private val database: AppDatabase by lazy {
    Room.databaseBuilder(appContext, AppDatabase::class.java, "minamo.db")
      .addMigrations(*AppDatabase.MIGRATIONS)
      .build()
  }

  val imageStorage: ImageStorage by lazy { ImageStorage(appContext) }

  val ocrAnalyzer: OnDeviceOcrAnalyzer by lazy { OnDeviceOcrAnalyzer(appContext) }

  val alarmScheduler: ReminderAlarmScheduler by lazy { ReminderAlarmScheduler(appContext) }

  val wishRepository: WishRepository by lazy {
    WishRepository(database.wishDao(), imageStorage)
  }

  val settingsRepository: SettingsRepository by lazy {
    SettingsRepository(SettingsDataStore(appContext))
  }
}
