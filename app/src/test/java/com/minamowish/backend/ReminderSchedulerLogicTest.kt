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
}
