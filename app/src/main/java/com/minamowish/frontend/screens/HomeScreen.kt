package com.minamowish.frontend.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.minamowish.backend.GenreClassifier
import com.minamowish.backend.ReminderSchedulerLogic
import com.minamowish.frontend.MinamoUiState
import com.minamowish.frontend.components.CatRoomHero
import com.minamowish.frontend.components.EmptyCatState
import com.minamowish.frontend.components.GenreChips
import com.minamowish.frontend.components.PageHeader
import com.minamowish.frontend.components.WishCard
import com.minamowish.schema.Wish

@Composable
fun HomeScreen(
  uiState: MinamoUiState,
  onOpenWish: (Wish) -> Unit,
  onGoImport: () -> Unit,
  onGoWishlist: () -> Unit,
  onGoJudge: () -> Unit,
  onGoDiagnosis: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedGenre by remember { mutableStateOf("すべて") }
  val availableGenres = remember(uiState.wishes) {
    GenreClassifier.categories.filter { cat -> uiState.wishes.any { it.category == cat } }
  }
  val filteredShots = remember(uiState.wishes, selectedGenre) {
    if (selectedGenre == "すべて") uiState.wishes
    else uiState.wishes.filter { it.category == selectedGenre }
  }
  val activeSpotlight = uiState.spotlightItems.let { list ->
    if (list.isNotEmpty()) list[uiState.spotlightIndex % list.size] else null
  }
  val spotlightReason = remember(activeSpotlight, uiState.settings.lifestyle) {
    activeSpotlight?.let {
      ReminderSchedulerLogic.recommendationReason(it, uiState.settings.lifestyle)
    }
  }
  val dueCount = uiState.dueWishes.size

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      PageHeader(
        eyebrow = "YOUR LITTLE WISHES",
        title = "欲しい！を、忘れない。",
        subtitle = "スクショから、欲しかったものをまとめよう。",
      )
    }

    // 猫のおへや＋吹き出しスポットライト
    item {
      CatRoomHero(
        totalCount = uiState.wishes.size,
        spotlightItems = uiState.spotlightItems,
        spotlightIndex = uiState.spotlightIndex,
        reason = spotlightReason,
        onOpenWish = onOpenWish,
        onAddClick = onGoImport,
      )
    }

    // 今日のジャッジ通知バナー（ある場合）
    if (dueCount > 0) {
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onGoJudge)
            .testTag("home_due_banner"),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "今日のジャッジが ${dueCount}こ あります",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = "スワイプで「買った！／欲しい！」を決めよう",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // 生活スタイル診断の案内（まだ未回答の場合）
    if (!uiState.settings.lifestyle.isCompleted) {
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onGoDiagnosis)
            .testTag("home_diagnosis_card"),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "まずは5つの質問でタイミング調整",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "給料日や通知の時間帯を教えてね（あとで変更可）",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // ジャンルチップ
    if (availableGenres.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "ジャンルから探す",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            TextButton(onClick = onGoWishlist, modifier = Modifier.testTag("home_see_all_button")) {
              Text("すべて見る")
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
            }
          }
          GenreChips(
            genres = availableGenres,
            selected = selectedGenre,
            onSelect = { selectedGenre = it },
          )
        }
      }
    }

    // スクショした一覧（2列グリッド）
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "スクショした写真",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "全${filteredShots.size}件",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (filteredShots.isEmpty()) {
      item {
        EmptyCatState(
          title = "まだ何も登録されていません",
          description = "気になる商品のスクショを追加すると、商品名や価格を自動で整理します。",
          action = {
            Button(
              onClick = onGoImport,
              modifier = Modifier.testTag("home_empty_add_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("スクショを追加する")
            }
          },
        )
      }
    } else {
      val rows = filteredShots.take(8).chunked(2)
      items(rows.size) { rowIndex ->
        val row = rows[rowIndex]
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          row.forEach { wish ->
            Box(modifier = Modifier.weight(1f)) {
              WishCard(
                wish = wish,
                hidePrices = uiState.settings.hidePrices,
                onClick = { onOpenWish(wish) },
              )
            }
          }
          if (row.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}
