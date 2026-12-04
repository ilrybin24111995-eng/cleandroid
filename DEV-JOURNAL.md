# DEV-JOURNAL — CleanDroid

## 2026-12-05
- Согласовано ТЗ (SPEC.md). Пользователь выбрал APK без root.
- Окружение: Windows, нет Java/SDK/winget. Решение: JDK 17 + Android cmdline-tools + Gradle 8.9 в папку проекта.
- Каркас: Kotlin 2.0.20 + Compose (BOM 2024.06.00), minSdk 26, targetSdk 34, AGP 8.5.2.
- Реализовано: обзор памяти (StorageStatsManager + Usage Access), список приложений с сортировкой,
  очистка собственного кэша, сканер трекеров по строкам classes*.dex, экран приватности
  (рекламный ID, опасные разрешения).
- Сборка: `gradlew assembleDebug` → BUILD SUCCESSFUL, APK 15.6 МБ, debug-подпись проверена.
- Lint: 0 errors, 8 warnings (косметические: версии зависимостей, obsolete v26, monochrome).
  Redundant label и monochrome исправлены; папку вернул в mipmap-anydpi-v26 (в anydpi AAPT не нашёл ресурс).
- Ограничение проверки: устройства/эмулятора нет — установка и запуск на телефоне не проверены.
- APK: dist/CleanDroid-1.0.apk
- Дальше (если нужно): VPN-фильтр трекеров, автоочистка по расписанию, release-подпись.
