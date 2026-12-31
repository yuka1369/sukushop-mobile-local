package com.minamowish.backend

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import java.util.UUID

/** MainActivity が外部から受け取る依頼。検証を通ったものだけがこの型になる。 */
sealed interface IncomingRequest {
  data class OpenWish(val wishId: String) : IncomingRequest
  data class ImportImages(val uris: List<Uri>, val sharedText: String?) : IncomingRequest
}

/**
 * MainActivity は exported なので、どのアプリからでも任意の Intent が届く。
 * 壊れた extras・不正な ID・自アプリ内部を指す URI はここで捨てる。
 */
fun parseIncomingRequest(intent: Intent?, ownPackage: String): IncomingRequest? {
  if (intent == null) return null
  // 「最近のアプリ」からの再開では、処理済みの共有 Intent が再び届く
  if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null

  return runCatching {
    val openWishId = intent.getStringExtra(ReminderReceiver.EXTRA_OPEN_WISH_ID)
    if (openWishId != null) {
      return@runCatching if (isUuid(openWishId)) IncomingRequest.OpenWish(openWishId) else null
    }

    val uris = when (intent.action) {
      Intent.ACTION_SEND ->
        listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
      Intent.ACTION_SEND_MULTIPLE ->
        IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
      else -> emptyList()
    }.filter { isExternalContentUri(it, ownPackage) }

    if (uris.isEmpty()) {
      null
    } else {
      val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.take(MAX_SHARED_TEXT_LENGTH)
      IncomingRequest.ImportImages(uris, text)
    }
  }.getOrNull()
}

private const val MAX_SHARED_TEXT_LENGTH = 4_000

private fun isUuid(value: String): Boolean =
  runCatching { UUID.fromString(value).toString().equals(value, ignoreCase = true) }.getOrDefault(false)

/** file:// などで自アプリの非公開領域を読ませる攻撃を防ぐ */
private fun isExternalContentUri(uri: Uri, ownPackage: String): Boolean =
  uri.scheme == "content" && !uri.authority.isNullOrBlank() &&
    uri.authority?.substringAfter('@')?.startsWith(ownPackage) == false
