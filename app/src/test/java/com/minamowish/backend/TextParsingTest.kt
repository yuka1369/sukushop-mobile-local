package com.minamowish.backend

import com.minamowish.schema.extractHttpUrl
import com.minamowish.schema.sanitizeHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextParsingTest {
  @Test fun `only http and https urls are accepted`() {
    listOf(
      "javascript:alert(1)", "intent://x#Intent;end", "file:///data/data/x", "content://a/b", "market://details",
      "https://a.example/\nx", "https://a.example/ b", "https://" + "a".repeat(3000), "", null,
    ).forEach { assertNull("$it", sanitizeHttpUrl(it)) }
    assertEquals("https://example.com/a?b=1", sanitizeHttpUrl("  https://example.com/a?b=1 "))
  }

  @Test fun `url stops before japanese text`() =
    assertEquals("https://example.com/item/1", extractHttpUrl("これ見てhttps://example.com/item/1かわいい"))

  @Test fun `genre is not fooled by partial words`() {
    assertEquals("ガジェット", GenreClassifier.classify("USB充電器 ブラック"))
    assertEquals("その他", GenreClassifier.classify("ブラック 日本製"))
    assertEquals("コスメ", GenreClassifier.classify("新作リップ ティント"))
    assertEquals("家具・インテリア", GenreClassifier.classify("木製ラック"))
    assertEquals("本・文具", GenreClassifier.classify("絵本"))
  }
}
