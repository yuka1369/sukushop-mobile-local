package com.minamowish.backend

import android.content.Context
import android.net.Uri
import com.minamowish.schema.LifestyleProfile
import com.minamowish.schema.LimitedKind
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus
import com.minamowish.schema.extractHttpUrl
import com.minamowish.schema.sanitizeHttpUrl
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import java.io.File
import java.util.Calendar
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * 端末内完結の日本語 OCR 解析（ML Kit Text Recognition）。
 * v6設計：通信不要・コスト0円・画像は端末外へ出さない。
 */
class OnDeviceOcrAnalyzer(private val context: Context) {
  private val recognizer by lazy {
    TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
  }

  /** 保存済みの画像ファイルから OCR テキストを読み取り、Wish 下書きを作る */
  suspend fun analyzeToDraft(
    wishId: String = UUID.randomUUID().toString(),
    imagePath: String?,
    sharedUrl: String?,
    lifestyle: LifestyleProfile,
  ): Wish = withContext(Dispatchers.Default) {
    val ocrText = if (!imagePath.isNullOrBlank() && File(imagePath).exists()) {
      recognizeText(Uri.fromFile(File(imagePath)))
    } else {
      ""
    }
    parseOcrTextToWish(
      wishId = wishId,
      ocrText = ocrText,
      imagePath = imagePath,
      sharedUrl = sharedUrl,
      lifestyle = lifestyle,
    )
  }

  /** OCR生テキスト（または手動テキスト）から商品情報候補を抽出する */
  fun parseOcrTextToWish(
    wishId: String = UUID.randomUUID().toString(),
    ocrText: String,
    imagePath: String?,
    sharedUrl: String?,
    lifestyle: LifestyleProfile,
  ): Wish {
    val lines = ocrText.lines().map { it.trim() }.filter { it.length >= 2 }
    val price = extractPrice(ocrText)
    val url = sanitizeHttpUrl(sharedUrl) ?: extractHttpUrl(ocrText)
    val limitedKind = detectLimitedKind(ocrText)
    val limitedUntil = extractLimitedDate(ocrText)
    val category = GenreClassifier.classify(ocrText)
    val name = extractProductName(lines, category)
    val shop = extractShopHint(ocrText, url)
    val quickChoice = ReminderSchedulerLogic.buildQuickChoices(lifestyle, limitedUntil).first()

    return Wish(
      id = wishId,
      name = name,
      brand = null,
      category = category,
      price = price,
      currency = "JPY",
      shop = shop,
      imagePath = imagePath,
      description = "",
      rawOcrText = ocrText.take(1200),
      url = url,
      isIdentified = ocrText.isNotBlank() && price != null,
      remindAt = quickChoice.remindAtMillis,
      reminderReason = quickChoice.reason,
      limitedUntil = limitedUntil,
      limitedKind = limitedKind,
      status = WishStatus.WANTED,
      isDraft = true,
    )
  }

  private suspend fun recognizeText(uri: Uri): String =
    withContext(Dispatchers.IO) {
      val inputImage = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
        ?: return@withContext ""
      suspendCancellableCoroutine { cont ->
        recognizer.process(inputImage)
          .addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result.text.orEmpty())
          }
          .addOnFailureListener {
            if (cont.isActive) cont.resume("")
          }
      }
    }

  private fun extractPrice(text: String): Long? {
    val patterns = listOf(
      Regex("[¥￥]\\s?([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{2,7})"),
      Regex("([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{2,7})\\s?円"),
    )
    for (pattern in patterns) {
      val match = pattern.find(text)
      if (match != null) {
        val value = match.groupValues[1].replace(",", "").toLongOrNull()
        if (value != null && value in 10..9_999_999) return value
      }
    }
    return null
  }

  private fun detectLimitedKind(text: String): LimitedKind? =
    when {
      text.contains("コラボ") || text.contains("受注") -> LimitedKind.COLLAB
      text.contains("SALE", ignoreCase = true) || text.contains("セール") || text.contains("OFF", ignoreCase = true) -> LimitedKind.SALE
      text.contains("期間限定") || text.contains("限定") || text.contains("まで") -> LimitedKind.LIMITED
      else -> null
    }

  private fun extractLimitedDate(text: String): Long? {
    val match = Regex("([0-9]{1,2})\\s?[/月]\\s?([0-9]{1,2})\\s?日?\\s?(?:まで|終了|締切)").find(text)
      ?: return null
    val month = match.groupValues[1].toIntOrNull() ?: return null
    val day = match.groupValues[2].toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31) return null

    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (target.timeInMillis < now.timeInMillis - 86_400_000L * 30) {
      target.add(Calendar.YEAR, 1)
    }
    // 2/30 のような存在しない日付は、OCRの読み違いとして無視する
    if (target.get(Calendar.DAY_OF_MONTH) != day) return null
    return target.timeInMillis
  }

  private fun extractProductName(lines: List<String>, category: String): String {
    val candidate = lines.firstOrNull { line ->
      line.length in 3..42 &&
        !line.matches(Regex("^[0-9:/.,¥￥円\\s%+-]+$")) &&
        !line.contains("http://") &&
        !line.contains("https://") &&
        !line.contains("カート") &&
        !line.contains("お気に入り")
    }
    return candidate?.take(40) ?: if (category != "その他") "${category}のスクショ" else "気になるアイテム"
  }

  private fun extractShopHint(text: String, url: String?): String? {
    val lower = (text + " " + (url ?: "")).lowercase()
    return when {
      lower.contains("amazon") -> "Amazon"
      lower.contains("rakuten") || lower.contains("楽天") -> "楽天市場"
      lower.contains("zozo") -> "ZOZOTOWN"
      lower.contains("uniqlo") || lower.contains("ユニクロ") -> "UNIQLO"
      lower.contains("muji") || lower.contains("無印") -> "無印良品"
      lower.contains("qoo10") -> "Qoo10"
      lower.contains("mercari") || lower.contains("メルカリ") -> "メルカリ"
      else -> null
    }
  }
}
