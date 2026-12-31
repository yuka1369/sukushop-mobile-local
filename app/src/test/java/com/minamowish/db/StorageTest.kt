package com.minamowish.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.minamowish.app.MinamoApp
import com.minamowish.schema.LifestyleProfile
import com.minamowish.schema.LimitedKind
import com.minamowish.schema.RepeatCycle
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StorageTest {
  private val context: Context = ApplicationProvider.getApplicationContext()
  private val container get() = (context as MinamoApp).container

  /** version 1（最初の版）で保存したデータが、更新後もそのまま読めること */
  @Test fun `v1 database is migrated without losing data`() = runBlocking {
    val file = context.getDatabasePath("migration-test.db").apply { parentFile?.mkdirs() }
    val future = System.currentTimeMillis() + 86_400_000
    SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
      db.execSQL(
        "CREATE TABLE wishes (id TEXT NOT NULL, name TEXT NOT NULL, brand TEXT, category TEXT NOT NULL, price INTEGER, " +
          "currency TEXT NOT NULL, shop TEXT, imagePath TEXT, description TEXT NOT NULL, rawOcrText TEXT NOT NULL, url TEXT, " +
          "isIdentified INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, deletedAt INTEGER, " +
          "remindAt INTEGER, reminderReason TEXT, limitedUntil INTEGER, limitedKind TEXT, repeat TEXT NOT NULL, " +
          "status TEXT NOT NULL, editedFieldsCsv TEXT NOT NULL, isDraft INTEGER NOT NULL, PRIMARY KEY(id))",
      )
      for ((id, at) in listOf("past" to 1000L, "future" to future)) {
        db.execSQL(
          "INSERT INTO wishes VALUES ('$id','n',NULL,'その他',NULL,'JPY',NULL,NULL,'','',NULL,0,1,1,NULL,$at,NULL,NULL,NULL,'NONE','WANTED','',0)",
        )
      }
      db.version = 1
    }
    val db = Room.databaseBuilder(context, AppDatabase::class.java, "migration-test.db")
      .addMigrations(*AppDatabase.MIGRATIONS).build()
    assertEquals(1000L, db.wishDao().findById("past")?.notifiedAt)
    assertEquals(future, db.wishDao().findById("future")?.remindAt)
    assertNull(db.wishDao().findById("future")?.notifiedAt)
    db.close()
  }

  /** 共通スキーマの全項目が、DB に保存して読み直しても変わらないこと */
  @Test fun `wish keeps every field through the database`() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    val wish = Wish(
      id = "full", name = "n", brand = "b", category = "コスメ", price = 1L, currency = "USD", shop = "s",
      imagePath = "p", description = "d", rawOcrText = "r", url = "https://example.com", isIdentified = true,
      createdAt = 2L, updatedAt = 3L, deletedAt = 4L, remindAt = 5L, notifiedAt = 6L, reminderReason = "x",
      limitedUntil = 7L, limitedKind = LimitedKind.SALE, repeat = RepeatCycle.WEEKLY, status = WishStatus.HOLD,
      editedFields = setOf("name", "brand"), isDraft = true,
    )
    val plain = Wish(id = "plain", name = "n")
    db.wishDao().upsertAll(listOf(wish, plain))
    assertEquals(wish, db.wishDao().findById("full"))
    assertEquals(plain, db.wishDao().findById("plain"))

    // 知らない値が入っていても落ちずに初期値へ戻る
    db.openHelper.writableDatabase.execSQL(
      "UPDATE wishes SET status = 'X', repeat = 'X', limitedKind = 'X' WHERE id = 'full'",
    )
    val broken = db.wishDao().findById("full")
    assertEquals(WishStatus.WANTED, broken?.status)
    assertEquals(RepeatCycle.NONE, broken?.repeat)
    assertNull(broken?.limitedKind)
    db.close()
  }

  @Test fun `deleted wishes are physically removed after 30 days`() = runBlocking {
    val day = 86_400_000L
    val now = System.currentTimeMillis()
    val repo = container.wishRepository
    repo.saveAll(
      listOf(
        Wish(id = "old", name = "a", rawOcrText = "住所", deletedAt = now - 31 * day),
        Wish(id = "new", name = "b", deletedAt = now - day),
        Wish(id = "live", name = "c"),
      ),
    )
    repo.purgeDeleted(now)
    assertNull(repo.getById("old"))
    assertNotNull(repo.getById("new"))
    assertNotNull(repo.getById("live"))
  }

  @Test fun `cleanup keeps images still being imported and never leaves its folder`() = runBlocking {
    val storage = ImageStorage(context)
    val dir = File(context.filesDir, "wish_images").apply { mkdirs() }
    val fresh = File(dir, "fresh.jpg").apply { writeText("x") }
    val stale = File(dir, "stale.jpg").apply { writeText("x"); setLastModified(1000) }
    storage.deleteOrphans(emptySet())
    assertTrue(fresh.exists())
    assertFalse(stale.exists())

    val outside = File(context.filesDir, "important.txt").apply { writeText("x") }
    storage.deleteFile(outside.absolutePath)
    storage.deleteFile(File(dir, "../important.txt").path)
    assertTrue(outside.exists())
  }

  @Test fun `ocr text is parsed into a draft`() {
    fun parse(text: String) =
      container.ocrAnalyzer.parseOcrTextToWish(ocrText = text, imagePath = null, sharedUrl = null, lifestyle = LifestyleProfile())
    val wish = parse("新作リップ\n¥3,850\n期間限定 12/31まで\nhttps://example.com/lipを見る")
    assertEquals("新作リップ", wish.name)
    assertEquals(3850L, wish.price)
    assertEquals("コスメ", wish.category)
    assertEquals("https://example.com/lip", wish.url)
    assertNotNull(wish.limitedUntil)
    assertNull(parse("2/30まで").limitedUntil)
  }
}
