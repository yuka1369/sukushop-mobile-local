package com.minamowish.backend

import com.minamowish.schema.LifestyleProfile
import com.minamowish.schema.RepeatCycle
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSchedulerLogicTest {
  private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long =
    Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, min) }.timeInMillis

  private val due = at(2026, 1, 31, 20)
  private fun wish(repeat: RepeatCycle = RepeatCycle.NONE, notifiedAt: Long? = null) =
    Wish(name = "リップ", remindAt = due, repeat = repeat, notifiedAt = notifiedAt)

  @Test fun `future reminder is scheduled as is`() =
    assertEquals(due, ReminderSchedulerLogic.nextAlarmAt(wish(), due - 1000))

  @Test fun `reminder missed while device was off fires now`() {
    val now = due + 3_600_000
    assertEquals(now, ReminderSchedulerLogic.nextAlarmAt(wish(), now))
    assertTrue(ReminderSchedulerLogic.isNotificationDue(wish(), now))
  }

  @Test fun `already notified one-shot never fires twice`() {
    val w = wish(notifiedAt = due + 10)
    assertNull(ReminderSchedulerLogic.nextAlarmAt(w, due + 20))
    assertFalse(ReminderSchedulerLogic.isNotificationDue(w, due + 20))
  }

  @Test fun `repeat continues without user action`() {
    val now = due + 60_000
    assertEquals(at(2026, 2, 1, 20), ReminderSchedulerLogic.nextAlarmAt(wish(RepeatCycle.DAILY, now), now))
    assertEquals(at(2026, 2, 7, 20), ReminderSchedulerLogic.nextAlarmAt(wish(RepeatCycle.WEEKLY, now), now))
    assertEquals(at(2026, 2, 28, 20), ReminderSchedulerLogic.nextAlarmAt(wish(RepeatCycle.MONTHLY, now), now))
  }

  @Test fun `monthly repeat keeps its day after a short month`() {
    val notified = at(2026, 2, 28, 20, 1)
    assertEquals(at(2026, 3, 31, 20), ReminderSchedulerLogic.nextAlarmAt(wish(RepeatCycle.MONTHLY, notified), notified))
  }

  @Test fun `finished or deleted wishes have no alarm`() {
    assertNull(ReminderSchedulerLogic.nextAlarmAt(wish().copy(status = WishStatus.BOUGHT), due - 1))
    assertNull(ReminderSchedulerLogic.nextAlarmAt(wish().copy(deletedAt = 1), due - 1))
    assertNull(ReminderSchedulerLogic.nextAlarmAt(wish().copy(remindAt = null), due - 1))
  }

  @Test fun `first choice never lands after the deadline`() {
    val now = at(2026, 5, 10, 12)
    for (limit in listOf(at(2026, 5, 10, 23, 59), at(2026, 5, 11, 9), at(2026, 5, 12, 23, 59), at(2026, 5, 30, 23, 59))) {
      val choice = ReminderSchedulerLogic.buildQuickChoices(LifestyleProfile(), limit, now).first()
      assertTrue(choice.label, choice.remindAtMillis in (now + 1)..limit)
    }
  }

  @Test fun `month end payday is the real last day`() {
    val p = LifestyleProfile(payday = "月末")
    fun payday(now: Long) = ReminderSchedulerLogic.buildQuickChoices(p, null, now)[1].remindAtMillis
    assertEquals(at(2026, 1, 31, 20), payday(at(2026, 1, 10, 9)))
    assertEquals(at(2026, 2, 28, 20), payday(at(2026, 2, 10, 9)))
  }

  @Test fun `lifestyle profile helpers and recommendation match mock rules`() {
    val buyer = LifestyleProfile(
      payday = "25日",
      shops = listOf("ドラッグストア"),
      treatPrice = "3,000円〜",
      habit = "期間限定を買い逃す",
      reminderPace = "毎日",
    )
    assertEquals(3_000L, buyer.treatPriceYen())
    assertEquals(6_000L, buyer.highPriceYen())
    assertEquals(14, buyer.deadlineAlertDays())

    val now = at(2026, 5, 10, 12)
    val limitedSoon = Wish(name = "限定リップ", category = "コスメ", limitedUntil = now + 10 * 86_400_000L)
    val limitedMsg = ReminderSchedulerLogic.recommendationReason(limitedSoon, buyer, now)
    assertTrue(limitedMsg, limitedMsg.contains("あと10日"))

    val expensiveAfterPayday = Wish(name = "ヘッドホン", category = "ガジェット", price = 10_000L)
    val paydayMsg = ReminderSchedulerLogic.recommendationReason(expensiveAfterPayday, buyer, at(2026, 5, 27, 12))
    assertTrue(paydayMsg, paydayMsg.contains("チャンス"))

    val normalCosme = Wish(id = "cosme-1", name = "チーク", category = "コスメ", price = 1_200L, createdAt = now)
    val shopOrHabit = ReminderSchedulerLogic.recommendationReason(normalCosme, buyer, now)
    assertTrue(shopOrHabit, shopOrHabit.contains("ドラッグストア") || shopOrHabit.contains("売り切れないように"))

    val onlineOnly = buyer.copy(shops = listOf(LifestyleProfile.SHOP_MOSTLY_ONLINE), habit = "迷いすぎて買えない")
    val onlineMsg = ReminderSchedulerLogic.recommendationReason(normalCosme, onlineOnly, now)
    assertTrue(onlineMsg, onlineMsg.contains("ネット") || onlineMsg.contains("今日決めちゃおう"))

    val genreUser = LifestyleProfile(
      payday = "25日",
      favoriteGenres = listOf("暮らし", "本", "推し活", "音楽", "文具・ガジェット"),
      habit = "迷いすぎて買えない",
    )
    val oshiItem = Wish(id = "oshi-1", name = "アクスタ", category = "推し活", price = 1_500L, createdAt = now)
    val oshiMsg = ReminderSchedulerLogic.recommendationReason(oshiItem, genreUser, now)
    assertTrue(oshiMsg, oshiMsg.contains("よく見る「推し活」") || oshiMsg.contains("今日決めちゃおう"))
  }
}
