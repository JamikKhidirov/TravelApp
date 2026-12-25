# CI/CD: сборка GoTravel и отправка APK в Telegram

Workflow: `.github/workflows/gotravel.yml`

## Что происходит

1. При каждом `push` в ветку `gotravel` (или вручную через **Actions → GoTravel CI/CD - Build & Telegram → Run workflow**) GitHub запускает сборку на `ubuntu-latest`.
2. Поднимается JDK 17, подтягивается кэш Gradle, выдаётся право на запуск `gradlew`.
3. Выполняется `./gradlew :applications:TravelApp:assembleRelease` с параметрами:
   - `-PversionCode=<номер запуска>`
   - `-PversionName=1.0.<номер запуска>`
   - `-Pgotravel.baseUrl=<URL бэкенда>` — по умолчанию берётся `vars.GOTRAVEL_BASE_URL`, а если переменная не задана — `http://192.168.31.15:8080/` (IP компьютера с Docker-сервером в текущей Wi-Fi сети; emulator и телефон в той же сети достучатся до него). Для ручного запуска можно указать свой адрес.
4. Готовый APK переименовывается в `GoTravel_TravelApp_v<версия>.apk` и проверяется на лимит Telegram: файл должен быть меньше 50 МБ (`52 428 800` байт). Если лимит превышен — шаг падает с понятной ошибкой, а не молча теряет APK.
5. APK загружается как artifact GitHub (хранится 14 дней).
6. APK отправляется в Telegram-чат через Bot API `sendDocument` с подписью: версия, ветка, размер, автор, коммит, URL бэкенда и ссылка на запуск.
7. Если сборка или проверка размера упала — в Telegram уходит текстовое уведомление с хвостом ошибки и ссылкой на логи.

## Что нужно один раз настроить в GitHub

В репозитории: **Settings → Secrets and variables → Actions → New repository secret**.

| Secret | Что это | Где взять |
|---|---|---|
| `TELEGRAM_BOT_TOKEN` | Токен бота | Создать бота у [@BotFather](https://t.me/BotFather) командой `/newbot`, скопировать токен вида `123456:AA...` |
| `TELEGRAM_CHAT_ID` | ID чата/канала/лички, куда слать APK | Написать боту любое сообщение, открыть `https://api.telegram.org/bot<TOKEN>/getUpdates` и взять `message.chat.id` (для группы ID отрицательный, вида `-100...`) |

Если эти секреты уже добавлены для `develop.yml` / `main.yml` — отдельно ничего создавать не нужно, новый workflow использует те же имена.

### Важно для групп и каналов

- Бота нужно добавить в группу/канал (в канал — администратором с правом публикации).
- Для группы бот должен видеть сообщения (в `@BotFather` → `/setprivacy` → Disable) либо получить команду/упоминание.
- Лимит Telegram Bot API на отправку документа ботом — **50 МБ**. Текущий APK TravelApp с GoTravel заметно меньше лимита; workflow дополнительно проверяет размер перед отправкой.

## Ручной запуск

**Actions → GoTravel CI/CD - Build & Telegram → Run workflow**:

- `base_url` — адрес GoTravel API, который будет зашит в APK (по умолчанию `http://192.168.31.15:8080/` — компьютер с Docker-сервером в локальной сети; `http://10.0.2.2:8080/` — только для эмулятора).
- Чтобы не менять адрес в файлах при смене IP компьютера, создайте в GitHub **Settings → Secrets and variables → Actions → Variables** переменную `GOTRAVEL_BASE_URL` (например `http://192.168.31.15:8080/`) — workflow берёт её автоматически.
- `send_to_telegram` — можно выключить, чтобы просто собрать APK и забрать его из artifact.

## Проверка размера локально

```powershell
.\gradlew :applications:TravelApp:assembleRelease --no-daemon
Get-ChildItem applications\TravelApp\build\outputs\apk\release\*.apk |
  ForEach-Object { "{0}  {1:N1} MB" -f $_.Name, ($_.Length / 1MB) }
```

Ограничение в workflow: APK должен быть `< 50 МБ`; при превышении сборка помечается failed и в Telegram уходит сообщение об ошибке.
