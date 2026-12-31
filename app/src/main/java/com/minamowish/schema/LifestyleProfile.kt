package com.minamowish.schema

import java.io.Serializable

/** 生活スタイル診断（5つの質問）の回答 */
data class LifestyleProfile(
  val payday: String = "25日",
  val favoriteGenres: List<String> = emptyList(),
  val treatPrice: String = "5,000円〜",
  val habit: String = "勢いで買って後悔する",
  val reminderTime: String = "夜（18〜22時）",
  val reminderPace: String = "週に数回",
  // 旧版の項目（既存データの読み込みと後方互換のため保持）
  val shops: List<String> = emptyList(),
  val shoppingStyle: String = "ネットで見ることが多い",
  val budgetTiming: String = "給料日のあと",
  val isCompleted: Boolean = false,
) : Serializable {
  /** 給料日の数値（月末は31とし、短い月はその月の末日に丸められる） */
  fun paydayNumber(): Int {
    if (payday.contains("月末")) return 31
    val digits = Regex("\\d{1,2}").find(payday)?.value?.toIntOrNull()
    return if (digits != null && digits in 1..31) digits else 25
  }

  /** 給料日が決まっているか */
  fun hasFixedPayday(): Boolean = !payday.contains("決まっていない")

  /** 「ちょっとお高め」の金額（円）。未回答・不正値は 5,000円 */
  fun treatPriceYen(): Long {
    val digits = treatPrice.filter { it.isDigit() }.toLongOrNull()
    return if (digits != null && digits > 0L) digits else DEFAULT_TREAT_PRICE_YEN
  }

  /** 「お高め」の金額（円）。ご褒美ラインの2倍 */
  fun highPriceYen(): Long = treatPriceYen() * 2L

  /** 期間限定の事前リマインド日数（「買い逃す」なら14日、それ以外は7日） */
  fun deadlineAlertDays(): Int = if (habit.contains("買い逃")) 14 else 7

  /** 通知を届ける希望時刻（時） */
  fun preferredHour(): Int =
    when {
      reminderTime.startsWith("朝") -> 9
      reminderTime.startsWith("昼") -> 14
      else -> 20
    }

  companion object {
    const val DEFAULT_TREAT_PRICE_YEN = 5_000L
    const val SHOP_MOSTLY_ONLINE = "ほとんどネット"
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
