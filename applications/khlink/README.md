# khLink

Мессенджер khLink — отдельное Android-приложение (`applicationId = com.example.khlink`) на Jetpack Compose + Hilt.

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

## Что внутри

- **Splash** с градиентом, частицами и пружинной анимацией логотипа.
- **Авторизация**: вход, регистрация, восстановление пароля, валидация и состояния загрузки.
- **Чаты**: поиск, фильтры «Все / Непрочитанные / Группы», unread-бейджи, skeleton-загрузка,
  realtime-обновление через WebSocket.
- **Переписка**: группировка по дням, баблы, статусы прочтения, реакции, фото, документы,
  голосовые с нативной View-волной, индикатор «печатает», отправка сообщений.
- **Контакты**: заявки, онлайн-фильтр, глобальный поиск по username, добавление и личный чат.
- **Звонки**: история входящих/исходящих/пропущенных, длительность и фильтр.
- **Профиль**: редактирование, уведомления, видимость онлайна, выбор темы, выход.
- Смешанный UI: нативные `ProgressBar` и `VoiceWaveformView` через `AndroidView` там, где это
  оправдано; остальное — Compose.

## Архитектура

```
core/       конфиг, сеть, сессия, realtime, тема, UI-компоненты, утилиты
data/       DTO, отдельные Retrofit-интерфейсы, mapper, реализации репозиториев
domain/     модели, интерфейсы репозиториев, use case'ы
di/         Hilt-модули
presentation/ splash, auth, main, chats, chat, contacts, calls, profile, navigation
```

Сетевые интерфейсы разделены по доменам: `AuthApi`, `UserApi`, `ChatApi`, `MessageApi`,
`ContactApi`, `CallApi`, `NotificationApi`. Все ответы проходят через `ApiExecutor`, который
разворачивает `APIResponse` и приводит ошибки к понятным сообщениям.

Токен хранится в `SessionStore` и подставляется `AuthInterceptor` как `Authorization: Bearer`.
Realtime: `GET /ws?token=<access_token>`.
