# TravelApp / khLink

Монорепозиторий Android-проектов на Kotlin. Корневая папка исторически называется **TravelApp**, но основной активный продукт сейчас — мессенджер **khLink** (`applications/khlink`). Рядом в репозитории остаются legacy-приложения **TravelApp** (поиск туров) и **TravelAdmin** (админ-каркас), а также общие модули `core:*`.

> ℹ️ План доработок бэкенда под khLink (приоритеты, примеры запросов/ответов, как проверить) вынесен в отдельный документ: [`docs/BACKEND_TODO.md`](docs/BACKEND_TODO.md).

---

## Содержание

- [Что в репозитории](#что-в-репозитории)
- [Приложение khLink](#приложение-khlink)
- [Архитектура khLink](#архитектура-khlink)
- [Технологический стек](#технологический-стек)
- [Требования и сборка](#требования-и-сборка)
- [Конфигурация](#конфигурация)
- [Тестирование](#тестирование)
- [Legacy-модули TravelApp и TravelAdmin](#legacy-модули-travelapp-и-traveladmin)
- [CI/CD и Fastlane](#cicd-и-fastlane)
- [Полезные ссылки](#полезные-ссылки)

---

## Что в репозитории

| Точка входа | Модуль Gradle | Назначение | Статус |
|---|---|---|---|
| **khLink** | `:applications:khlink` | Android-мессенджер: чаты, голосовые, presence, профиль, звонки LiveKit, локальные уведомления | 🟢 Активная разработка |
| TravelApp | `:applications:TravelApp` | Legacy-приложение для поиска туров, городов и достопримечательностей | 🟡 Legacy |
| TravelAdmin | `:applications:TravelAdmin` | Legacy-каркас админ-контура (push, уведомления) | 🟡 Legacy |

Корень проекта — модульный монолит: точки входа подключают фичи (`feature:*`), фичи опираются на `core:*`, а `core`-модули не знают о слоях выше. Список всех Gradle-модулей объявлен в [`settings.gradle.kts`](settings.gradle.kts), версии зависимостей — в [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

---

## Приложение khLink

Пакет `com.example.khlink`, `minSdk 24`, `targetSdk 36`. Интерфейс на русском, Jetpack Compose + Material 3, DI на Hilt.

### Что уже работает

- **Авторизация и сплэш** — вход/регистрация, хранение токенов, автоматическое обновление access-токена, выход.
- **Список чатов** — личные и групповые чаты, превью последнего сообщения, непрочитанные, presence собеседника, поиск/создание чатов.
- **Чат**:
  - текст, вложения (изображения, видео, документы), медиа из галереи/файлов;
  - **голосовые сообщения**: запись через `MediaRecorder`, live-волна, отправка, воспроизведение через `MediaPlayer` с seek по волне и сохранением формы волны (`VoiceWaveformStore`);
  - **оптимистичная отправка**: сообщение сразу появляется в ленте (`Message.isSending`), затем заменяется серверным или откатывается при ошибке; одинаковые тексты не склеиваются;
  - **статусы сообщений**: одна галочка — «Отправляется», две — «Отправлено», две синие — «Прочитано»; read receipts сохраняются при перезагрузке ленты и по WS-событию `message.read`;
  - **реакции**: оптимистичное добавление/удаление с откатом при ошибке сервера;
  - ответы на сообщение, редактирование, удаление (у себя/у всех), закрепление, пересылка, поиск, «печатает…».
- **Presence** — онлайн-статус и «был(а) в сети» для собеседников в чатах, списке чатов, контактах и профиле: обновление по WebSocket (`presence`/`online`/`user.status`) и через `GET /user/presence?ids=...`.
- **Профиль** — свой профиль (редактирование, аватар, настройки) и **профиль другого пользователя** (`user/{userId}`): открывается из шапки личного чата, из списка контактов и из поиска; fallback-загрузка через контакты/поиск/справочник, если бэкенд не отдаёт публичный профиль.
- **Контакты** — список контактов, заявки, добавление/удаление, блокировка, переход в профиль/чат.
- **Звонки (LiveKit)** — аудио и видео:
  - старт/ответ/отклонение/завершение, входящий экран, `autoAnswer` из уведомления;
  - переключение микрофона, камеры, динамика, смена камеры;
  - **permission-flow**: запрос `RECORD_AUDIO`/`CAMERA`, объясняющий экран с кнопками «Разрешить», «Открыть настройки», «Проверить разрешения» и «Отменить», повторная проверка при возврате из настроек, обработка `shouldShowRequestPermissionRationale`/permanent deny без фатального `ERROR`;
  - нормализация URL LiveKit (`http→ws`, `https→wss`) в `normalizeLiveKitUrl`.
- **Локальные уведомления** — по WebSocket-событиям `message.new`, `notification`, `call.started`, `call.ended`: сообщения с быстрым ответом и «Отметить прочитанным», входящий звонок с «Ответить»/«Отклонить» (full-screen intent, где разрешено), отмена уведомлений чата/звонка при открытии и фильтрация собственных событий.

### Чего ждём от бэкенда

Часть поведения пока компенсируется на клиенте (fallback-профиль, локальные read receipts, оптимистичные реакции, нормализация URL). Полный список нужных доработок бэкенда с примерами и приоритетами — в [`docs/BACKEND_TODO.md`](docs/BACKEND_TODO.md).

---

## Архитектура khLink

```mermaid
graph TD
    APP[":applications:khlink<br/>Application, MainActivity, NavHost, notifications"]

    subgraph FEATURES["feature:*"]
        SPLASH["splash"]
        AUTH["auth"]
        CHATS["chats"]
        CHAT["chat"]
        CONTACTS["contacts"]
        CALLS["calls"]
        PROFILE["profile"]
    end

    subgraph CORE["core:*"]
        NAV["navigation"]
        MEDIA["media"]
        DS["designsystem"]
        COMMON["common"]
        DOMAIN["domain"]
        DATA["data"]
        NET["network"]
    end

    APP --> SPLASH & AUTH & CHATS & CHAT & CONTACTS & CALLS & PROFILE
    APP --> DS & NAV & DATA & NET
    CHAT --> COMMON & DOMAIN & DS & MEDIA & NAV
    CALLS --> COMMON & DOMAIN & DS & MEDIA
    PROFILE --> COMMON & DOMAIN & DS & NAV
    CHATS --> COMMON & DOMAIN & DS & NAV
    CONTACTS --> COMMON & DOMAIN & DS & NAV
    DATA --> DOMAIN & NET & COMMON
    NET --> DOMAIN & COMMON
    MEDIA --> COMMON
```

| Модуль | Ответственность |
|---|---|
| `:applications:khlink` | Точка входа: `KhLinkApplication`, `MainActivity`, `KhLinkRoot`, `KhLinkNavHost`, `MainScreen`, `notifications/*` (WebSocket-уведомления, reply/decline-экшен, deep links) |
| `feature:splash` | Сплэш/проверка сессии |
| `feature:auth` | Вход, регистрация, восстановление пароля |
| `feature:chats` | Список чатов, поиск, создание чата |
| `feature:chat` | Экран переписки, сообщения, реакции, голосовые, вложения, звонок из чата |
| `feature:contacts` | Контакты, заявки, поиск пользователей, переход в профиль |
| `feature:calls` | Экран звонка, permission-flow, `CallViewModel`, контракт, `normalizeLiveKitUrl`, `LiveKitCallMediaClient` |
| `feature:profile` | Свой профиль и чужой `UserProfileScreen` |
| `core:navigation` | Маршруты `KhLinkRoutes` (включая `user/{userId}`, `call/...`) |
| `core:media` | Порты и реализации записи/воспроизведения голосовых, хранение волны |
| `core:designsystem` | Тема, градиенты, `KhAvatar`, `KhProgressBar`, волны голосовых |
| `core:common` | `KhResult`, форматирование времени/длительности/инициалов (`TimeFormat.kt`) |
| `core:domain` | Модели (`Message`, `User`, `UserPresence`, `MessageReaction`, …), репозитории-порты, use case-ы, `RealtimeService` |
| `core:data` | Реализации репозиториев, DTO, мапперы `KhLinkMapper`, `UserDirectory`, presence |
| `core:network` | Retrofit API (`AuthApi`, `ChatApi`, `MessageApi`, `ContactApi`, `CallApi`, `UserApi`, `NotificationApi`, `MediaApi`), OkHttp, `ApiEnvelope`, `RealtimeService` (WebSocket `/ws?token=...`), `KhLinkConfig` |

---

## Технологический стек

| Категория | Технология | Версия |
|---|---|---|
| Язык | Kotlin | 2.1.0 |
| Сборка | Android Gradle Plugin / Gradle | 8.13.2 / 8.13 |
| UI | Jetpack Compose BOM, Material 3, Navigation Compose | 2025.12.01, 1.4.0, 2.8.5 |
| DI | Hilt + `hilt-navigation-compose` | 2.57.2 / 1.3.0 |
| Асинхронность | Coroutines / Flow | 1.10.2 |
| Сеть | Retrofit + Gson converter + OkHttp + Logging Interceptor | 3.0.0 / 2.10.1 / 5.3.2 |
| Realtime | OkHttp WebSocket (`/ws?token=<access_token>`), авто-переподключение с backoff | — |
| Сериализация | Gson, `kotlinx-serialization-json` | 2.10.1 / 1.9.0 |
| Звонки | LiveKit Android SDK (`io.livekit:livekit-android`, JitPack) | 2.32.0 |
| UI-детали | Coil Compose, Material Icons Extended | 2.7.0 / 1.7.8 |
| Фон/уведомления | WorkManager, Firebase Messaging (в legacy-приложениях) | 2.11.0 / 24.1.2 |
| Тесты | JUnit4, AndroidX Test, Compose UI Test | 4.13.2 / 1.3.0 / 3.7.0 |
| Java | `sourceCompatibility` / `jvmTarget` = 11, рекомендуется JDK 17 | — |

---

## Требования и сборка

- Android Studio (актуальная) или JDK 17 + Android SDK с `compileSdk 36`.
- PowerShell 5.1 на Windows: при проблемах с кодировкой используйте UTF-8-инструменты/редактор, а не перенаправление вывода консоли.
- Все команды выполняются из корня репозитория (папка проекта). На Windows используйте `gradlew.bat`, на macOS/Linux — `./gradlew`.

### khLink: debug-сборка и установка

```powershell
# Компиляция Kotlin
.\gradlew.bat :applications:khlink:compileDebugKotlin --console=plain --no-daemon

# Unit-тесты
.\gradlew.bat :applications:khlink:testDebugUnitTest --console=plain --no-daemon

# APK
.\gradlew.bat :applications:khlink:assembleDebug --console=plain --no-daemon
adb install -r applications\khlink\build\outputs\apk\debug\khlink-debug.apk
```

> Если Gradle падает на удалении кэша Kotlin (`Could not delete ... caches-jvm`), повторите команду или удалите `applications/khlink/**/build` / `core/**/build` у затронутого модуля.

### Legacy-приложения

```powershell
.\gradlew.bat :applications:TravelApp:assembleDebug --console=plain
.\gradlew.bat :applications:TravelAdmin:assembleDebug --console=plain
```

---

## Конфигурация

### Базовый URL бэкенда khLink

Адрес API и WebSocket задаётся при сборке через Gradle-свойство `khlink.baseUrl` (см. [`core/network/build.gradle.kts`](applications/khlink/core/network/build.gradle.kts)). По умолчанию:

```text
http://192.168.31.15:8080/
```

Переопределение:

```powershell
.\gradlew.bat :applications:khlink:assembleDebug -Pkhlink.baseUrl=http://10.0.2.2:8080/ --console=plain
```

- `10.0.2.2` — локальный компьютер для Android-эмулятора.
- Для физического устройства укажите LAN-IP машины с бэкендом; телефон и компьютер должны быть в одной сети.
- WebSocket строится от того же адреса: `http(s)://host:port/` → `ws(s)://host:port/ws?token=<access_token>&...`.
- В манифесте khLink включён `android:usesCleartextTraffic="true"` для отладки по `http/ws` в локальной сети.

### Разрешения khLink

`INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `RECORD_AUDIO`, `CAMERA`, `MODIFY_AUDIO_SETTINGS`, `USE_FULL_SCREEN_INTENT`.

### Тестовый стенд

- Бэкенд: `http://192.168.31.15:8080` (Swagger/OpenAPI — в `%TEMP%\khlink_swagger.json`, если сохранён локально).
- Тестовые аккаунты: `ktest1@example.com` / `ktest2@example.com`, пароль `Password123`.
- Тестовый чат: `cfa0e5c1-066a-41af-9655-bf633b6b5ff4`.
- Важные идентификаторы и сценарии проверки описаны в [`docs/BACKEND_TODO.md`](docs/BACKEND_TODO.md).

### Legacy-конфигурация TravelApp

- `applications/TravelApp/google-services.json` — Firebase (обязателен для сборки legacy-приложения).
- Release-подпись в legacy-модулях читает переменные окружения `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- Секреты CI: `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`, `TELEGRAM_CHAT_ID_DEV`; для Fastlane/RuStore — `RUSTORE_CLIENT_ID`, `RUSTORE_CLIENT_SECRET`.

---

## Тестирование

В app-модуле khLink лежат JVM unit-тесты:

- `MessageModelTest` — статусы доставки (`SENDING`/`SENT`/`READ`), `applyReadReceipt`, `toggleReaction`;
- `TimeFormatTest` — `asDuration`, `initials`, `asLastSeen`, `asChatTime`, `asClock` (ISO с TZ, UTC);
- `LiveKitUrlTest` — `normalizeLiveKitUrl` (`http/https/ws/wss`, пробелы, `/` в конце, регистр схемы);
- `ExampleUnitTest` — базовый тест.

```powershell
.\gradlew.bat :applications:khlink:testDebugUnitTest --console=plain --no-daemon
```

Отчёт: `applications/khlink/build/reports/tests/testDebugUnitTest/index.html`.

Для legacy-модулей также доступны `./gradlew test`, `connectedAndroidTest`, Compose UI-тесты (нужен подключённый эмулятор/устройство).

---

## Legacy-модули TravelApp и TravelAdmin

- **TravelApp** (`applications/TravelApp`) — приложение для поиска туров: главный экран с табами, карусели городов/достопримечательностей, пагинация туров, shimmer-скелетоны, экран ошибки сети с retry, геолокация foreground-сервисом, Firebase push, Room-кэш городов, WeGo/Sputnik API. Собственные `core:*` (`location`, `network-info`, `battery`, `bluetooth`, `uikit` и др.) в основном не подключены к UI khLink.
- **TravelAdmin** (`applications/TravelAdmin`) — каркас админ-панели с `core:pushing` и `feature:notification`.
- Остальные `core:*`-модули (`camera`, `contacts`, `device`, `sensors`, `storage`, `sync`, `wifi`, `worker`, `network:apis/firebase/supabase/telegram`) объявлены в Gradle как заготовки/наследие.

---

## CI/CD и Fastlane

В репозитории GitHub Actions workflow (`main.yml`, `develop.yml`, `gotravel.yml`, `khlink.yml`): сборка release/dev APK, тесты, доставка артефактов и отчётов в Telegram, разбор ошибок компиляции. Fastlane-лейн `deploy_rustore` публикует legacy-сборку в RuStore.

- `gotravel.yml` — release-сборка TravelApp с мини-приложением GoTravel, проверка лимита Telegram 50 МБ и отправка APK в чат (подробности: [`docs/CI-CD-TELEGRAM-GOTRAVEL.md`](docs/CI-CD-TELEGRAM-GOTRAVEL.md)).
- `khlink.yml` — отдельный CI/CD khLink: release-сборка с R8 (`isMinifyEnabled`, `isShrinkResources`, правила Gson/Retrofit в `proguard-rules.pro`), только ARM-ABI (`arm64-v8a`, `armeabi-v7a`), проверка лимита 50 МБ, отправка APK и R8 `mapping.txt` в Telegram/artifacts (подробности: [`docs/CI-CD-TELEGRAM-KHLINK.md`](docs/CI-CD-TELEGRAM-KHLINK.md)).

---

## Полезные ссылки

- [`docs/BACKEND_TODO.md`](docs/BACKEND_TODO.md) — статус бэкенда khLink после починки: что исправлено и проверено вживую, что осталось (ошибки API, приватность поиска, Swagger/OpenAPI, push, WS-контракт) и чек-лист проверки.
- [`docs/screenshots/README.md`](docs/screenshots/README.md) — как добавить скриншоты/демо-ролики.
- [`applications/khlink`](applications/khlink) — исходники khLink.
- [`gradle/libs.versions.toml`](gradle/libs.versions.toml) — версии зависимостей.
- [`settings.gradle.kts`](settings.gradle.kts) — карта модулей.
