package com.minamowish.schema

import java.io.Serializable

/** 生活スタイル診断（5つの質問）の回答 */
data class LifestyleProfile(
  val payday: String = "25日",
  val favoriteGenres: List<String> = emptyList(),
  val shoppingStyle: String = "ネットで見ることが多い",
  val budgetTiming: String = "給料日のあと",
  val reminderTime: String = "夜（18〜22時）",
  val isCompleted: Boolean = false,
) : Serializable {
  /** 給料日の数値（月末は31とし、短い月はその月の末日に丸められる） */
  fun paydayNumber(): Int {
    if (payday.contains("月末")) return 31
    val digits = Regex("\\d{1,2}").find(payday)?.value?.toIntOrNull()
    return if (digits != null && digits in 1..31) digits else 25
  }

  /** 通知を届ける希望時刻（時） */
  fun preferredHour(): Int =
    when {
      reminderTime.startsWith("朝") -> 9
      reminderTime.startsWith("昼") -> 14
      else -> 20
    }
}

/** アプリ全体の設定値 */
data class AppSettings(
  val remindersEnabled: Boolean = true,
  val hidePrices: Boolean = false,
  val screenLockPrivacy: Boolean = false, // FLAG_SECURE（アプリ履歴のプレビュー隠し）
  val judgeGuideSeen: Boolean = false,
  val helpSeen: Boolean = false,
  val lifestyle: LifestyleProfile = LifestyleProfile(),
)
