# Архитектура Service Desk

Документ описывает архитектуру системы обработки ИТ-заявок Service Desk
в нотации [C4](https://c4model.com/): контекст, контейнеры и компоненты.
Источник диаграмм — [`architecture.drawio`](architecture.drawio) (3 страницы,
открывается в draw.io / app.diagrams.net / VS Code Draw.io Integration).
PNG-версии: [`c4-context.png`](c4-context.png),
[`c4-container.png`](c4-container.png),
[`c4-component.png`](c4-component.png).

## 1. Назначение системы

Service Desk — учебная микросервисная система для обработки ИТ-заявок:

- сотрудник создаёт заявку и следит за её статусом;
- сотрудник поддержки назначается на заявку и переводит её по статусам
  `NEW → IN_PROGRESS → DONE`;
- система ведёт журнал уведомлений о событиях заявок;
- администратор разворачивает стек через `docker compose` и наблюдает health-статусы.

Обязательные элементы по заданию:

| Требование | Реализация |
|---|---|
| ≥ 3 Java-микросервиса | `users-service`, `tickets-service`, `notifications-service` |
| PostgreSQL | `postgres:16`, БД `app`, пользователь `postgres` |
| Dockerfile на каждый сервис | многоступенчатые `*/Dockerfile` |
| `docker-compose.yml` | корневой файл, volume `db_data` |
| Взаимодействие по HTTP | `tickets-service → users-service`, `tickets-service → notifications-service` |
| API Gateway / Load Balancer | `gateway` на nginx, порт 8080 |
| Дополнительный компонент | Redis 7 — кэш списков заявок |
| C4-диаграммы | контекст, контейнеры, компоненты |

## 2. C4. Уровень 1 — Контекст

![C4 Context](c4-context.png)

| Актор / система | Роль |
|---|---|
| Сотрудник | Создаёт заявки, смотрит статус, читает уведомления |
| Сотрудник поддержки | Берёт заявки в работу, меняет статус и приоритет |
| Администратор | Разворачивает стек, следит за health-статусами, обслуживает БД |
| Service Desk | Сама система: пользователи, заявки, уведомления |
| GitLab CI/CD | Внешняя система: тесты, сборка образов, деплой на VM |

Все клиентские запросы идут через единую точку входа — API Gateway.

## 3. C4. Уровень 2 — Контейнеры

![C4 Containers](c4-container.png)

| Контейнер | Технология | Порт | Ответственность |
|---|---|---|---|
| API Gateway | `nginx:1.27-alpine` | 8080 → 80 | Маршрутизация `/api/**`, единая точка входа |
| users-service | Java 17, Spring Boot 3.3.6 | 8081 | CRUD пользователей, роли `EMPLOYEE/SUPPORT/ADMIN` |
| tickets-service | Java 17, Spring Boot 3.3.6 | 8082 | CRUD заявок, статусы, приоритеты, кэш, события |
| notifications-service | Java 17, Spring Boot 3.3.6 | 8083 | Журнал уведомлений о событиях заявок |
| PostgreSQL 16 | `postgres:16` | 5432 | Таблицы `users`, `tickets`, `notifications`; volume `db_data` |
| Redis 7 | `redis:7-alpine` | 6379 | Кэш списков заявок, TTL 60 с; AOF-персистентность |

Особенности:

- все три сервиса используют **одну БД `app`**, но разные таблицы
  (в учебном проекте этого достаточно; в production — schema/database per service);
- `tickets-service` синхронно проверяет пользователя в `users-service`
  и асинхронно по смыслу (fire-and-forget) отправляет событие в
  `notifications-service`; недоступность сервиса уведомлений не ломает
  создание заявки — ошибка только логируется;
- кэш инвалидируется при любом изменении заявок (`@CacheEvict(allEntries = true)`);
- у всех контейнеров есть healthcheck, у инфраструктуры — `depends_on: service_healthy`.

### Поток «создание заявки»

```
Клиент → Gateway : POST /api/tickets
Gateway → tickets-service : POST /api/tickets
tickets-service → users-service : GET /api/users/{createdBy}
tickets-service → PostgreSQL : INSERT ticket (status = NEW)
tickets-service → notifications-service : POST /api/notifications (TICKET_CREATED)
tickets-service → Redis : evict cache "tickets"
tickets-service → Клиент : 201 Created + JSON заявки
```

## 4. C4. Уровень 3 — Компоненты tickets-service

![C4 Components](c4-component.png)

| Компонент | Тип | Ответственность |
|---|---|---|
| `TicketController` | REST Controller | Валидация DTO, маршруты `/api/tickets` |
| `TicketService` | Service | Бизнес-логика, транзакции, кэш, события |
| `TicketRepository` | Spring Data JPA | Доступ к таблице `tickets` |
| `UserClient` | HTTP-клиент | Проверка существования пользователя |
| `NotificationClient` | HTTP-клиент | Публикация событий заявок, устойчив к сбоям |
| `TicketCache` | Redis-кэш | Кэширование списков заявок |

Ошибки преобразуются в единый формат `ErrorResponse` через
`@RestControllerAdvice`:

| Ситуация | HTTP |
|---|---|
| Не найдена заявка/пользователь | 404 |
| Ошибка валидации | 400 |
| `users-service` недоступен | 503 |
| Дубликат username | 409 |
| Прочее | 500 |

## 5. Данные

| Таблица | Поля (основные) |
|---|---|
| `users` | `id`, `username` (unique), `full_name`, `email`, `role`, `created_at` |
| `tickets` | `id`, `title`, `description`, `status`, `priority`, `created_by`, `assignee_id`, `created_at`, `updated_at` |
| `notifications` | `id`, `ticket_id`, `event`, `message`, `created_at` |

Данные PostgreSQL хранятся в именованном volume `db_data`, поэтому
переживают `docker compose down` / `up` (проверяется в `scripts/demo.sh`).
Redis использует собственный volume `redis_data` с AOF.

Схема создаётся Hibernate (`ddl-auto: update`) — для учебного проекта
это допустимо; в production использовались бы Flyway/Liquibase.

## 6. Архитектурные решения (ADR, кратко)

1. **Nginx как API Gateway.** Дешёвый, предсказуемый, легко проверяется
   `nginx -t`; даёт единый origin для клиентов и точку для TLS/rate limit
   в будущем. Альтернатива Spring Cloud Gateway отклонена как лишняя
   зависимость для учебного стека.
2. **Redis для кэша.** Список заявок читается чаще, чем меняется;
   TTL 60 с + явная инвалидация дают простой и наглядный пример
   дополнительного компонента без изменения модели данных.
3. **Единая БД `app`.** Упрощает запуск и проверку; границы сервисов
   соблюдаются на уровне таблиц и репозиториев.
4. **Устойчивость к сбою уведомлений.** Уведомления — вторичный сценарий,
   поэтому ошибки `NotificationClient` логируются, но не откатывают заявку.
5. **Healthchecks + `depends_on`.** Docker Compose поднимает сервисы
   в правильном порядке и не отдаёт трафик в неготовый контейнер.

## 7. Пересборка PNG из исходника

```bash
cd docs
javac -encoding UTF-8 -d build tools/DiagramRenderer.java
java -Dfile.encoding=UTF-8 -cp build DiagramRenderer .
```

Диаграммы в `.drawio` и PNG синхронны по составу элементов; при изменении
архитектуры правьте `.drawio` и класс `DiagramRenderer`.
