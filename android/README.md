# Chorely! Android

Android-клиент приложения Chorely!.

## Стек

- UI — Jetpack Compose
- Архитектура — MVVM
- Dependency Injection — Hilt
- Локальная БД — Room
- Сетевой клиент — Ktor Client + OkHttp
- Асинхронность — Coroutines + Flow
- Навигация — Navigation Compose
- Сериализация — Kotlinx Serialization
- Сборка — Gradle Kotlin DSL
- Min SDK — 26 (Android 8.0)
- IDE — Android Studio

## Сборка проекта

1. Открыть в Android Studio папку `android/`.
2. Дождаться завершения Gradle Sync.
3. Для проверки сборки выполнить из папки `android/`:

```powershell
.\gradlew.bat assembleDebug
```

При успешной сборке Gradle выводит `BUILD SUCCESSFUL`.

## Запуск

1. Запустить Android Emulator или подключить Android-устройство.
2. В Android Studio выбрать конфигурацию `app`.
3. Выбрать доступное устройство.
4. Нажать **Run ▶**.

После успешного запуска отображается sample Compose-экран приложения.