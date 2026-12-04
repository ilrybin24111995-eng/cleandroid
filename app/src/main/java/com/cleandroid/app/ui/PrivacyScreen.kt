package com.cleandroid.app.ui

import android.Manifest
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cleandroid.app.data.PermissionGroup
import com.cleandroid.app.data.PermissionScanner
import com.cleandroid.app.data.StorageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PrivacyScreen(
    snapshot: StorageSnapshot?,
    onOpenAdSettings: () -> Unit,
) {
    val context = LocalContext.current
    var groups by remember { mutableStateOf<List<PermissionGroup>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(snapshot) {
        if (snapshot == null) {
            loading = true
            return@LaunchedEffect
        }
        loading = true
        groups = withContext(Dispatchers.IO) {
            PermissionScanner(context).scan(snapshot.apps)
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "Приватность",
                subtitle = "Рекламный ID и доступ к данным",
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdsClick,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Рекламный ID",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Уникальный идентификатор, по которому рекламные сети связывают вас между приложениями. Его можно сбросить или удалить в настройках Google.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenAdSettings) {
                        Text("Открыть настройки рекламы")
                    }
                }
            }
        }

        item { SectionTitle("Доступ к личным данным") }

        if (loading) {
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
        } else if (groups.isEmpty()) {
            item { EmptyState("Нет данных о разрешениях. Проверьте доступ к статистике использования.") }
        } else {
            items(groups.size) { index ->
                val group = groups[index]
                PermissionCard(group)
            }
        }

        item {
            InfoCard(
                icon = Icons.Rounded.Info,
                title = "Как отозвать доступ",
                text = "Откройте «Настройки → Приложения → [приложение] → Разрешения» и отключите лишнее. Если приложение не нужно — удалите его: это надёжнее любых чисток.",
            )
        }
    }
}

@Composable
private fun PermissionCard(group: PermissionGroup) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = permissionIcon(group.permission),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${group.packages.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = group.packages.take(4).joinToString(", ") +
                        if (group.packages.size > 4) " и ещё ${group.packages.size - 4}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun permissionIcon(permission: String): ImageVector = when (permission) {
    Manifest.permission.CAMERA -> Icons.Rounded.PhotoCamera
    Manifest.permission.RECORD_AUDIO -> Icons.Rounded.Mic
    Manifest.permission.ACCESS_FINE_LOCATION -> Icons.Rounded.LocationOn
    Manifest.permission.READ_CONTACTS -> Icons.Rounded.Contacts
    Manifest.permission.READ_SMS -> Icons.Rounded.Sms
    Manifest.permission.READ_CALL_LOG -> Icons.Rounded.Phone
    Manifest.permission.READ_PHONE_STATE -> Icons.Rounded.Smartphone
    Manifest.permission.READ_CALENDAR -> Icons.Rounded.CalendarMonth
    else -> Icons.Rounded.Favorite
}
