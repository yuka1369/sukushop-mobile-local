package com.minamowish.db

import com.minamowish.schema.EditableField
import com.minamowish.schema.Wish
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

/**
 * 欲しいものデータの窓口（Repository）。
 * 将来 F-34 でクラウド同期を追加するときは、このクラスの中身を差し替えるだけで画面層を変えずに済む。
 */
class WishRepository(
  private val wishDao: WishDao,
  private val imageStorage: ImageStorage,
) {
  val wishes: Flow<List<Wish>> = wishDao.observeAll()

  val drafts: Flow<List<Wish>> = wishDao.observeDrafts()

  suspend fun getById(id: String): Wish? = wishDao.findById(id)

  suspend fun listScheduled(): List<Wish> = wishDao.listScheduled()

  suspend fun save(wish: Wish) {
    wishDao.upsert(wish.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun saveAll(wishes: List<Wish>) {
    val now = System.currentTimeMillis()
    wishDao.upsertAll(wishes.map { it.copy(updatedAt = now) })
  }

  suspend fun commitDrafts() {
    wishDao.commitDrafts(System.currentTimeMillis())
  }

  /**
   * v6設計：非同期AIの結果を後から反映する際、ユーザーが手動編集済みの項目は上書きしない。
   */
  suspend fun mergeAnalysisResult(
    wishId: String,
    suggestedName: String? = null,
    suggestedBrand: String? = null,
    suggestedCategory: String? = null,
    suggestedPrice: Long? = null,
    suggestedShop: String? = null,
    suggestedUrl: String? = null,
    suggestedDescription: String? = null,
    isIdentified: Boolean = false,
  ): Wish? {
    val current = wishDao.findById(wishId) ?: return null
    val edited = current.editedFields
    val merged = current.copy(
      name = if (EditableField.NAME !in edited && !suggestedName.isNullOrBlank()) suggestedName else current.name,
      brand = if (EditableField.BRAND !in edited && suggestedBrand != null) suggestedBrand else current.brand,
      category = if (EditableField.CATEGORY !in edited && !suggestedCategory.isNullOrBlank()) suggestedCategory else current.category,
      price = if (EditableField.PRICE !in edited && suggestedPrice != null) suggestedPrice else current.price,
      shop = if (EditableField.SHOP !in edited && suggestedShop != null) suggestedShop else current.shop,
      url = if (EditableField.URL !in edited && suggestedUrl != null) suggestedUrl else current.url,
      description = if (EditableField.DESCRIPTION !in edited && suggestedDescription != null) suggestedDescription else current.description,
      isIdentified = isIdentified || current.isIdentified,
      updatedAt = System.currentTimeMillis(),
    )
    wishDao.upsert(merged)
    return merged
  }

  suspend fun markNotified(id: String, notifiedAt: Long) = wishDao.markNotified(id, notifiedAt)

  /** 論理削除（「元に戻す」と将来の同期に備えて物理削除はすぐにはしない） */
  suspend fun deleteLogical(id: String) {
    wishDao.logicalDelete(id, System.currentTimeMillis())
  }

  suspend fun restore(id: String) {
    wishDao.restore(id, System.currentTimeMillis())
  }

  /** 削除から30日たった項目を完全に消す */
  suspend fun purgeDeleted(nowMillis: Long = System.currentTimeMillis()): Int =
    wishDao.purgeDeleted(nowMillis - 30 * DAY_MS)

  /** 全データ削除（DB + 画像ファイル） */
  suspend fun deleteAllData() {
    wishDao.hardDeleteAll()
    imageStorage.deleteAll()
  }

  /** 画像クリーンアップ（GC）：削除済み・30日以上前に完了した項目と孤児ファイルを掃除 */
  suspend fun runImageGc(nowMillis: Long = System.currentTimeMillis()): Int {
    val deleteThreshold = nowMillis - 7 * DAY_MS
    val doneThreshold = nowMillis - 30 * DAY_MS
    var deletedCount = 0

    val candidates = wishDao.listImageGcCandidates(deleteThreshold, doneThreshold)
    for (item in candidates) {
      imageStorage.deleteFile(item.imagePath)
      wishDao.clearImagePath(item.id, nowMillis)
      deletedCount++
    }

    val referenced = wishDao.listAllImagePaths().toSet()
    deletedCount += imageStorage.deleteOrphans(referenced)
    return deletedCount
  }

  /** JSON 書き出し（F-33） */
  suspend fun exportAsJson(): String {
    val items = wishDao.listAllActiveSnapshot()
    val array = JSONArray()
    for (item in items) {
      array.put(
        JSONObject().apply {
          put("id", item.id)
          put("name", item.name)
          put("brand", item.brand ?: JSONObject.NULL)
          put("category", item.category)
          put("price", item.price ?: JSONObject.NULL)
          put("currency", item.currency)
          put("shop", item.shop ?: JSONObject.NULL)
          put("url", item.url ?: JSONObject.NULL)
          put("description", item.description)
          put("status", item.status.name)
          put("repeat", item.repeat.name)
          put("remindAt", item.remindAt ?: JSONObject.NULL)
          put("createdAt", item.createdAt)
          put("updatedAt", item.updatedAt)
        },
      )
    }
    return JSONObject().apply {
      put("app", "minamo")
      put("schemaVersion", 1)
      put("exportedAt", System.currentTimeMillis())
      put("count", items.size)
      put("wishes", array)
    }.toString(2)
  }

  companion object {
    private const val DAY_MS = 86_400_000L
  }
}
