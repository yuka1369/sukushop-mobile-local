package com.minamowish.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.minamowish.schema.Wish
import kotlinx.coroutines.flow.Flow

@Dao
interface WishDao {
  /** 登録済み（論理削除・下書き除く）を新しい順で監視 */
  @Query("SELECT * FROM wishes WHERE deletedAt IS NULL AND isDraft = 0 ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<Wish>>

  /** 下書き一覧（取り込み後の確認待ち） */
  @Query("SELECT * FROM wishes WHERE deletedAt IS NULL AND isDraft = 1 ORDER BY createdAt DESC")
  fun observeDrafts(): Flow<List<Wish>>

  @Query("SELECT * FROM wishes WHERE id = :id LIMIT 1")
  suspend fun findById(id: String): Wish?

  @Query("SELECT * FROM wishes WHERE deletedAt IS NULL AND isDraft = 0 ORDER BY createdAt DESC")
  suspend fun listAllActiveSnapshot(): List<Wish>

  /** アラーム再予約用：有効かつリマインド日時が設定されているもの */
  @Query(
    "SELECT * FROM wishes WHERE deletedAt IS NULL AND isDraft = 0 " +
      "AND status IN ('WANTED', 'HOLD') AND remindAt IS NOT NULL",
  )
  suspend fun listScheduled(): List<Wish>

  /** 画像GC用：現在参照中の全画像パス */
  @Query("SELECT imagePath FROM wishes WHERE imagePath IS NOT NULL")
  suspend fun listAllImagePaths(): List<String>

  /** 画像GC用：論理削除済み、または30日以上前に完了した項目 */
  @Query(
    "SELECT * FROM wishes WHERE imagePath IS NOT NULL AND (" +
      "(deletedAt IS NOT NULL AND deletedAt < :deleteThreshold) OR " +
      "(status IN ('BOUGHT', 'UNNEEDED') AND updatedAt < :doneThreshold))",
  )
  suspend fun listImageGcCandidates(deleteThreshold: Long, doneThreshold: Long): List<Wish>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(wish: Wish)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(wishes: List<Wish>)

  @Query("UPDATE wishes SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
  suspend fun logicalDelete(id: String, deletedAt: Long)

  @Query("UPDATE wishes SET deletedAt = NULL, updatedAt = :updatedAt WHERE id = :id")
  suspend fun restore(id: String, updatedAt: Long)

  @Query("UPDATE wishes SET isDraft = 0, updatedAt = :updatedAt WHERE isDraft = 1 AND deletedAt IS NULL")
  suspend fun commitDrafts(updatedAt: Long)

  @Query("UPDATE wishes SET imagePath = NULL, updatedAt = :updatedAt WHERE id = :id")
  suspend fun clearImagePath(id: String, updatedAt: Long)

  @Query("UPDATE wishes SET notifiedAt = :notifiedAt WHERE id = :id")
  suspend fun markNotified(id: String, notifiedAt: Long)

  /** 削除から一定期間たった行を物理削除（OCRで読み取った文字も端末から消す） */
  @Query("DELETE FROM wishes WHERE deletedAt IS NOT NULL AND deletedAt < :threshold")
  suspend fun purgeDeleted(threshold: Long): Int

  @Query("DELETE FROM wishes")
  suspend fun hardDeleteAll()
}
