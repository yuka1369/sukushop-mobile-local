package com.minamowish.backend

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.minamowish.schema.Wish

/**
 * AlarmManager によるリマインド予約・解除。
 * v6設計：Android 12+ で正確なアラームが未許可なら setWindow で安全に代替する。
 */
class ReminderAlarmScheduler(private val context: Context) {
  private val alarmManager: AlarmManager?
    get() = context.getSystemService(AlarmManager::class.java)

  fun canScheduleExact(): Boolean {
    val manager = alarmManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      manager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  /** 次に鳴らすべき時刻で予約する。鳴らす必要がなければ、残っている予約を消す。 */
  fun schedule(wish: Wish) {
    val triggerAt = ReminderSchedulerLogic.nextAlarmAt(wish, System.currentTimeMillis())
    if (triggerAt == null) {
      cancel(wish.id)
      return
    }

    val manager = alarmManager ?: return
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      0,
      reminderIntent(wish.id),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    try {
      if (canScheduleExact()) {
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      } else {
        manager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, WINDOW_LENGTH_MS, pendingIntent)
      }
    } catch (_: SecurityException) {
      manager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, WINDOW_LENGTH_MS, pendingIntent)
    }
  }

  fun cancel(wishId: String) {
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      0,
      reminderIntent(wishId),
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    ) ?: return
    alarmManager?.cancel(pendingIntent)
    pendingIntent.cancel()
  }

  /** 表示中の通知を消す（アプリ内で判断・削除したとき） */
  fun dismissNotification(wishId: String) {
    NotificationManagerCompat.from(context).cancel(wishId, ReminderReceiver.NOTIFICATION_ID)
  }

  fun dismissAllNotifications() {
    NotificationManagerCompat.from(context).cancelAll()
  }

  fun rescheduleAll(wishes: List<Wish>, enabled: Boolean) {
    for (wish in wishes) {
      if (enabled) schedule(wish) else cancel(wish.id)
    }
  }

  /**
   * 予約と解除で必ず同じ Intent を使う。
   * PendingIntent の同一性は action と data で決まり extras は見られないため、
   * ID は data に入れて商品ごとに区別する（hashCode の衝突も起きない）。
   */
  private fun reminderIntent(wishId: String): Intent =
    Intent(context, ReminderReceiver::class.java).apply {
      action = ReminderReceiver.ACTION_SHOW_REMINDER
      data = wishUri(wishId)
      putExtra(ReminderReceiver.EXTRA_WISH_ID, wishId)
    }

  companion object {
    private const val WINDOW_LENGTH_MS = 10 * 60 * 1000L // 10分幅の代替ウィンドウ

    fun wishUri(wishId: String): Uri = Uri.fromParts("minamo-wish", wishId, null)
  }
}
