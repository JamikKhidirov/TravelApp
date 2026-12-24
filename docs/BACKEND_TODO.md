# Доработки бэкенда khLink (Jeogram-Go) — план на ремонт

Дата фиксации: **19.12.2026**  
Стенд: `http://192.168.31.15:8080` (Swagger/OpenAPI 2.0 сохранён локально в `%TEMP%\khlink_swagger.json`; разбор его пробелов и лишних эндпоинтов — в п. 9).  
Клиент: `applications/khlink` (ветка `feature/jeogram-go/api-screens`), запросы идут на `/auth/...`, `/user/...`, `/chats/...`, `/messages/...`, `/contacts/...`, `/calls/...`, `/notifications/...`; WebSocket — `/ws?token=<access_token>` (дублируется заголовком `Authorization: Bearer <token>`).

Документ описывает **что именно нужно поправить на бэкенде**, в каком порядке, с примерами запросов/ответов, ожидаемым поведением WebSocket и способом проверки. В конце — сквозной чек-лист и список тестовых данных.

---

## Приоритеты

| Приоритет | Задача | Почему срочно |
|---|---|---|
| **P0** | [1. Публичный профиль `GET /users/{userId}`](#1-публичный-профиль-get-usersuserid) | Без него чужой профиль собирается fallback-ами и может показать заглушку «Пользователь» + UUID |
| **P0** | [2. Read receipts: `read_by`, реальный `status` и WS `message.read`](#2-read-receipts-read_by-реальный-status-и-ws-messageread) | Статус «Прочитано» и синие галочки живут только локально и теряются после перезагрузки ленты |
| **P0** | [3. WS-события реакций (add/remove) + `reactions` в сообщениях](#3-ws-события-реакций-addremove--reactions-в-сообщениях) | Удаление реакции не доезжает до второго участника; после reload реакции пропадают/рассинхронятся |
| **P0** | [4. Звонки: права получателя на end/join, `call.started`/`call.ended`, `client_url`](#4-звонки-livekit-права-получателя-события-и-client_url) | Получатель не может отклонить/завершить входящий звонок (403), второй участник не узнаёт о завершении |
| **P1** | [5. Presence: `last_seen_at`, события онлайн-статуса](#5-presence-last_seen_at-события-и-publicuser) | «Был(а) в сети» не приходит; статус в поиске/контактах/профиле неполный |
| **P1** | [6. Единый контракт WS-событий и payload-полей](#6-единый-контракт-ws-событий-и-payload-полей) | Клиент уже поддерживает алиасы, но разнобой в именах ломает уведомления, read receipts, звонки |
| **P1** | [7. Гигиена звонков: зависшие `active`, согласованность `/calls/active` и LiveKit](#7-гигиена-звонков-зависшие-active-и-согласованность-с-livekit) | `/calls/active` отдаёт старые «активные» звонки, которых уже нет в LiveKit |
| **P1** | [9. Swagger/OpenAPI: схемы ответов, тела запросов, realtime-каналы и безопасность](#9-swaggeropenapi-что-дополнить-и-почистить) | Все ответы описаны как `APIResponse` с `data: {}`, часть тел — `object`, legacy-каналы и публичные медиа не размечены; генераторы и новые клиенты не видят контракт |
| **P2** | [8. Единые ошибки API и семантика `GET /contacts/{id}`](#8-единые-ошибки-api-и-семантика-get-contactsid) | Упрощает диагностику и убирает 400 `contact not found` там, где ожидается 404/публичный профиль |
| **P2** | [10. Push-регистрация устройств (`POST /notifications/device`)](#10-push-регистрация-устройств-post-notificationsdevice) | `platform`+`token` обязательны, но ответ/upsert/доставка не описаны, а в Android push-токен пока не подключён |

> **Порядок работ:** сначала P0 (1–4), затем P1 (5–7, 9), затем P2 (8, 10) по остатку времени. Пункт 9 (Swagger) можно делать параллельно с backend-фиксами и закрыть вместе с ними. После каждого блока — проверка из раздела [«Как проверить после фикса»](#как-проверить-после-фикса).

---

## 1. Публичный профиль `GET /users/{userId}`

### Сейчас

- `GET /user/profile` и `GET /user/me` отдают **только свой** профиль.
- `GET /users/{userId}` в Swagger отсутствует.
- `GET /contacts/{user_id}` работает только для существующего контакта, иначе возвращает `400`:
  ```json
  {"success":false,"error":{"code":"bad_request","message":"contact not found"}}
  ```
- `GET /user/search?q=username` возвращает `PublicUser`, но без `online`/`last_seen_at`/`bio`.

Из-за этого Android в `UserRepositoryImpl.user(id)` вынужден перебирать `GET /contacts/{id}` → `GET /user/search?q=<username>` → `GET /contacts` → локальный `UserDirectory`, а при неудаче создаёт placeholder `User(id = id)` и показывает «Пользователь» и UUID вместо имени/аватара.

### Что нужно

Добавить `GET /users/{userId}` (альтернативно можно также расширить `GET /contacts/{id}`, но публичный эндпоинт по UUID — правильный контракт):

- доступен любому авторизованному пользователю по UUID;
- возвращает публичные поля: `id`, `username`, `display_name`, `avatar_url`, `bio`, `status`, `role`, `online`, `last_seen_at`, `created_at`;
- **не отдаёт** чужие `email` и `phone` (приватность; для своего профиля остаётся `/user/profile`);
- для несуществующего UUID — `404` в стандартном конверте ошибки;
- если пользователь заблокирован/удалён — согласованное поведение (`404` или `status: "banned"/"deleted"`).

### Контракт

Запрос:

```http
GET /users/c95f0e90-0fc7-4cad-8674-1f7fbb56bf94 HTTP/1.1
Host: 192.168.31.15:8080
Authorization: Bearer <access_token>
```

Успешный ответ `200 OK`:

```json
{
  "success": true,
  "data": {
    "id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "username": "ktest2",
    "display_name": "ktest2",
    "avatar_url": "",
    "bio": null,
    "status": "active",
    "role": "user",
    "online": false,
    "last_seen_at": "2026-12-19T09:15:00Z",
    "created_at": "2026-12-18T21:18:22Z"
  }
}
```

Не найдено `404 Not Found`:

```json
{
  "success": false,
  "error": {
    "code": "not_found",
    "message": "user not found"
  }
}
```

### Влияние на Android

- В шапке личного чата, в контактах и поиске профиль откроется сразу с реальными `display_name`/`username`/`avatar_url`/`bio` и presence.
- Исчезнет placeholder «Пользователь» + UUID у не-контактов (например, если открыть профиль из общего чата/поиска).
- После появления эндпоинта на клиенте нужно добавить `@GET("users/{id}")` в `UserApi` и вызывать его в `UserRepositoryImpl.user(id)` **до** fallback-цепочек.

### Проверка

```bash
curl -s "$BASE/users/$U2" -H "Authorization: Bearer $TOKEN1"
curl -s -o /dev/null -w "%{http_code}\n" "$BASE/users/00000000-0000-0000-0000-000000000000" -H "Authorization: Bearer $TOKEN1"   # ожидается 404
```

---

## 2. Read receipts: `read_by`, реальный `status` и WS `message.read`

### Сейчас

- `GET /chats/{chat_id}/messages` (и `GET /messages/{id}`) возвращают сообщение **без `read_by`**, а `status` всегда `"sent"`:
  ```json
  {
    "id": "42b12e82-ce05-41d1-b312-8ec17a435108",
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "sender_id": "84aff76b-8d1d-4441-a774-625d1a7a222c",
    "type": "text",
    "text": "reaction test",
    "created_at": "2026-12-18T21:19:49Z",
    "status": "sent"
  }
  ```
- `POST /chats/{chat_id}/read` с телом `{"message_ids": ["..."]}` работает и рассылает WS `message.read` обоим участникам — но отметки не сохраняются в ответе `GET .../messages`.
- `POST /messages/{id}/read` тоже существует; нужно, чтобы оба пути давали одинаковый результат и события.
- В Swagger у `MarkReadRequest` `message_ids` обязательное, `minItems: 1` — пустой массив даёт `422`.

Итог: после перезагрузки чата галочки «Прочитано» пропадают, а `isRead` рассчитывается только по локальным/WS-событиям.

### Что нужно

1. **Хранить read receipts на сервере**: при `POST /chats/{chat_id}/read` и `POST /messages/{id}/read` добавлять id читателя в `read_by` сообщений.
2. **Возвращать `read_by` и корректный `status`** в:
   - `GET /chats/{chat_id}/messages`;
   - `GET /messages/{id}`;
   - `GET /chats/{chat_id}/messages/search`, `GET /chats/{chat_id}/pinned`, `GET /chats/{chat_id}/media` (если там есть сообщения);
   - `POST /messages` / `POST /chats/{chat_id}/messages` (если возвращают сообщение).
3. **Семантика `status`**:
   - `"sent"` — доставлено/сохранено, ещё не прочитано;
   - `"read"` — прочитано хотя бы одним другим участником (для peer-чата это получатель; для группы Android помечает исходящее прочитанным, если есть любой читатель, отличный от отправителя и текущего пользователя);
   - `read_by` — полный массив UUID читателей (без дублей).
4. **WS `message.read`** отправлять обоим участникам (и остальным устройствам читателя), чтобы второй участник сразу видел синие галочки, не делая reload.

### Контракт

Чтение:

```http
POST /chats/cfa0e5c1-066a-41af-9655-bf633b6b5ff4/read HTTP/1.1
Authorization: Bearer <access_token_ktest2>
Content-Type: application/json

{"message_ids":["42b12e82-ce05-41d1-b312-8ec17a435108"]}
```

Ответ `200 OK` (формат `data` может быть любым, клиент не парсит его для галочек):

```json
{"success": true, "data": {"updated": 1}}
```

`GET /chats/{chat_id}/messages` после прочтения:

```json
{
  "success": true,
  "data": [
    {
      "id": "42b12e82-ce05-41d1-b312-8ec17a435108",
      "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
      "sender_id": "84aff76b-8d1d-4441-a774-625d1a7a222c",
      "type": "text",
      "text": "reaction test",
      "created_at": "2026-12-18T21:19:49Z",
      "status": "read",
      "read_by": ["c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"]
    }
  ]
}
```

WS-событие (пример на одно сообщение; при батче можно эмитить по событию на каждое сообщение или добавить `message_ids` и поддержать массив на клиенте):

```json
{
  "type": "message.read",
  "payload": {
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "message_id": "42b12e82-ce05-41d1-b312-8ec17a435108",
    "reader_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"
  }
}
```

> ⚠️ Важно: Android сейчас берёт читателя из `event.userId`, а транспорт извлекает его из `user_id` / `sender_id` / `from`. Поэтому в `message.read` **обязательно дублировать читателя в `user_id`** (или добавить `reader_id` в парсер Android дополнительно). `message_id` и `chat_id` обязательны — по ним обновляется конкретное сообщение только в открытом чате.

### Влияние на Android

- `Message.applyReadReceipt` и `KhLinkMapper` уже умеют читать `read_by` и `status`; после фикса статус «Прочитано» сохранится при перезагрузке чата и при cold start.
- `ChatViewModel` обрабатывает `message.read` точечно: `type == "message.read"`, `messageId = event.messageId`, `readerId = event.userId`.
- `POST /chats/{id}/read` вызывается из чата (`MarkChatReadUseCase`) и из уведомлений (`NotificationCenter.onChatOpened`).

### Проверка

1. `ktest1` отправляет сообщение в `$CHAT`.
2. `ktest2` вызывает `POST /chats/$CHAT/read` с id этого сообщения.
3. Под `ktest1` и `ktest2` открыт WS (или открыт чат в приложении): оба должны получить `message.read` с `user_id = U2`.
4. `ktest1` делает `GET /chats/$CHAT/messages` — у сообщения `status: "read"` и `read_by: [U2]`.
5. Перезапустить приложение под `ktest1`, открыть чат — сообщение остаётся с двумя синими галочками.

---

## 3. WS-события реакций (add/remove) + `reactions` в сообщениях

### Сейчас

- `POST /messages/{id}/reactions` с `{"emoji":"❤️"}` и `DELETE /messages/{id}/reactions?emoji=...` работают, `GET /messages/{id}/reactions` возвращает список (пример: `{"success":true,"data":[]}`).
- **WS-событие при добавлении/удалении реакции не приходит** (проверено: после `DELETE` события нет).
- В `GET /chats/{chat_id}/messages` у сообщений без реакций поле `reactions` отсутствует; нужно убедиться, что после появления реакций сервер отдаёт актуальный массив `reactions` в каждом сообщении (и в `GET /messages/{id}`).

### Что нужно

1. При **добавлении** и **удалении** реакции рассылать WS-событие всем участникам чата (включая остальные устройства автора реакции).
2. Назвать событие так, чтобы Android гарантированно обновил ленту: рекомендуется **`message.reaction`** или **`message.updated`** — `ChatViewModel` перезагружает сообщения для любого типа, содержащего `message` (с задержкой ~350 мс), и забирает `reactions` из `GET /chats/{chat_id}/messages`.
3. В payload обязательно включить `chat_id`, `message_id`, `emoji`, `user_id` (кто нажал), `action` (`add`/`remove`) и желательно итоговый массив `reactions` — тогда клиент сможет обновляться быстрее/без reload.
4. `GET /messages/{id}/reactions` должен быть согласован с `reactions` в сообщении и с WS-событием: `users` — массив UUID, `count` — количество пользователей (не сумма нажатий).

### Контракт

`GET /messages/{id}/reactions` → `200 OK`:

```json
{
  "success": true,
  "data": [
    {
      "emoji": "❤️",
      "count": 2,
      "users": [
        "84aff76b-8d1d-4441-a774-625d1a7a222c",
        "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"
      ]
    }
  ]
}
```

Сообщение в `GET /chats/{chat_id}/messages`:

```json
{
  "id": "42b12e82-ce05-41d1-b312-8ec17a435108",
  "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
  "sender_id": "84aff76b-8d1d-4441-a774-625d1a7a222c",
  "type": "text",
  "text": "reaction test",
  "created_at": "2026-12-18T21:19:49Z",
  "status": "sent",
  "reactions": [
    {
      "emoji": "❤️",
      "count": 1,
      "users": ["c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"]
    }
  ]
}
```

WS при добавлении:

```json
{
  "type": "message.reaction",
  "payload": {
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "message_id": "42b12e82-ce05-41d1-b312-8ec17a435108",
    "emoji": "❤️",
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "action": "add",
    "reactions": [
      {
        "emoji": "❤️",
        "count": 1,
        "users": ["c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"]
      }
    ]
  }
}
```

WS при удалении:

```json
{
  "type": "message.reaction",
  "payload": {
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "message_id": "42b12e82-ce05-41d1-b312-8ec17a435108",
    "emoji": "❤️",
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "action": "remove",
    "reactions": []
  }
}
```

> Если событие называется `message.reaction`, Android уже отреагирует на него перезагрузкой сообщений (потому что тип содержит `message`). Если называете иначе (например, `reaction.updated`), это нужно отдельно обрабатывать в `ChatViewModel`.

### Влияние на Android

- Сейчас Android делает оптимистичное добавление/удаление (`toggleReaction`) с откатом при ошибке, но после успеха `load()` не вызывает и ждёт серверных событий/перезагрузки.
- После фикса реакции второго участника и удаление реакции будут приходить в реальном времени; после любого reload ленты реакции сохранятся (сейчас `mergeLoadedMessages` сохраняет старые реакции, если сервер вернул пустой список, но для новых пользователей/устройств нужен именно серверный список `reactions`).

### Проверка

1. Слушать WS под `ktest1` и `ktest2`.
2. `ktest1`: `POST /messages/$MID/reactions` с `{"emoji":"🔥"}` → оба получили `message.reaction` с `action: "add"`; `GET /messages/$MID/reactions` содержит `🔥` с `count: 1`, `users: [U1]`.
3. `ktest2`: `DELETE /messages/$MID/reactions?emoji=%F0%9F%94%A5` → оба получили `message.reaction` с `action: "remove"` и пустым `reactions`; `GET .../reactions` → `[]`.
4. `GET /chats/$CHAT/messages` под обоими аккаунтами → `reactions` соответствует состоянию.

---

## 4. Звонки LiveKit: права получателя, события и `client_url`

### Сейчас (проверено вживую)

- `POST /calls/livekit/start` с `{"chat_id":"...","type":"audio|video","group":false}` создаёт звонок и возвращает `{call, room_name, client_url}`; `GET /calls/livekit/{id}/token` возвращает `{token, room_name, client_url}`; `POST /calls/livekit/{id}/mute` с `{"kind":"audio|video","muted":true}` работает; `POST /calls/livekit/{id}/join`, `POST /calls/livekit/{id}/end` есть в Swagger.
- `client_url` приходит в виде `ws://192.168.31.15:7880` (Android дополнительно нормализует `http(s)` → `ws(s)` в `normalizeLiveKitUrl`).
- **Проблема прав**: `POST /calls/livekit/{id}/end` для получателя (не инициатора) может вернуть `403`. В `CallViewModel` завершение/отклонение вызывающего/входящего звонка вызывает `EndCallUseCase`; при 403 у получателя звонок не закрывается на сервере, а ``call.ended`` второму участнику не приходит.
- Не подтверждена доставка WS `call.started` получателю (нужно, чтобы входящий звонок приходил, даже если экран чата не открыт) и `call.ended` **обоим** участникам (сейчас `CallViewModel` слушает `call.ended` и завершает экран, `NotificationCenter` отменяет уведомление по `call_id`).

### Что нужно

1. **Разрешить `end` любому участнику звонка**, а не только инициатору: для получателя это «отклонить входящий» / «завершить». Эндпоинт должен быть идемпотентным (повторный end → `200`, не `403/404/500`).
2. **Проверять членство в чате** для `token`, `join`, `mute`, `end`: доступ только участникам чата/звонка; чужим — `403/404`.
3. **Статусы**: при end/decline выставлять `status: "ended"` (или `declined`/`missed` при необходимости), `ended_at`; активные звонки исключать из `GET /calls/active`.
4. **WS `call.started`** — всем участникам чата, кроме инициатора (или всем, клиент сам фильтрует self по `initiator`/`initiator_id`/`user_id`). Обязательно с объектом `call` и полем `id`.
5. **WS `call.ended`** — обоим участникам (и остальным устройствам) с `call_id`, `chat_id`, `status`, `ended_by`, `ended_at`.
6. **`client_url`** — отдавать сразу `ws://` (или `wss://` для TLS), без `http(s)://`; это соответствует контракту LiveKit SDK и убирает лишнюю нормализацию на клиенте.
7. Для групповых звонков (`group: true`) — рассылать события всем участникам группы.

### Контракт

Старт звонка:

```http
POST /calls/livekit/start HTTP/1.1
Authorization: Bearer <access_token_ktest1>
Content-Type: application/json

{"chat_id":"cfa0e5c1-066a-41af-9655-bf633b6b5ff4","type":"audio","group":false}
```

Ответ `201 Created`:

```json
{
  "success": true,
  "data": {
    "call": {
      "id": "b66a0b1a-7923-4485-9fb2-7eee37a08aad",
      "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
      "initiator": "84aff76b-8d1d-4441-a774-625d1a7a222c",
      "type": "audio",
      "mode": "peer",
      "status": "active",
      "started_at": "2026-12-19T09:30:00Z"
    },
    "room_name": "jeogram_b66a0b1a-7923-4485-9fb2-7eee37a08aad",
    "client_url": "ws://192.168.31.15:7880"
  }
}
```

Токен:

```http
GET /calls/livekit/b66a0b1a-7923-4485-9fb2-7eee37a08aad/token HTTP/1.1
Authorization: Bearer <access_token_ktest2>
```

Ответ `200 OK`:

```json
{
  "success": true,
  "data": {
    "token": "eyJhbGciOi...",
    "room_name": "jeogram_b66a0b1a-7923-4485-9fb2-7eee37a08aad",
    "client_url": "ws://192.168.31.15:7880"
  }
}
```

Завершение/отклонение:

```http
POST /calls/livekit/b66a0b1a-7923-4485-9fb2-7eee37a08aad/end HTTP/1.1
Authorization: Bearer <access_token_ktest2>
```

Ответ `200 OK`:

```json
{"success": true, "data": {"id": "b66a0b1a-7923-4485-9fb2-7eee37a08aad", "status": "ended"}}
```

Mute:

```http
POST /calls/livekit/b66a0b1a-7923-4485-9fb2-7eee37a08aad/mute HTTP/1.1
Authorization: Bearer <access_token_ktest2>
Content-Type: application/json

{"kind":"audio","muted":true}
```

WS `call.started` (получателю):

```json
{
  "type": "call.started",
  "payload": {
    "call": {
      "id": "b66a0b1a-7923-4485-9fb2-7eee37a08aad",
      "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
      "initiator": "84aff76b-8d1d-4441-a774-625d1a7a222c",
      "type": "audio",
      "mode": "peer",
      "status": "active",
      "started_at": "2026-12-19T09:30:00Z"
    },
    "room_name": "jeogram_b66a0b1a-7923-4485-9fb2-7eee37a08aad"
  }
}
```

WS `call.ended` (обоим):

```json
{
  "type": "call.ended",
  "payload": {
    "call_id": "b66a0b1a-7923-4485-9fb2-7eee37a08aad",
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "status": "ended",
    "ended_by": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "ended_at": "2026-12-19T09:31:10Z",
    "reason": "declined"
  }
}
```

### Влияние на Android

- `CallViewModel` при `CallIntent.Decline`/`End` вызывает `EndCallUseCase` и слушает `call.ended` по `event.callId == callId`; 403 у получателя сейчас проглатывается (`runCatching`), но на сервере звонок остаётся активным.
- `NotificationCenter` показывает входящий звонок по `call.started` (фильтруя self по `initiatorId`/`userId`) и отменяет уведомление по `call.ended`/открытию экрана.
- `CallScreen`/`CallViewModel` уже запрашивают `token` и нормализуют `client_url`.
- В `RealtimeService` `callId` берётся из `call_id` или `call.id` в `call`-объекте — сохраняйте эти поля.

### Проверка

1. `ktest1` создаёт звонок в `$CHAT`; у `ktest2` на WS приходит `call.started` с `call.id` и `call.initiator = U1`.
2. `ktest2` получает токен `GET /calls/livekit/{id}/token` → `200`; `ktest1` и `ktest2` подключаются к комнате (Android: нажать «Ответить»/принять звонок).
3. `ktest2` (не инициатор) вызывает `POST /calls/livekit/{id}/end` → `200` (не `403`); оба получают `call.ended`; у обоих экран/уведомление закрываются.
4. `GET /calls/active` под обоими не содержит завершённый звонок.
5. Проверить `client_url` в ответах start/token — `ws://...` или `wss://...`.

---

## 5. Presence: `last_seen_at`, события и `PublicUser`

### Сейчас

- `GET /user/presence?ids=<uuid1>,<uuid2>` возвращает только карту онлайн-флагов:
  ```json
  {"success":true,"data":{"online":{"84aff76b-8d1d-4441-a774-625d1a7a222c":false,"c95f0e90-0fc7-4cad-8674-1f7fbb56bf94":false}}}
  ```
- `last_seen_at`/`last_seen` в ответе отсутствуют.
- `PublicUser` в `GET /user/search?q=ktest2` содержит `id`, `email`, `username`, `display_name`, `avatar_url`, `status`, `role`, `created_at`, но **без** `online`, `last_seen_at`, `bio`.
- Android `PresenceRepositoryImpl` уже слушает WS `presence*`, `user.status`, `user.online`, `user.offline`, `online.status`, а также активности `message.new`/`notification`/`call.started`; ждёт `user_id`, `online`/`is_online`/`status`, `last_seen_at`.

### Что нужно

1. Расширить `GET /user/presence?ids=...` картой `last_seen` (можно `last_seen_at`), не ломая существующее поле `online`:
   ```json
   {
     "success": true,
     "data": {
       "online": {"<uuid1>": true, "<uuid2>": false},
       "last_seen": {
         "<uuid1>": null,
         "<uuid2>": "2026-12-19T09:20:00Z"
       }
     }
   }
   ```
2. В `PublicUser` (поиск, контакты, `GET /users/{id}`, `GET /user/profile` для себя) добавить `online` (bool) и `last_seen_at` (ISO-8601 UTC или `null`, если онлайн).
3. Отправлять WS-события присутствия при подключении/отключении WS/уходе в фон:
   - `user.status` (или `presence`) с `{"user_id":"<uuid>","online":false,"last_seen_at":"2026-12-19T09:20:00Z"}`;
   - для `online: true` — `last_seen_at: null`;
   - широковещательно участникам общих чатов/контактов (или всем заинтересованным).
4. Учитывать настройку `online_visible` (если пользователь скрыл онлайн — не раскрывать его статус другим, либо отдавать `online: false`/`last_seen: null`).
5. Игнорировать устаревшие/разорванные соединения (несколько устройств: онлайн, пока есть хотя бы одно активное WS; `last_seen_at` обновлять при уходе последнего).

### Контракт

WS:

```json
{
  "type": "user.status",
  "payload": {
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "online": true,
    "last_seen_at": null
  }
}
```

```json
{
  "type": "user.status",
  "payload": {
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "online": false,
    "last_seen_at": "2026-12-19T09:20:00Z"
  }
}
```

### Влияние на Android

- `PresenceRepositoryImpl.handleRealtimeEvent` поддерживает типы, содержащие `presence`, и `user.status`/`user.online`/`user.offline`/`online.status`; `online` читается из `event.online`/поля `online`/`is_online`/`status`, `last_seen_at` — из payload или вложенных `user`/`presence`/`data`.
- `GET /user/presence` маппер сейчас читает `data.online`; дополнительные поля можно начать читать для отображения «был(а) в сети» после рестарта без WS-истории.
- UI уже показывает «онлайн» / «был(а) в сети …» в чатах, списке чатов, контактах и профиле.

### Проверка

```bash
curl -s "$BASE/user/presence?ids=$U1,$U2" -H "Authorization: Bearer $TOKEN1"
curl -s "$BASE/user/search?q=ktest2" -H "Authorization: Bearer $TOKEN1"
```

Плюс подключить WS под `ktest2`, отключить/закрыть приложение и убедиться, что `ktest1` получил `user.status` с `online: false` и `last_seen_at`.

---

## 6. Единый контракт WS-событий и payload-полей

### Сейчас

Android-транспорт `core/network/RealtimeService.kt` поддерживает гибкие алиасы, чтобы пережить разнобой:

- тип события: `type` / `event` / `name`;
- тело: `payload` или `data` (если нет — корень);
- `chat_id`: `chat_id` / `chatId`, также ищется в `call`-объекте и корне;
- пользователь: `user_id` / `sender_id` / `from`, для звонков — `call.initiator`; парсер уведомлений дополнительно смотрит `initiator_id`/`initiatorId`, вложенные `sender`/`from`;
- `message_id`: `message_id` / `id` (для `message.new`) / `message.id`;
- `call_id`: `call_id` / `call.id` / `id` (для `call.*`);
- presence: `online` / `is_online` / `status: online|offline`, вложенные `user`/`presence`/`data`.

Но разнобой приводит к ошибкам: например, если в `message.read` нет `user_id`, событие игнорируется; если у `call.started` нет `chat_id`/`id` — уведомление о звонке не показывается.

### Требуемый канонический формат

Транспорт: `ws(s)://<host>:<port>/ws?token=<access_token>` (заголовок `Authorization: Bearer <token>` тоже принимается). Кадр — JSON-объект:

```json
{
  "type": "<event.type>",
  "payload": { }
}
```

| `type` | Обязательные поля `payload` | Получатели | Назначение в Android |
|---|---|---|---|
| `message.new` | `id`, `chat_id`, `sender_id`, `type` (`text/voice/image/video/document`), `text`, `media_url`, `created_at`, `status`, `reactions` (опц.) | все участники чата, включая отправителя (его другие устройства) | обновление открытого чата, локальное уведомление (не для своих `sender_id`) |
| `notification` | `chat_id`, `message_id`, `user_id`/`sender_id`, `title`, `body`, `type`, `read` | получатель | локальное уведомление с reply/mark-read |
| `message.read` | `chat_id`, `message_id`, `user_id` (читатель) + `reader_id` | оба участника / устройства | синие галочки без reload |
| `message.reaction` | `chat_id`, `message_id`, `emoji`, `user_id` (автор реакции), `action` (`add`/`remove`), `reactions[]` | все участники чата | перезагрузка/обновление реакций |
| `typing` | `chat_id`, `user_id`, `typing` (bool) | остальные участники | индикатор «печатает…» |
| `presence` / `user.status` | `user_id`, `online` (bool), `last_seen_at` (ISO/null) | участники общих чатов/контакты | presence в UI |
| `call.started` | `call: {id, chat_id, initiator, type, mode, status, started_at}`, `room_name` | все участники чата (клиент отфильтрует self) | входящий экран/уведомление звонка |
| `call.ended` | `call_id`, `chat_id`, `status`, `ended_by`, `ended_at` | все участники чата | закрыть экран/отменить уведомление |
| `profile.updated` (опц.) | `user_id` | участники общих чатов | перезагрузка профиля/чата |

> В Swagger описание `GET /ws` перечисляет только `message.new`, `message.edited`, `message.read`, `call.started`, `call.ended`, `user.status`, `presence` и не содержит payload-схем. Синхронизируйте список с таблицей выше — в описании не хватает `message.reaction`, `notification`, `typing`, `profile.updated` (подробнее см. п. 9.3).

Правила:

- **Всегда передавайте UUID** отправителя/инициатора/читателя/автора реакции в `user_id`/`sender_id`/`initiator`. Android отбрасывает собственные уведомления, сравнивая эти поля с `currentUserId`; если поле отсутствует — уведомление может прийти самому отправителю.
- **События чата должны содержать `chat_id`** — иначе `ChatViewModel` их игнорирует для открытого чата (`belongsHere`), а уведомления не привяжутся к чату.
- **`call.ended` должен содержать `call_id`** (в корне payload или в `call.id`) — по нему закрывается звонок и отменяется уведомление.
- **Не отправляйте `notification` и `call.started` инициатору** (лучше на сервере), но клиентская фильтрация self останется как страховка.
- **Дедупликация**: Android-уведомления дедуплицируют `message.new`/`notification` по `message_id` в пределах 3 минут; повторная доставка того же события допустима, но нежелательна.
- **Keepalive**: приложение игнорирует `ping`/`pong`; используйте WebSocket ping-фреймы или шлите `{"type":"ping"}` и не считайте отсутствие pong ошибкой.

---

## 7. Гигиена звонков: зависшие `active` и согласованность с LiveKit

### Сейчас

`GET /calls/active` под тестовым аккаунтом вернул **13 записей** со `status: "active"` и датами `16 декабря`, при этом `GET /calls/livekit/rooms` показывает комнаты с `active: false` / `participant_count: 0`. То есть в БД звонки остаются активными после завершения/обрыва.

### Что нужно

- При `end`/`decline`/потере всех участников переводить звонок в `ended`/`missed` и проставлять `ended_at`.
- Добавить фоновый cleanup/expiry: звонок без активности дольше N минут (например, 1–2 минуты без участников в LiveKit или TTL для входящего без ответа) переводить в `missed`/`ended`.
- `GET /calls/active` должен возвращать только реально активные звонки, доступные текущему пользователю (его чаты), и не содержать дублей/завершённых.
- Проверять состояние комнаты LiveKit при сомнении (room exists & participants > 0 или недавно создан).

### Влияние на Android

- Экран звонков/история и логика входящих могут путаться из-за старых «активных» звонков; после фикса `/calls/active` станет надёжным источником для восстановления активного звонка.

---

## 8. Единые ошибки API и семантика `GET /contacts/{id}`

### Сейчас

- `GET /contacts/{user_id}` для не-контакта возвращает `400 {"success":false,"error":{"code":"bad_request","message":"contact not found"}}`.
- Ошибки в целом приходят в конверте `{"success":false,"error":{"code":"...","message":"..."}}`, но коды не всегда соответствуют смыслу (`400` вместо `404`, `403` на end звонка получателем и т.п.).

### Что нужно

- Для отсутствующего ресурса (`GET /users/{id}`, `GET /contacts/{id}` для не-контакта, `GET /calls/livekit/{id}/...`) — `404` с `code: "not_found"`.
- Для отсутствия прав (чужой чат/звонок) — `403` с `code: "forbidden"`.
- Для невалидного тела/параметров — `400`/`422` с понятным `message` (например, `message_ids` не должен быть пустым для `POST /chats/{id}/read`).
- `GET /contacts/{id}` может продолжать отдавать данные контакта, но для произвольного пользователя клиент будет использовать `GET /users/{id}` (см. п. 1).

---

## 9. Swagger/OpenAPI: что дополнить и почистить

### Сейчас

Сохранённый Swagger (`%TEMP%\khlink_swagger.json`, Swagger 2.0, `host: 192.168.31.15:8080`, 136 paths / 188 операций, 79 definitions) перечисляет почти все роуты, которые вызывает Android, но как контракт он неполный и шумный:

- **Ни у одного эндпоинта нет схемы ответа**: везде `schema: {"$ref": ".../APIResponse"}`, а у `APIResponse.data` тип `{}`. Моделей `PublicUser`, `Message`, `Reaction`, `Call`, `LiveKitToken`, `UploadedMedia`, `Presence` в `definitions` нет.
- **Часть тел запросов описана как `body: object`** без полей: `PUT /chats/{chat_id}`, `POST /chats/{chat_id}/participants`.
- **`POST /chats/{chat_id}/messages` требует `chat_id` в теле** `SendMessageRequest`, хотя id уже есть в path (Android сейчас шлёт его и в path, и в body).
- **Нет схем ответа** у `POST /media/upload`, `POST /notifications/device`, `/auth/*`, `/calls/livekit/*` и остальных.
- **Realtime-каналы описаны вразнобой**: `/ws` — основной, рядом `/socket.io/` («тот же канал») и `/calls/ws` (только `101`, без описания), причём у `/socket.io/` нет `security`.
- **Дубли звонков**: legacy `/calls/*` и `/calls/livekit/*` с похожими, но разными DTO (`mode` vs `group`).
- **Медиа отдаётся без `security`**: `GET /media/{id}`, `/media/{id}/download`, `/media/{id}/thumbnail`, `/media/{type}/{file}`.
- **`definitions` частично продублированы** под длинным (`github_com_jeogram_messenger_internal_modules_*`) и коротким (`modules_*`) именами (например, `startCallRequest`, `muteRequest`, `changePasswordRequest`, `syncRequest`, `userStatusRequest`).
- **`/phone/*` (52 операции), `/admin/*` (15 операций), `/e2ee/*`** не относятся к khLink, но лежат в общем Swagger; у `/phone/*` к тому же тела `POST` описаны как `array` без `items`.

### 9.1. Схемы ответов вместо `data: {}`

Нужно завести именованные модели и ссылаться на них из `data` (в Swagger 2.0 — через `allOf` от `APIResponse` или отдельный `XxxResponse`). Минимум для khLink:

```json
{
  "PublicUser": {
    "type": "object",
    "properties": {
      "id": {"type": "string", "format": "uuid"},
      "username": {"type": "string"},
      "display_name": {"type": "string"},
      "avatar_url": {"type": "string"},
      "bio": {"type": "string", "x-nullable": true},
      "status": {"type": "string"},
      "role": {"type": "string"},
      "online": {"type": "boolean"},
      "last_seen_at": {"type": "string", "format": "date-time", "x-nullable": true},
      "created_at": {"type": "string", "format": "date-time"}
    }
  },
  "Reaction": {
    "type": "object",
    "required": ["emoji", "count", "users"],
    "properties": {
      "emoji": {"type": "string"},
      "count": {"type": "integer"},
      "users": {"type": "array", "items": {"type": "string", "format": "uuid"}}
    }
  },
  "UploadedMedia": {
    "type": "object",
    "required": ["url"],
    "properties": {
      "id": {"type": "string", "format": "uuid"},
      "url": {"type": "string"},
      "type": {"type": "string", "enum": ["image", "voice", "video", "document"]},
      "mime_type": {"type": "string"},
      "size": {"type": "integer"}
    }
  },
  "LiveKitToken": {
    "type": "object",
    "required": ["token", "room_name", "client_url"],
    "properties": {
      "token": {"type": "string"},
      "room_name": {"type": "string"},
      "client_url": {"type": "string", "example": "wss://livekit.example.com"}
    }
  }
}
```

Плюс `Message` с полями `id`, `chat_id`, `sender_id`, `type` (`text|voice|image|video|document`), `text`, `media_url`, `reply_to_id`, `reply_preview`, `reactions[]`, `created_at`, `edited_at`, `status` (`sent|read`), `read_by[]` (см. п. 2–3), `Call` (`id`, `chat_id`, `initiator_id`/`initiator`, `type`, `status`, `started_at`, `ended_at`, `room_name`, `client_url`, `participants`) и `Presence` (`online` map + `last_seen`/`last_seen_at`, см. п. 5). Для nullable-полей в Swagger 2.0 используйте `x-nullable` (в OpenAPI 3 — `nullable`).

- Для каждого используемого эндпоинта — `200`/`201` с типизированным `data` и примерами, а также ошибки `400/401/403/404/409/422/429` со схемой `APIResponse`/`APIError`.
- Для списочных ответов (`GET /chats`, `/chats/{id}/messages`, `/contacts`, `/notifications`, `/calls/history`, поиск) — `meta: {page, limit, total}` и единый формат: массив в `data` или `{items, ...}`. Сейчас `data` может быть и массивом, и объектом.

### 9.2. Тела запросов: `object` и несогласованные DTO

| Эндпоинт | Сейчас в Swagger | Что шлёт/ждёт Android | Что сделать |
|---|---|---|---|
| `PUT /chats/{chat_id}` | `body: object` | `UpdateChatRequest {title?, avatar_url?}` | Добавить `UpdateChatRequest` (`title` ≤ 128, `avatar_url` ≤ 512). |
| `POST /chats/{chat_id}/participants` | `body: object` | `AddParticipantRequest {user_id}` | Описать `{user_id: uuid}` (required), ответ и ошибки `403/404/409`. |
| `POST /chats/{chat_id}/messages` | `SendMessageRequest`, required `chat_id`, `type` | шлёт `chat_id` и в path, и в body | Сделать `chat_id` необязательным/игнорируемым для path-версии (или проверять совпадение), оставить required для `POST /messages`. |
| `POST /chats/{chat_id}/typing` | нет тела и схемы ответа | `POST` без тела | Описать пустой ответ и WS-событие `typing` (`chat_id`, `user_id`, `typing`). |
| `POST /user/avatar` | `consumes: application/json`, `UpdateProfileRequest` | JSON с `avatar_url` (файл не шлёт) | Уточнить в описании: файл сначала через `POST /media/upload`, затем `avatar_url`; либо переименовать в `POST /user/avatar-url` / сделать multipart. |
| `POST /auth/2fa/enable`, `/disable` | нет тела и схемы ответа | вызывает без тела | Описать ответ `enable` (секрет/QR/ссылку или `{enabled:true}`) и `disable`, а также ошибки. |
| `DELETE /messages/{id}/reactions` | `emoji` query (required) | `emoji` query | Указать поведение при отсутствии реакции (идемпотентно `200` или `404`) и формат ответа. |
| `POST /notifications/read` | `notification.MarkReadRequest {ids?}` | `{ids: []}` | Переименовать в `NotificationMarkReadRequest`, чтобы не путать с message `MarkReadRequest {message_ids}`; описать пустой `ids` (= все). |
| `POST /contacts/sync` | `syncRequest {user_ids[]}` | `user_ids[]`; ответ читается как число или `{added|count|total}` | Описать фактический ответ (сколько добавлено/список найденных) и поведение при пустом массиве. |
| `POST /messages/{id}/reactions` | `ReactRequest {emoji}` | `{emoji}` | Добавить примеры (в т.ч. ZWJ/скин-тоны), лимит длины и семантику повторного нажатия. |

Дубли auth и профиля:

- `GET /auth/me`, `GET /user/me`, `GET /user/profile` — три эндпоинта с одним смыслом (Android вызывает все три из `AuthApi`/`UserApi`). Нужно выбрать канонический (например, `GET /user/me`) и либо пометить остальные `deprecated: true`, либо описать как алиасы с одинаковой схемой `User`.
- `POST /auth/logout`, `/auth/logout-all`, `GET /auth/sessions` — добавить схемы (`sessions[]` с `id`, `device`, `created_at`, `current`).

### 9.3. Realtime в Swagger: `/ws` vs `/socket.io/` vs `/calls/ws`

- **`GET /ws`** — канонический канал (см. п. 6). В Swagger уже есть `security: BearerAuth` и описание: авторизация через `Authorization: Bearer` или `?token=`, ping каждые 30 с, кадры `{"type":"<event>","payload":{...}}`, примеры событий `message.new`, `message.edited`, `message.read`, `call.started`, `call.ended`, `user.status`, `presence`. Нужно:
  - добавить в описание отсутствующие события `message.reaction`, `notification`, `typing`, `profile.updated`;
  - добавить query-параметр `token` (Android ходит на `/ws?token=<access_token>`) в `parameters`, т.к. `security` в Swagger UI не показывает query-токен;
  - перечислить обязательные поля payload (таблица в п. 6) — в Swagger их сейчас нет; при желании — vendor-расширение `x-websocket-events` или отдельный AsyncAPI-документ, т.к. Swagger 2.0 не умеет описывать WS-события.
- **`GET /socket.io/`** — по описанию «тот же realtime-канал, но поверх Socket.IO», подключение `/socket.io/?token=<access_token>&EIO=3&transport=websocket`, события идентичны `/ws`. В Swagger у него нет `security` (токен только в query) и ответ `200` вместо `101`. khLink его не использует: пометить `deprecated: true` (или явно написать «legacy, не использовать новым клиентам») и не публиковать в клиентском контракте.
- **`GET /calls/ws`** — «WebRTC-сигналинг (WebSocket)», в Swagger только `security` и ответ `101`, без событий и payload. khLink не подключается к нему (звонки — LiveKit SDK + события `call.started`/`call.ended` в `/ws`). Либо описать протокол, либо пометить `deprecated: true`; если legacy ещё нужен — вынести в тег `legacy`.

### 9.4. Legacy-звонки `/calls/*` и `/calls/livekit/*`

Сейчас в Swagger два параллельных семейства:

- **`/calls/livekit/*`**: `POST /calls/livekit/start`, `GET /{id}/token`, `POST /{id}/end|join|mute`, `GET /{id}/participants|recording`, `POST /{id}/record/start|stop`, `GET /calls/livekit/rooms|ice-servers`. Android использует `start`, `token`, `end`, `mute`.
- **`/calls/*` (legacy)**: `POST /calls`, `/{id}/end|join|mute|record|recording`, `GET /calls/{id}|history|active|ice-servers`, `/calls/ws`. Android дополнительно использует `GET /calls/{id}`, `GET /calls/history`, `GET /calls/active`, `GET /calls/ice-servers`, `POST /calls/{id}/record`, `POST /calls/{id}/recording`.

Что нужно:

1. Пометить legacy-эндпоинты `deprecated: true` и явно написать, что новые звонки создаются через `/calls/livekit/start`, а `GET /calls/{id}`, `/calls/history`, `/calls/active` возвращают и LiveKit-звонки (см. п. 7).
2. Согласовать DTO старта: legacy `startCallRequest {chat_id, type, mode?: "peer|group"}`, LiveKit `startCallRequest {chat_id, type, group?: bool}` — одинаковые имена у разных схем путают генераторы; назвать `StartCallRequest` / `StartLiveKitCallRequest` и описать, какая схема где.
3. Запись: legacy `POST /calls/{id}/record {action: start|stop}` и `POST /calls/{id}/recording {url}` не соответствуют LiveKit-методам `/calls/livekit/{id}/record/start|stop` и `GET /calls/livekit/{id}/recording`. Android вызывает legacy-версии для звонка, начатого через LiveKit, — либо сделать legacy прокси на LiveKit, либо перевести Android на `/calls/livekit/{id}/record/*` и пометить legacy как deprecated.
4. `GET /calls/ice-servers` (legacy, используется Android) и `GET /calls/livekit/ice-servers` — описать, что возвращать (LiveKit сам выдаёт ICE в токене; если endpoint оставлен — алиас/заглушка с явным описанием).
5. Описать единую схему `Call` (`id`, `chat_id`, `initiator_id`/`initiator`, `type`, `status`, `started_at`, `ended_at`, `room_name`, `client_url`) и правило `client_url`: всегда `ws://`/`wss://` (Android нормализует `http(s)` → `ws(s)`, но контракт должен быть `ws(s)://`).
6. `GET /calls/livekit/rooms` — диагностический эндпоинт; описать ответ или ограничить админами.

### 9.5. Безопасность в Swagger

Без `security` сейчас объявлены 8 публичных auth-эндпоинтов (`POST /auth/login`, `/register`, `/refresh`, `/forgot-password`, `/request-otp`, `/reset-password`, `/verify-otp`, `/auth/2fa/verify`) — это нормально. Но также без `security`:

- `GET /media/{id}`, `GET /media/{id}/download`, `GET /media/{id}/thumbnail`, `GET /media/{type}/{file}`;
- `GET /socket.io/`.

Что сделать:

- **Определиться с политикой медиа** и отразить её в Swagger. Если файлы публичны по UUID (удобно для загрузчика изображений/плеера без заголовков) — так и написать в `description`, использовать неугадываемые UUID-имена, не класть в URL чувствительные данные, проверить, что `DELETE /media/{id}` (Bearer) проверяет владельца. Если медиа приватные — перейти на Bearer или краткоживущие подписанные URL (`?expires=...&sig=...`), но тогда Android-загрузчику изображений/аудио нужно будет передавать `Authorization` (сейчас это не гарантируется).
- **`GET /media/{type}/{file}`**: зафиксировать белый список `type` (`image|voice|video|document`) и валидацию `file` (без `..`, `/`, `\`, только выданные сервером имена) — иначе возможен path traversal и доступ к чужим файлам.
- **`/socket.io/`**: либо `security` + описание query-токена, либо `deprecated: true` (см. 9.3).
- `BearerAuth` как `apiKey` в `Authorization` для Swagger 2.0 корректен; при переходе на OpenAPI 3 — `type: http, scheme: bearer, bearerFormat: JWT`. В Swagger UI учтите, что это не влияет на WebSocket — для `/ws` нужен query-параметр `token` в `parameters`.
- Добавить в Swagger описания ошибок `401` (истёк/невалиден токен) и `403` (нет доступа к чату/звонку/медиа).

### 9.6. `POST /media/upload`: контракт загрузки и ответа

Сейчас: `consumes: multipart/form-data`, поля `type: string` (`image|voice|video|document`) и `file: file`, ответ `201 APIResponse` с `data: {}`. Нужно описать `data` и ограничения:

```http
POST /media/upload HTTP/1.1
Authorization: Bearer <access_token_ktest1>
Content-Type: multipart/form-data; boundary=----khlink

------khlink
Content-Disposition: form-data; name="type"

image
------khlink
Content-Disposition: form-data; name="file"; filename="photo.jpg"
Content-Type: image/jpeg

<binary>
------khlink--
```

Ожидаемый ответ `201 Created` (поля — ориентир, важно наличие `url` или `id`):

```json
{
  "success": true,
  "data": {
    "id": "7d7b2c88-2f5b-4b1e-9d0f-4e1a3f0f9b11",
    "url": "http://192.168.31.15:8080/media/image/7d7b2c88-2f5b-4b1e-9d0f-4e1a3f0f9b11.jpg",
    "type": "image",
    "mime_type": "image/jpeg",
    "size": 483920
  }
}
```

Android (`ChatRepositoryImpl.uploadMedia` → `KhLinkMapper.uploadedMediaUrl`) читает строку из `data`/`data.media`/`data.file`, либо ключи `url`/`media_url`/`file_url`/`path`/`location`, либо `id` (тогда собирает `media/{id}`). Поэтому:

- гарантируйте `data.url` (абсолютный или относительный) либо `data.id`;
- опишите лимиты размера/MIME (и коды `413`/`415`), голосовые (`voice`, m4a/aac/ogg), превью для `image`/`video` (`GET /media/{id}/thumbnail`), поведение при вирусах/модерации (если есть);
- укажите, какие из ссылок `GET /media/{id}`, `/media/{id}/download`, `/media/{id}/thumbnail`, `/media/{type}/{file}` возвращаются в `media_url`/`url` и требуют ли они авторизации (см. 9.5).

### 9.7. Прочие используемые эндпоинты без описания

- **`GET /chats/{chat_id}/unread`** — фактически возвращает `{"success":true,"data":{"unread":0}}`; зафиксировать в схеме `{unread: integer}`.
- **`GET /user/presence?ids=`** — `ids` через запятую (пусто — все онлайн); сейчас отдаёт `data.online` map без `last_seen`; нужна схема с `online` и `last_seen`/`last_seen_at` (п. 5) и описание дубля `GET /user/online` («список онлайн-друзей») — объединить/алиасить.
- **`GET /user/search?q=`** — в `PublicUser` нужны `online`, `last_seen_at`, `bio` (п. 1, 5) и описание, по каким полям идёт поиск (username/email/phone) и минимальная длина `q`.
- **Поиск и выборки**: `GET /chats/search?q=`, `GET /messages/search?q=`, `GET /chats/{chat_id}/messages/search?q=`, `GET /chats/{chat_id}/pinned?limit=`, `GET /chats/{chat_id}/media?limit=` — описать формат `data` (список сообщений/чатов), `meta` и лимиты.
- **`POST /messages/{id}/read`** — эндпоинт без тела; описать, что это эквивалент `POST /chats/{chat_id}/read` с `message_ids:[id]` (та же запись `read_by` и WS `message.read`).
- **Участники чата**: `GET /chats/{chat_id}/participants`, `POST .../participants`, `DELETE .../participants/{user_id}`, `.../promote|demote` — схема участника (`PublicUser` + `role`, `joined_at`?), права (кто может добавлять/повышать) и коды ошибок.
- **Управление чатом**: `POST/DELETE /chats/{chat_id}/mute`, `POST /chats/{chat_id}/leave`, `POST /chats/{chat_id}/pin/{message_id}`, `DELETE /chats/{chat_id}/pin/{message_id}`, `POST /chats/{chat_id}/e2ee/enable`, `DELETE /chats/{chat_id}/messages`, `DELETE /chats/{chat_id}/messages/{id}/admin` — пустые тела, ответы (`200`/`204`), идемпотентность, права администратора/владельца.
- **Уведомления**: `GET /notifications` (добавить `limit/offset`), `GET /notifications/unread-count` (схема `{unread: N}`), `POST /notifications/read` (см. 9.2), `DELETE /notifications/{id}`, `DELETE /notifications` — схема `NotificationItem` (`id`, `chat_id`, `message_id`, `title`, `body`, `type`, `read`, `created_at`).
- **Настройки и профиль**: `GET/PUT /user/settings` (схема есть: `theme: system|light|dark`, `language`, `notifications_enabled`, `online_visible`), `POST /user/status {status}` (ограничения длины/значений), `GET /user/export`, `DELETE /user/account`, `GET /user/blocks`, `POST /user/block {user_id}`, `DELETE /user/block/{user_id}`, `GET /user/devices`, `DELETE /user/devices/{platform}` — ответы и коды (`200/204/404`).
- **Auth**: `POST /auth/register` (201 + токены/пользователь?), `POST /auth/login` (ответ с `access_token`, `refresh_token`, `expires_in`, `user`; ошибки `401/429`), `POST /auth/refresh`, `POST /auth/logout`, `/auth/logout-all`, `GET /auth/sessions` — сейчас ни у одного нет схемы ответа; `POST /auth/verify-email`, `/resend-verification`, `/change-email(/request)`, `/change-phone(/request)`, `/change-password`, `/request-otp`, `/verify-otp`, `/forgot-password`, `/reset-password` — ответы и ошибки.
- **Ошибки и мета**: для всех эндпоинтов — `400`, `401`, `403`, `404`, `409`, `422`, `429` с телом `{"success":false,"error":{"code":"...","message":"..."}}` (см. п. 8); для пагинации — `meta: {page, limit, total}`.

### 9.8. Шум и приватность: `/phone/*`, `/admin/*`, `/e2ee/*`

- **`/phone/*`** — 17 ресурсов (`accounts`, `apps`, `bluetooth`, `browser`, `calendar`, `calls`, `clipboard`, `contacts`, `device`, `location`, `media`, `notifications`, `sensors`, `sms`, `status`, `usage`, `wifi`), по `GET/POST/DELETE` + `GET /phone/summary` = 52 операции. Это очень чувствительные данные (SMS, журнал звонков, буфер обмена, геолокация, уведомления, Wi-Fi/Bluetooth), и khLink их не вызывает. Нужно: вынести в отдельный Swagger/тег `phone-telemetry`, не отдавать в клиентской документации, проверить, что сбор идёт с явным согласием пользователя и отдельными правами токена; у `POST /phone/*` описать `items` массивов (сейчас `body: array` без схемы, хотя модели `SmsLog`, `CallLog` и т.д. в `definitions` уже есть).
- **`/admin/*`** — 15 операций (`/admin/users`, `/admin/chats`, `/admin/stats`, `/admin/broadcast`, `/admin/devices`, бан/роль и т.д.). Пометить тегом `admin`, описать требуемую роль (`role: admin`), не показывать в Swagger для обычного клиента.
- **`/e2ee/*`** — `PUT /e2ee/prekeys`, `GET /e2ee/prekeys/{user_id}`, `POST /chats/{chat_id}/e2ee/enable`. Android вызывает только `e2ee/enable` (E2EE-обмена ключами в khLink нет) — пометить `experimental` или убрать из клиентского контракта.
- **Дубли `definitions`**: убрать копии `modules_*` / `github_com_..._modules_*` (оставить один набор имён), переименовать одинаковые `MarkReadRequest` (message/notification) и `startCallRequest` (legacy/LiveKit) в уникальные имена.
- **Регенерация**: после правок прогонять валидатор (`swagger-cli validate` / Spectral) и сверять пути с Retrofit-интерфейсами `applications/khlink/core/data/.../remote/api` — так расхождения вроде `body: object` или отсутствующих эндпоинтов будут ловиться в CI.

### 9.9. Минимальный чек-лист правок Swagger

- [ ] Для используемых khLink эндпоинтов — типизированный `data` + примеры `200/201` и ошибок `400/401/403/404/422`.
- [ ] `PUT /chats/{chat_id}` и `POST /chats/{chat_id}/participants` — нормальные request-схемы; `SendMessageRequest.chat_id` не обязателен для path-версии.
- [ ] Модели `Message` (`status`, `read_by`, `reactions`), `PublicUser` (`online`, `last_seen_at`, `bio`), `Presence`, `Call`/`LiveKitToken` (`client_url: ws(s)://`, `room_name`, `token`), `UploadedMedia`.
- [ ] В описании `/ws` — `message.reaction`, `notification`, `typing`, `profile.updated` и поля payload; query-параметр `token`; `/socket.io/` и `/calls/ws` — `deprecated: true`; legacy `/calls/*` — `deprecated` или маппинг на LiveKit.
- [ ] Политика доступа к медиа описана (публичные UUID или Bearer/подпись), валидация `type`/`file` для `/media/{type}/{file}`, `security` у `/socket.io/` или `deprecated`.
- [ ] `POST /media/upload` — схема ответа; `POST /notifications/device` — контракт (п. 10); `MarkReadRequest`/`startCallRequest` переименованы, `definitions` без дублей.
- [ ] `/phone/*` и `/admin/*` — отдельные теги/документы; в клиентском Swagger только то, что нужно khLink.

---

## 10. Push-регистрация устройств (`POST /notifications/device`)

### Сейчас

- В Swagger: `POST /notifications/device`, `security: BearerAuth`, тело `RegisterDeviceRequest`: обязательные `platform` (`ios|android|web`) и `token`; опционально `device_model`, `os_version`, `app_version`, `locale`, `timezone`. Ответ — `201 APIResponse` с `data: {}`.
- В Android уже есть DTO `RegisterDeviceRequest(platform = "android", token, ...)` и `RegisterPushDeviceUseCase(token)`, который отправляет `{"platform":"android","token":"..."}` (пустые опциональные поля опускаются Gson). Но use-case пока **нигде не вызывается**, а Firebase/FCM в `applications/khlink` не подключён — реальный push-токен сейчас не регистрируется, уведомления работают локально по WS (`notification`/`message.new`, см. п. 6).
- Не описано: upsert по токену или дубли, ответ с `id`, поведение при logout/смене аккаунта, формат push-сообщений и какие события вообще отправляются через FCM/APNs; `GET /user/devices` и `DELETE /user/devices/{platform}` существуют, но без схем.

### Что нужно

1. Описать контракт `POST /notifications/device`: upsert по `(platform, token)` (или `(user_id, platform, token)`), перепривязка токена к новому пользователю при смене аккаунта, ответ с `id` (и `updated_at`), ошибка `422` при отсутствии/невалидном `platform` или пустом `token`.
2. Определиться с каналом доставки: если push (FCM) планируется — описать формат data-push (те же поля, что у WS `notification`/`message.new`/`call.started`: `type`, `chat_id`, `message_id`/`call_id`, `title`, `body`), обработку на Android (высокий приоритет для звонков, канал уведомлений, дедупликация с локальными по `message_id`), и что push не шлётся инициатору; если push не планируется — пометить эндпоинт как зарезервированный и оставить WS единственным каналом.
3. Описать `GET /user/devices` (список устройств с `platform`, маскированным `token`, `updated_at`) и `DELETE /user/devices/{platform}` (отзыв push-токена при logout/удалении аккаунта; сейчас `AuthRepositoryImpl.logout` только чистит локальную сессию).

### Контракт

Регистрация:

```http
POST /notifications/device HTTP/1.1
Authorization: Bearer <access_token_ktest1>
Content-Type: application/json

{
  "platform": "android",
  "token": "fcm-token-example",
  "device_model": "Pixel 8",
  "os_version": "14",
  "app_version": "1.0.0",
  "locale": "ru",
  "timezone": "Europe/Moscow"
}
```

Ожидаемый ответ `201 Created` (или `200 OK` при повторной регистрации того же токена):

```json
{
  "success": true,
  "data": {
    "id": "1f82b0fe-43a8-4c14-9c41-2f5f0a7d9e10",
    "platform": "android",
    "token": "fcm-token-example",
    "updated_at": "2026-12-19T12:00:00Z"
  }
}
```

Повторный вызов с тем же токеном не должен создавать дубль (тот же `id` или замена записи); при отсутствии `platform` — `400`/`422` с понятным `message`.

### Проверка

```bash
curl -s -X POST "$BASE/notifications/device" -H "$AUTH1" -H "Content-Type: application/json" \
  -d '{"platform":"android","token":"test-fcm-token-1"}'
# 201/200, success:true, в data есть id
curl -s -X POST "$BASE/notifications/device" -H "$AUTH1" -H "Content-Type: application/json" \
  -d '{"platform":"android","token":"test-fcm-token-1"}'
# upsert: не создаёт второй записи
curl -s -X POST "$BASE/notifications/device" -H "$AUTH1" -H "Content-Type: application/json" \
  -d '{"token":"test-fcm-token-1"}'
# 400/422: platform обязателен
curl -s "$BASE/user/devices" -H "$AUTH1"
# список устройств без дублей
```

> ⚠️ При проверке на тестовом стенде используйте фиктивный токен (`test-fcm-token-1`) и удаляйте его после (`DELETE /user/devices/android` или очистка в БД), чтобы не копить мусор в push-регистрациях.

---

## Как проверить после фикса

### Переменные окружения

Bash / Git Bash / WSL (нужен `jq`; на Windows можно использовать `curl.exe` и `ConvertFrom-Json` в PowerShell):

```bash
BASE=http://192.168.31.15:8080
U1=84aff76b-8d1d-4441-a774-625d1a7a222c   # ktest1@example.com
U2=c95f0e90-0fc7-4cad-8674-1f7fbb56bf94   # ktest2@example.com
CHAT=cfa0e5c1-066a-41af-9655-bf633b6b5ff4
SWAGGER_FILE=khlink_swagger.json          # локальная копия Swagger (из %TEMP%)

TOKEN1=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" \
  -d '{"email":"ktest1@example.com","password":"Password123"}' | jq -r '.data.access_token')
TOKEN2=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" \
  -d '{"email":"ktest2@example.com","password":"Password123"}' | jq -r '.data.access_token')

AUTH1="Authorization: Bearer $TOKEN1"
AUTH2="Authorization: Bearer $TOKEN2"
```

Пароль тестовых аккаунтов: `Password123`.

### Чек-лист

- [ ] **Профиль**
  ```bash
  curl -s "$BASE/users/$U2" -H "$AUTH1"
  # 200, success:true, есть username/display_name/avatar_url/online/last_seen_at; нет чужого email/phone
  curl -s -o /dev/null -w "%{http_code}\n" "$BASE/users/00000000-0000-0000-0000-000000000000" -H "$AUTH1"
  # 404
  ```

- [ ] **Read receipts**
  ```bash
  MID=$(curl -s -X POST "$BASE/chats/$CHAT/messages" -H "$AUTH1" -H "Content-Type: application/json" \
    -d "{\"chat_id\":\"$CHAT\",\"type\":\"text\",\"text\":\"receipt check\"}" | jq -r '.data.id')
  curl -s -X POST "$BASE/chats/$CHAT/read" -H "$AUTH2" -H "Content-Type: application/json" \
    -d "{\"message_ids\":[\"$MID\"]}"
  curl -s "$BASE/chats/$CHAT/messages?limit=5" -H "$AUTH1" | jq ".data[] | select(.id==\"$MID\")"
  # status:"read", read_by:[U2]
  ```
  WS под обоими аккаунтами должен получить `message.read` с `message_id=$MID`, `chat_id=$CHAT`, `user_id=$U2` (и `reader_id=$U2`).

- [ ] **Реакции**
  ```bash
  curl -s -X POST "$BASE/messages/$MID/reactions" -H "$AUTH1" -H "Content-Type: application/json" -d '{"emoji":"🔥"}'
  # WS обоим: message.reaction, action:add, emoji:🔥, user_id:U1, chat_id, message_id
  curl -s "$BASE/messages/$MID/reactions" -H "$AUTH2"
  # [{"emoji":"🔥","count":1,"users":[U1]}]
  curl -s -X DELETE "$BASE/messages/$MID/reactions?emoji=%F0%9F%94%A5" -H "$AUTH1"
  # WS обоим: message.reaction, action:remove, reactions:[]
  curl -s "$BASE/messages/$MID/reactions" -H "$AUTH2"
  # []
  curl -s "$BASE/chats/$CHAT/messages?limit=5" -H "$AUTH1" | jq ".data[] | select(.id==\"$MID\") | .reactions"
  # соответствует состоянию (пусто/список)
  ```

- [ ] **Presence**
  ```bash
  curl -s "$BASE/user/presence?ids=$U1,$U2" -H "$AUTH1"
  # data.online + data.last_seen (или last_seen_at)
  curl -s "$BASE/user/search?q=ktest2" -H "$AUTH1"
  # у PublicUser есть online и last_seen_at
  ```
  WS: подключение/отключение `ktest2` → `ktest1` получает `user.status`/`presence` с `user_id`, `online`, `last_seen_at`.

- [ ] **Звонки**
  ```bash
  START=$(curl -s -X POST "$BASE/calls/livekit/start" -H "$AUTH1" -H "Content-Type: application/json" \
    -d "{\"chat_id\":\"$CHAT\",\"type\":\"audio\",\"group\":false}")
  CALL=$(echo "$START" | jq -r '.data.call.id')
  echo "$START" | jq '.data.client_url'          # ws://... или wss://...
  # WS ktest2: call.started с call.id=$CALL, call.initiator=U1, chat_id=$CHAT
  curl -s "$BASE/calls/livekit/$CALL/token" -H "$AUTH2"
  # 200, token/room_name/client_url
  curl -s -o /dev/null -w "%{http_code}\n" -X POST "$BASE/calls/livekit/$CALL/end" -H "$AUTH2"
  # 200 (не 403) — получатель может отклонить/завершить
  # WS обоим: call.ended с call_id=$CALL
  curl -s "$BASE/calls/active" -H "$AUTH1" | jq ".data[] | select(.id==\"$CALL\")"
  # пусто (завершённый звонок не активен)
  ```

- [ ] **Android-приложение**
  - Собрать: `.\gradlew.bat :applications:khlink:assembleDebug --console=plain --no-daemon`.
  - Проверить вручную: чужой профиль из шапки чата/контактов/поиска, отправка сообщения → прочтение вторым аккаунтом → синие галочки и сохранение после перезапуска, реакции add/remove у обоих, presence, входящий звонок и отклонение/завершение получателем, permission-flow при отказе в разрешениях.

- [ ] **Swagger и push**
  ```bash
  # после правок Swagger: файл валиден, нет body:object у чатов, есть схемы моделей
  jq '.paths["/chats/{chat_id}/participants"].post.parameters[1].schema' "$SWAGGER_FILE"
  jq '.definitions | has("Message") and has("PublicUser")' "$SWAGGER_FILE"
  curl -s -X POST "$BASE/notifications/device" -H "$AUTH1" -H "Content-Type: application/json" \
    -d '{"platform":"android","token":"test-fcm-token-1"}'
  # 201/200 с id в data; повторный вызов не создаёт дубль; без platform — 400/422
  ```
  Чек-лист правок Swagger — п. 9.9, контракт push — п. 10.

---

## Что уже готово на Android (чтобы не делать лишнего)

- Модель сообщения: `isSending`, `status` (`sending/pending/failed` → «Отправляется»), `read_by`, `status:"read"` → «Прочитано»; `applyReadReceipt` и `mergeLoadedMessages` сохраняют read receipts/реакции при reload.
- Оптимистичные реакции с откатом при ошибке (`toggleReaction`), оптимистичная отправка сообщений/медиа/голосовых.
- `NotificationPayloadParser` уже понимает алиасы `sender_id`/`user_id`/`from`/`initiator_id`/`initiatorId`, вложенные `sender`/`from`, `call.id`/`call_id`.
- `NotificationCenter` фильтрует собственные `message.new`/`call.started`, отменяет уведомления чата/звонка при открытии, поддерживает reply/mark-read/decline.
- `CallViewModel`/`CallScreen`: permission-flow с объясняющим экраном, настройками и повторной проверкой при `ON_RESUME`; `normalizeLiveKitUrl` (`http→ws`, `https→wss`).
- `PresenceRepositoryImpl` обрабатывает WS-присутствие и `GET /user/presence`.
- Push: в data-слое есть `RegisterDeviceRequest(platform = "android", token, ...)` и `RegisterPushDeviceUseCase`, но вызов из UI не подключён и FCM/Firebase в приложении отсутствует.
- Unit-тесты: `MessageModelTest`, `TimeFormatTest`, `LiveKitUrlTest`.

## Тестовые данные

| Что | Значение |
|---|---|
| Бэкенд | `http://192.168.31.15:8080` |
| Swagger | `%TEMP%\khlink_swagger.json` |
| Аккаунт 1 | `ktest1@example.com` / `Password123`, UUID `84aff76b-8d1d-4441-a774-625d1a7a222c` |
| Аккаунт 2 | `ktest2@example.com` / `Password123`, UUID `c95f0e90-0fc7-4cad-8674-1f7fbb56bf94` |
| Тестовый чат | `cfa0e5c1-066a-41af-9655-bf633b6b5ff4` |
| LiveKit URL в ответах | сейчас `ws://192.168.31.15:7880` (нужно сохранить `ws://`/`wss://`) |

> ⚠️ Напоминание: после проверок не забудьте удалить созданные тестовые сообщения/реакции или использовать отдельный тестовый чат, чтобы не засорять переписку.
