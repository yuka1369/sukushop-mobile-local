package com.minamowish.frontend.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minamowish.backend.ReminderSchedulerLogic
import com.minamowish.frontend.MinamoUiState
import com.minamowish.frontend.components.EmptyCatState
import com.minamowish.frontend.components.PageHeader
import com.minamowish.frontend.components.PriceText
import com.minamowish.frontend.components.WishImage
import com.minamowish.frontend.theme.bought
import com.minamowish.frontend.theme.boughtContainer
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * ジャッジ画面（SwipeJudge.tsx を Compose で再現）。
 * 右スワイプ：欲しい！（再予約） ／ 左スワイプ：買った！ ／ ゴミ箱：もういらない
 */
@Composable
fun JudgeScreen(
  uiState: MinamoUiState,
  onDecide: (Wish, WishStatus) -> Unit,
  onOpenWish: (Wish) -> Unit,
  onDismissGuide: () -> Unit,
  onGoImport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAllActive by remember { mutableStateOf(false) }
  var guideVisible by remember(uiState.settings.judgeGuideSeen) {
    mutableStateOf(!uiState.settings.judgeGuideSeen)
  }

  val queue = remember(uiState.wishes, showAllActive) {
    if (showAllActive) {
      uiState.activeWishes.sortedBy { it.remindAt ?: Long.MAX_VALUE }
    } else {
      uiState.dueWishes
    }
  }
  val activeItem = queue.firstOrNull()
  val offsetX = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()

  fun triggerChoice(wish: Wish, choice: WishStatus, targetX: Float) {
    scope.launch {
      offsetX.animateTo(targetX, spring(stiffness = 500f))
      onDecide(wish, choice)
      offsetX.snapTo(0f)
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      PageHeader(
        eyebrow = "A MOMENT TO DECIDE",
        title = "ジャッジ",
        subtitle = "左へスワイプで「買った！」、右へスワイプで「欲しい！」。",
      )
    }

    // 期限が来たもの / すべて見直す 切り替え
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = !showAllActive,
          onClick = { showAllActive = false },
          label = { Text("今日のジャッジ (${uiState.dueWishes.size})") },
          modifier = Modifier.testTag("judge_tab_due"),
        )
        FilterChip(
          selected = showAllActive,
          onClick = { showAllActive = true },
          label = { Text("全部見直す (${uiState.activeWishes.size})") },
          modifier = Modifier.testTag("judge_tab_all"),
        )
      }
    }

    if (activeItem == null) {
      item {
        EmptyCatState(
          title = "今日はここまで。",
          description = if (uiState.activeWishes.isNotEmpty() && !showAllActive) {
            "期限が来たものはありません。「全部見直す」から今すぐ整理することもできます。"
          } else {
            "次のリマインドまで、ゆっくりしていてね。"
          },
          action = {
            if (uiState.activeWishes.isNotEmpty() && !showAllActive) {
              TextButton(onClick = { showAllActive = true }) {
                Text("全部見直すを開く")
              }
            } else {
              TextButton(onClick = onGoImport) {
                Text("スクショを追加する")
              }
            }
          },
        )
      }
    } else {
      // 上部操作バー（件数・ヘルプ・ゴミ箱）
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "YOUR TURN",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${queue.size}こ",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
              onClick = { guideVisible = !guideVisible },
              modifier = Modifier.testTag("judge_help_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = "スワイプの使い方",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FilledTonalIconButton(
              onClick = { onDecide(activeItem, WishStatus.UNNEEDED) },
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
              ),
              modifier = Modifier.testTag("judge_discard_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "もういらないにする",
              )
            }
          }
        }
      }

      // 初回チュートリアルカード
      if (guideVisible) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.bought, modifier = Modifier.size(16.dp))
                Text("買った！", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.bought)
                Text("  /  ", color = MaterialTheme.colorScheme.outline)
                Text("欲しい！", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
              }
              TextButton(
                onClick = {
                  guideVisible = false
                  onDismissGuide()
                },
                modifier = Modifier.testTag("judge_guide_dismiss"),
              ) {
                Text("わかった")
              }
            }
          }
        }
      }

      // スワイプカード本体
      item {
        val dx = offsetX.value
        val likeAlpha = (dx / 160f).coerceIn(0f, 1f)
        val boughtAlpha = (-dx / 160f).coerceIn(0f, 1f)
        val reason = ReminderSchedulerLogic.recommendationReason(activeItem, uiState.settings.lifestyle)

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .offset { IntOffset(dx.roundToInt(), 0) }
              .rotate(dx / 45f)
              .pointerInput(activeItem.id) {
                detectHorizontalDragGestures(
                  onDragEnd = {
                    val finalX = offsetX.value
                    when {
                      finalX > 220f -> triggerChoice(activeItem, WishStatus.WANTED, 900f)
                      finalX < -220f -> triggerChoice(activeItem, WishStatus.BOUGHT, -900f)
                      else -> scope.launch { offsetX.animateTo(0f, spring()) }
                    }
                  },
                  onDragCancel = {
                    scope.launch { offsetX.animateTo(0f, spring()) }
                  },
                  onHorizontalDrag = { _, dragAmount ->
                    scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                  },
                )
              }
              .testTag("judge_swipe_card"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp,
          ) {
            Box {
              Column {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                  WishImage(
                    imagePath = activeItem.imagePath,
                    contentDescription = activeItem.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                  )
                  // 欲しい！スタンプ
                  if (likeAlpha > 0.08f) {
                    Surface(
                      modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .rotate(-12f)
                        .alpha(likeAlpha),
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                      border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    ) {
                      Text(
                        text = "欲しい！",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                      )
                    }
                  }
                  // 買った！スタンプ
                  if (boughtAlpha > 0.08f) {
                    Surface(
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .rotate(12f)
                        .alpha(boughtAlpha),
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.boughtContainer.copy(alpha = 0.95f),
                      border = BorderStroke(2.dp, MaterialTheme.colorScheme.bought),
                    ) {
                      Text(
                        text = "買った！",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.bought,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                      )
                    }
                  }
                }

                Column(modifier = Modifier.padding(16.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                      Text(
                        text = activeItem.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                    activeItem.remindAt?.let {
                      Text(
                        text = "${ReminderSchedulerLogic.formatShortDate(it)} ごろ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = activeItem.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  PriceText(price = activeItem.price, hidePrices = uiState.settings.hidePrices)
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  TextButton(
                    onClick = { onOpenWish(activeItem) },
                    contentPadding = PaddingValues(0.dp),
                  ) {
                    Text("商品詳細を見る")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                  }
                }
              }

              // ドラッグ量の淡いティント
              if (abs(dx) > 12f) {
                Box(
                  modifier = Modifier
                    .matchParentSize()
                    .background(
                      if (dx > 0) MaterialTheme.colorScheme.primary.copy(alpha = (likeAlpha * 0.12f))
                      else MaterialTheme.colorScheme.bought.copy(alpha = (boughtAlpha * 0.12f)),
                    ),
                )
              }
            }
          }
        }
      }

      // アクセシブルなボタン操作（スワイプなしでも押せる）
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FilledTonalIconButton(
              onClick = { triggerChoice(activeItem, WishStatus.BOUGHT, -700f) },
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .testTag("judge_bought_button"),
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.boughtContainer,
                contentColor = MaterialTheme.colorScheme.bought,
              ),
            ) {
              Icon(Icons.Outlined.Check, contentDescription = "買った", modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("買った！", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.bought)
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FilledTonalIconButton(
              onClick = { triggerChoice(activeItem, WishStatus.WANTED, 700f) },
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .testTag("judge_wanted_button"),
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
            ) {
              Icon(Icons.Outlined.Favorite, contentDescription = "欲しい", modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("欲しい！", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
          }
        }
      }
    }
  }
}
