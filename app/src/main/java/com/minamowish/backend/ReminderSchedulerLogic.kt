package com.minamowish.backend

import com.minamowish.schema.LifestyleProfile
import com.minamowish.schema.LimitedKind
import com.minamowish.schema.RepeatCycle
import com.minamowish.schema.Wish
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

/** 「いつ思い出す？」3択候補 */
data class ReminderChoice(
  val id: String,
  val label: String,
  val subLabel: String,
  val remindAtMillis: Long,
  val reason: String,
)

/**
 * リマインド候補日（期限3日前・給料日・週末）と、ホームの吹き出しおすすめ理由を計算する。
 */
object ReminderSchedulerLogic {
  private const val DAY_MS = 86_400_000L
  private const val HOUR_MS = 3_600_000L

  fun buildQuickChoices(
    lifestyle: LifestyleProfile,
    limitedUntil: Long? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ReminderChoice> {
    val hour = lifestyle.preferredHour()
    val choices = mutableListOf<ReminderChoice>()

    // 1. 期限があるなら3日前（過ぎていれば翌日）
    val hasUpcomingLimit = limitedUntil != null && limitedUntil > nowMillis
    val threeDaysBefore = limitedUntil?.let { atHour(it - 3 * DAY_MS, hour) }
    val tomorrow = nextDayAt(nowMillis, 1, hour)
    val (firstMillis, firstLabel) = when {
      limitedUntil == null || !hasUpcomingLimit -> nextDayAt(nowMillis, 3, hour) to "3日後に見直す"
      threeDaysBefore != null && threeDaysBefore > nowMillis -> threeDaysBefore to "期限の3日前"
      tomorrow < limitedUntil -> tomorrow to "明日（期限前）"
      // 期限が今日・明日に迫っている：期限を過ぎてから知らせない
      else -> minOf(nowMillis + HOUR_MS, limitedUntil) to "1時間後（期限間近）"
    }
    choices += ReminderChoice(
      id = "soon",
      label = firstLabel,
      subLabel = formatShortDate(firstMillis),
      remindAtMillis = firstMillis,
      reason = if (hasUpcomingLimit) "終わる前に、もう一度チェックできます。" else "少し時間をおいて、まだ欲しいか確かめます。",
    )

    // 2. 次の給料日（+1日か当日）
    val paydayMillis = nextDayOfMonth(lifestyle.paydayNumber(), hour, nowMillis)
    choices += ReminderChoice(
      id = "payday",
      label = "給料日（${lifestyle.payday}）",
      subLabel = formatShortDate(paydayMillis),
      remindAtMillis = paydayMillis,
      reason = "お給料日（${lifestyle.payday}）に合わせて落ち着いて考えられます。",
    )

    // 3. 今度の週末（土曜日）
    val weekendMillis = nextSaturday(hour, nowMillis)
    choices += ReminderChoice(
      id = "weekend",
      label = "今度の週末",
      subLabel = formatShortDate(weekendMillis),
      remindAtMillis = weekendMillis,
      reason = "時間に余裕のある週末にゆっくり見直せます。",
    )

    return choices
  }

  /** スヌーズ・繰り返しの次回リマインド時刻 */
  fun nextRemindAfterDecision(
    choice: RepeatCycle,
    isHold: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
    hour: Int = 20,
  ): Long {
    if (isHold) return nextDayAt(nowMillis, 1, hour)
    return when (choice) {
      RepeatCycle.DAILY -> nextDayAt(nowMillis, 1, hour)
      RepeatCycle.WEEKLY -> nextDayAt(nowMillis, 7, hour)
      RepeatCycle.MONTHLY -> addMonths(nowMillis, 1, hour)
      RepeatCycle.NONE -> nextDayAt(nowMillis, 3, hour)
    }
  }

  /**
   * 次にアラームを鳴らす時刻。鳴らす必要がなければ null。
   * 予定を過ぎていて未通知なら「今すぐ」、通知済みで繰り返し設定があれば次の回を返す。
   */
  fun nextAlarmAt(wish: Wish, nowMillis: Long): Long? {
    val remindAt = wish.remindAt ?: return null
    if (!wish.isActive) return null
    if (remindAt > nowMillis) return remindAt
    val expected = nextExpectedNotification(wish, remindAt) ?: return null
    return if (expected > nowMillis) expected else nowMillis
  }

  /** いま通知してよいか（古いアラームや二重通知を弾く） */
  fun isNotificationDue(wish: Wish, nowMillis: Long): Boolean {
    val remindAt = wish.remindAt ?: return false
    if (!wish.isActive) return false
    val expected = nextExpectedNotification(wish, remindAt) ?: return false
    return expected <= nowMillis
  }

  private fun nextExpectedNotification(wish: Wish, remindAt: Long): Long? {
    val notifiedAt = wish.notifiedAt
    if (notifiedAt == null || notifiedAt < remindAt) return remindAt
    return nextOccurrence(remindAt, wish.repeat, notifiedAt)
  }

  /** 起点 [baseMillis] から繰り返したとき、[afterMillis] より後の最初の時刻 */
  private fun nextOccurrence(baseMillis: Long, repeat: RepeatCycle, afterMillis: Long): Long? {
    val (field, amount, approxMs) = when (repeat) {
      RepeatCycle.NONE -> return null
      RepeatCycle.DAILY -> Triple(Calendar.DAY_OF_YEAR, 1, DAY_MS)
      RepeatCycle.WEEKLY -> Triple(Calendar.DAY_OF_YEAR, 7, 7 * DAY_MS)
      RepeatCycle.MONTHLY -> Triple(Calendar.MONTH, 1, 31 * DAY_MS)
    }
    // 夏時間などのずれを見込み、少し手前から数える
    var step = ((afterMillis - baseMillis) / approxMs - 1).coerceAtLeast(1).toInt()
    while (true) {
      val candidate = Calendar.getInstance().apply {
        timeInMillis = baseMillis
        add(field, amount * step)
      }.timeInMillis
      if (candidate > afterMillis) return candidate
      step++
    }
  }

  /** ホームの吹き出しや通知に出すおすすめ理由 */
  fun recommendationReason(
    wish: Wish,
    lifestyle: LifestyleProfile,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    // 1. 期間限定が近い（「買い逃す」なら14日前から、それ以外は7日前から）
    wish.limitedUntil?.let { until ->
      val daysLeft = ceil((until - nowMillis).toDouble() / DAY_MS).toInt()
      if (daysLeft in 0..lifestyle.deadlineAlertDays()) {
        val whenText = if (daysLeft <= 0) "今日まで！" else "あと${daysLeft}日"
        return when (wish.limitedKind) {
          LimitedKind.COLLAB -> if (daysLeft <= 0) {
            "コラボグッズの販売期間、今日で終わりだよ！"
          } else {
            "コラボグッズの販売期間、終わり近づいているよ（$whenText）"
          }
          LimitedKind.SALE -> if (daysLeft <= 0) {
            "セールは今日まで！"
          } else {
            "セール終了まで $whenText。いつもよりお得なうちに。"
          }
          else -> if (daysLeft <= 0) {
            "期間限定の販売が今日で終わります！"
          } else {
            "期間限定の販売終了まで、$whenText です。"
          }
        }
      }
    }

    // 2. お高め / ちょっとお高め × 給料日（決まっていない場合はスキップ）
    val price = wish.price ?: 0L
    val treatPrice = lifestyle.treatPriceYen()
    val highPrice = lifestyle.highPriceYen()
    if (lifestyle.hasFixedPayday()) {
      val paydayNum = lifestyle.paydayNumber()
      val hour = lifestyle.preferredHour()
      val nextPayday = nextDayOfMonth(paydayNum, hour, nowMillis)
      val prevPayday = previousDayOfMonth(paydayNum, hour, nowMillis)
      val daysSince = ((nowMillis - prevPayday) / DAY_MS).toInt().coerceAtLeast(0)
      val daysUntil = ((nextPayday - nowMillis) / DAY_MS).toInt().coerceAtLeast(0)

      if (price >= highPrice) {
        return when {
          daysSince <= 7 -> "お高めなので、お給料が入った今がチャンス！"
          daysUntil <= 10 -> "お高めなので、お給料日まであと${daysUntil}日。入ったら今度こそ！"
          else -> "お高めなので、次のお給料日（${lifestyle.payday}）のあとに考えるのがおすすめ。"
        }
      }
      if (price >= treatPrice && daysUntil <= 14) {
        return "お給料日前！ちょっとお高めのこれ、ご褒美にどう？"
      }
    }

    // 3. よく見るジャンル・お買いもののクセ・経過日数から候補を集めて決定的に選ぶ
    val candidates = mutableListOf<String>()

    val genreGroup = genreGroupFor(wish.category)
    if (wish.category in lifestyle.favoriteGenres || genreGroup in lifestyle.favoriteGenres) {
      candidates += "よく見る「${wish.category}」のアイテム。今日の気分に合うかも。"
    }

    val matchedShop = categoryShops(wish.category).firstOrNull { it in lifestyle.shops }
    when {
      matchedShop != null -> candidates += "${matchedShop}の前を通りました。"
      LifestyleProfile.SHOP_MOSTLY_ONLINE in lifestyle.shops ->
        candidates += "ネットで似たものを見かけたら、これを思い出してね。"
      lifestyle.shops.isEmpty() && wish.category !in lifestyle.favoriteGenres && genreGroup !in lifestyle.favoriteGenres ->
        candidates += "${defaultShopFor(wish.category)}の前を通りました。"
    }

    val habit = lifestyle.habit
    when {
      habit.contains("勢い") -> candidates += "勢いで買う前に、ひと呼吸。使っている場面、思い浮かぶ？"
      habit.contains("迷いすぎ") -> candidates += "ずっと迷っているなら、今日決めちゃおう。欲しい？もういらない？"
      habit.contains("忘れて") -> candidates += "似たもの、もう持ってない？買う前に「買った」リストを見てみてね。"
      habit.contains("買い逃") -> candidates += "迷っているうちに売り切れないように、今日もう一度チェック！"
    }

    val daysPassed = ((nowMillis - wish.createdAt) / DAY_MS).toInt()
    if (daysPassed >= 1) {
      candidates += "保存してから${daysPassed}日。まだ欲しい気持ち、続いてる？"
    }

    if (candidates.isEmpty()) {
      return wish.reminderReason ?: "そろそろもう一度、見てみない？"
    }
    val pick = wish.id.fold(0) { acc, ch -> acc + ch.code } % candidates.size
    return candidates[pick]
  }

  private fun genreGroupFor(category: String): String =
    when (category) {
      "家具・インテリア", "日用品" -> "暮らし"
      "ガジェット" -> "文具・ガジェット"
      "本・文具" -> "本"
      else -> category
    }

  private fun categoryShops(category: String): List<String> =
    when (category) {
      "コスメ", "日用品" -> listOf("ドラッグストア", "100円ショップ", "コンビニ")
      "ファッション" -> listOf("ファッションビル")
      "暮らし", "家具・インテリア" -> listOf("雑貨屋さん", "100円ショップ")
      "ガジェット" -> listOf("家電量販店")
      "文具・ガジェット" -> listOf("家電量販店", "雑貨屋さん", "100円ショップ")
      "本", "本・文具" -> listOf("本屋さん", "100円ショップ")
      "推し活" -> listOf("雑貨屋さん", "ファッションビル")
      "音楽" -> listOf("本屋さん", "家電量販店")
      else -> listOf("雑貨屋さん", "100円ショップ", "コンビニ")
    }

  private fun defaultShopFor(category: String): String =
    when (category) {
      "コスメ", "日用品" -> "ドラッグストア"
      "ファッション" -> "よく行くセレクトショップ"
      "家具・インテリア" -> "インテリアショップ"
      "暮らし" -> "雑貨屋さん"
      "ガジェット", "文具・ガジェット" -> "家電量販店"
      "本", "本・文具" -> "本屋さん"
      "推し活" -> "アニメ・グッズショップ"
      "音楽" -> "CDショップ"
      else -> "文房具屋さん"
    }

  fun formatShortDate(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val min = cal.get(Calendar.MINUTE)
    return String.format(Locale.JAPAN, "%d/%d %02d:%02d", month, day, hour, min)
  }

  private fun atHour(baseMillis: Long, hour: Int): Long =
    Calendar.getInstance().apply {
      timeInMillis = baseMillis
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  private fun nextDayAt(nowMillis: Long, daysToAdd: Int, hour: Int): Long =
    Calendar.getInstance().apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, daysToAdd)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  private fun addMonths(nowMillis: Long, months: Int, hour: Int): Long =
    Calendar.getInstance().apply {
      timeInMillis = nowMillis
      add(Calendar.MONTH, months)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  private fun nextDayOfMonth(day: Int, hour: Int, nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val maxThisMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val candidate = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxThisMonth))
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (candidate.timeInMillis <= nowMillis) {
      candidate.set(Calendar.DAY_OF_MONTH, 1)
      candidate.add(Calendar.MONTH, 1)
      val maxNext = candidate.getActualMaximum(Calendar.DAY_OF_MONTH)
      candidate.set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxNext))
    }
    return candidate.timeInMillis
  }

  private fun previousDayOfMonth(day: Int, hour: Int, nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val maxThisMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val candidate = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxThisMonth))
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (candidate.timeInMillis > nowMillis) {
      candidate.set(Calendar.DAY_OF_MONTH, 1)
      candidate.add(Calendar.MONTH, -1)
      val maxPrev = candidate.getActualMaximum(Calendar.DAY_OF_MONTH)
      candidate.set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxPrev))
    }
    return candidate.timeInMillis
  }

  private fun nextSaturday(hour: Int, nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    var diff = Calendar.SATURDAY - cal.get(Calendar.DAY_OF_WEEK)
    if (diff <= 0 || cal.timeInMillis + diff * DAY_MS <= nowMillis) {
      diff += 7
    }
    cal.add(Calendar.DAY_OF_YEAR, diff)
    return cal.timeInMillis
  }
}
