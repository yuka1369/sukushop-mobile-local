package com.minamowish.backend

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.minamowish.app.MainActivity
import com.minamowish.app.MinamoApp
import com.minamowish.R
import com.minamowish.schema.WishStatus
import kotlinx.coroutines.flow.first

/**
 * リマインド通知の表示と、通知ボタン（買った！／あとで／いらない）の処理を担当する。
 * v6設計：ロック画面プライバシー保護（VISIBILITY_PRIVATE）を有効にする。
 */
class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext as? MinamoApp ?: return
    val wishId = intent.getStringExtra(EXTRA_WISH_ID) ?: return

    when (val action = intent.action) {
      ACTION_SHOW_REMINDER -> runAsync(TAG) { showReminder(app, wishId) }
      ACTION_BOUGHT, ACTION_LATER, ACTION_UNNEEDED -> runAsync(TAG) { applyDecision(app, wishId, action) }
    }
  }

  private suspend fun showReminder(app: MinamoApp, wishId: String) {
    val container = app.container
    val settings = container.settingsRepository.settings.first()
    if (!settings.remindersEnabled) return
    val wish = container.wishRepository.getById(wishId) ?: return
    val now = System.currentTimeMillis()

    // 予約後に日時が変わった・すでに通知した、などの古いアラームでは鳴らさない
    if (ReminderSchedulerLogic.isNotificationDue(wish, now)) {
      val reason = ReminderSchedulerLogic.recommendationReason(wish, settings.lifestyle)
      if (showNotification(app, wish.id, wish.name, reason)) {
        container.wishRepository.markNotified(wish.id, now)
      } else {
        return // 通知が許可されていない。許可されたときに再予約される
      }
    }
    container.wishRepository.getById(wishId)?.let(container.alarmScheduler::schedule)
  }

  private suspend fun applyDecision(app: MinamoApp, wishId: String, action: String) {
    val container = app.container
    val wish = container.wishRepository.getById(wishId)
    // アプリ内で整理・削除済みの商品を、残っていた通知のボタンで復活させない
    if (wish != null && wish.isActive) {
      val settings = container.settingsRepository.settings.first()
      val updated = when (action) {
        ACTION_BOUGHT -> wish.copy(status = WishStatus.BOUGHT, remindAt = null)
        ACTION_UNNEEDED -> wish.copy(status = WishStatus.UNNEEDED, remindAt = null)
        else -> wish.copy(
          status = WishStatus.HOLD,
          remindAt = ReminderSchedulerLogic.nextRemindAfterDecision(
            choice = wish.repeat,
            isHold = true,
            hour = settings.lifestyle.preferredHour(),
          ),
        )
      }
      container.wishRepository.save(updated)
      if (settings.remindersEnabled) {
        container.alarmScheduler.schedule(updated)
      } else {
        container.alarmScheduler.cancel(updated.id)
      }
    }
    container.alarmScheduler.dismissNotification(wishId)
  }

  /** @return 実際に表示できたら true */
  private fun showNotification(context: Context, wishId: String, wishName: String, reason: String): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }

    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

    ensureChannel(context)

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      data = ReminderAlarmScheduler.wishUri(wishId)
      putExtra(EXTRA_OPEN_WISH_ID, wishId)
    }
    val contentPending = PendingIntent.getActivity(
      context,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(context.getString(R.string.notification_private_title))
      .setContentText(context.getString(R.string.notification_private_text))
      .build()

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle("「$wishName」を見直してみる？")
      .setContentText(reason)
      .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
      .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
      .setPublicVersion(publicVersion)
      .setContentIntent(contentPending)
      .setAutoCancel(true)
      .addAction(0, context.getString(R.string.action_bought), actionIntent(context, ACTION_BOUGHT, wishId))
      .addAction(0, context.getString(R.string.action_later), actionIntent(context, ACTION_LATER, wishId))
      .addAction(0, context.getString(R.string.action_unneeded), actionIntent(context, ACTION_UNNEEDED, wishId))
      .build()

    NotificationManagerCompat.from(context).notify(wishId, NOTIFICATION_ID, notification)
    return true
  }

  private fun actionIntent(context: Context, action: String, wishId: String): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      this.action = action
      data = ReminderAlarmScheduler.wishUri(wishId)
      putExtra(EXTRA_WISH_ID, wishId)
    }
    return PendingIntent.getBroadcast(
      context,
      0,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  companion object {
    private const val TAG = "ReminderReceiver"
    const val NOTIFICATION_ID = 1
    const val CHANNEL_ID = "minamo_reminders"
    const val ACTION_SHOW_REMINDER = "com.minamowish.action.SHOW_REMINDER"
    const val ACTION_BOUGHT = "com.minamowish.action.BOUGHT"
    const val ACTION_LATER = "com.minamowish.action.LATER"
    const val ACTION_UNNEEDED = "com.minamowish.action.UNNEEDED"
    const val EXTRA_WISH_ID = "wish_id"
    const val EXTRA_OPEN_WISH_ID = "open_wish_id"

    fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
          CHANNEL_ID,
          context.getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = context.getString(R.string.notification_channel_description)
          lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
      }
    }
  }
}
