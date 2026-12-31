package com.minamowish.backend

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.minamowish.app.MinamoApp
import kotlinx.coroutines.flow.first

/**
 * v6設計：以下の5つの OS イベントで Room からアラームを全件張り直す。
 * 電源オフ中などに過ぎてしまった未通知のリマインドも、ここで拾って知らせる。
 */
class RescheduleReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action !in SUPPORTED_ACTIONS) return
    val app = context.applicationContext as? MinamoApp ?: return
    runAsync("RescheduleReceiver") {
      val settings = app.container.settingsRepository.settings.first()
      val wishes = app.container.wishRepository.listScheduled()
      app.container.alarmScheduler.rescheduleAll(wishes, settings.remindersEnabled)
    }
  }

  private companion object {
    val SUPPORTED_ACTIONS = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
    )
  }
}
