package com.minamowish.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minamowish.backend.IncomingRequest
import com.minamowish.backend.parseIncomingRequest
import com.minamowish.frontend.MinamoAppScaffold
import com.minamowish.frontend.MinamoViewModel
import com.minamowish.frontend.theme.MinamoTheme

class MainActivity : ComponentActivity() {
  private val viewModel: MinamoViewModel by viewModels {
    val container = (application as MinamoApp).container
    MinamoViewModel.factory(container)
  }

  private var pendingWishId by mutableStateOf<String?>(null)
  private var pendingSharedImport by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    // 設定を読み終えるまでは隠しておき、起動直後の一瞬の露出を防ぐ
    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    // 画面回転などの再生成では同じ Intent が残っているので、二重に取り込まない
    if (savedInstanceState == null) handleIncomingIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      // v6設計：プライバシー設定オン時にタスク履歴プレビューを隠す（FLAG_SECURE）
      LaunchedEffect(uiState.isLoaded, uiState.settings.screenLockPrivacy) {
        if (!uiState.isLoaded || uiState.settings.screenLockPrivacy) {
          window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }

      MinamoTheme {
        MinamoAppScaffold(
          uiState = uiState,
          viewModel = viewModel,
          pendingRouteWishId = pendingWishId,
          pendingSharedNavigateToImport = pendingSharedImport,
          onConsumeDeepLink = { pendingWishId = null },
          onConsumeSharedImport = { pendingSharedImport = false },
        )
      }
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.syncReminders()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    when (val request = parseIncomingRequest(intent, packageName)) {
      is IncomingRequest.OpenWish -> pendingWishId = request.wishId
      is IncomingRequest.ImportImages -> {
        viewModel.importScreenshots(request.uris, request.sharedText)
        pendingSharedImport = true
      }
      null -> Unit
    }
  }
}
