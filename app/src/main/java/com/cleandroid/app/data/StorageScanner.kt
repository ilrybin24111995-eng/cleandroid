package com.cleandroid.app.data

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.util.UUID

class StorageScanner(private val context: Context) {

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        } catch (_: Throwable) {
            return false
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun scan(): StorageSnapshot {
        val pm = context.packageManager
        val stats: StorageStatsManager? = context.getSystemService(StorageStatsManager::class.java)
        val user = Process.myUserHandle()
        val storageUuid: UUID = StorageManager.UUID_DEFAULT
        val packages = try {
            pm.getInstalledPackages(0)
        } catch (_: Throwable) {
            emptyList()
        }

        val seen = HashSet<String>()
        val apps = ArrayList<AppStorageInfo>(packages.size)
        for (pkg in packages) {
            val ai = pkg.applicationInfo ?: continue
            if (!seen.add(ai.packageName)) continue

            var cache = 0L
            var data = 0L
            var apk = 0L
            if (stats != null) {
                try {
                    val s = stats.queryStatsForPackage(storageUuid, ai.packageName, user)
                    cache = s.cacheBytes
                    data = s.dataBytes
                    apk = s.appBytes
                } catch (_: Throwable) {
                    // нет доступа или пакет удалён — пропускаем
                }
            }
            if (apk == 0L) {
                apk = try {
                    File(ai.sourceDir).length()
                } catch (_: Throwable) {
                    0L
                }
            }

            val icon = try {
                ai.loadIcon(pm)?.toBitmap(96, 96)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
            val label = try {
                ai.loadLabel(pm).toString()
            } catch (_: Throwable) {
                ai.packageName
            }

            apps.add(
                AppStorageInfo(
                    packageName = ai.packageName,
                    label = label,
                    icon = icon,
                    cacheBytes = cache,
                    dataBytes = data,
                    apkBytes = apk,
                    isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                ),
            )
        }

        val stat = try {
            StatFs(Environment.getDataDirectory().absolutePath)
        } catch (_: Throwable) {
            null
        }
        val total = stat?.totalBytes ?: 0L
        val free = stat?.availableBytes ?: 0L

        return StorageSnapshot(
            apps = apps
                .filter { it.cacheBytes > 0 || it.dataBytes > 0 || !it.isSystem }
                .sortedByDescending { it.cacheBytes + it.dataBytes },
            totalBytes = total,
            freeBytes = free,
        )
    }
}
