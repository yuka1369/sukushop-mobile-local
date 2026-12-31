package com.minamowish.frontend.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minamowish.R
import com.minamowish.backend.ReminderSchedulerLogic
import com.minamowish.frontend.ImportState
import com.minamowish.frontend.MinamoUiState
import com.minamowish.frontend.components.PageHeader
import com.minamowish.frontend.components.PriceText
import com.minamowish.frontend.components.WishImage
import com.minamowish.schema.Wish

@Composable
fun ImportScreen(
  uiState: MinamoUiState,
  onPickImages: (List<android.net.Uri>) -> Unit,
  onAddQuickText: (String, Long?, String?) -> Unit,
  onEditDraft: (Wish) -> Unit,
  onRemoveDraft: (String) -> Unit,
  onCommitDrafts: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val multiPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
  ) { uris ->
    if (uris.isNotEmpty()) onPickImages(uris)
  }
  val singlePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onPickImages(listOf(uri))
  }

  var quickText by rememberSaveable { mutableStateOf("") }
  val quickChoices = remember(uiState.settings.lifestyle) {
    ReminderSchedulerLogic.buildQuickChoices(uiState.settings.lifestyle)
  }
  var selectedChoiceIndex by rememberSaveable { mutableIntStateOf(0) }

  val currentStep = if (uiState.drafts.isNotEmpty()) 2 else 1
  val isAnalyzing = uiState.importState is ImportState.Analyzing

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.img_app_icon),
          contentDescription = stringResource(R.string.cd_app_icon),
          modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp)),
        )
        PageHeader(
          eyebrow = "COLLECT YOUR WISHES",
          title = "スクショを、ひとまとめに。",
          subtitle = "選んだ写真だけを、端末の中で読み取ります。",
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 3ステップ表示
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StepLabel(num = "1", text = "写真を選ぶ", active = currentStep == 1)
        Text("  —  ", color = MaterialTheme.colorScheme.outline)
        StepLabel(num = "2", text = "内容を確認", active = currentStep == 2)
        Text("  —  ", color = MaterialTheme.colorScheme.outline)
        StepLabel(num = "3", text = "リストに保存", active = false)
      }
    }

    // 解析中プログレス（猫ヘッドアイコン付き）
    if (uiState.importState is ImportState.Analyzing) {
      item {
        val state = uiState.importState
        val progress = if (state.total > 0) state.current.toFloat() / state.total else 0f
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.img_cat_head),
                contentDescription = null,
                modifier = Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(10.dp)),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "猫がスクショを読み取っています…",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "${state.current} / ${state.total} 枚（画像は端末の外に送りません）",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            )
          }
        }
      }
    }

    // 読み取り失敗の案内
    val importError = uiState.importState as? ImportState.Error
    if (importError != null) {
      item {
        Text(
          text = importError.message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("import_error_text"),
        )
      }
    }

    // 写真選択カード（Photo Picker：権限不要！）
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "写真を選ぶと、自動で文字を読み取ります",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "SNS の共有メニューから直接 minamo へ送ることもできます。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              multiPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            enabled = !isAnalyzing,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("import_pick_multiple_button"),
          ) {
            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("スクショをまとめて選ぶ（最大20枚）")
          }
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = {
              singlePicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            enabled = !isAnalyzing,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("import_pick_single_button"),
          ) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("1枚だけ選ぶ")
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "画像は端末の中だけで読み取り、縮小して保存します",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // 下書き確認リスト（解析後）
    if (uiState.drafts.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "${uiState.drafts.size}この候補を確認しよう",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      items(uiState.drafts, key = { it.id }) { draft ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("draft_card_${draft.id}"),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              WishImage(
                imagePath = draft.imagePath,
                contentDescription = draft.name,
                modifier = Modifier
                  .size(76.dp)
                  .clip(RoundedCornerShape(12.dp)),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = draft.category,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = draft.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                PriceText(price = draft.price, hidePrices = uiState.settings.hidePrices)
                if (draft.remindAt != null) {
                  Text(
                    text = "リマインド候補：${ReminderSchedulerLogic.formatShortDate(draft.remindAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IconButton(
                onClick = { onRemoveDraft(draft.id) },
                modifier = Modifier.testTag("draft_remove_${draft.id}"),
              ) {
                Icon(Icons.Outlined.Close, contentDescription = "除外")
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              OutlinedButton(
                onClick = { onEditDraft(draft) },
                modifier = Modifier.testTag("draft_edit_${draft.id}"),
              ) {
                Text("内容を編集・日時を選ぶ")
              }
            }
          }
        }
      }

      item {
        Button(
          onClick = onCommitDrafts,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("import_commit_drafts_button"),
        ) {
          Icon(Icons.Outlined.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("${uiState.drafts.size}こを欲しいものリストに保存")
        }
      }
    }

    // テキストからクイック登録（3択タイミングシート付き）
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.EditNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "メモやURLからクイック登録",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          OutlinedTextField(
            value = quickText,
            onValueChange = { quickText = it.take(2_000) },
            placeholder = { Text("例：新作リップ ¥3,850 期間限定 12/31まで") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("import_quick_text_input"),
          )
          Text(
            text = "いつ思い出す？（3択）",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            quickChoices.forEachIndexed { idx, choice ->
              val selected = idx == selectedChoiceIndex
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { selectedChoiceIndex = idx }
                  .testTag("quick_choice_${choice.id}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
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
          Button(
            onClick = {
              val chosen = quickChoices.getOrNull(selectedChoiceIndex)
              onAddQuickText(quickText, chosen?.remindAtMillis, chosen?.reason)
              quickText = ""
            },
            enabled = quickText.isNotBlank() && !isAnalyzing,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("import_quick_add_button"),
          ) {
            Text("この内容でリストに追加")
          }
        }
      }
    }
  }
}

@Composable
private fun StepLabel(num: String, text: String, active: Boolean) {
  Text(
    text = "$num $text",
    style = MaterialTheme.typography.labelSmall.copy(
      fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
    ),
    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
  )
}
