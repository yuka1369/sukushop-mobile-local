package com.minamowish.frontend.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

private data class GuideItem(
  val title: String,
  val icon: ImageVector,
  val steps: List<String>,
)

private val guideItems = listOf(
  GuideItem(
    title = "ホーム",
    icon = Icons.Outlined.Home,
    steps = listOf(
      "吹き出しには、猫がいま考えている「欲しい」が約5秒ごとに出ます。タップで詳細へ。",
      "スクショを登録するほど、猫のおへや Lv. が上がって家具が増えていきます。",
    ),
  ),
  GuideItem(
    title = "スクショを追加する",
    icon = Icons.Outlined.AddPhotoAlternate,
    steps = listOf(
      "下の「追加」からスクショを選ぶか、他アプリの共有メニューから minamo へ送ります。",
      "端末の中で商品名・価格・期限の候補を読み取り、確認してから保存します。",
    ),
  ),
  GuideItem(
    title = "欲しいもの",
    icon = Icons.Outlined.FavoriteBorder,
    steps = listOf(
      "「欲しい／買った／もういらない」タブで整理状況ごとに切り替えられます。",
      "商品名・ブランド検索やジャンル絞り込みができます。",
    ),
  ),
  GuideItem(
    title = "ジャッジ",
    icon = Icons.Outlined.NotificationsActive,
    steps = listOf(
      "右へスワイプで「欲しい！」（次のタイミングでまた通知）。",
      "左へスワイプで「買った！」、右上のゴミ箱で「もういらない」に整理します。",
    ),
  ),
  GuideItem(
    title = "設定とプライバシー",
    icon = Icons.Outlined.Settings,
    steps = listOf(
      "画像と読み取った文字は端末の中に保存され、開発者に送られることはありません。",
      "「5つの質問を見直す」で給料日や通知時刻を変えると、リマインド候補も更新されます。",
    ),
  ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpBottomSheet(onDismiss: () -> Unit) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "HOW TO USE",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "使い方ガイド",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))

      guideItems.forEach { item ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = item.icon,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
              }
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            item.steps.forEachIndexed { idx, step ->
              Row(
                modifier = Modifier.padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "${idx + 1}.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = step,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}
