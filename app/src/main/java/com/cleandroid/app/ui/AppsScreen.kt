package com.cleandroid.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cleandroid.app.data.StorageSnapshot
import com.cleandroid.app.data.formatBytes

@Composable
fun AppsScreen(
    snapshot: StorageSnapshot?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onOpenApp: (String) -> Unit,
) {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var showSystem by rememberSaveable { mutableStateOf(false) }

    val apps = remember(snapshot, sort, showSystem) {
        val base = snapshot?.apps?.filter { showSystem || !it.isSystem } ?: emptyList()
        when (sort) {
            0 -> base.sortedByDescending { it.cacheBytes }
            1 -> base.sortedByDescending { it.dataBytes }
            else -> base.sortedByDescending { it.totalBytes }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "Приложения",
                subtitle = "Кэш, данные и размер APK",
                action = {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
                        }
                    }
                },
            )
        }

        item {
            InfoCard(
                icon = Icons.Rounded.Info,
                title = "Как освободить место",
                text = "Нажмите на приложение и выберите «Очистить кэш» или «Удалить». Кэш чужих приложений Android не даёт стирать из другого приложения — только через их экран настроек.",
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = sort == 0,
                    onClick = { sort = 0 },
                    label = { Text("По кэшу") },
                )
                FilterChip(
                    selected = sort == 1,
                    onClick = { sort = 1 },
                    label = { Text("По данным") },
                )
                FilterChip(
                    selected = sort == 2,
                    onClick = { sort = 2 },
                    label = { Text("По размеру") },
                )
                FilterChip(
                    selected = showSystem,
                    onClick = { showSystem = !showSystem },
                    label = { Text("Системные") },
                )
            }
        }

        if (snapshot == null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                }
            }
        } else if (apps.isEmpty()) {
            item { EmptyState("Список пуст. Проверьте доступ к статистике использования.") }
        } else {
            items(apps, key = { it.packageName }) { app ->
                AppRow(
                    app = app,
                    onClick = { onOpenApp(app.packageName) },
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatBytes(
                                when (sort) {
                                    0 -> app.cacheBytes
                                    1 -> app.dataBytes
                                    else -> app.totalBytes
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = when (sort) {
                                0 -> "кэш"
                                1 -> "данные"
                                else -> "всего"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (apps.isNotEmpty()) {
            item {
                Text(
                    text = "Показано ${apps.size} приложений",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
