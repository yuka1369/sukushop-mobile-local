package com.minamowish.backend

/**
 * ジャンル一覧と、OCRテキストからのキーワード分類ルール。
 * （Webモック frontend/src/domain/types.ts と backend-py/app/services/genres.py を統合）
 */
object GenreClassifier {
  val categories: List<String> = listOf(
    "コスメ",
    "ファッション",
    "家具・インテリア",
    "暮らし",
    "日用品",
    "ガジェット",
    "本・文具",
    "その他",
  )

  private val keywordMap: List<Pair<String, List<String>>> = listOf(
    "コスメ" to listOf(
      "リップ", "ティント", "ファンデ", "コスメ", "アイシャドウ", "マスカラ", "化粧水",
      "美容液", "乳液", "チーク", "アイライナー", "日焼け止め", "スキンケア", "メイク",
      "パレット", "香水", "ネイル", "コンシーラー", "下地",
    ),
    "ファッション" to listOf(
      "ワンピース", "スカート", "パンツ", "ニット", "カーディガン", "ジャケット", "コート",
      "シャツ", "ブラウス", "スニーカー", "ブーツ", "バッグ", "トート", "トップス",
      "デニム", "パーカー", "コーデ", "アクセサリー", "ピアス", "ネックレス", "帽子", "腕時計",
    ),
    "家具・インテリア" to listOf(
      "ソファ", "ラグ", "カーテン", "照明", "ランプ", "テーブル", "チェア", "椅子",
      "棚", "ラック", "収納", "インテリア", "観葉植物", "ベッド", "クッション", "花瓶", "家具",
    ),
    "暮らし" to listOf(
      "マグ", "食器", "キッチン", "鍋", "フライパン", "コーヒー", "ティー", "タオル",
      "雑貨", "器", "グラス", "お弁当", "水筒", "タンブラー",
    ),
    "日用品" to listOf(
      "洗剤", "柔軟剤", "シャンプー", "ボディソープ", "ティッシュ", "トイレットペーパー",
      "歯ブラシ", "歯磨き", "ハンドソープ", "ゴミ袋", "マスク", "電池", "日用品",
    ),
    "ガジェット" to listOf(
      "イヤホン", "ヘッドホン", "キーボード", "マウス", "モニター", "ディスプレイ", "充電器",
      "ケーブル", "スマホ", "タブレット", "パソコン", "SSD", "USB", "Bluetooth",
      "ワイヤレス", "スピーカー", "カメラ", "ガジェット", "家電",
    ),
    "本・文具" to listOf(
      "本", "漫画", "マンガ", "コミック", "小説", "単行本", "文庫", "新刊",
      "書籍", "ノート", "ペン", "文具", "手帳", "シール", "付箋",
    ),
  )

  /** キーワードを偶然含むが、ジャンルとは関係のない語（ブラック⊃ラック、日本⊃本 など） */
  private val neutralWords = listOf("ブラック", "日本", "本体", "本日", "本店", "本物", "基本", "ペンダント")

  fun classify(text: String): String {
    val target = neutralWords.fold(text.lowercase()) { acc, word -> acc.replace(word, " ") }
    // 「充電器」が「器」（暮らし）に負けないよう、一致した語の長さの合計で比べる
    val scores = keywordMap.map { (genre, words) ->
      genre to words.filter { target.contains(it.lowercase()) }.sumOf { it.length }
    }
    val best = scores.maxBy { it.second }
    return if (best.second > 0) best.first else "その他"
  }
}
