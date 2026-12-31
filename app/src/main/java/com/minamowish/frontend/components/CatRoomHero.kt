package com.minamowish.frontend.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minamowish.R
import com.minamowish.backend.RoomLevel
import com.minamowish.schema.Wish

/**
 * ホーム画面の主役「猫のおへや」ヒーローカード。
 * 登録数が増えるとおへや Lv. が上がり、観葉植物・ガーランド・王冠などが Canvas で増えていく。
 */
@Composable
fun CatRoomHero(
  totalCount: Int,
  spotlightItems: List<Wish>,
  spotlightIndex: Int,
  reason: String?,
  onOpenWish: (Wish) -> Unit,
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val level = RoomLevel.levelFor(totalCount)
  val nextItem = RoomLevel.nextItemFor(totalCount)
  val activeWish = if (spotlightItems.isNotEmpty()) {
    spotlightItems[spotlightIndex % spotlightItems.size]
  } else {
    null
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(212.dp),
    ) {
      // 背景の猫の部屋イラスト
      Image(
        painter = painterResource(R.drawable.img_room),
        contentDescription = stringResource(R.string.cd_cat_room),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      // おへや Lv. に応じて増える小物（Canvas描画）
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val strokeColor = Color(0xFF3A3A3A)

        // Lv.3+: 上部ガーランド
        if (level >= 3) {
          val garland = Path().apply {
            moveTo(w * 0.04f, h * 0.06f)
            quadraticTo(w * 0.45f, h * 0.22f, w * 0.86f, h * 0.06f)
          }
          drawPath(garland, color = strokeColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
          val flagColors = listOf(Color(0xFFF0C9B8), Color(0xFFB8D6CF), Color(0xFFF2DC9B), Color(0xFFC9C3E6))
          for (i in 0..5) {
            val t = 0.14f + i * 0.12f
            val x = w * t
            val y = h * (0.06f + 0.12f * (1f - (2f * t - 1f) * (2f * t - 1f)))
            val flag = Path().apply {
              moveTo(x - 10f, y)
              lineTo(x + 10f, y)
              lineTo(x, y + 18f)
              close()
            }
            drawPath(flag, color = flagColors[i % flagColors.size])
            drawPath(flag, color = strokeColor, style = Stroke(width = 2f))
          }
        }

        // Lv.1+: 左下の観葉植物
        if (level >= 1) {
          val px = w * 0.09f
          val py = h * 0.85f
          val pot = Path().apply {
            moveTo(px - 18f, py - 24f)
            lineTo(px + 18f, py - 24f)
            lineTo(px + 12f, py + 8f)
            lineTo(px - 12f, py + 8f)
            close()
          }
          drawPath(pot, color = Color(0xFFD9A07A))
          drawPath(pot, color = strokeColor, style = Stroke(width = 2.4f))
          drawCircle(color = Color(0xFF8FBF8A), radius = 14f, center = Offset(px - 10f, py - 34f))
          drawCircle(color = Color(0xFFA9D19A), radius = 15f, center = Offset(px + 10f, py - 36f))
          drawCircle(color = Color(0xFF7FB07C), radius = 14f, center = Offset(px, py - 46f))
        }

        // Lv.5: 猫のおうかん
        if (level >= 5) {
          val cx = w * 0.64f
          val cy = h * 0.25f
          val crown = Path().apply {
            moveTo(cx - 18f, cy + 8f)
            lineTo(cx - 22f, cy - 12f)
            lineTo(cx - 8f, cy - 2f)
            lineTo(cx, cy - 18f)
            lineTo(cx + 8f, cy - 2f)
            lineTo(cx + 22f, cy - 12f)
            lineTo(cx + 18f, cy + 8f)
            close()
          }
          drawPath(crown, color = Color(0xFFF4CD5C))
          drawPath(crown, color = strokeColor, style = Stroke(width = 2.4f))
        }
      }

      // 左上：吹き出しスポットライト（タップで詳細または追加へ）
      Surface(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(start = 12.dp, top = 14.dp, end = 128.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .clickable {
            if (activeWish != null) onOpenWish(activeWish) else onAddClick()
          }
          .testTag("spotlight_bubble"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          SpotlightBadge(text = "いま考えているのは…")
          Spacer(modifier = Modifier.height(6.dp))
          AnimatedContent(
            targetState = activeWish,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "spotlight_wish",
          ) { wish ->
            if (wish != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                WishImage(
                  imagePath = wish.imagePath,
                  contentDescription = wish.name,
                  modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = wish.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = reason ?: wish.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
              }
            } else {
              Text(
                text = "写真を追加して、猫に教えてあげよう。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (spotlightItems.size > 1) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              repeat(spotlightItems.size.coerceAtMost(5)) { idx ->
                val active = idx == (spotlightIndex % spotlightItems.size)
                Box(
                  modifier = Modifier
                    .height(5.dp)
                    .width(if (active) 14.dp else 5.dp)
                    .clip(CircleShape)
                    .background(
                      if (active) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                    ),
                )
              }
            }
          }
        }
      }

      // 左下：おへや Lv. バッジ
      Surface(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(12.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable(onClick = onAddClick)
          .testTag("room_level_badge"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "おへや Lv.$level",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (nextItem != null) "あと${nextItem.need - totalCount}枚で${nextItem.name}" else "家具がそろったよ",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
