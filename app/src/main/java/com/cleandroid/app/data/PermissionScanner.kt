package com.cleandroid.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

class PermissionScanner(private val context: Context) {

    private val tracked = listOf(
        Manifest.permission.CAMERA to "Камера",
        Manifest.permission.RECORD_AUDIO to "Микрофон",
        Manifest.permission.ACCESS_FINE_LOCATION to "Геолокация",
        Manifest.permission.READ_CONTACTS to "Контакты",
        Manifest.permission.READ_SMS to "SMS-сообщения",
        Manifest.permission.READ_CALL_LOG to "Журнал звонков",
        Manifest.permission.READ_PHONE_STATE to "Данные телефона",
        Manifest.permission.READ_CALENDAR to "Календарь",
        Manifest.permission.BODY_SENSORS to "Датчики тела",
    )

    fun scan(apps: List<AppStorageInfo>): List<PermissionGroup> {
        val pm = context.packageManager
        val groups = tracked.map { (permission, title) ->
            PermissionGroup(permission, title, emptyList())
        }.toMutableList()

        for (app in apps) {
            val info = try {
                pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            } catch (_: Throwable) {
                continue
            }
            val requested = info.requestedPermissions ?: continue
            val set = requested.toHashSet()
            for (index in groups.indices) {
                if (groups[index].permission in set) {
                    val current = groups[index]
                    groups[index] = current.copy(packages = current.packages + app.label)
                }
            }
        }

        return groups
            .filter { it.packages.isNotEmpty() }
            .sortedByDescending { it.packages.size }
    }
}
