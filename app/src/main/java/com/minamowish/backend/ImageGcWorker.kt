package com.minamowish.backend

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.minamowish.app.MinamoApp
import java.util.concurrent.TimeUnit

/**
 * v6設計：定期的な画像クリーンアップ（GC）。
 * 削除済み・30日以上前に完了した項目や孤児画像ファイルを掃除して容量肥大化を防ぐ。
 */
class ImageGcWorker(
  context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val app = applicationContext as? MinamoApp ?: return Result.failure()
    return runCatching {
      app.container.wishRepository.runImageGc()
      app.container.wishRepository.purgeDeleted()
      Result.success()
    }.getOrElse { Result.retry() }
  }

  companion object {
    private const val WORK_NAME = "minamo_image_gc"

    fun schedulePeriodic(context: Context) {
      val request = PeriodicWorkRequestBuilder<ImageGcWorker>(7, TimeUnit.DAYS).build()
      // UPDATE：クラスの場所が変わっても、登録済みの予約を新しいクラスに更新する（周期は保たれる）
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }
  }
}
