package com.minamowish.schema

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/** 欲しいものの状態 */
enum class WishStatus(val label: String) {
  WANTED("欲しい"),
  HOLD("保留"),
  BOUGHT("買った"),
  UNNEEDED("もういらない");

  val isActive: Boolean
    get() = this == WANTED || this == HOLD
}

/** リマインドの繰り返し設定 */
enum class RepeatCycle(val label: String) {
  NONE("繰り返さない"),
  DAILY("毎日"),
  WEEKLY("毎週"),
  MONTHLY("毎月"),
}

/** 期限の種類（OCRで検出したキーワード） */
enum class LimitedKind(val label: String) {
  LIMITED("期間限定"),
  COLLAB("コラボ"),
  SALE("セール"),
}

/**
 * ユーザーが手動編集した項目（v6設計：AI結果が後から届いても上書きしないための保護フラグ）
 */
object EditableField {
  const val NAME = "name"
  const val BRAND = "brand"
  const val CATEGORY = "category"
  const val PRICE = "price"
  const val SHOP = "shop"
  const val URL = "url"
  const val DESCRIPTION = "description"
  const val REMIND_AT = "remindAt"
}

/**
 * 欲しいもの 1件の共通スキーマ。frontend / backend / db はすべてこの定義を使い、DB の wishes テーブルもここから作られる。
 * 項目を変えたら `AppDatabase` の version を上げ、MIGRATIONS に追加する。
 * 将来の同期（F-34）を見据え、主キーは UUID、更新時刻と論理削除時刻を最初から保持する。
 */
@Entity(tableName = "wishes")
data class Wish(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val name: String,
  val brand: String? = null,
  val category: String = "その他",
  val price: Long? = null,
  val currency: String = "JPY",
  val shop: String? = null,
  val imagePath: String? = null,
  val description: String = "",
  val rawOcrText: String = "",
  val url: String? = null,
  val isIdentified: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val deletedAt: Long? = null,
  val remindAt: Long? = null,
  /** 最後にリマインド通知を出した時刻（二重通知と通知漏れを防ぐ） */
  val notifiedAt: Long? = null,
  val reminderReason: String? = null,
  val limitedUntil: Long? = null,
  val limitedKind: LimitedKind? = null,
  val repeat: RepeatCycle = RepeatCycle.NONE,
  val status: WishStatus = WishStatus.WANTED,
  @ColumnInfo(name = "editedFieldsCsv") val editedFields: Set<String> = emptySet(),
  val isDraft: Boolean = false,
) {
  val isActive: Boolean
    get() = deletedAt == null && !isDraft && status.isActive

  val isDue: Boolean
    get() = isActive && remindAt != null && remindAt <= System.currentTimeMillis()
}

private const val MAX_URL_LENGTH = 2_048

// \w は Android では日本語にも一致し、URL直後の文章まで取り込むため ASCII を明示する
private val HTTP_URL_REGEX = Regex("https?://[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)

/** 文章の中から最初の http / https URL を取り出す */
fun extractHttpUrl(text: String?): String? = sanitizeHttpUrl(text?.let { HTTP_URL_REGEX.find(it)?.value })

/** URLが http / https のみか安全にチェック */
fun sanitizeHttpUrl(raw: String?): String? {
  val trimmed = raw?.trim().orEmpty()
  if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null
  if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null
  return if (trimmed.startsWith("https://", ignoreCase = true) ||
    trimmed.startsWith("http://", ignoreCase = true)
  ) {
    trimmed
  } else {
    null
  }
}
