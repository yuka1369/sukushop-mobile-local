package com.minamowish.db

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * アプリ専用領域への画像保存・縮小・クリーンアップ（GC）を担当する。
 * v6設計：長辺1600pxのJPEGに縮小保存し、Auto Backup対象外の wish_images/ 配下に置く。
 */
class ImageStorage(private val context: Context) {
  private val dir: File
    get() = File(context.filesDir, "wish_images").apply { if (!exists()) mkdirs() }

  /** Uri の画像を長辺 1600px 以下に縮小してアプリ専用領域へ保存し、絶対パスを返す */
  suspend fun saveResizedFromUri(uri: Uri, wishId: String): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        val sampleSize = calculateSampleSize(maxSide, MAX_DIMENSION_PX)

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, options)
        } ?: return@runCatching null

        val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
        val outFile = File(dir, "$wishId.jpg")
        FileOutputStream(outFile).use { out ->
          scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        if (scaled !== decoded) decoded.recycle()
        scaled.recycle()
        outFile.absolutePath
      }.getOrNull()
    }

  /** 画像ファイルが存在すれば true */
  fun exists(path: String?): Boolean {
    if (path.isNullOrBlank()) return false
    return File(path).exists()
  }

  /** 単一ファイル削除 */
  suspend fun deleteFile(path: String?) =
    withContext(Dispatchers.IO) {
      if (!path.isNullOrBlank()) {
        val file = File(path)
        // 保存先フォルダの外は決して消さない
        if (file.canonicalFile.parentFile == dir.canonicalFile) runCatching { file.delete() }
      }
    }

  /** DBから参照されていない孤児ファイルを削除 */
  suspend fun deleteOrphans(referencedPaths: Set<String>): Int =
    withContext(Dispatchers.IO) {
      var removed = 0
      val files = dir.listFiles().orEmpty()
      for (file in files) {
        // 取り込み中（DB保存前）の画像を消さないよう、新しいファイルは対象外にする
        val isOld = file.lastModified() < System.currentTimeMillis() - ORPHAN_GRACE_MS
        if (isOld && file.absolutePath !in referencedPaths) {
          if (file.delete()) removed++
        }
      }
      removed
    }

  /** 全画像ファイルを削除（全データ削除時） */
  suspend fun deleteAll() =
    withContext(Dispatchers.IO) {
      dir.listFiles()?.forEach { runCatching { it.delete() } }
    }

  private fun calculateSampleSize(maxSide: Int, target: Int): Int {
    var sample = 1
    while (maxSide / (sample * 2) >= target) {
      sample *= 2
    }
    return sample
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val maxSide = max(bitmap.width, bitmap.height)
    if (maxSide <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / maxSide.toFloat()
    val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
    val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, width, height, true)
  }

  companion object {
    private const val MAX_DIMENSION_PX = 1600
    private const val JPEG_QUALITY = 85
    private const val ORPHAN_GRACE_MS = 60 * 60 * 1000L
  }
}
