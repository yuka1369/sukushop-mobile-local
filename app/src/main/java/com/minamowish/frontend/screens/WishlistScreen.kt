package com.minamowish.frontend.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.minamowish.backend.GenreClassifier
import com.minamowish.frontend.MinamoUiState
import com.minamowish.frontend.components.EmptyCatState
import com.minamowish.frontend.components.GenreChips
import com.minamowish.frontend.components.PageHeader
import com.minamowish.frontend.components.WishCard
import com.minamowish.schema.Wish
import com.minamowish.schema.WishStatus

private enum class StatusFilter(val label: String) {
  ACTIVE("欲しい"),
  BOUGHT("買った"),
  UNNEEDED("もういらない"),
  ALL("すべて"),
}

private enum class SortMode(val label: String) {
  NEWEST("追加順"),
  PRICE_LOW("安い順"),
  REMIND("リマインド順"),
}

@Composable
fun WishlistScreen(
  uiState: MinamoUiState,
  onOpenWish: (Wish) -> Unit,
  onGoImport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var query by rememberSaveable { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf(StatusFilter.ACTIVE) }
  var selectedGenre by remember { mutableStateOf("すべて") }
  var sortMode by remember { mutableStateOf(SortMode.NEWEST) }
  var sortMenuExpanded by remember { mutableStateOf(false) }

  val filtered = remember(uiState.wishes, query, statusFilter, selectedGenre, sortMode) {
    val q = query.trim().lowercase()
    uiState.wishes
      .filter { wish ->
        val matchesStatus = when (statusFilter) {
          StatusFilter.ACTIVE -> wish.isActive
          StatusFilter.BOUGHT -> wish.status == WishStatus.BOUGHT
          StatusFilter.UNNEEDED -> wish.status == WishStatus.UNNEEDED
          StatusFilter.ALL -> true
        }
        val matchesGenre = selectedGenre == "すべて" || wish.category == selectedGenre
        val matchesQuery = q.isEmpty() ||
          listOf(wish.name, wish.brand.orEmpty(), wish.description, wish.rawOcrText)
            .any { it.lowercase().contains(q) }
        matchesStatus && matchesGenre && matchesQuery
      }
      .let { list ->
        when (sortMode) {
          SortMode.NEWEST -> list.sortedByDescending { it.createdAt }
          SortMode.PRICE_LOW -> list.sortedBy { it.price ?: Long.MAX_VALUE }
          SortMode.REMIND -> list.sortedBy { it.remindAt ?: Long.MAX_VALUE }
        }
      }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      PageHeader(
        eyebrow = "MY WISHLIST",
        title = "わたしの、欲しいもの。",
        subtitle = "好きなものも、迷っているものも。ゆっくり整理しよう。",
      )
    }

    // 検索バー＋並び替え
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("商品名・ブランドで検索") },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("wishlist_search_input"),
        )
        Box {
          OutlinedButton(
            onClick = { sortMenuExpanded = true },
            modifier = Modifier
              .heightIn(min = 52.dp)
              .testTag("wishlist_sort_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "並び替え", modifier = Modifier.size(18.dp))
          }
          DropdownMenu(
            expanded = sortMenuExpanded,
            onDismissRequest = { sortMenuExpanded = false },
          ) {
            SortMode.entries.forEach { mode ->
              DropdownMenuItem(
                text = { Text(mode.label) },
                onClick = {
                  sortMode = mode
                  sortMenuExpanded = false
                },
              )
            }
          }
        }
      }
    }

    // 状態フィルタ
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        StatusFilter.entries.forEach { filter ->
          val count = when (filter) {
            StatusFilter.ACTIVE -> uiState.wishes.count { it.isActive }
            StatusFilter.BOUGHT -> uiState.wishes.count { it.status == WishStatus.BOUGHT }
            StatusFilter.UNNEEDED -> uiState.wishes.count { it.status == WishStatus.UNNEEDED }
            StatusFilter.ALL -> uiState.wishes.size
          }
          FilterChip(
            selected = statusFilter == filter,
            onClick = { statusFilter = filter },
            label = { Text("${filter.label} $count", maxLines = 1) },
            modifier = Modifier.testTag("wishlist_filter_${filter.name.lowercase()}"),
          )
        }
      }
    }

    // ジャンル絞り込み
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GenreChips(
          genres = GenreClassifier.categories,
          selected = selectedGenre,
          onSelect = { selectedGenre = it },
        )
        Text(
          text = "${filtered.size}このアイテム（${sortMode.label}）",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp),
        )
      }
    }

    if (filtered.isEmpty()) {
      item {
        EmptyCatState(
          title = "ここには、まだ何もないみたい。",
          description = "検索条件を変えるか、新しいスクショを追加してね。",
          action = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (query.isNotEmpty() || selectedGenre != "すべて" || statusFilter != StatusFilter.ALL) {
                TextButton(
                  onClick = {
                    query = ""
                    selectedGenre = "すべて"
                    statusFilter = StatusFilter.ALL
                  },
                ) {
                  Text("絞り込みを解除")
                }
              }
              TextButton(onClick = onGoImport, modifier = Modifier.testTag("wishlist_empty_add_button")) {
                Text("スクショを追加")
              }
            }
          },
        )
      }
    } else {
      val rows = filtered.chunked(2)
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
