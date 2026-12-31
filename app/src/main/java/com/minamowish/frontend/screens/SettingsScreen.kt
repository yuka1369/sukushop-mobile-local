package com.minamowish.frontend.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.minamowish.R
import com.minamowish.frontend.MinamoUiState
import com.minamowish.frontend.components.PageHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
  uiState: MinamoUiState,
  canScheduleExactAlarms: () -> Boolean,
  onGoDiagnosis: () -> Unit,
  onSetRemindersEnabled: (Boolean) -> Unit,
  onSetHidePrices: (Boolean) -> Unit,
  onSetScreenLockPrivacy: (Boolean) -> Unit,
  onRunImageGc: () -> Unit,
  onExportJson: suspend () -> String,
  onDeleteAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var confirmDeleteAll by remember { mutableStateOf(false) }
  var privacyOpen by remember { mutableStateOf(false) }
  var exportMessage by remember { mutableStateOf<String?>(null) }

  // OS の設定画面から戻ったときに、許可の状態を読み直す
  var exactAlarmAllowed by remember { mutableStateOf(canScheduleExactAlarms()) }
  var notificationsAllowed by remember {
    mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
  }
  LifecycleResumeEffect(Unit) {
    exactAlarmAllowed = canScheduleExactAlarms()
    notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
    onPauseOrDispose { }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    notificationsAllowed = granted
    onSetRemindersEnabled(true)
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val succeeded = runCatching {
          val json = onExportJson()
          withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("no output stream")
            stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
          }
        }.isSuccess
        exportMessage = if (succeeded) "書き出しました。" else "書き出せませんでした。別の保存先をお試しください。"
      }
    }
  }

  val lifestyle = uiState.settings.lifestyle

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      PageHeader(
        eyebrow = "JUST THE WAY YOU LIKE",
        title = "わたしに合う、使い方。",
        subtitle = "通知・プライバシー・データの管理。",
      )
    }

    // 生活スタイル
    item {
      SettingsPanel(title = "生活スタイル", icon = Icons.Outlined.AutoAwesome) {
        Text(
          text = "給料日：${lifestyle.payday} ／ お高め：${lifestyle.treatPrice}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "よく見るジャンル：${lifestyle.favoriteGenres.joinToString("・").ifEmpty { "未選択" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "お買いもののクセ：${lifestyle.habit}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "お知らせ：${lifestyle.reminderTime} ／ ${lifestyle.reminderPace}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = onGoDiagnosis,
          modifier = Modifier.testTag("settings_diagnosis_button"),
        ) {
          Text("5つの質問を見直す")
        }
      }
    }

    // 通知とアラーム
    item {
      SettingsPanel(title = "お知らせ・アラーム", icon = Icons.Outlined.Notifications) {
        ToggleRow(
          title = "リマインド通知",
          description = "ロック画面では商品名を伏せてお知らせします。",
          checked = uiState.settings.remindersEnabled,
          onCheckedChange = { enabled ->
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              onSetRemindersEnabled(enabled)
            }
          },
          tag = "settings_reminders_switch",
        )

        if (uiState.settings.remindersEnabled && !notificationsAllowed) {
          Row(
            modifier = Modifier.fillMaxWidth().testTag("settings_notification_blocked"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "端末側で通知がオフになっているため、お知らせが届きません。",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { runCatching { context.startActivity(notificationSettingsIntent(context)) } }) {
              Text("設定を開く")
            }
          }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (exactAlarmAllowed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (exactAlarmAllowed) "時刻ちょうどのお知らせ：オン" else "お知らせは最大10分ほど遅れます",
                  style = MaterialTheme.typography.labelLarge,
                )
                Text(
                  text = "「アラームとリマインダー」を許可すると、時刻ちょうどに届きます。",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (!exactAlarmAllowed) {
                TextButton(
                  onClick = {
                    val intent = Intent(
                      Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                      Uri.fromParts("package", context.packageName, null),
                    )
                    runCatching { context.startActivity(intent) }
                  },
                ) {
                  Text("設定")
                }
              }
            }
          }
        }
      }
    }

    // プライバシーと表示（v6設計）
    item {
      SettingsPanel(title = "プライバシーと表示", icon = Icons.Outlined.Security) {
        ToggleRow(
          title = "アプリ履歴を隠す",
          description = "アプリ切替画面でのプレビュー表示とスクショを防止します。",
          checked = uiState.settings.screenLockPrivacy,
          onCheckedChange = onSetScreenLockPrivacy,
          tag = "settings_flag_secure_switch",
        )
        ToggleRow(
          title = "価格を隠す",
          description = "一覧やジャッジ画面で金額を「••••」表示にします。",
          checked = uiState.settings.hidePrices,
          onCheckedChange = onSetHidePrices,
          tag = "settings_hide_prices_switch",
        )
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(
              text = "画像と欲しいもの一覧は、開発者のサーバーには送りません。文字読み取り機能（Google ML Kit）は、端末の機種や動作状況などの診断情報を Google に送ります。",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        TextButton(
          onClick = { privacyOpen = true },
          modifier = Modifier.testTag("settings_privacy_policy_button"),
        ) {
          Text("プライバシーポリシー")
        }
      }
    }

    // データ管理（JSON書き出し・画像GC・全削除）
    item {
      SettingsPanel(title = "データ管理", icon = Icons.Outlined.Download) {
        Text(
          text = "保存済み：${uiState.wishes.size}こ",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { exportLauncher.launch("minamo-wishes.json") },
            modifier = Modifier
              .weight(1f)
              .testTag("settings_export_button"),
          ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("書き出し")
          }
          OutlinedButton(
            onClick = onRunImageGc,
            modifier = Modifier
              .weight(1f)
              .testTag("settings_gc_button"),
          ) {
            Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("画像掃除")
          }
        }
        exportMessage?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }
        TextButton(
          onClick = { confirmDeleteAll = true },
          modifier = Modifier.testTag("settings_delete_all_button"),
        ) {
          Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("すべてのデータを削除", color = MaterialTheme.colorScheme.error)
        }
      }
    }
  }

  if (privacyOpen) {
    PrivacyPolicyDialog(onDismiss = { privacyOpen = false })
  }

  if (confirmDeleteAll) {
    AlertDialog(
      onDismissRequest = { confirmDeleteAll = false },
      title = { Text("すべてのデータを削除しますか？") },
      text = { Text("保存した欲しいもの・画像・予約中のお知らせ・生活スタイルの回答がすべて消えます。元には戻せません。") },
      confirmButton = {
        TextButton(
          onClick = {
            confirmDeleteAll = false
            onDeleteAll()
          },
        ) {
          Text("削除する", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteAll = false }) {
          Text("キャンセル")
        }
      },
    )
  }
}

private fun notificationSettingsIntent(context: Context): Intent =
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
      .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
  } else {
    Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.fromParts("package", context.packageName, null),
    )
  }

@Composable
private fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("プライバシーポリシー") },
    text = {
      Text(
        text = stringResource(R.string.privacy_policy_body),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.verticalScroll(rememberScrollState()),
      )
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
  )
}

@Composable
private fun SettingsPanel(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium)
      }
      content()
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.bodyMedium)
      Text(text = description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag),
    )
  }
}
