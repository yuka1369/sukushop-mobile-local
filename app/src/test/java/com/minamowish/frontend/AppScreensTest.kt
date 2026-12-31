package com.minamowish.frontend

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.minamowish.app.MainActivity
import com.minamowish.app.MinamoApp
import com.minamowish.backend.ReminderReceiver
import com.minamowish.schema.LifestyleProfile
import com.minamowish.schema.Wish
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 実際の MainActivity を起動して主要画面を操作し、build/screenshots に画像を残す */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ja-w411dp-h891dp-420dpi")
class AppScreensTest {
  @get:Rule val rule = createEmptyComposeRule()
  private val app: MinamoApp = ApplicationProvider.getApplicationContext()

  private fun ActivityScenario<MainActivity>.shot(name: String) {
    rule.waitForIdle()
    onActivity { activity ->
      val view = activity.window.decorView
      val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
      view.draw(Canvas(bitmap))
      val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
      file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
  }

  private fun waitForTag(tag: String) = rule.waitUntil(10_000) {
    shadowOf(Looper.getMainLooper()).idle()
    rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
  }

  private fun seed() = runBlocking {
    val now = System.currentTimeMillis()
    app.container.settingsRepository.saveLifestyle(
      LifestyleProfile(
        payday = "25日",
        favoriteGenres = listOf("コスメ", "推し活", "本"),
        treatPrice = "5,000円〜",
        habit = "勢いで買って後悔する",
        reminderTime = "夜（18〜22時）",
        reminderPace = "週に数回",
        isCompleted = true,
      ),
    )
    app.container.wishRepository.saveAll(
      listOf(
        Wish(name = "新作リップ コーラルピンク", category = "コスメ", price = 3850, remindAt = now - 1000),
        Wish(name = "ワイヤレスイヤホン", category = "ガジェット", price = 19800, remindAt = now + 86_400_000),
        Wish(name = "木製ラック", category = "家具・インテリア", price = 6900, remindAt = now + 86_400_000),
      ),
    )
  }

  private fun tour(suffix: String) {
    seed()
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      waitForTag("nav_tab_home")
      rule.waitUntil(10_000) {
        shadowOf(Looper.getMainLooper()).idle()
        rule.onAllNodes(hasText("1")).fetchSemanticsNodes().isNotEmpty() // 見直し件数のバッジ
      }
      scenario.shot("home$suffix")
      rule.onNodeWithTag("nav_tab_wishlist").performClick(); scenario.shot("wishlist$suffix")
      rule.onNodeWithTag("nav_tab_import").performClick(); scenario.shot("import$suffix")
      rule.onNodeWithTag("nav_tab_judge").performClick(); scenario.shot("judge$suffix")
      rule.onNodeWithTag("nav_tab_settings").performClick(); scenario.shot("settings$suffix")
      rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_delete_all_button")); scenario.shot("settings2$suffix")
    }
  }

  @Test fun `tour light`() = tour("")

  @Test @Config(qualifiers = "ja-w360dp-h740dp-night-xhdpi")
  fun `tour dark small`() = tour("-dark")

  @Test fun `first launch opens diagnosis and saves answers before home`() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      waitForTag("diagnosis_card")
      scenario.shot("diagnosis-step1")
      rule.onNodeWithTag("diagnosis_option_月末").performClick()
      rule.onNodeWithTag("diagnosis_next_button").performClick()
      waitForTag("diagnosis_option_推し活")
      rule.onNodeWithTag("diagnosis_option_推し活").performClick()
      rule.onNodeWithTag("diagnosis_option_本").performClick()
      rule.onNodeWithTag("diagnosis_option_音楽").performClick()
      scenario.shot("diagnosis-step2")
      rule.onNodeWithTag("diagnosis_next_button").performClick()
      rule.onNodeWithTag("diagnosis_option_10,000円〜").performClick()
      rule.onNodeWithTag("diagnosis_next_button").performClick()
      rule.onNodeWithTag("diagnosis_option_期間限定を買い逃す").performClick()
      rule.onNodeWithTag("diagnosis_next_button").performClick()
      rule.onNodeWithTag("diagnosis_option_毎日").performClick()
      rule.onNodeWithTag("diagnosis_complete_button").performClick()
      waitForTag("nav_tab_home")
    }
  }

  @Test fun `quick add shows up in the wishlist`() {
    runBlocking { app.container.settingsRepository.saveLifestyle(LifestyleProfile(isCompleted = true)) }
    ActivityScenario.launch(MainActivity::class.java).use {
      waitForTag("nav_tab_import")
      rule.onNodeWithTag("nav_tab_import").performClick()
      rule.onNode(hasScrollAction() and !hasTestTag("import_quick_text_input")).performScrollToNode(hasTestTag("import_quick_add_button"))
      rule.onNodeWithTag("import_quick_text_input").performTextInput("テスト用マグカップ ¥1,200")
      rule.onNodeWithTag("import_quick_add_button").performClick()
      rule.waitUntil(10_000) {
        shadowOf(Looper.getMainLooper()).idle()
        runBlocking { app.container.wishRepository.listScheduled() }.any { it.name.contains("マグカップ") }
      }
    }
  }

  @Test fun `hostile intent does not crash and unknown wish shows a message`() {
    runBlocking { app.container.settingsRepository.saveLifestyle(LifestyleProfile(isCompleted = true)) }
    val base = Intent(app, MainActivity::class.java)
    ActivityScenario.launch<MainActivity>(Intent(base).putExtra(ReminderReceiver.EXTRA_OPEN_WISH_ID, "a/b?c={d}")).use {
      waitForTag("nav_tab_home")
    }
    val gone = Intent(base).putExtra(ReminderReceiver.EXTRA_OPEN_WISH_ID, "3f2b8c1e-0f5a-4c1d-9a7e-2b6d5c4e3f21")
    ActivityScenario.launch<MainActivity>(gone).use {
      rule.waitUntil(10_000) {
        shadowOf(Looper.getMainLooper()).idle()
        runCatching { rule.onNodeWithText("この「欲しい」は見つかりません").assertExists() }.isSuccess
      }
    }
  }
}
