package com.minamowish.frontend.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minamowish.R
import com.minamowish.frontend.theme.MintBright
import com.minamowish.frontend.theme.brandInk
import com.minamowish.frontend.theme.cardBorder
import com.minamowish.frontend.theme.catPortraitContainer
import com.minamowish.frontend.theme.diagnosisGlow
import com.minamowish.frontend.theme.progressTrack
import com.minamowish.frontend.theme.selectedOptionBorder
import com.minamowish.schema.LifestyleProfile
import kotlin.math.max

private data class DiagnosisQuestion(
  val title: String,
  val hint: String,
  val multiSelect: Boolean = false,
  val label: String? = null,
  val options: List<String>,
  val extraLabel: String? = null,
  val extraOptions: List<String> = emptyList(),
)

private val diagnosisQuestions = listOf(
  DiagnosisQuestion(
    title = "お給料日はいつごろ？",
    hint = "「お給料が入った今がチャンス」などの声かけに使います。",
    options = listOf("1日", "5日", "10日", "15日", "20日", "25日", "月末", "決まっていない"),
  ),
  DiagnosisQuestion(
    title = "よく見るジャンルは？",
    hint = "複数選べます。\n気になるジャンルの声かけに使います。",
    multiSelect = true,
    options = listOf(
      "ファッション",
      "コスメ",
      "暮らし",
      "文具・ガジェット",
      "本",
      "推し活",
      "音楽",
      "その他",
    ),
  ),
  DiagnosisQuestion(
    title = "「ちょっとお高め」は、いくらから？",
    hint = "これより高いものは、お給料日に合わせておすすめします。",
    options = listOf("3,000円〜", "5,000円〜", "10,000円〜", "30,000円〜"),
  ),
  DiagnosisQuestion(
    title = "お買いもので、ついやりがちなのは？",
    hint = "声かけの向きを、あなたに合わせます。",
    options = listOf(
      "勢いで買って後悔する",
      "期間限定を買い逃す",
      "迷いすぎて買えない",
      "買ったのを忘れてまた買う",
    ),
  ),
  DiagnosisQuestion(
    title = "お知らせはいつ・どのくらい？",
    hint = "多すぎると感じたら、あとから変えられます。",
    label = "時間帯",
    options = listOf("朝（6〜11時）", "昼（11〜18時）", "夜（18〜22時）"),
    extraLabel = "ペース",
    extraOptions = listOf("毎日", "週に数回", "期限やお給料日のときだけ"),
  ),
)

@Composable
fun DiagnosisScreen(
  initial: LifestyleProfile,
  editing: Boolean,
  onBack: (() -> Unit)? = null,
  onComplete: (LifestyleProfile) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (editing && onBack != null) {
    BackHandler(onBack = onBack)
  }

  var step by rememberSaveable { mutableIntStateOf(0) }
  var profile by rememberSaveable(initial) { mutableStateOf(initial) }

  val glowColor = MaterialTheme.colorScheme.diagnosisGlow
  val bgColor = MaterialTheme.colorScheme.background

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(bgColor)
      .drawBehind {
        val radius = max(size.width * 0.95f, size.height * 0.38f)
        drawRect(
          brush = Brush.radialGradient(
            colors = listOf(glowColor, Color.Transparent),
            center = Offset(size.width * 0.5f, 0f),
            radius = radius,
          ),
        )
      }
      .then(if (!editing) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(
          start = 16.dp,
          end = 16.dp,
          top = if (editing) 16.dp else 32.dp,
          bottom = 32.dp,
        ),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp)
          .testTag("diagnosis_card"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.cardBorder),
        shadowElevation = 4.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 26.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (editing && onBack != null) {
            Row(modifier = Modifier.fillMaxWidth()) {
              TextButton(
                onClick = onBack,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("diagnosis_back_settings"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "設定に戻る",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
          }

          // 丸い黒猫ポートレート（#def8f5 + 白リング）
          Surface(
            modifier = Modifier.size(104.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.catPortraitContainer,
            border = BorderStroke(5.dp, MaterialTheme.colorScheme.surface),
            shadowElevation = 6.dp,
          ) {
            Image(
              painter = painterResource(R.drawable.img_cat_portrait),
              contentDescription = stringResource(R.string.cd_cat_portrait),
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "A LITTLE ABOUT YOUR ROUTINE",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (editing) "生活スタイルを見直そう。" else "あなたのことを、少しだけ。",
            style = MaterialTheme.typography.headlineMedium.copy(
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (editing) {
              "回答はいつでも変更できます。"
            } else {
              "5つの質問から、声をかける\nタイミングと理由を考えます。"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(20.dp))

          // 進捗バー
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "QUESTION ${step + 1} / ${diagnosisQuestions.size}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
              ),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
              modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.progressTrack),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth((step + 1).toFloat() / diagnosisQuestions.size)
                  .clip(RoundedCornerShape(9.dp))
                  .background(MintBright),
              )
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          // 質問本文（ステップ切り替えアニメーション）
          AnimatedContent(
            targetState = step,
            transitionSpec = {
              val dir = if (targetState >= initialState) 1 else -1
              (slideInHorizontally(tween(220)) { it / 6 * dir } + fadeIn(tween(180))) togetherWith
                (slideOutHorizontally(tween(180)) { -it / 6 * dir } + fadeOut(tween(150)))
            },
            label = "diagnosis_step",
            modifier = Modifier.fillMaxWidth(),
          ) { currentStep ->
            val question = diagnosisQuestions[currentStep]
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.Start,
            ) {
              Text(
                text = "0${currentStep + 1}",
                style = MaterialTheme.typography.labelLarge.copy(
                  letterSpacing = 1.4.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = question.title,
                style = MaterialTheme.typography.titleLarge.copy(
                  fontSize = 20.sp,
                  fontWeight = FontWeight.Bold,
                  lineHeight = 28.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(5.dp))
              Text(
                text = question.hint,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (question.label != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                  text = question.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.brandInk,
                )
                Spacer(modifier = Modifier.height(8.dp))
              } else {
                Spacer(modifier = Modifier.height(14.dp))
              }

              OptionGrid(
                options = question.options,
                isSelected = { option ->
                  when (currentStep) {
                    0 -> profile.payday == option
                    1 -> option in profile.favoriteGenres
                    2 -> profile.treatPrice == option
                    3 -> profile.habit == option
                    else -> profile.reminderTime == option
                  }
                },
                onSelect = { option ->
                  profile = when (currentStep) {
                    0 -> profile.copy(payday = option)
                    1 -> {
                      val next = if (option in profile.favoriteGenres) {
                        profile.favoriteGenres - option
                      } else {
                        profile.favoriteGenres + option
                      }
                      profile.copy(favoriteGenres = next)
                    }
                    2 -> profile.copy(treatPrice = option)
                    3 -> profile.copy(habit = option)
                    else -> profile.copy(reminderTime = option)
                  }
                },
              )

              if (question.extraLabel != null && question.extraOptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                  text = question.extraLabel,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.brandInk,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OptionGrid(
                  options = question.extraOptions,
                  isSelected = { option -> profile.reminderPace == option },
                  onSelect = { option -> profile = profile.copy(reminderPace = option) },
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(22.dp))

          // 戻る / 次へ・完了ボタン
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (step > 0) {
              OutlinedButton(
                onClick = { step-- },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .widthIn(min = 104.dp)
                  .testTag("diagnosis_prev_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("戻る", style = MaterialTheme.typography.labelLarge)
              }
            } else {
              Spacer(modifier = Modifier.width(1.dp))
            }

            if (step < diagnosisQuestions.lastIndex) {
              Button(
                onClick = { step++ },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MintBright,
                  contentColor = Color.White,
                ),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .widthIn(min = 116.dp)
                  .testTag("diagnosis_next_button"),
              ) {
                Text("次へ", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              }
            } else {
              Button(
                onClick = { onComplete(profile.copy(isCompleted = true)) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MintBright,
                  contentColor = Color.White,
                ),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .widthIn(min = 136.dp)
                  .testTag("diagnosis_complete_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.AutoAwesome,
                  contentDescription = null,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (editing) "回答を保存" else "ホームへ進む",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }

      if (!editing) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "回答は端末の中にだけ保存します。\nあとから「設定」で見直せます。",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, lineHeight = 18.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun OptionGrid(
  options: List<String>,
  isSelected: (String) -> Boolean,
  onSelect: (String) -> Unit,
) {
  val rows = options.chunked(2)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    rows.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        row.forEach { option ->
          val selected = isSelected(option)
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 50.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelect(option) }
              .testTag("diagnosis_option_$option"),
            shape = RoundedCornerShape(14.dp),
            color = if (selected) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
              width = 1.5.dp,
              color = if (selected) {
                MaterialTheme.colorScheme.selectedOptionBorder
              } else {
                MaterialTheme.colorScheme.outline
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = option,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 13.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  lineHeight = 18.sp,
                ),
                color = if (selected) {
                  MaterialTheme.colorScheme.brandInk
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
              )
              if (selected) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Outlined.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.brandInk,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
          }
        }
        if (row.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}
