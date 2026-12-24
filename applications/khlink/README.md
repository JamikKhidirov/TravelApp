# khLink

Мессенджер khLink — отдельное Android-приложение (`applicationId = com.example.khlink`) на Jetpack Compose + Hilt, разбитое на настоящие Gradle-модули с чистыми слоями `core` / `feature`.

## Запуск

```powershell
# Для реального устройства/ПК в локальной сети
.\gradlew :applications:khlink:assembleDebug

# Для эмулятора (localhost хоста доступен как 10.0.2.2)
.\gradlew :applications:khlink:assembleDebug -Pkhlink.baseUrl=http://10.0.2.2:8080/

# Установка
adb install -r applications/khlink/build/outputs/apk/debug/khlink-debug.apk
```

APK: `applications/khlink/build/outputs/apk/debug/khlink-debug.apk`.

Базовый URL по умолчанию: `http://192.168.31.15:8080/`. Переопределяется на этапе сборки через `-Pkhlink.baseUrl=http://host:port/` (значение попадает в `BuildConfig.KH_LINK_BASE_URL` модуля `core:network`).

## Модульная архитектура

```
applications/khlink
├── src/                      приложение-оболочка: KhLinkApplication, MainActivity,
│                             KhLinkRoot, MainScreen, KhLinkNavHost, ресурсы
├── core/
│   ├── common/               KhResult, форматирование времени/длительности
│   ├── domain/               модели, интерфейсы репозиториев, use case'ы,
│   │                         порт RealtimeService и RealtimeEvent
│   ├── network/              OkHttp/Retrofit/Gson, AuthInterceptor, SessionStore,
│   │                         ApiExecutor, ApiEnvelope, KhLinkConfig,
│   │                         WebSocket-реализация, NetworkModule/Bindings
│   ├── data/                 Retrofit API по доменам, DTO, KhLinkMapper,
│   │                         реализации репозиториев, ApiModule/RepositoryModule
│   ├── designsystem/         тема, градиенты, типографика, ThemeController,
│   │                         переиспользуемые компоненты и View-interop
│   └── navigation/           KhLinkRoutes
└── feature/
    ├── splash/               анимированный сплэш
    ├── auth/                 вход, регистрация, восстановление пароля
    ├── chats/                список чатов, поиск, фильтры, unread, realtime
    ├── chat/                 переписка, медиа, голосовые, вложения, typing
    ├── contacts/             контакты, заявки, онлайн-фильтр, поиск людей
    ├── calls/                история звонков и фильтр пропущенных
    └── profile/              профиль, настройки, тема, выход
```

Правила зависимостей:

- `feature:*` зависят только от `core:designsystem`, `core:domain`, `core:common`;
  UI-фичи не знают о `core:data` и `core:network`.
- `core:domain` не зависит от Android-фреймворка и сетевых библиотек, содержит
  только модели, репозитории, use case'ы и Gson-free порт realtime-событий.
- `core:data` реализует доменные репозитории поверх Retrofit API и маппера.
- `core:network` отвечает за транспорт, сессию и WebSocket.
- Приложение-оболочка связывает модули, навигацию и передаёт фичам значения
  вроде `versionName` / `serverUrl`, чтобы фичи не зависели от `BuildConfig` приложения.

## DI (Hilt)

- `NetworkModule` — `Gson`, `OkHttpClient` (Bearer-интерцептор, логирование в debug,
  `pingInterval = 25s`, таймауты), `Retrofit`.
- `NetworkBindings` — привязки `SessionStore` и `RealtimeService`.
- `ApiModule` — Retrofit-интерфейсы: `AuthApi`, `UserApi`, `ChatApi`, `MessageApi`,
  `ContactApi`, `CallApi`, `MediaApi`, `NotificationApi`.
- `RepositoryModule` — привязки реализаций всех доменных репозиториев.
- `ThemeController` в `core:designsystem` хранит выбранную тему (system/light/dark).
- ViewModel'ы фич получают только use case'ы, `AuthRepository` и порт `RealtimeService`.

## Realtime / WebSocket

- Подключение: `GET /ws?token=<access_token>` (токен в query-параметре).
- `KhLinkRealtimeService` в `core:network` реализует доменный порт `RealtimeService`
  и отдаёт `Flow<RealtimeEvent>` без Gson в domain-слое.
- Устойчивость: синхронизированное состояние сокета, heartbeat через OkHttp
  `pingInterval`, экспоненциальный backoff переподключения 1s → 30s с джиттером,
  сброс счётчика после `onOpen`, переподключение после close/failure,
  игнорирование ping/pong, автоматическое отключение при выходе из аккаунта.
- Форматы событий: поддерживаются `{type, payload}`, `{event, data}` и плоские
  события; `chat_id` извлекается из payload или корня.
- `ChatsViewModel`, `ChatViewModel` и `CallsViewModel` подписаны на события и
  обновляют ленту/статусы; индикатор соединения показывается в шапке чатов.

## Что внутри

- **Splash** с градиентом, частицами и пружинной анимацией логотипа.
- **Авторизация**: вход, регистрация, восстановление пароля, валидация,
  состояния загрузки, обработка клавиатуры (`imePadding`, IME actions).
- **Чаты**: поиск, фильтры «Все / Непрочитанные / Группы», unread-бейджи,
  skeleton-загрузка, ошибки с повтором, realtime-обновление.
- **Переписка**: группировка по дням, адаптивные баблы, статусы прочтения,
  реакции, фото с состояниями загрузки/ошибки и открытием по нажатию, видео-карточки,
  документы с открытием, голосовые с нативной View-волной и паузой с сохранением
  позиции, индикатор «печатает», вложения через `/media/upload` (до 25 МБ),
  умная автопрокрутка и кнопка «вниз».
- **Контакты**: заявки, онлайн-фильтр, глобальный поиск по username с debounce
  и обработкой ошибок, добавление и личный чат.
- **Звонки**: история входящих/исходящих/пропущенных, длительность и фильтр;
  кнопки звонков пока показывают уведомление о следующем обновлении.
- **Профиль**: редактирование, уведомления, видимость онлайна, выбор темы, выход.
- Смешанный UI: нативные `ProgressBar` и `VoiceWaveformView` через `AndroidView`
  там, где это оправдано; остальное — Compose с градиентами, shimmer и анимациями.

## Сборка и проверка

```powershell
.\gradlew :applications:khlink:compileDebugKotlin --console=plain --no-daemon
.\gradlew :applications:khlink:assembleDebug --console=plain --no-daemon
```
