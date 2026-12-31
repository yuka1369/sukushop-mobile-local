package com.minamowish.frontend.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minamowish.R
import com.minamowish.schema.LifestyleProfile

private data class DiagnosisQuestion(
  val title: String,
  val hint: String,
  val multiSelect: Boolean,
  val options: List<String>,
)

private val diagnosisQuestions = listOf(
  DiagnosisQuestion(
    title = "お給料日はいつごろ？",
    hint = "お買いものを考えるタイミングの参考にします。",
    multiSelect = false,
    options = listOf("1日", "5日", "10日", "15日", "20日", "25日", "月末", "決まっていない"),
  ),
  DiagnosisQuestion(
    title = "よく見るジャンルは？",
    hint = "複数選べます。後から変更できます。",
    multiSelect = true,
    options = listOf("ファッション", "コスメ", "暮らし", "ガジェット", "本・文具", "その他"),
  ),
  DiagnosisQuestion(
    title = "お買いものはどんなスタイル？",
    hint = "思い出すきっかけを考えるための質問です。",
    multiSelect = false,
    options = listOf("ネットで見ることが多い", "お店で見ることが多い", "どちらも同じくらい"),
  ),
  DiagnosisQuestion(
    title = "買うものを考えることが多いのは？",
    hint = "無理のないタイミングを一緒に探します。",
    multiSelect = false,
    options = listOf("給料日のあと", "月の真ん中", "月末ごろ", "特に決まっていない"),
  ),
  DiagnosisQuestion(
    title = "お知らせを見るならいつがいい？",
    hint = "お知らせを届ける時間帯に使います。",
    multiSelect = false,
    options = listOf("朝（6〜11時）", "昼（11〜18時）", "夜（18〜22時）"),
  ),
)

@Composable
fun DiagnosisScreen(
  initial: LifestyleProfile,
  onBack: () -> Unit,
  onComplete: (LifestyleProfile) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var step by rememberSaveable { mutableIntStateOf(0) }
  var profile by rememberSaveable(initial) { mutableStateOf(initial) }
  val question = diagnosisQuestions[step]

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("戻る")
      }
    }

    Box(
      modifier = Modifier
        .size(84.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(R.drawable.img_cat_portrait),
        contentDescription = stringResource(R.string.cd_cat_portrait),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text("A LITTLE ABOUT YOUR ROUTINE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "あなたのことを、少しだけ。",
      style = MaterialTheme.typography.headlineMedium,
      textAlign = TextAlign.Center,
    )
    Text(
      text = "5つの質問から、思い出すタイミングを考えます。",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(18.dp))
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("QUESTION ${step + 1} / 5", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          LinearProgressIndicator(
            progress = { (step + 1) / 5f },
            modifier = Modifier
              .weight(1f)
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "0${step + 1}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(text = question.title, style = MaterialTheme.typography.titleLarge)
        Text(
          text = question.hint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))

        val rows = question.options.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rows.forEach { row ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              row.forEach { option ->
                val selected = when (step) {
                  0 -> profile.payday == option
                  1 -> option in profile.favoriteGenres
                  2 -> profile.shoppingStyle == option
                  3 -> profile.budgetTiming == option
                  else -> profile.reminderTime == option
                }
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      profile = when (step) {
                        0 -> profile.copy(payday = option)
                        1 -> {
                          val next = if (option in profile.favoriteGenres) {
                            profile.favoriteGenres - option
                          } else {
                            profile.favoriteGenres + option
                          }
                          profile.copy(favoriteGenres = next)
                        }
                        2 -> profile.copy(shoppingStyle = option)
                        3 -> profile.copy(budgetTiming = option)
                        else -> profile.copy(reminderTime = option)
                      }
                    }
                    .testTag("diagnosis_option_${option}"),
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                  ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = option,
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      ),
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                      Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }
              if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          if (step > 0) {
            OutlinedButton(onClick = { step-- }) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("戻る")
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }

          if (step < 4) {
            Button(
              onClick = { step++ },
              modifier = Modifier.testTag("diagnosis_next_button"),
            ) {
              Text("次へ")
              Spacer(modifier = Modifier.width(4.dp))
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          } else {
            Button(
              onClick = { onComplete(profile.copy(isCompleted = true)) },
              modifier = Modifier.testTag("diagnosis_complete_button"),
            ) {
              Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("回答を保存")
            }
          }
        }
      }
    }
  }
}
