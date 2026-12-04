package com.cleandroid.app.data

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipFile

class TrackerScanner(private val context: Context) {

    private val signatures = listOf(
        TrackerSignature("Firebase Analytics", "Аналитика", "com/google/firebase/analytics"),
        TrackerSignature("Google Analytics", "Аналитика", "com/google/android/gms/analytics"),
        TrackerSignature("Crashlytics", "Крэш-репортинг", "com/google/firebase/crashlytics"),
        TrackerSignature("AdMob", "Реклама", "com/google/android/gms/ads"),
        TrackerSignature("Facebook SDK", "Аналитика и реклама", "com/facebook/appevents"),
        TrackerSignature("Facebook Ads", "Реклама", "com/facebook/ads"),
        TrackerSignature("AppsFlyer", "Атрибуция", "com/appsflyer"),
        TrackerSignature("Adjust", "Атрибуция", "com/adjust/sdk"),
        TrackerSignature("AppMetrica", "Аналитика", "com/yandex/metrica"),
        TrackerSignature("Amplitude", "Аналитика", "com/amplitude/api"),
        TrackerSignature("Mixpanel", "Аналитика", "com/mixpanel/android"),
        TrackerSignature("Sentry", "Крэш-репортинг", "io/sentry"),
        TrackerSignature("Branch", "Атрибуция", "io/branch/referral"),
        TrackerSignature("OneSignal", "Push и аналитика", "com/onesignal"),
        TrackerSignature("Unity Ads", "Реклама", "com/unity3d/ads"),
        TrackerSignature("AppLovin", "Реклама", "com/applovin"),
        TrackerSignature("ironSource", "Реклама", "com/ironsource"),
        TrackerSignature("Vungle", "Реклама", "com/vungle"),
    )

    suspend fun scan(
        apps: List<AppStorageInfo>,
        onProgress: (done: Int, total: Int, current: String) -> Unit,
    ): List<AppTrackerResult> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val candidates = apps.filter { !it.isSystem }
        val results = ArrayList<AppTrackerResult>()

        candidates.forEachIndexed { index, app ->
            onProgress(index, candidates.size, app.label)
            val hits = scanApk(app.packageName, pm)
            if (hits.isNotEmpty()) {
                results.add(AppTrackerResult(app.packageName, app.label, app.icon, hits))
            }
        }
        onProgress(candidates.size, candidates.size, "")

        results.sortedByDescending { it.hits.size }
    }

    /**
     * Ищем известные трекер-библиотеки по строкам в classes*.dex.
     * Без парсинга DEX: читаем первые ~10 МБ и ищем ASCII-подстроки.
     */
    private fun scanApk(packageName: String, pm: PackageManager): List<TrackerSignature> {
        val path = try {
            pm.getApplicationInfo(packageName, 0).sourceDir
        } catch (_: Throwable) {
            null
        } ?: return emptyList()

        val found = LinkedHashSet<TrackerSignature>()
        val remaining = signatures.toMutableList()

        try {
            ZipFile(path).use { zip ->
                val dexEntries = zip.entries().toList()
                    .filter { it.name.matches(Regex("classes\\d*\\.dex")) }
                    .sortedBy { it.name }

                var budget = 10L * 1024L * 1024L
                for (entry in dexEntries) {
                    if (budget <= 0L || remaining.isEmpty()) break
                    zip.getInputStream(entry).use { input ->
                        val buffer = ByteArray(256 * 1024)
                        var carry = ByteArray(0)
                        while (budget > 0L && remaining.isNotEmpty()) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            val chunk = buffer.copyOf(read)
                            val bytes = if (carry.isEmpty()) chunk else carry + chunk
                            val text = String(bytes, Charsets.ISO_8859_1)

                            val iterator = remaining.iterator()
                            while (iterator.hasNext()) {
                                val sig = iterator.next()
                                if (text.contains(sig.marker)) {
                                    found.add(sig)
                                    iterator.remove()
                                }
                            }

                            carry = bytes.copyOfRange(maxOf(0, bytes.size - 64), bytes.size)
                            budget -= read
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // повреждённый APK или нет доступа
        }

        return found.toList()
    }
}
