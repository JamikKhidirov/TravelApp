# CI/CD: khLink — release APK с R8 и доставка в Telegram

Workflow: `.github/workflows/khlink.yml`

## Что делает пайплайн

1. Запускается при `push` в ветки `gotravel` и `khlink`, а также вручную: **Actions → khLink CI/CD - Build & Telegram → Run workflow**.
2. Ставит JDK 17, кеширует Gradle и собирает release-APK:
   ```bash
   ./gradlew :applications:khlink:assembleRelease \
     -PversionCode=<run_number> \
     -PversionName=1.0.<run_number> \
     -Pkhlink.baseUrl=<URL бэкенда>
   ```
   `khlink.baseUrl` можно задать input-ом `base_url` при ручном запуске или переменной репозитория `KHLINK_BASE_URL`; по умолчанию используется `http://192.168.31.15:8080/`.
3. Проверяет, что R8 действительно отработал: существует непустой `applications/khlink/build/outputs/mapping/release/mapping.txt`.
4. Проверяет жёсткий лимит Telegram Bot API: APK должен быть **меньше 50 000 000 байт**. Если больше — job падает с ошибкой, APK не отправляется.
5. Загружает APK (`khLink-release-<версия>`) и `mapping.txt` (`khLink-mapping-<версия>`) в artifacts GitHub (хранение 14 дней).
6. Отправляет APK в Telegram через `sendDocument` с подписью: версия, ветка, размер, ABI, автор/коммит, API URL, ссылка на run.
7. При ошибке сборки/проверки отправляет в Telegram краткий лог (`What went wrong` / хвост лога).

## R8 и размер APK

В `applications/khlink/build.gradle.kts` для `release` включены:

- `isMinifyEnabled = true` — R8 удаляет неиспользуемый код, обфусцирует имена и оптимизирует байткод;
- `isShrinkResources = true` — удаляются неиспользуемые ресурсы;
- `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")`;
- `ndk { abiFilters = ["arm64-v8a", "armeabi-v7a"] }` — в release-APK попадают только реальные ARM-устройства; x86/x86_64 остаются в debug для эмулятора.

В `applications/khlink/proguard-rules.pro` закреплены:

- аннотации и generic-сигнатуры, которые читают Gson и Retrofit;
- DTO (`com.example.khlink.core.data.remote.dto.**`) и конверт `ApiEnvelope` — Gson разбирает их рефлексией;
- Retrofit-интерфейсы и `Call` / `Response` / `Continuation` — важно для R8 full mode;
- `SourceFile`/`LineNumberTable` — чтобы stack trace из release оставались читаемыми (номера строк соответствуют `mapping.txt`).

Почему раньше APK был больше 50 МБ: в release попадали нативные библиотеки LiveKit/WebRTC/JNA для четырёх ABI (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), а также устаревшие `armeabi`/`mips`/`mips64`; один только `x86_64` добавлял ~18 МБ. После ограничения ABI и R8 release-APK весит около **24 МБ** (проверено локально: 24 924 160 байт).

## Секреты и переменные

Используются те же секреты, что и в остальных workflow:

| Имя | Где задать | Назначение |
|---|---|---|
| `TELEGRAM_BOT_TOKEN` | Settings → Secrets and variables → Actions → Secrets | токен бота из @BotFather |
| `TELEGRAM_CHAT_ID` | Secrets | ID чата/канала для доставки APK |
| `KHLINK_BASE_URL` | Actions → Variables (необязательно) | базовый URL API khLink по умолчанию |

## Inputs ручного запуска

- `base_url` — адрес API khLink, который запекается в `BuildConfig.KH_LINK_BASE_URL` (по умолчанию `http://192.168.31.15:8080/`).
- `send_to_telegram` — отправлять ли APK в Telegram (по умолчанию `true`; artifact и проверка размера выполняются в любом случае).

## Локальная проверка

```powershell
.\gradlew.bat :applications:khlink:assembleRelease `
  "-PversionCode=123" "-PversionName=1.0.123" `
  "-Pkhlink.baseUrl=http://127.0.0.1:8080/" --console=plain

Get-ChildItem applications\khlink\build\outputs\apk\release\*.apk |
  ForEach-Object { "{0}  {1:N2} MB" -f $_.Name, ($_.Length / 1MB) }
```

Ожидаемый результат: `khlink-release.apk` < 50 МБ, mapping-файл создан в `applications/khlink/build/outputs/mapping/release/mapping.txt`.
