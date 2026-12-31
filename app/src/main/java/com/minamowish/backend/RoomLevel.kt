package com.minamowish.backend

/** 猫のおへやの家具。登録したスクショ数に応じて増えていく。 */
data class RoomItem(
  val id: String,
  val need: Int,
  val name: String,
)

object RoomLevel {
  val items: List<RoomItem> = listOf(
    RoomItem("plant", 1, "かんようしょくぶつ"),
    RoomItem("frame", 3, "かべの絵"),
    RoomItem("garland", 5, "ガーランド"),
    RoomItem("lamp", 8, "フロアランプ"),
    RoomItem("crown", 12, "猫のおうかん"),
  )

  fun levelFor(count: Int): Int = items.count { count >= it.need }

  fun nextItemFor(count: Int): RoomItem? = items.firstOrNull { count < it.need }
}
