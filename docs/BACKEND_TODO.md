# Доработки бэкенда khLink (Jeogram-Go) — статус после починки сервера

Дата перепроверки: **25.12.2026**  
Стенд: `http://192.168.31.15:8080`  
Актуальный Swagger/OpenAPI 2.0: `http://192.168.31.15:8080/swagger/doc.json` (снимок сохранён в `%TEMP%\khlink_swagger.json`; снимок до фикса — `%TEMP%\khlink_swagger_20261219.json`).  
Клиент: `applications/khlink` (ветка `feature/khlink-backend-docs`), запросы идут на `/auth/...`, `/user/...`, `/users/...`, `/chats/...`, `/messages/...`, `/contacts/...`, `/calls/...`, `/notifications/...`; WebSocket — `/ws?token=<access_token>` (дублируется заголовком `Authorization: Bearer <token>`).

Документ фиксирует, **что уже исправлено и проверено вживую** 25.12.2026 (под тестовыми аккаунтами `ktest1`/`ktest2`), и **что ещё осталось** на бэкенде — в первую очередь по WS-контракту, ошибкам API, Swagger и push.

---

## Сводка на 25.12.2026

### ✅ Исправлено и проверено вживую

| № | Что | Проверка |
|---|---|---|
| 1 | **`GET /users/{user_id}`** — публичный профиль | `200` с `id, username, display_name, avatar_url, bio, status, role, online, last_seen_at, created_at`; **без** `email`/`phone`; несуществующий UUID → `404` |
| 2 | **Read receipts** | `GET /chats/{chat}/messages` и `GET /messages/{id}` возвращают `read_by` и `status: "sent"/"read"`; `POST /chats/{chat}/read` → `{"status":"read","updated":1}` и WS `message.read` обоим с `user_id`/`reader_id` |
| 3 | **Реакции** | WS `message.reaction` при add/remove обоим участникам с `action`, `emoji`, `reactions[]`, `user_id`; `GET /messages/{id}/reactions` и сообщения в ленте согласованы |
| 4 | **Звонки LiveKit** | `call.started`/`call.ended` приходят обоим; `POST /calls/livekit/{id}/end` получателем → `200` (идемпотентно, повторный `end` → `200`); `client_url` — `ws://192.168.31.15:7880`; в `call.started` есть и вложенный `call`, и top-level `call_id`/`chat_id`/`initiator`/`initiator_id`/`room_name` |
| 5 | **Presence** | `GET /user/presence` отдаёт `online`, `last_seen` и `last_seen_at`; `PublicUser` в `/user/search` содержит `online`, `last_seen_at`, `bio`; WS `presence` и `user.status` приходят на connect (`online:true`) и disconnect (`online:false` + `last_seen_at`) |
| 6 | **Гигиена звонков** | `GET /calls/active` пуст; завершённый звонок в `GET /calls/{id}`/`/calls/history` имеет `status:"ended"`, `ended_by`, `reason`, `ended_at` |
| 7 | **`GET /contacts/{id}` для не-контакта** | `404` (было `400 contact not found`) |
| 8 | **Расширенный `GET /chats`** | есть query `archived`; в ответе `members` (с `username`/`display_name`/`role`/`joined_at`), `pinned`, `archived`, `muted`, `unread_count`, `last_message`; сообщения содержат `reactions` и `read_by` |
| 9 | **Push-регистрация** | `POST /notifications/device` → `201 {"success":true,"data":{"status":"registered"}}`, повтор → `201`, без `platform` → `422`; `GET /user/devices` и `DELETE /user/devices/{platform}` работают |

### ⚠️ Осталось на бэкенде

| Приоритет | Задача | Кратко |
|---|---|---|
| **P1** | [Ошибки API без тела](#8-ошибки-api-пустые-тела-404422) | `404` (`/users/{id}`, `/contacts/{id}`) и `422` (`/notifications/device` без `platform`) приходят с **пустым телом** — нет JSON-конверта ошибки |
| **P1** | [Приватность `/user/search`](#приватность-поиска-пользователей) | `GET /user/search` всё ещё возвращает чужие `email` и `phone_verified` |
| **P1** | [WS `notification` без `user_id`/`sender_id`](#6-контракт-ws-событий-фактические-payload-25122026) | в `notification` есть только `title`, нет UUID отправителя; `notification` и `message.new` дублируются у получателя (ок для клиента, но стоит описать) |
| **P1** | [Swagger: схемы ответов и WS](#9-swaggeropenapi-что-осталось-почистить) | 165 paths / 225 операций / 91 definition, но `APIResponse.data` по-прежнему `{}`; нет моделей `PublicUser`/`Message`/`Call`/...; `/ws` не обновлён; legacy `/calls/*` и `/socket.io/` не помечены `deprecated`; `body: object` у чатов; дубли `definitions` |
| **P2** | [Push: контракт и доставка](#10-push-регистрация-устройств-post-notificationsdevice) | ответ регистрации без `id`, `GET /user/devices` без `id`/`token`/модели устройства; формат FCM/APNs data-push и доставка звонков не описаны |
| **P2** | [Legacy-запись звонков](#запись-и-история-звонков) | Android всё ещё вызывает legacy `POST /calls/{id}/record` и `POST /calls/{id}/recording`; в Swagger два семейства DTO |

> Android-клиент уже совместим с исправлениями: `message.read`, `message.reaction`, `read_by`/`status`, `call.started`/`call.ended`, presence-события и full-screen звонки обрабатываются. `GET /users/{id}` в `UserApi` пока не добавлен — после добавления можно убрать fallback-цепочки и placeholder-профили.

---

## 1. Публичный профиль `GET /users/{user_id}` — ✅ исправлено

Проверено 25.12.2026:

```http
GET /users/c95f0e90-0fc7-4cad-8674-1f7fbb56bf94 HTTP/1.1
Host: 192.168.31.15:8080
Authorization: Bearer <access_token_ktest1>
```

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
    "last_seen_at": null,
    "created_at": "2026-12-18T21:18:22Z"
  }
}
```

- Несуществующий UUID (`/users/00000000-0000-0000-0000-000000000000`) → `404`, **но тело ответа пустое** (см. [Ошибки API](#8-ошибки-api-пустые-тела-404422)).
- Чужие `email`/`phone` не отдаются — приватность соблюдена.
- Swagger: эндпоинт добавлен, описаны ответы `200` и `404` (схема — общий `APIResponse` с `data: {}`).

**Осталось на Android:** добавить `@GET("users/{id}")` в `UserApi` и использовать в `UserRepositoryImpl.user(id)` / при открытии чужого профиля до fallback-цепочек (`contacts/{id}` → `search` → `directory`) — тогда исчезнут заглушки «Пользователь» + UUID.

---

## 2. Read receipts — ✅ исправлено

Проверено 25.12.2026:

- `POST /chats/{chat_id}/read` с `{"message_ids":["..."]}` → `200 {"success":true,"data":{"status":"read","updated":1}}`.
- `GET /chats/{chat_id}/messages` и `GET /messages/{id}` возвращают сохранённые `status` и `read_by`:

```json
{
  "id": "60f60d08-d26a-4fcb-b1e6-770966a21df2",
  "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
  "sender_id": "84aff76b-8d1d-4441-a774-625d1a7a222c",
  "type": "text",
  "text": "probe2 002639",
  "reactions": [],
  "created_at": "2026-12-24T21:26:35Z",
  "status": "read",
  "read_by": ["c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"]
}
```

- WS `message.read` приходит **обоим** участникам (и отправителю, и читателю) с `chat_id`, `message_id`, `reader_id` и дублированным `user_id`:

```json
{
  "type": "message.read",
  "payload": {
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "message_id": "60f60d08-d26a-4fcb-b1e6-770966a21df2",
    "reader_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"
  }
}
```

- В новых и непрочитанных сообщениях сервер отдаёт `read_by: []` и `reactions: []` (массивы присутствуют всегда).
- `POST /messages` возвращает созданное сообщение с `status:"sent"`, `read_by:[]`.

Осталось только описать схемы `Message`/`MarkReadRequest` в Swagger (п. 9).

---

## 3. WS-события реакций — ✅ исправлено

Проверено 25.12.2026: при `POST /messages/{id}/reactions` и `DELETE /messages/{id}/reactions?emoji=...` событие `message.reaction` приходит **обоим** участникам (включая автора реакции).

Add:

```json
{
  "type": "message.reaction",
  "payload": {
    "action": "add",
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "emoji": "🔥",
    "message_id": "60f60d08-d26a-4fcb-b1e6-770966a21df2",
    "reactions": [
      {
        "emoji": "🔥",
        "count": 1,
        "users": ["84aff76b-8d1d-4441-a774-625d1a7a222c"]
      }
    ],
    "user_id": "84aff76b-8d1d-4441-a774-625d1a7a222c"
  }
}
```

Remove:

```json
{
  "type": "message.reaction",
  "payload": {
    "action": "remove",
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "emoji": "🔥",
    "message_id": "60f60d08-d26a-4fcb-b1e6-770966a21df2",
    "reactions": [],
    "user_id": "84aff76b-8d1d-4441-a774-625d1a7a222c"
  }
}
```

- `GET /messages/{id}/reactions` после add → `[{"emoji":"🔥","count":1,"users":["84aff7..."]}]`, после remove → `[]`.
- `POST /messages/{id}/reactions` → `{"success":true,"data":{"status":"reacted"}}`; `DELETE` → `{"success":true,"data":{"status":"removed"}}`.
- Android `ChatViewModel` перезагружает сообщения по типу, содержащему `message`, и подхватывает `reactions` из ленты — менять клиент не нужно.

---

## 4. Звонки LiveKit — ✅ исправлено

Проверено 25.12.2026:

- `POST /calls/livekit/start` (`{"chat_id":"...","type":"audio","group":false}`) → `201`:

```json
{
  "success": true,
  "data": {
    "call": {
      "id": "04509af7-cdf8-4263-86e0-bc91c55c93f3",
      "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
      "initiator": "84aff76b-8d1d-4441-a774-625d1a7a222c",
      "type": "audio",
      "mode": "peer",
      "status": "active",
      "started_at": "2026-12-24T21:26:36.504063775Z"
    },
    "client_url": "ws://192.168.31.15:7880",
    "room_name": "jeogram_04509af7-cdf8-4263-86e0-bc91c55c93f3"
  }
}
```

- `GET /calls/livekit/{id}/token` под получателем → `200` с `token`, `room_name`, `client_url` (`ws://192.168.31.15:7880`).
- `POST /calls/livekit/{id}/end` **под получателем** → `200` (не `403`), идемпотентно: повторный `end` от получателя и `end` от инициатора тоже возвращают `200` с уже сохранённой записью:

```json
{
  "success": true,
  "data": {
    "call_id": "04509af7-cdf8-4263-86e0-bc91c55c93f3",
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "ended_at": "2026-12-24T21:26:36Z",
    "ended_by": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
    "id": "04509af7-cdf8-4263-86e0-bc91c55c93f3",
    "reason": "declined",
    "status": "ended"
  }
}
```

- WS `call.started` теперь приходит **обоим** (инициатору и получателю — self клиент отфильтровывает) и содержит и вложенный `call`, и top-level поля для удобства парсеров:

```json
{
  "type": "call.started",
  "payload": {
    "call": {
      "id": "04509af7-cdf8-4263-86e0-bc91c55c93f3",
      "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
      "initiator": "84aff76b-8d1d-4441-a774-625d1a7a222c",
      "type": "audio",
      "mode": "peer",
      "status": "active",
      "started_at": "2026-12-24T21:26:36.504063775Z"
    },
    "call_id": "04509af7-cdf8-4263-86e0-bc91c55c93f3",
    "chat_id": "cfa0e5c1-066a-41af-9655-bf633b6b5ff4",
    "initiator": "84aff76b-8d1d-4441-a774-625d1a7a222c",
    "initiator_id": "84aff76b-8d1d-4441-a774-625d1a7a222c",
    "room_name": "jeogram_04509af7-cdf8-4263-86e0-bc91c55c93f3"
  }
}
```

- WS `call.ended` приходит обоим с `call_id`, `chat_id`, `ended_at`, `ended_by`, `reason: "declined"`, `status: "ended"`.
- `GET /calls/{id}` под получателем → `200`, после завершения: `status:"ended"`, `ended_by`, `reason`, `started_at`, `ended_at` (без `client_url`/`room_name`).
- `GET /calls/active` → `data: []`; `GET /calls/history` содержит завершённый звонок с `ended_by`/`reason`.

**Осталось:**

- `client_url` остаётся `ws://...` (это корректно для LiveKit SDK); в Swagger правило `client_url: ws(s)://` явно не описано.
- См. [Запись и история звонков](#запись-и-история-звонков) — legacy-методы записи и несогласованные DTO всё ещё в Swagger.

---

## 5. Presence — ✅ исправлено

Проверено 25.12.2026:

- `GET /user/presence?ids=U1,U2` → `200`:

```json
{
  "success": true,
  "data": {
    "last_seen": {
      "84aff76b-8d1d-4441-a774-625d1a7a222c": null,
      "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94": null
    },
    "last_seen_at": {
      "84aff76b-8d1d-4441-a774-625d1a7a222c": null,
      "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94": null
    },
    "online": {
      "84aff76b-8d1d-4441-a774-625d1a7a222c": false,
      "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94": false
    }
  }
}
```

- `GET /user/search?q=ktest2` → `PublicUser` с `online`, `last_seen_at`, `bio` (но всё ещё с `email` — см. [Приватность поиска](#приватность-поиска-пользователей)).
- WS при подключении присылает **оба** события — `presence` и `user.status`:

```json
{
  "type": "presence",
  "payload": {
    "last_seen_at": null,
    "online": true,
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"
  }
}
```

```json
{
  "type": "user.status",
  "payload": {
    "last_seen_at": null,
    "online": true,
    "user_id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94"
  }
}
```

- При отключении WS `ktest2` `ktest1` получает `presence` и `user.status` с `"online": false` и `"last_seen_at": "2026-12-24T21:28:50Z"`.
- События приходят и о себе (клиент может игнорировать/обновлять свой статус), и о собеседниках.

**Осталось на Android:** `UserDto`/`KhLinkMapper.user` уже читают `online`, `last_seen_at`, `bio` из `PublicUser`, а `KhLinkMapper.chat` — `members` из `GET /chats` (имена участников без запроса `GET /users/{id}`). `presence`-маппер по-прежнему берёт только карту `online`; `last_seen`/`last_seen_at` из `GET /user/presence` пока не используются — после доработки «был(а) в сети» будет доступно сразу после запуска, без ожидания WS-события.

---

## 6. Контракт WS-событий (фактические payload, 25.12.2026)

Транспорт: `ws(s)://<host>:<port>/ws?token=<access_token>` — **работает и query-токен, и заголовок `Authorization: Bearer <token>`** (Android отправляет оба). Кадр — JSON-объект `{"type": "...", "payload": {...}}`. Ping-фреймы/`{"type":"ping"}` клиент игнорирует.

| `type` | Фактические поля `payload` | Кому приходит | Примечание |
|---|---|---|---|
| `message.new` | `id`, `chat_id`, `sender_id`, `type`, `text`, `reactions[]`, `created_at`, `status`, `read_by[]` | всем участникам, включая отправителя | получатель дополнительно получает `notification` |
| `notification` | `id`, `chat_id`, `message_id`, `title`, `body`, `type`, `read`, `created_at` | получателю (отправителю не приходит) | **нет `user_id`/`sender_id`** — стоит добавить UUID отправителя |
| `message.read` | `chat_id`, `message_id`, `reader_id`, `user_id` | обоим участникам | `user_id == reader_id` |
| `message.reaction` | `action` (`add`/`remove`), `chat_id`, `emoji`, `message_id`, `reactions[]`, `user_id` | всем участникам | `message.reaction` |
| `presence` | `user_id`, `online`, `last_seen_at` | подписанным/участникам | дублируется парой с `user.status` |
| `user.status` | `user_id`, `online`, `last_seen_at` | подписанным/участникам | при connect `last_seen_at: null` |
| `call.started` | `call{id, chat_id, initiator, type, mode, status, started_at}`, `call_id`, `chat_id`, `initiator`, `initiator_id`, `room_name` | всем участникам, **включая инициатора** | клиент фильтрует self по `initiator_id`/`initiator` |
| `call.ended` | `call_id`, `chat_id`, `ended_at`, `ended_by`, `reason`, `status` | всем участникам | `reason` бывает `declined` |
| `typing`, `message.edited` | не проверялись в этом прогоне | — | должны содержать `chat_id`/`message_id` |

Что стоит поправить/описать:

1. В `notification` добавить `user_id`/`sender_id` и `sender_name` — сейчас отправитель только в `title` (`"ktest1"`), клиент вынужден угадывать.
2. В Swagger `GET /ws` описание не обновлялось: перечислены только `message.new`, `message.edited`, `message.read`, `call.started`, `call.ended`, `user.status`, `presence`; нет `message.reaction`, `notification`, `typing`, `profile.updated`; нет query-параметра `token` и payload-схем (см. п. 9.3).
3. `notification` + `message.new` для получателя — дублирование по смыслу; Android дедуплицирует по `message_id` (3 мин), но лучше описать это поведение или оставить одно событие для уведомлений.
4. События приходят всем участникам, включая self/инициатора — клиентская фильтрация self остаётся обязательной страховкой.

---

## 7. Гигиена звонков — ✅ исправлено (проверено на новом звонке)

- После `POST /calls/livekit/{id}/end` звонок сразу получает `status: "ended"`, `ended_by`, `reason`, `ended_at`; `GET /calls/active` пуст.
- `GET /calls/{id}` после завершения возвращает `status:"ended"` и не содержит `client_url`/`room_name`.
- `GET /calls/history` показывает завершённый звонок с `ended_by`/`reason`.

Не проверялось отдельно: автоматический cleanup звонков, участники которых пропали без вызова `/end` (обрыв сети/убитое приложение). Если такой cleanup уже есть — стоит описать TTL в Swagger/README; если нет — оставить как задачу.

---

## 8. Ошибки API: пустые тела 404/422

Проверено 25.12.2026:

- `GET /users/00000000-0000-0000-0000-000000000000` → `404`, тело **пустое** (0 байт).
- `GET /contacts/{U2}` (не контакт) → `404`, тело **пустое** (было `400` с JSON `contact not found` — код исправлен, тело потерялось).
- `POST /notifications/device` с `{"token":"..."}` без `platform` → `422`, тело **пустое**.

Нужно:

- Возвращать единый конверт ошибки с телом для всех `4xx/5xx`:

```json
{
  "success": false,
  "error": {
    "code": "not_found",
    "message": "user not found"
  }
}
```

- Коды: `404 not_found` (нет пользователя/контакта/чата), `403 forbidden` (чужой чат/звонок), `422 validation_error` (нет обязательного поля), `400 bad_request`.
- Описать ошибки в Swagger у соответствующих эндпоинтов (сейчас у `GET /users/{user_id}` `404` ссылается на `APIResponse`, но фактическое тело пустое).

---

## 9. Swagger/OpenAPI: что осталось почистить

### Сейчас (снимок 25.12.2026)

- `165` paths / `225` операций / `91` definition (было `136` / `188` / `79`). Файл: `%TEMP%\khlink_swagger.json` (старый — `%TEMP%\khlink_swagger_20261219.json`).
- **Добавлены новые эндпоинты** (37 операций):
  - пользователи/чаты: `GET /users/{user_id}`, `GET /chats/{chat_id}/members`, `GET /chats/{chat_id}/invite`, `POST /chats/join`, `POST /chats/{chat_id}/transfer-owner`, `POST/DELETE /chats/{chat_id}/pin`, `POST/DELETE /chats/{chat_id}/archive`, `POST /chats/{chat_id}/recording`, `POST /chats/{chat_id}/avatar`, `POST /chats/{chat_id}/avatar/upload`, `DELETE /chats/{chat_id}/avatar`;
  - профиль: `POST /user/avatar/upload`, `DELETE /user/avatar`;
  - звонки: `GET /recordings/{file}`;
  - опросы: `POST /polls`, `GET /polls/{id}`, `POST /polls/{id}/vote`, `GET /messages/{id}/poll`;
  - каналы: `POST /channels`, `GET /channels/{channel_id}`, `GET /channels/search`, `PUT /channels/{channel_id}/settings`, `PUT /channels/{channel_id}/username`, `POST /channels/{channel_id}/subscribe|unsubscribe`;
  - боты: `GET/POST /bots`, `GET/PUT/DELETE /bots/{id}`, `POST /bots/{id}/rotate-token`;
  - прочее: `GET/POST /link-preview`, `GET /media/gif/search`, `GET /auth/verify-email/confirm`.
- `GET /chats` получил query `archived`; `POST /chats/group` — `avatar_url`/`description`; `SendMessageRequest` — `poll`, `scheduled_at`, `ttl_seconds`, `type` теперь `text|voice|image|video|document|gif|sticker|poll`; `UpdateProfileRequest` — `bio`; `muteRequest` — `track_sid`; запросы auth переключены на короткие имена `modules_auth_handler.*` (при этом дубли остались).

### Что всё ещё не так

- **Схемы ответов**: у всех эндпоинтов `schema: {"$ref": ".../APIResponse"}`, а `APIResponse.data` — `{}`. В `definitions` нет `PublicUser`, `Message`, `Reaction`, `Call`, `LiveKitToken`, `UploadedMedia`, `Presence`, `Chat`, `NotificationItem`. Для новых сущностей (каналы, боты, опросы, превью ссылок, записи) моделей тоже нет.
- **Тела запросов без схем**:
  - `PUT /chats/{chat_id}` — `body: {"type":"object"}` (в описании теперь `title, avatar_url, description`, но полей нет);
  - `POST /chats/{chat_id}/participants` — `body: {"type":"object"}` (описание «поле user_id»);
  - `POST /chats/{chat_id}/transfer-owner` — `body: {"type":"object"}`;
  - `POST /chats/{chat_id}/avatar` — `body` без описания полей;
  - `POST /phone/*` — `body: array` без `items` (как и было).
- **`SendMessageRequest.chat_id`** по-прежнему `required` для `POST /chats/{chat_id}/messages`, хотя id уже есть в path.
- **Realtime**:
  - `GET /ws`: без query-параметра `token` в `parameters`; в описании нет `message.reaction`, `notification`, `typing`, `profile.updated`; payload-схем нет; фактический `call.started` (top-level `call_id`/`initiator_id` + вложенный `call`) и `notification` без `user_id` не отражены.
  - `GET /socket.io/` — без `security` и не помечен `deprecated`; `GET /calls/ws` — без описания протокола и не помечен `deprecated`.
- **Безопасность**: без `security` объявлены 9 публичных auth-эндпоинтов (`POST /auth/login`, `/register`, `/refresh`, `/forgot-password`, `/request-otp`, `/reset-password`, `/verify-otp`, `/auth/2fa/verify`, `GET /auth/verify-email/confirm`) — это нормально, плюс `GET /media/{id}`, `/media/{id}/download`, `/media/{id}/thumbnail`, `/media/{type}/{file}`, `GET /recordings/{file}`, `GET /socket.io/`. Для `/recordings/{file}` и медиа политика доступа не описана (публичные UUID или Bearer/подпись).
- **Legacy-звонки**: `/calls/*` и `/calls/livekit/*` не помечены `deprecated`; два `startCallRequest` (`mode` vs `group`), два набора `muteRequest`, legacy-запись `/calls/{id}/record` и `/calls/{id}/recording` не согласованы с `/calls/livekit/{id}/record/start|stop`. `client_url` в ответах — `ws://...`, правило `ws(s)://` в Swagger не зафиксировано.
- **Дубли `definitions`**: 21 короткое имя `modules_*` и 70 длинных `github_com_...`; одинаковые схемы продублированы (`startCallRequest`, `muteRequest`, `changePasswordRequest`, `syncRequest`, `userStatusRequest`, `linkPreviewRequest` и др.). `MarkReadRequest` (message) и `MarkReadRequest` (notification) по-прежнему с одинаковым коротким именем.
- **Шум**: `/phone/*` — 52 операции (SMS, звонки, буфер обмена, геолокация и т.п.), `/admin/*` — 15, `/e2ee/*` — 2; всё в одном клиентском Swagger, теги (`tags`) у операций есть (`chat`, `auth`, `calls`, ...), но глобальный список `tags` пуст.
- **Ответы новых эндпоинтов** не описаны: `GET /auth/verify-email/confirm` возвращает `200` с HTML-страницей (без `security`), `GET /recordings/{file}` — бинарный файл, `POST /media/upload` — `201 APIResponse data: {}`.

### 9.1. Минимальный чек-лист правок Swagger (осталось)

- [ ] Добавить схемы ответов (`PublicUser`, `Message`, `Reaction`, `Call`, `LiveKitToken`, `UploadedMedia`, `Chat`, `Presence`, `NotificationItem`, `Channel`, `Bot`, `Poll`, `LinkPreview`, `DeviceToken`) и типизировать `data` у используемых khLink эндпоинтов + примеры.
- [ ] `PUT /chats/{chat_id}`, `POST /chats/{chat_id}/participants`, `POST /chats/{chat_id}/transfer-owner`, `POST /chats/{chat_id}/avatar` — нормальные request-схемы; `SendMessageRequest.chat_id` необязателен для path-версии; `POST /phone/*` — `items` или вынести из клиентского Swagger.
- [ ] `GET /ws`: добавить query `token`, события `message.reaction`, `notification`, `typing`, `profile.updated`, фактические payload-поля (таблица в п. 6); `call.started` — top-level `call_id`/`initiator_id`/`room_name` + вложенный `call`; `notification` — добавить `user_id`/`sender_id` и отразить в схеме.
- [ ] Пометить `deprecated: true`: `GET /socket.io/`, `GET /calls/ws`, legacy `/calls/*`, legacy `POST /calls/{id}/record|recording`; описать `client_url` как `ws(s)://` и единую схему `Call`.
- [ ] Описать политику доступа к медиа и `/recordings/{file}` (публичные UUID или Bearer/подпись), валидацию `type`/`file` для `/media/{type}/{file}`; добавить `security` или `deprecated` для `/socket.io/`.
- [ ] Убрать дубли `definitions` (`modules_*` vs `github_com_*`), переименовать одинаковые `MarkReadRequest`/`startCallRequest`/`muteRequest` (message/notification, legacy/LiveKit).
- [ ] Описать контракт `POST /notifications/device`, `GET /user/devices`, `DELETE /user/devices/{platform}` (п. 10), а также `404/422/403` с телом ошибки (п. 8).
- [ ] `/phone/*`, `/admin/*`, `/e2ee/*` — вынести в отдельные теги/документы или пометить как служебные; заполнить глобальный список `tags`; прогонять валидатор и сверять пути с Retrofit-интерфейсами `applications/khlink/core/data/.../remote/api`.

---

## 10. Push-регистрация устройств (`POST /notifications/device`)

### Проверено 25.12.2026

- `POST /notifications/device` с `{"platform":"android","token":"test-fcm-token-1"}` → `201`:

```json
{"success": true, "data": {"status": "registered"}}
```

- Повторный вызов с тем же токеном → `201` с тем же ответом (отдельной записи-дубля в `GET /user/devices` не появилось).
- Без `platform` → `422` с **пустым телом** (см. п. 8).
- `GET /user/devices` → `200` с массивом:

```json
{
  "success": true,
  "data": [
    {
      "user_id": "84aff76b-8d1d-4441-a774-625d1a7a222c",
      "platform": "android",
      "last_ip": "172.18.0.1",
      "user_agent": "Mozilla/5.0 (Windows NT; Windows NT 10.0; ru-RU) WindowsPowerShell/5.1.22621.963",
      "created_at": "2026-12-24T21:28:47.432691Z",
      "updated_at": "2026-12-24T21:28:47.472292Z"
    }
  ]
}
```

- `DELETE /user/devices/android` → `200 {"success":true,"data":{"platform":"android","status":"device_removed"}}`; после — `GET /user/devices` → `[]`.

### Что нужно

1. **Контракт в Swagger**: ответ регистрации сейчас `201 APIResponse` с `data: {}` — добавить фактическую схему (`status: "registered"` или `id`/`updated_at`); описать upsert по `(user_id, platform, token)`, повторную регистрацию и перепривязку токена к новому пользователю; для `GET /user/devices` описать фактические поля (и решить, возвращать ли `id`/модель устройства; сейчас `device_model`/`os_version`/`app_version`, переданные при регистрации, в списке не видны — видны только `user_agent`/`last_ip`).
2. **Ошибки**: `422` без тела заменить на JSON-конверт с `message` (п. 8).
3. **Доставка push**: определить, реально ли сервер шлёт FCM/APNs. Формат data-push для звонка (`type: call.started`, `call_id`, `chat_id`, `initiator_id`, `caller_name`, `room_name`, `type: audio|video`) и сообщения (`message_id`, `chat_id`, `sender_id`, `title`, `body`) с высоким приоритетом для звонков; описать поведение при нескольких устройствах и отзыв токена при logout.
4. **Android**: `RegisterDeviceRequest(platform = "android", token, ...)` и `RegisterPushDeviceUseCase` уже есть в data-слое, но FCM/Firebase в `applications/khlink` не подключены, use-case не вызывается — уведомления и входящие звонки (включая full-screen) работают по WS, пока жив процесс; при убитом процессе/Doze звонок не дойдёт без push или foreground service.

---

## Запись и история звонков

- Android (`CallApi`) использует legacy `POST /calls/{id}/record` и `POST /calls/{id}/recording`, а также `GET /calls/history`, `GET /calls/active`, `GET /calls/ice-servers`, `GET /calls/{id}`.
- В Swagger остаются оба семейства (`/calls/*` и `/calls/livekit/*`) с разными DTO; у `GET /calls/livekit/{id}/recording` и `GET /recordings/{file}` нет описания ответа/безопасности.
- Нужно: пометить legacy как `deprecated` (или явно описать, что `GET /calls/{id}|history|active` возвращают и LiveKit-звонки), согласовать DTO (`StartLiveKitCallRequest {chat_id, type, group}` vs legacy `mode: peer|group`), описать `GET /calls/livekit/rooms` (диагностика) и единую схему `Call` (`id`, `chat_id`, `initiator`/`initiator_id`, `type`, `status`, `mode`, `started_at`, `ended_at`, `ended_by`, `reason`, `room_name`, `client_url`).

---

## Приватность поиска пользователей

Проверено 25.12.2026: `GET /user/search?q=ktest2` под `ktest1` возвращает:

```json
{
  "success": true,
  "data": [
    {
      "id": "c95f0e90-0fc7-4cad-8674-1f7fbb56bf94",
      "email": "ktest2@example.com",
      "username": "ktest2",
      "display_name": "ktest2",
      "avatar_url": "",
      "bio": null,
      "email_verified": false,
      "phone_verified": false,
      "status": "active",
      "role": "user",
      "online": false,
      "last_seen_at": null,
      "created_at": "2026-12-18T21:18:22Z"
    }
  ]
}
```

`GET /users/{user_id}` уже отдаёт публичный профиль без `email`/`phone`, а `/user/search` всё ещё раскрывает чужой `email` (и флаги `email_verified`/`phone_verified`). Нужно: в результатах поиска маскировать/убирать `email` и `phone_verified` для чужих пользователей (или использовать одну схему `PublicUser`), а email/phone оставлять только в `/user/me`/`/user/profile`.

---

## Как проверить после фикса (актуальный чек-лист)

### Переменные окружения

Bash / Git Bash / WSL (нужен `jq`; на Windows удобно использовать `curl.exe` и `ConvertFrom-Json` в PowerShell):

```bash
BASE=http://192.168.31.15:8080
U1=84aff76b-8d1d-4441-a774-625d1a7a222c   # ktest1@example.com
U2=c95f0e90-0fc7-4cad-8674-1f7fbb56bf94   # ktest2@example.com
CHAT=cfa0e5c1-066a-41af-9655-bf633b6b5ff4
SWAGGER_FILE=khlink_swagger.json          # %TEMP%\khlink_swagger.json

TOKEN1=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" \
  -d '{"email":"ktest1@example.com","password":"Password123"}' | jq -r '.data.access_token')
TOKEN2=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" \
  -d '{"email":"ktest2@example.com","password":"Password123"}' | jq -r '.data.access_token')

AUTH1="Authorization: Bearer $TOKEN1"
AUTH2="Authorization: Bearer $TOKEN2"
```

Пароль тестовых аккаунтов: `Password123`.

### Чек-лист

- [x] **Профиль**
  ```bash
  curl -s "$BASE/users/$U2" -H "$AUTH1"
  # 200, success:true, username/display_name/avatar_url/online/last_seen_at; без email/phone
  curl -s -o /dev/null -w "%{http_code}\n" "$BASE/users/00000000-0000-0000-0000-000000000000" -H "$AUTH1"
  # 404 (сейчас с пустым телом — см. п. 8)
  curl -s -o /dev/null -w "%{http_code}\n" "$BASE/contacts/$U2" -H "$AUTH1"
  # 404, если U2 не в контактах
  ```
- [x] **Read receipts**
  ```bash
  MID=$(curl -s -X POST "$BASE/chats/$CHAT/messages" -H "$AUTH1" -H "Content-Type: application/json" \
    -d "{\"chat_id\":\"$CHAT\",\"type\":\"text\",\"text\":\"receipt check\"}" | jq -r '.data.id')
  curl -s -X POST "$BASE/chats/$CHAT/read" -H "$AUTH2" -H "Content-Type: application/json" \
    -d "{\"message_ids\":[\"$MID\"]}"
  curl -s "$BASE/chats/$CHAT/messages?limit=5" -H "$AUTH1" | jq ".data[] | select(.id==\"$MID\")"
  # status:"read", read_by:[U2]; WS обоим: message.read с user_id=U2 и reader_id=U2
  ```
- [x] **Реакции**
  ```bash
  curl -s -X POST "$BASE/messages/$MID/reactions" -H "$AUTH1" -H "Content-Type: application/json" -d '{"emoji":"🔥"}'
  # WS обоим: message.reaction, action:add, emoji:🔥, user_id:U1, reactions[...]
  curl -s "$BASE/messages/$MID/reactions" -H "$AUTH2"
  # [{"emoji":"🔥","count":1,"users":[U1]}]
  curl -s -X DELETE "$BASE/messages/$MID/reactions?emoji=%F0%9F%94%A5" -H "$AUTH1"
  # WS обоим: message.reaction, action:remove, reactions:[]
  ```
- [x] **Presence**
  ```bash
  curl -s "$BASE/user/presence?ids=$U1,$U2" -H "$AUTH1"
  # data.online + data.last_seen + data.last_seen_at
  curl -s "$BASE/user/search?q=ktest2" -H "$AUTH1"
  # online, last_seen_at, bio (email пока лишний — п. «Приватность поиска»)
  ```
  WS: подключение/отключение `ktest2` → `presence` и `user.status` с `user_id`, `online`, `last_seen_at`.
- [x] **Звонки**
  ```bash
  START=$(curl -s -X POST "$BASE/calls/livekit/start" -H "$AUTH1" -H "Content-Type: application/json" \
    -d "{\"chat_id\":\"$CHAT\",\"type\":\"audio\",\"group\":false}")
  CALL=$(echo "$START" | jq -r '.data.call.id')
  echo "$START" | jq '.data.client_url'          # ws://...
  # WS обоим: call.started (call + top-level call_id/chat_id/initiator/initiator_id/room_name)
  curl -s "$BASE/calls/livekit/$CALL/token" -H "$AUTH2"
  # 200, token/room_name/client_url
  curl -s -o /dev/null -w "%{http_code}\n" -X POST "$BASE/calls/livekit/$CALL/end" -H "$AUTH2"
  # 200 (получатель может отклонить/завершить; повторный end — тоже 200)
  # WS обоим: call.ended с call_id, chat_id, ended_by, reason, status, ended_at
  curl -s "$BASE/calls/active" -H "$AUTH1" | jq ".data[] | select(.id==\"$CALL\")"
  # пусто
  ```
- [x] **Push-регистрация**
  ```bash
  curl -s -X POST "$BASE/notifications/device" -H "$AUTH1" -H "Content-Type: application/json" \
    -d '{"platform":"android","token":"test-fcm-token-1"}'   # 201 {"status":"registered"}
  curl -s "$BASE/user/devices" -H "$AUTH1"                     # массив устройств
  curl -s -X DELETE "$BASE/user/devices/android" -H "$AUTH1"  # 200 device_removed
  curl -s -o /dev/null -w "%{http_code}\n" -X POST "$BASE/notifications/device" -H "$AUTH1" \
    -H "Content-Type: application/json" -d '{"token":"test-fcm-token-1"}'  # 422
  ```
- [ ] **Осталось после правок бэкенда**
  - [ ] Тела ошибок `404/422/403` — JSON-конверт `{"success":false,"error":{"code":...,"message":...}}`.
  - [ ] `/user/search` не отдаёт чужой `email`.
  - [ ] `notification` содержит `user_id`/`sender_id`, `sender_name`.
  - [ ] Swagger пропатчен по чек-листу 9.1; `jq '.definitions | has("Message") and has("PublicUser")' "$SWAGGER_FILE"` → `true`; `.paths["/chats/{chat_id}/participants"].post.parameters[1].schema` → не `{"type":"object"}`.
  - [ ] Push-доставка звонков/сообщений (FCM) описана и проверена на устройстве; при убитом процессе входящий звонок доходит.
- [ ] **Android-приложение**
  - Собрать: `.\gradlew.bat :applications:khlink:assembleDebug --console=plain --no-daemon`.
  - Проверить вручную: чужой профиль из шапки чата/контактов/поиска, отправка сообщения → прочтение вторым аккаунтом → синие галочки и сохранение после перезапуска, реакции add/remove у обоих, presence, входящий звонок (в т.ч. на заблокированном экране с full-screen intent), отклонение/завершение получателем, permission-flow при отказе в разрешениях.

---

## Что уже готово на Android (чтобы не делать лишнего)

- Модель сообщения: `isSending`, `status`, `read_by`, `isRead`, `applyReadReceipt` и `mergeLoadedMessages` сохраняют read receipts/реакции при reload; `KhLinkMapper` читает `read_by`, `status`, `reactions`, а также `online`/`last_seen_at`/`bio` из `PublicUser` и `members` из `GET /chats`.
- `ChatViewModel` обрабатывает `message.read` точечно и перезагружает ленту по `message.reaction`/`message.*`; оптимистичные реакции/отправка с откатом при ошибке.
- Уведомления (`NotificationCenter`, `NotificationPayloadParser`, `NotificationActionReceiver`, `NotificationDeepLinks`): `message.new`/`notification`/`call.started`/`call.ended` с алиасами полей, self-фильтр по `initiator_id`/`initiator`/`user_id`/`sender_id`, быстрый ответ/прочитано, отмена уведомлений чата/звонка при открытии, подавление повторного звонка после реконнекта WS; `CallStyle` + full-screen intent, `setOnlyAlertOnce`, канал «Звонки».
- Разрешения для звонков: `CallNotificationPermissions` (уведомления → важность канала «Звонки» → `USE_FULL_SCREEN_INTENT`), диалог на главном экране (перепроверка на `ON_RESUME`) и пункт «Входящие звонки на весь экран» в профиле.
- Звонки: `CallViewModel`/`CallScreen` — permission-flow с повторной проверкой при возврате из настроек, `normalizeLiveKitUrl` (`http→ws`, `https→wss`), `CallWindowController` (показ поверх lock screen, `FLAG_KEEP_SCREEN_ON`, `dismissKeyguard` после ответа), мгновенное закрытие входящего при отклонении, ускоренный старт из call-intent (`SplashScreen.fastStart`).
- Presence: `PresenceRepositoryImpl` обрабатывает WS `presence`/`user.status`/`user.online`/`user.offline`/`online.status` и `GET /user/presence` (`online`).
- Push: в data-слое есть `RegisterDeviceRequest(platform = "android", token, ...)` и `RegisterPushDeviceUseCase`, но вызов из UI не подключён и FCM/Firebase в приложении отсутствует.
- Unit-тесты в ветке: `ExampleUnitTest` (JVM); на ветке с фичами — также `MessageModelTest`, `TimeFormatTest`, `LiveKitUrlTest`.

## Тестовые данные

| Что | Значение |
|---|---|
| Бэкенд | `http://192.168.31.15:8080` |
| Swagger | `http://192.168.31.15:8080/swagger/doc.json`; копия `%TEMP%\khlink_swagger.json` (25.12.2026, 165 paths / 225 операций / 91 definition) |
| Swagger до фикса | `%TEMP%\khlink_swagger_20261219.json` (19.12.2026, 136 / 188 / 79) |
| Аккаунт 1 | `ktest1@example.com` / `Password123`, UUID `84aff76b-8d1d-4441-a774-625d1a7a222c` |
| Аккаунт 2 | `ktest2@example.com` / `Password123`, UUID `c95f0e90-0fc7-4cad-8674-1f7fbb56bf94` |
| Тестовый чат | `cfa0e5c1-066a-41af-9655-bf633b6b5ff4` |
| LiveKit URL в ответах | `ws://192.168.31.15:7880` |

> ⚠️ Напоминание: после проверок удаляйте созданные тестовые сообщения (`DELETE /messages/{id}`), реакции и тестовые push-токены (`DELETE /user/devices/android`), чтобы не засорять переписку и устройства.
