package com.minamowish.backend

import android.content.BroadcastReceiver
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** BroadcastReceiver の非同期処理。失敗してもアプリ全体を落とさず、必ず finish() する。 */
internal fun BroadcastReceiver.runAsync(tag: String, block: suspend () -> Unit) {
  val pending = goAsync()
  CoroutineScope(Dispatchers.IO).launch {
    try {
      block()
    } catch (e: Exception) {
      // 商品名などの個人的な情報を残さないよう、例外の種類だけを記録する
      Log.w(tag, "background work failed: ${e.javaClass.simpleName}")
    } finally {
      pending?.finish()
    }
  }
}
