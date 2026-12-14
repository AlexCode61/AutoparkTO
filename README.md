# Автопарк-ТО — backend

REST API для учёта техники и контроля технического обслуживания.
Java 17 · Spring Boot 3.3 · PostgreSQL 16 · Flyway · Spring Security · springdoc-openapi (Swagger) · STOMP WebSocket · Apache POI.

Фронтенд (React + Vite) — в папке [`frontend/`](frontend/README.md); API описано в Swagger UI.

## Возможности

| Модуль | Что делает |
|---|---|
| Техника | Карточки (госномер, марка, модель, VIN, пробег, дата и пробег последнего ТО, интервалы ТО по км и/или дням, уровень нагрузки), поиск, фильтры, пагинация |
| Пробег | Ввод текущего пробега (не может уменьшаться), журнал пробега |
| Планирование ТО | Расчёт ближайшего ТО; при достижении порога автоматически создаётся запись о предстоящем ТО; статусы PLANNED → IN_PROGRESS → DONE / CANCELLED; журнал выполненных работ |
| Уведомления | В приложении: «скоро ТО» и «срок наступил», счётчик непрочитанных; автоматически закрываются после выполнения ТО |
| Email | Письмо при появлении уведомления (включается настройкой, SMTP) |
| Live-обновления | WebSocket (STOMP): изменения техники, статусов ТО, новые уведомления |
| Прогноз износа | Износ и прогнозная дата ТО с учётом нагрузки и среднесуточного пробега |
| Экспорт | Список техники и журнал ТО в Excel (XLSX) или CSV |
| Роли | ADMIN и DISPATCHER, права проверяются на сервере |

## Быстрый старт

### Вариант 1 — всё в Docker

```bash
docker compose up --build
```

- Интерфейс: http://localhost:3000
- Swagger UI: http://localhost:8080/swagger-ui.html
- Письма (Mailpit): http://localhost:8025
- Профиль `demo` загружает тестовую технику в разных состояниях ТО.

### Вариант 2 — локально (для разработки)

```bash
docker compose up -d postgres mailpit   # только БД и тестовый SMTP
mvn spring-boot:run
# с демо-данными:
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

Требования: JDK 17+, Maven 3.9+, Docker (для БД).

### Учётные записи

| Логин | Пароль | Роль | Когда создаётся |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | при первом запуске на пустой БД (меняется через `ADMIN_USERNAME` / `ADMIN_PASSWORD`) |
| `dispatcher` | `dispatcher123` | DISPATCHER | только в профиле `demo` |

## Swagger

- UI: `/swagger-ui.html` → кнопка **Authorize** → логин/пароль.
- OpenAPI JSON: `/v3/api-docs` (можно сгенерировать клиент для фронтенда, например `openapi-typescript`).
- У каждой операции описаны параметры, примеры, коды ответов и единый формат ошибки `ApiError`.

## Аутентификация

HTTP Basic: заголовок `Authorization: Basic base64(login:password)` в каждом запросе.
`GET /api/auth/me` — проверка логина и получение роли (401 при неверных данных).
`POST /api/auth/register` — самостоятельная регистрация без авторизации: новый пользователь получает роль DISPATCHER,
повысить до ADMIN может только администратор. Отключается переменной `REGISTRATION_ENABLED=false`.
Ответ 401 приходит без `WWW-Authenticate`, поэтому браузер не показывает системное окно входа.

| Действие | ADMIN | DISPATCHER |
|---|:-:|:-:|
| Просмотр техники, ТО, уведомлений, прогноза, экспорт | ✅ | ✅ |
| Ввод пробега, планирование и выполнение ТО | ✅ | ✅ |
| Создание / изменение / удаление техники | ✅ | ❌ |
| Удаление записей ТО | ✅ | ❌ |
| Управление пользователями | ✅ | ❌ |

## Основные эндпоинты

| Метод | Путь | Описание |
|---|---|---|
| GET | `/api/vehicles?q=&state=&loadLevel=&page=&size=&sort=` | список техники |
| GET / POST / PUT / DELETE | `/api/vehicles/{id}` | карточка техники |
| POST | `/api/vehicles/{id}/mileage` | ввод пробега |
| GET | `/api/vehicles/{id}/mileage` | журнал пробега |
| GET | `/api/vehicles/{id}/maintenance` | история ТО техники |
| GET | `/api/maintenance?vehicleId=&status=&from=&to=` | журнал / план ТО |
| GET | `/api/maintenance/upcoming` | техника со сроком «скоро» и «наступил» |
| POST | `/api/maintenance` | запланировать ТО вручную |
| POST | `/api/maintenance/completed` | внести выполненное ТО |
| PATCH | `/api/maintenance/{id}/status` | сменить статус ТО |
| GET | `/api/notifications`, `/api/notifications/counters` | уведомления |
| POST | `/api/notifications/{id}/read`, `/api/notifications/read-all` | прочитано |
| GET | `/api/forecast`, `/api/forecast/vehicles/{id}` | прогноз износа |
| GET | `/api/export/vehicles?format=XLSX\|CSV` | экспорт техники |
| GET | `/api/export/maintenance?format=XLSX\|CSV` | экспорт журнала ТО |
| GET | `/api/realtime/info` | описание WebSocket-топиков |
| CRUD | `/api/users` | пользователи (ADMIN) |

## Логика сроков ТО

Для каждой единицы техники задаётся интервал по пробегу (`serviceIntervalKm`) и/или по времени (`serviceIntervalDays`).

```
следующее ТО (км)   = пробег на последнем ТО + интервал км
следующее ТО (дата) = дата последнего ТО + интервал дней
```

| Состояние | Условие |
|---|---|
| `OVERDUE` | осталось ≤ 0 км **или** ≤ 0 дней (порог включительно: ровно на пороге — уже «срок наступил») |
| `UPCOMING` | осталось ≤ `warn-before-km` (1000) **или** ≤ `warn-before-days` (14) |
| `OK` | иначе |

При переходе в `UPCOMING` / `OVERDUE`:
1. создаётся запись ТО со статусом `PLANNED` (источник `AUTO`), если активной ещё нет;
2. создаётся уведомление в приложении (одно активное на технику и тип);
3. после фиксации транзакции — email (если включён) и событие WebSocket.

Пересчёт выполняется при каждом изменении карточки/пробега, при выполнении ТО и ежедневно по расписанию
(`MAINTENANCE_CHECK_CRON`, по умолчанию 06:00) — для сроков по дате.
Выполнение ТО обновляет дату и пробег последнего ТО в карточке и закрывает уведомления в той же транзакции.

## Прогноз износа

```
коэффициент нагрузки: LIGHT 0.85 · NORMAL 1.0 · HEAVY 1.3 · SEVERE 1.6
эффективный пробег   = (пробег − пробег на последнем ТО) × коэффициент
износ по пробегу, %  = эффективный пробег / интервал км × 100
износ по времени, %  = дней после ТО / интервал дней × 100
износ, %             = max(износ по пробегу, износ по времени)
прогнозная дата ТО   = сегодня + (интервал км − эффективный пробег) / (среднесуточный пробег × коэффициент),
                       но не позже регламентной даты
```

Среднесуточный пробег считается по журналу пробега за последние 90 дней (`app.forecast.history-days`),
если данных мало — по пробегу с последнего ТО. Уровень риска: LOW < 60 %, MEDIUM < 85 %, HIGH < 100 %, CRITICAL ≥ 100 %.

## WebSocket (live-обновления)

STOMP-endpoint: `ws://localhost:8080/ws` (или SockJS: `http://localhost:8080/ws-sockjs`).

| Топик | События |
|---|---|
| `/topic/vehicles` | `VEHICLE_UPDATED`, `SERVICE_STATE_CHANGED`, `VEHICLE_DELETED` |
| `/topic/maintenance` | `MAINTENANCE_UPDATED`, `MAINTENANCE_DELETED` |
| `/topic/notifications` | `NOTIFICATION_CREATED` |

Формат сообщения: `{ "type": "...", "action": "...", "payload": {...}, "timestamp": "..." }`,
`payload` — те же DTO, что в REST (`VehicleResponse`, `MaintenanceResponse`, `NotificationResponse`).

```js
import { Client } from '@stomp/stompjs';

const client = new Client({ brokerURL: 'ws://localhost:8080/ws', reconnectDelay: 3000 });
client.onConnect = () => {
  client.subscribe('/topic/vehicles', (msg) => {
    const event = JSON.parse(msg.body);
    if (event.type === 'SERVICE_STATE_CHANGED') updateVehicleRow(event.payload);
  });
  client.subscribe('/topic/notifications', (msg) => showToast(JSON.parse(msg.body).payload.message));
};
client.activate();
```

## Email-уведомления

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `EMAIL_NOTIFICATIONS_ENABLED` | `false` | включить отправку |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | SMTP-сервер |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | — | учётные данные SMTP |
| `MAIL_SMTP_AUTH` / `MAIL_STARTTLS` | `false` | для реального SMTP (например, Яндекс: 465/587) |
| `MAIL_FROM` | `avtopark-to@localhost` | отправитель |
| `EMAIL_RECIPIENTS` | — | доп. получатели через запятую |

Письма также получают все активные пользователи, у которых указан email.
Отправка асинхронная и только после фиксации транзакции; ошибка SMTP не ломает API.

## Конфигурация

Все параметры — в `src/main/resources/application.yml`, переопределяются переменными окружения
(см. `.env.example`): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`,
`MAINTENANCE_WARN_KM`, `MAINTENANCE_WARN_DAYS`, `ADMIN_USERNAME`, `ADMIN_PASSWORD` и т. д.

## Тесты

```bash
mvn test
```

- unit-тесты: граничные случаи порогов ТО (риск R-01), переходы статусов, модель износа, CSV/XLSX;
- интеграционный тест на PostgreSQL через Testcontainers: полный цикл «пробег → ТО запланировано →
  уведомление → ТО выполнено → уведомление закрыто», проверка ролей, Swagger. Без Docker пропускается.

CI: GitHub Actions (`.github/workflows/ci.yml`) запускает сборку и тесты на каждый push.

## Структура

```
src/main/java/ru/avtopark/to
├── config/        Swagger, Security, CORS, async, часы
├── common/        ошибки (ApiError), пагинация
├── user/          пользователи, роли, /api/auth/me
├── vehicle/       карточки техники, журнал пробега
├── maintenance/   расчёт сроков, записи ТО, планировщик
├── notification/  уведомления в приложении
├── email/         email-уведомления
├── realtime/      WebSocket (STOMP)
├── forecast/      прогноз износа
├── export/        Excel / CSV
└── demo/          демо-данные (профиль demo)
src/main/resources/db/migration   миграции Flyway (V1…V4)
```
