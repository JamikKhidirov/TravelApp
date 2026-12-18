# Доработки бэкенда khLink (Jeogram-Go) — план на ремонт

Дата фиксации: **19.12.2026**  
Стенд: `http://192.168.31.15:8080` (Swagger/OpenAPI сохранён локально в `%TEMP%\khlink_swagger.json`).  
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
| **P2** | [8. Единые ошибки API и семантика `GET /contacts/{id}`](#8-единые-ошибки-api-и-семантика-get-contactsid) | Упрощает диагностику и убирает 400 `contact not found` там, где ожидается 404/публичный профиль |

> **Порядок работ:** сначала P0 (1–4), затем P1 (5–7), P2 (8) по остатку времени. После каждого блока — проверка из раздела [«Как проверить после фикса»](#как-проверить-после-фикса).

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

## Как проверить после фикса

### Переменные окружения

Bash / Git Bash / WSL (нужен `jq`; на Windows можно использовать `curl.exe` и `ConvertFrom-Json` в PowerShell):

```bash
BASE=http://192.168.31.15:8080
U1=84aff76b-8d1d-4441-a774-625d1a7a222c   # ktest1@example.com
U2=c95f0e90-0fc7-4cad-8674-1f7fbb56bf94   # ktest2@example.com
CHAT=cfa0e5c1-066a-41af-9655-bf633b6b5ff4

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

---

## Что уже готово на Android (чтобы не делать лишнего)

- Модель сообщения: `isSending`, `status` (`sending/pending/failed` → «Отправляется»), `read_by`, `status:"read"` → «Прочитано»; `applyReadReceipt` и `mergeLoadedMessages` сохраняют read receipts/реакции при reload.
- Оптимистичные реакции с откатом при ошибке (`toggleReaction`), оптимистичная отправка сообщений/медиа/голосовых.
- `NotificationPayloadParser` уже понимает алиасы `sender_id`/`user_id`/`from`/`initiator_id`/`initiatorId`, вложенные `sender`/`from`, `call.id`/`call_id`.
- `NotificationCenter` фильтрует собственные `message.new`/`call.started`, отменяет уведомления чата/звонка при открытии, поддерживает reply/mark-read/decline.
- `CallViewModel`/`CallScreen`: permission-flow с объясняющим экраном, настройками и повторной проверкой при `ON_RESUME`; `normalizeLiveKitUrl` (`http→ws`, `https→wss`).
- `PresenceRepositoryImpl` обрабатывает WS-присутствие и `GET /user/presence`.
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
