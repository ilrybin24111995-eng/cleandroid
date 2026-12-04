package com.cleandroid.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cleandroid.app.data.AppTrackerResult
import com.cleandroid.app.data.CacheCleaner
import com.cleandroid.app.data.StorageScanner
import com.cleandroid.app.data.StorageSnapshot
import com.cleandroid.app.data.TrackerScanner
import com.cleandroid.app.data.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Tab(val title: String, val icon: ImageVector) {
    Overview("Обзор", Icons.Rounded.SpaceDashboard),
    Apps("Приложения", Icons.Rounded.Apps),
    Trackers("Трекеры", Icons.Rounded.Radar),
    Privacy("Приватность", Icons.Rounded.Shield),
}

@Composable
fun CleanDroidApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanner = remember { StorageScanner(context) }
    val snackbar = remember { SnackbarHostState() }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<StorageSnapshot?>(null) }
    var loading by remember { mutableStateOf(true) }
    var hasAccess by remember { mutableStateOf(scanner.hasUsageAccess()) }

    var trackerResults by remember { mutableStateOf<List<AppTrackerResult>?>(null) }
    var trackerScanning by remember { mutableStateOf(false) }
    var trackerProgress by remember { mutableFloatStateOf(0f) }
    var trackerCurrent by remember { mutableStateOf("") }

    suspend fun reload() {
        loading = true
        snapshot = withContext(Dispatchers.IO) { scanner.scan() }
        loading = false
    }

    LaunchedEffect(Unit) {
        reload()
        hasAccess = scanner.hasUsageAccess()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val access = scanner.hasUsageAccess()
                hasAccess = access
                if (access && snapshot == null) {
                    scope.launch { reload() }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun startTrackerScan() {
        if (trackerScanning) return
        val snap = snapshot ?: return
        scope.launch {
            trackerScanning = true
            trackerResults = null
            trackerProgress = 0f
            trackerCurrent = ""
            val results = withContext(Dispatchers.IO) {
                TrackerScanner(context).scan(snap.apps) { done, total, current ->
                    trackerProgress = if (total == 0) 0f else done.toFloat() / total.toFloat()
                    trackerCurrent = current
                }
            }
            trackerResults = results
            trackerScanning = false
            trackerCurrent = ""
            if (results.isEmpty()) {
                snackbar.showSnackbar("Трекеров не найдено")
            }
        }
    }

    fun clearCache() {
        scope.launch {
            val freed = withContext(Dispatchers.IO) { CacheCleaner.clear(context) }
            snackbar.showSnackbar("Освобождено ${formatBytes(freed)}")
            reload()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar {
                Tab.entries.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (tab) {
                0 -> OverviewScreen(
                    snapshot = snapshot,
                    hasAccess = hasAccess,
                    onGrantAccess = { openUsageAccessSettings(context) },
                    onClearCache = { clearCache() },
                    onOpenApp = { openAppSettings(context, it) },
                    onOpenAppsTab = { tab = 1 },
                )
                1 -> AppsScreen(
                    snapshot = snapshot,
                    loading = loading,
                    onRefresh = { scope.launch { reload() } },
                    onOpenApp = { openAppSettings(context, it) },
                )
                2 -> TrackersScreen(
                    results = trackerResults,
                    scanning = trackerScanning,
                    progress = trackerProgress,
                    current = trackerCurrent,
                    onScan = { startTrackerScan() },
                    onOpenApp = { openAppSettings(context, it) },
                )
                else -> PrivacyScreen(
                    snapshot = snapshot,
                    onOpenAdSettings = { openAdSettings(context) },
                )
            }
        }
    }
}
