package com.minamowish.backend

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.minamowish.app.MinamoApp
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** 予約 → 通知 → 通知ボタン、の一連の流れ */
@RunWith(RobolectricTestRunner::class)
class ReminderFlowTest {
  private val app: MinamoApp = ApplicationProvider.getApplicationContext()
  private val repo get() = app.container.wishRepository
  private val scheduler get() = app.container.alarmScheduler
  private val alarms get() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
  private val notifications get() = shadowOf(app.getSystemService(NotificationManager::class.java))
  private val hour = 3_600_000L

  @Before fun grant() {
    shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
  }

  private fun waitUntil(what: String, condition: () -> Boolean) {
    val limit = System.nanoTime() + 5_000_000_000
    while (!condition()) {
      if (System.nanoTime() > limit) throw AssertionError("timeout: $what")
      Thread.sleep(20)
      shadowOf(android.os.Looper.getMainLooper()).idle()
    }
  }

  private fun send(action: String, id: String) {
    app.sendBroadcast(
      Intent(app, ReminderReceiver::class.java).setAction(action).putExtra(ReminderReceiver.EXTRA_WISH_ID, id),
    )
    shadowOf(android.os.Looper.getMainLooper()).idle()
  }

  @Test fun `cancel really removes the alarm`() {
    val wish = Wish(name = "a", remindAt = System.currentTimeMillis() + hour)
    scheduler.schedule(wish)
    assertEquals(1, alarms.size)
    scheduler.cancel(wish.id)
    assertEquals(0, alarms.size)
  }

  @Test fun `clearing the date removes the alarm`() {
    val wish = Wish(name = "a", remindAt = System.currentTimeMillis() + hour)
    scheduler.schedule(wish)
    scheduler.schedule(wish.copy(remindAt = null))
    assertEquals(0, alarms.size)
  }

  @Test fun `each wish has its own alarm even when hash codes collide`() {
    assertEquals("Aa".hashCode(), "BB".hashCode())
    val at = System.currentTimeMillis() + hour
    scheduler.schedule(Wish(id = "Aa", name = "a", remindAt = at))
    scheduler.schedule(Wish(id = "BB", name = "b", remindAt = at))
    assertEquals(2, alarms.size)
  }

  @Test fun `due wish notifies once and is recorded`() = runBlocking {
    val wish = Wish(name = "リップ", remindAt = System.currentTimeMillis() - 1000)
    repo.save(wish)
    send(ReminderReceiver.ACTION_SHOW_REMINDER, wish.id)
    waitUntil("notified") { runBlocking { repo.getById(wish.id)?.notifiedAt != null } }
    val shown = notifications.getNotification(wish.id, ReminderReceiver.NOTIFICATION_ID)
    assertNotNull(shown)
    // ロック画面用の表示に商品名を出さない
    val publicTitle = shown.publicVersion.extras.getCharSequence("android.title").toString()
    assertEquals("minamo", publicTitle)
  }

  @Test fun `buttons on a stale notification do not revive a finished wish`() = runBlocking {
    val wish = Wish(name = "a", status = WishStatus.BOUGHT)
    repo.save(wish)
    send(ReminderReceiver.ACTION_LATER, wish.id)
    Thread.sleep(500)
    assertEquals(WishStatus.BOUGHT, repo.getById(wish.id)?.status)
    assertNull(repo.getById(wish.id)?.remindAt)
  }

  @Test fun `later button postpones and reschedules`() = runBlocking {
    val wish = Wish(name = "a", remindAt = System.currentTimeMillis() - 1000)
    repo.save(wish)
    send(ReminderReceiver.ACTION_LATER, wish.id)
    waitUntil("hold") { runBlocking { repo.getById(wish.id)?.status == WishStatus.HOLD } }
    waitUntil("alarm") { alarms.size == 1 }
  }
}
