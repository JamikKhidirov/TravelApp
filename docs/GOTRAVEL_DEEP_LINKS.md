# GoTravel: ссылки-приглашения и App Links

Кнопка «Поделиться» на экранах направления, тура, билета и готового предложения
формирует текст на русском языке с ценой в рублях и ссылкой на сервер GoTravel:
`gotravel://<ip-сервера>:<порт>/<маршрут>`, например
`gotravel://192.168.31.15:8080/tour/{id}`. Хост и порт берутся из
`gotravel.baseUrl` (тот же адрес, что и у API), в ссылке нет сторонних доменов,
и она сразу открывает standalone-приложение GoTravel на нужном экране.

Манифест standalone-приложения (`com.example.gotravel`) также объявляет
intent-filter на HTTP-ссылки этого же сервера: `http://<ip-сервера>:<порт>/...`
(хост и порт подставляются из `gotravel.baseUrl` при сборке). На Android 12+
HTTP-ссылки без подтверждённого HTTPS-домена могут открываться браузером,
поэтому в «Поделиться» используется схема `gotravel://` с адресом сервера.

Дополнительно поддерживаются короткие ссылки `gotravel://tour/{id}` и
«красивые» HTTPS-ссылки `https://gotravel.app/...` (App Links, после публикации
`assetlinks.json` — см. раздел ниже).

## Поддерживаемые ссылки

Основной формат — ссылки на сервер (в примерах release-адрес
`192.168.31.15:8080`, в debug-сборке — `127.0.0.1:8080`).

| Экран | Ссылка |
| --- | --- |
| Главная | `gotravel://192.168.31.15:8080` |
| Направления | `gotravel://192.168.31.15:8080/destinations` |
| Направление | `gotravel://192.168.31.15:8080/destination/{id}` |
| Туры | `gotravel://192.168.31.15:8080/tours` |
| Туры города | `gotravel://192.168.31.15:8080/tours?city=Paris` |
| Тур | `gotravel://192.168.31.15:8080/tour/{id}` |
| Билеты | `gotravel://192.168.31.15:8080/tickets?origin=Moscow&destination=Paris` |
| Билет | `gotravel://192.168.31.15:8080/ticket/{id}` |
| Готовое предложение | `gotravel://192.168.31.15:8080/voucher/{id}` |
| Корзина / заказы | `gotravel://192.168.31.15:8080/cart`, `gotravel://192.168.31.15:8080/orders`, `gotravel://192.168.31.15:8080/order/{id}` |

Те же пути работают для `http://192.168.31.15:8080/...`,
`https://gotravel.app/...` и коротких `gotravel://tour/{id}`,
`gotravel://ticket/{id}`, `gotravel://voucher/{id}`,
`gotravel://destination/{id}`, `gotravel://tours`, `gotravel://tickets`,
`gotravel://destinations`, `gotravel://cart`, `gotravel://orders`,
`gotravel://home`.

Параметр `city` в `/tours?city=...` принимается как по-русски, так и по-английски:
бэкенд GoTravel понимает оба варианта.

## App Links (https://gotravel.app)

GoTravel теперь собирается как самостоятельное приложение в модуле
`applications/GoTravel` (`applicationId = "com.example.gotravel"`). Именно его
манифест объявляет intent-filter с `android:autoVerify="true"` для
`gotravel.app` и `www.gotravel.app` (а также схему `gotravel://`).
В TravelApp (`com.example.travelapp`) GoTravel остаётся доступен как отдельная
активность из лончера, но App Links обрабатывает standalone-приложение.

Чтобы Android открывал ссылки сразу в приложении без выбора браузера,
на домене должен быть доступен файл:

```
https://gotravel.app/.well-known/assetlinks.json
```

Шаблон лежит в `docs/gotravel-assetlinks.json` и содержит записи для обоих
пакетов:

```json
[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "com.example.gotravel",
      "sha256_cert_fingerprints": ["<SHA-256 отпечаток ключа подписи APK>"]
    }
  },
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "com.example.travelapp",
      "sha256_cert_fingerprints": ["<SHA-256 отпечаток ключа подписи APK>"]
    }
  }
]
```

- Текущий шаблон содержит отпечаток локального debug-ключа, которым собирается
  отладочный APK: `BA:9F:5F:...:DD:FB`.
- Для release-сборки из CI (`KEYSTORE_PATH`) получите отпечаток ключа:

  ```powershell
  keytool -list -v -keystore <release.keystore> -alias <KEY_ALIAS> | Select-String "SHA256:"
  ```

  и добавьте его в массив `sha256_cert_fingerprints` (можно указать оба отпечатка).
- Файл должен отдаваться с `Content-Type: application/json` по HTTPS без редиректов.

## Проверка на устройстве

```powershell
adb shell am start -a android.intent.action.VIEW -d "gotravel://192.168.31.15:8080/tour/<tourId>"
adb shell am start -a android.intent.action.VIEW -d "gotravel://tour/<tourId>"
adb shell am start -a android.intent.action.VIEW -d "http://192.168.31.15:8080/tour/<tourId>"
adb shell am start -a android.intent.action.VIEW -d "https://gotravel.app/tour/<tourId>"
```

Проверить, что приложение `com.example.gotravel` зарегистрировало фильтр
для ссылок сервера:

```powershell
adb shell pm get-app-links com.example.gotravel
```

Если домен `gotravel.app` ещё не настроен, `https`-ссылки на него откроют
браузер, а ссылки на сервер и `gotravel://` всегда откроют GoTravel на нужном
экране. Кнопка «Назад» из deep link ведёт на главную GoTravel.
