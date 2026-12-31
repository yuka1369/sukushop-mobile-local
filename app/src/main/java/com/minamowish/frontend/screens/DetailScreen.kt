package com.minamowish.frontend.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.minamowish.backend.GenreClassifier
import com.minamowish.backend.ReminderSchedulerLogic
import com.minamowish.frontend.components.EmptyCatState
import com.minamowish.frontend.components.PageHeader
import com.minamowish.frontend.components.WishImage
import com.minamowish.schema.LifestyleProfile
import com.minamowish.schema.RepeatCycle
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus
import com.minamowish.schema.sanitizeHttpUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
  wish: Wish,
  lifestyle: LifestyleProfile,
  onBack: () -> Unit,
  onSave: (Wish) -> Unit,
  onDelete: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val uriHandler = LocalUriHandler.current

  var name by rememberSaveable(wish.id) { mutableStateOf(wish.name) }
  var brand by rememberSaveable(wish.id) { mutableStateOf(wish.brand.orEmpty()) }
  var category by rememberSaveable(wish.id) { mutableStateOf(wish.category) }
  var priceText by rememberSaveable(wish.id) { mutableStateOf(wish.price?.toString().orEmpty()) }
  var shop by rememberSaveable(wish.id) { mutableStateOf(wish.shop.orEmpty()) }
  var url by rememberSaveable(wish.id) { mutableStateOf(wish.url.orEmpty()) }
  var description by rememberSaveable(wish.id) { mutableStateOf(wish.description) }
  var remindAt by rememberSaveable(wish.id) { mutableStateOf(wish.remindAt) }
  var reminderReason by rememberSaveable(wish.id) { mutableStateOf(wish.reminderReason) }
  var repeat by rememberSaveable(wish.id) { mutableStateOf(wish.repeat) }
  var status by rememberSaveable(wish.id) { mutableStateOf(wish.status) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var categoryMenuExpanded by remember { mutableStateOf(false) }

  val quickChoices = remember(lifestyle, wish.limitedUntil) {
    ReminderSchedulerLogic.buildQuickChoices(lifestyle, wish.limitedUntil)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      TextButton(
        onClick = onBack,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.testTag("detail_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(if (wish.isDraft) "取り込み結果に戻る" else "戻る")
      }
    }

    item {
      PageHeader(
        eyebrow = "A LITTLE CLOSER LOOK",
        title = if (wish.isDraft) "見つけたものを確認しよう" else "この「欲しい」を詳しく",
        subtitle = "読み取り結果が違っていたら、ここで直せます。",
      )
    }

    // 画像プレビューカード
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(1.25f)
              .padding(8.dp)
              .clip(RoundedCornerShape(12.dp)),
          ) {
            WishImage(
              imagePath = wish.imagePath,
              contentDescription = wish.name,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
          }
          val safeLink = sanitizeHttpUrl(url)
          if (safeLink != null) {
            OutlinedButton(
              onClick = { runCatching { uriHandler.openUri(safeLink) } },
              modifier = Modifier
                .padding(bottom = 12.dp)
                .testTag("detail_open_url_button"),
            ) {
              Text("購入先を開く")
              Spacer(modifier = Modifier.width(4.dp))
              Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          }
        }
      }
    }

    // 手動編集保護バッジ（v6設計）
    if (wish.editedFields.isNotEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Shield,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "自分で直した項目：${wish.editedFields.size}こ",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    // 商品情報フォーム
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("商品について", style = MaterialTheme.typography.titleMedium)

          OutlinedTextField(
            value = name,
            onValueChange = {
              name = it.take(100)
              errorText = null
            },
            label = { Text("商品名（必須）") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("detail_name_input"),
          )

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = brand,
              onValueChange = { brand = it },
              label = { Text("ブランド") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = priceText,
              onValueChange = { priceText = it.filter { ch -> ch in '0'..'9' }.take(9) },
              label = { Text("価格（円）") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier
                .weight(1f)
                .testTag("detail_price_input"),
            )
          }

          ExposedDropdownMenuBox(
            expanded = categoryMenuExpanded,
            onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded },
          ) {
            OutlinedTextField(
              value = category,
              onValueChange = {},
              readOnly = true,
              label = { Text("ジャンル") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
              modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
              expanded = categoryMenuExpanded,
              onDismissRequest = { categoryMenuExpanded = false },
            ) {
              GenreClassifier.categories.forEach { cat ->
                DropdownMenuItem(
                  text = { Text(cat) },
                  onClick = {
                    category = cat
                    categoryMenuExpanded = false
                  },
                )
              }
            }
          }

          OutlinedTextField(
            value = shop,
            onValueChange = { shop = it },
            label = { Text("販売元・ショップ名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = url,
            onValueChange = {
              url = it
              errorText = null
            },
            label = { Text("購入先 URL（http / https）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(2_000) },
            label = { Text("メモ") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    // いつ思い出す？（3択タイミングシート＋繰り返し・状態）
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("いつ思い出す？", style = MaterialTheme.typography.titleMedium)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            quickChoices.forEach { choice ->
              val selected = remindAt != null && kotlin.math.abs(remindAt!! - choice.remindAtMillis) < 3_600_000L
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    remindAt = choice.remindAtMillis
                    reminderReason = choice.reason
                  }
                  .testTag("detail_choice_${choice.id}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
              ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                  Text(
                    text = choice.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                  Text(
                    text = choice.subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          if (remindAt != null) {
            Text(
              text = "現在の予定：${ReminderSchedulerLogic.formatShortDate(remindAt!!)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Text("繰り返し", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            RepeatCycle.entries.forEach { cycle ->
              FilterChip(
                selected = repeat == cycle,
                onClick = { repeat = cycle },
                label = { Text(cycle.label) },
              )
            }
          }

          Text("状態", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            WishStatus.entries.forEach { st ->
              FilterChip(
                selected = status == st,
                onClick = { status = st },
                label = { Text(st.label) },
              )
            }
          }
        }
      }
    }

    if (errorText != null) {
      item {
        Text(
          text = errorText!!,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }

    // 保存・削除ボタン
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onDelete != null && !wish.isDraft) {
          TextButton(
            onClick = onDelete,
            modifier = Modifier.testTag("detail_delete_button"),
          ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("削除", color = MaterialTheme.colorScheme.error)
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onBack) {
          Text("キャンセル")
        }
        Button(
          onClick = {
            if (name.trim().isEmpty()) {
              errorText = "商品名を入力してください。"
              return@Button
            }
            if (url.isNotBlank() && sanitizeHttpUrl(url) == null) {
              errorText = "購入先URLは http:// または https:// で始めてください。"
              return@Button
            }
            onSave(
              wish.copy(
                name = name.trim(),
                brand = brand.trim().ifEmpty { null },
                category = category,
                price = priceText.toLongOrNull(),
                shop = shop.trim().ifEmpty { null },
                url = sanitizeHttpUrl(url),
                description = description.trim(),
                remindAt = remindAt,
                reminderReason = reminderReason,
                repeat = repeat,
                status = status,
              ),
            )
          },
          modifier = Modifier.testTag("detail_save_button"),
        ) {
          Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (wish.isDraft) "反映" else "保存")
        }
      }
    }
  }
}

/** 通知を開いたときに、対象がすでに削除されていた場合の画面 */
@Composable
fun MissingWishScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
  Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
    EmptyCatState(
      title = "この「欲しい」は見つかりません",
      description = "すでに削除されたか、整理されたようです。",
      action = { OutlinedButton(onClick = onBack) { Text("戻る") } },
    )
  }
}
