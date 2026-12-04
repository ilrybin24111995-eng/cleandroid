package com.cleandroid.app.data

import android.content.Context
import java.io.File

object CacheCleaner {

    fun clear(context: Context): Long {
        var freed = 0L
        freed += deleteRecursively(context.cacheDir)
        freed += deleteRecursively(context.externalCacheDir)
        return freed
    }

    private fun deleteRecursively(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var size = 0L
        try {
            dir.walkBottomUp().forEach { file ->
                size += file.length()
                try {
                    file.delete()
                } catch (_: Throwable) {
                    // занятый файл — пропускаем
                }
            }
        } catch (_: Throwable) {
            // директория недоступна
        }
        return size
    }
}
