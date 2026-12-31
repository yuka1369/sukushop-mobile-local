package com.minamowish.db

import androidx.room.TypeConverter
import com.minamowish.schema.LimitedKind
import com.minamowish.schema.RepeatCycle
import com.minamowish.schema.WishStatus

/** 共通スキーマの型と DB の文字列を相互に変換する。知らない値が入っていても落とさず、初期値に戻す。 */
class Converters {
  @TypeConverter fun statusToText(value: WishStatus): String = value.name

  @TypeConverter fun textToStatus(value: String): WishStatus =
    WishStatus.entries.firstOrNull { it.name == value } ?: WishStatus.WANTED

  @TypeConverter fun repeatToText(value: RepeatCycle): String = value.name

  @TypeConverter fun textToRepeat(value: String): RepeatCycle =
    RepeatCycle.entries.firstOrNull { it.name == value } ?: RepeatCycle.NONE

  @TypeConverter fun limitedKindToText(value: LimitedKind?): String? = value?.name

  @TypeConverter fun textToLimitedKind(value: String?): LimitedKind? =
    LimitedKind.entries.firstOrNull { it.name == value }

  @TypeConverter fun fieldsToCsv(value: Set<String>): String = value.sorted().joinToString(",")

  @TypeConverter fun csvToFields(value: String): Set<String> =
    value.split(",").filter { it.isNotBlank() }.toSet()
}
