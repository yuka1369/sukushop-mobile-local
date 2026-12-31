package com.minamowish.frontend

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.minamowish.R
import com.minamowish.frontend.components.HelpBottomSheet
import com.minamowish.frontend.screens.DetailScreen
import com.minamowish.frontend.screens.DiagnosisScreen
import com.minamowish.frontend.screens.HomeScreen
import com.minamowish.frontend.screens.ImportScreen
import com.minamowish.frontend.screens.JudgeScreen
import com.minamowish.frontend.screens.MissingWishScreen
import com.minamowish.frontend.screens.SettingsScreen
import com.minamowish.frontend.screens.WishlistScreen
import com.minamowish.frontend.theme.OverpassFont

object Routes {
  const val HOME = "home"
  const val WISHLIST = "wishlist"
  const val IMPORT = "import"
  const val JUDGE = "judge"
  const val SETTINGS = "settings"
  const val DIAGNOSIS = "diagnosis"
  const val DETAIL = "detail/{wishId}"

  fun detail(wishId: String): String = "detail/$wishId"
}

private data class BottomTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val bottomTabs = listOf(
  BottomTab(Routes.HOME, "ホーム", Icons.Filled.Home, Icons.Outlined.Home),
  BottomTab(Routes.WISHLIST, "欲しいもの", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
  BottomTab(Routes.IMPORT, "追加", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
  BottomTab(Routes.JUDGE, "ジャッジ", Icons.Filled.Notifications, Icons.Outlined.Notifications),
  BottomTab(Routes.SETTINGS, "設定", Icons.Filled.Settings, Icons.Outlined.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinamoAppScaffold(
  uiState: MinamoUiState,
  viewModel: MinamoViewModel,
  pendingRouteWishId: String?,
  pendingSharedNavigateToImport: Boolean,
  onConsumeDeepLink: () -> Unit,
  onConsumeSharedImport: () -> Unit,
) {
  // 初回読み込み中は背景色のみ出してホームの一瞬表示を防ぐ
  if (!uiState.isLoaded) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    )
    return
  }

  // 初回起動時（生活スタイル診断が未完了）は診断画面から始める（通知・共有からの起動は妨げない）
  if (
    !uiState.settings.lifestyle.isCompleted &&
    pendingRouteWishId.isNullOrBlank() &&
    !pendingSharedNavigateToImport
  ) {
    DiagnosisScreen(
      initial = uiState.settings.lifestyle,
      editing = false,
      onComplete = { profile -> viewModel.saveLifestyle(profile) },
    )
    return
  }

  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  var helpOpen by remember { mutableStateOf(false) }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showBottomBar = bottomTabs.any { it.route == currentRoute }

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  // 最初の登録時に、理由が伝わる流れで通知の許可を求める（Android 13+）
  val context = LocalContext.current
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted -> if (granted) viewModel.syncReminders() }

  fun askNotificationPermissionIfNeeded() {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      uiState.settings.remindersEnabled &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  // 通知からのディープリンク処理
  LaunchedEffect(pendingRouteWishId) {
    if (!pendingRouteWishId.isNullOrBlank()) {
      navController.navigate(Routes.detail(pendingRouteWishId))
      onConsumeDeepLink()
    }
  }

  // 他アプリ共有からの遷移
  LaunchedEffect(pendingSharedNavigateToImport) {
    if (pendingSharedNavigateToImport) {
      navigateTab(Routes.IMPORT)
      onConsumeSharedImport()
    }
  }

  // トースト・Undo スナックバー表示
  LaunchedEffect(uiState.message, uiState.undoDeletedWishId) {
    val msg = uiState.message ?: return@LaunchedEffect
    val hasUndo = uiState.undoDeletedWishId != null
    val result = snackbarHostState.showSnackbar(
      message = msg,
      actionLabel = if (hasUndo) "元に戻す" else null,
      duration = if (hasUndo) SnackbarDuration.Long else SnackbarDuration.Short,
    )
    if (result == SnackbarResult.ActionPerformed && hasUndo) {
      viewModel.undoDelete()
    } else if (hasUndo) {
      viewModel.dismissUndo()
    }
    viewModel.clearMessage()
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      if (showBottomBar) {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          ),
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Image(
                painter = painterResource(R.drawable.img_app_icon),
                contentDescription = stringResource(R.string.cd_app_icon),
                modifier = Modifier
                  .size(32.dp)
                  .clip(RoundedCornerShape(9.dp)),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "minamo",
                fontFamily = OverpassFont,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          },
          actions = {
            IconButton(
              onClick = {
                helpOpen = true
                if (!uiState.settings.helpSeen) viewModel.markHelpSeen()
              },
              modifier = Modifier.testTag("topbar_help_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = "使い方ガイドを開く",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { navigateTab(Routes.JUDGE) },
              modifier = Modifier.testTag("topbar_judge_button"),
            ) {
              BadgedBox(
                badge = {
                  val dueCount = uiState.dueWishes.size
                  if (dueCount > 0) {
                    Badge { Text("$dueCount") }
                  }
                },
              ) {
                Icon(
                  imageVector = Icons.Outlined.Notifications,
                  contentDescription = "今日のジャッジを開く",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          },
        )
      }
    },
    bottomBar = {
      if (showBottomBar) {
        NavigationBar(
          containerColor = MaterialTheme.colorScheme.surface,
          windowInsets = WindowInsets.navigationBars,
        ) {
          bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val isJudge = tab.route == Routes.JUDGE
            val dueCount = uiState.dueWishes.size
            NavigationBarItem(
              selected = selected,
              onClick = { navigateTab(tab.route) },
              icon = {
                if (isJudge && dueCount > 0) {
                  BadgedBox(badge = { Badge { Text("$dueCount") } }) {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  }
                } else {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                }
              },
              label = { Text(tab.label, maxLines = 1) },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              ),
              modifier = Modifier.testTag("nav_tab_${tab.route}"),
            )
          }
        }
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
    ) {
      NavHost(
        navController = navController,
        startDestination = Routes.HOME,
      ) {
        composable(Routes.HOME) {
          HomeScreen(
            uiState = uiState,
            onOpenWish = { wish -> navController.navigate(Routes.detail(wish.id)) },
            onGoImport = { navigateTab(Routes.IMPORT) },
            onGoWishlist = { navigateTab(Routes.WISHLIST) },
            onGoJudge = { navigateTab(Routes.JUDGE) },
            onGoDiagnosis = { navController.navigate(Routes.DIAGNOSIS) },
          )
        }

        composable(Routes.WISHLIST) {
          WishlistScreen(
            uiState = uiState,
            onOpenWish = { wish -> navController.navigate(Routes.detail(wish.id)) },
            onGoImport = { navigateTab(Routes.IMPORT) },
          )
        }

        composable(Routes.IMPORT) {
          ImportScreen(
            uiState = uiState,
            onPickImages = { uris -> viewModel.importScreenshots(uris) },
            onAddQuickText = { raw, remindAt, reason ->
              viewModel.addQuickTextWish(raw, remindAt, reason) { askNotificationPermissionIfNeeded() }
            },
            onEditDraft = { draft -> navController.navigate(Routes.detail(draft.id)) },
            onRemoveDraft = { id -> viewModel.removeDraft(id) },
            onCommitDrafts = { 
              viewModel.commitDrafts {
                navigateTab(Routes.WISHLIST)
                askNotificationPermissionIfNeeded()
              }
            },
          )
        }

        composable(Routes.JUDGE) {
          JudgeScreen(
            uiState = uiState,
            onDecide = { wish, choice -> viewModel.decideWish(wish, choice) },
            onOpenWish = { wish -> navController.navigate(Routes.detail(wish.id)) },
            onDismissGuide = { viewModel.markJudgeGuideSeen() },
            onGoImport = { navigateTab(Routes.IMPORT) },
          )
        }

        composable(Routes.SETTINGS) {
          SettingsScreen(
            uiState = uiState,
            canScheduleExactAlarms = viewModel::canScheduleExactAlarms,
            onGoDiagnosis = { navController.navigate(Routes.DIAGNOSIS) },
            onSetRemindersEnabled = { viewModel.setRemindersEnabled(it) },
            onSetHidePrices = { viewModel.setHidePrices(it) },
            onSetScreenLockPrivacy = { viewModel.setScreenLockPrivacy(it) },
            onRunImageGc = { viewModel.runImageGcNow() },
            onExportJson = { viewModel.exportJson() },
            onDeleteAll = { viewModel.deleteAllData() },
          )
        }

        composable(Routes.DIAGNOSIS) {
          DiagnosisScreen(
            initial = uiState.settings.lifestyle,
            editing = true,
            onBack = { navController.popBackStack() },
            onComplete = { profile ->
              viewModel.saveLifestyle(profile) {
                navController.popBackStack()
              }
            },
          )
        }

        composable(
          route = Routes.DETAIL,
          arguments = listOf(navArgument("wishId") { type = NavType.StringType }),
        ) { entry ->
          val wishId = entry.arguments?.getString("wishId")
          val target = uiState.wishes.firstOrNull { it.id == wishId }
            ?: uiState.drafts.firstOrNull { it.id == wishId }

          if (target != null) {
            DetailScreen(
              wish = target,
              lifestyle = uiState.settings.lifestyle,
              onBack = { navController.popBackStack() },
              onSave = { updated ->
                viewModel.saveWish(target, updated) {
                  navController.popBackStack()
                }
              },
              onDelete = if (target.isDraft) null else {
                {
                  viewModel.deleteWish(target)
                  navController.popBackStack()
                }
              },
            )
          } else if (uiState.isLoaded) {
            MissingWishScreen(onBack = { navController.popBackStack() })
          }
        }
      }
    }
  }

  if (helpOpen) {
    HelpBottomSheet(onDismiss = { helpOpen = false })
  }
}
