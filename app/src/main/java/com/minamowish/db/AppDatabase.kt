package com.minamowish.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.minamowish.schema.Wish

/** テーブルの形は schema/Wish.kt で決まる。変えるときは version を上げ、MIGRATIONS に追加する（app/schemas に履歴が残る） */
@Database(entities = [Wish::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun wishDao(): WishDao

  companion object {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE wishes ADD COLUMN notifiedAt INTEGER")
        // 過去の予定は通知済みとみなし、更新直後に古い通知が一斉に出るのを防ぐ
        db.execSQL(
          "UPDATE wishes SET notifiedAt = remindAt WHERE remindAt IS NOT NULL " +
            "AND remindAt <= CAST(strftime('%s','now') AS INTEGER) * 1000",
        )
      }
    }

    val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
  }
}
