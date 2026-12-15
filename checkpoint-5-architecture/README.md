# Контрольная точка 5 — Архитектура (C4)

**Задание (LXP):** спроектировать архитектуру системы в нотации C4:
Context, Container, Component. Обязательные элементы: API, PostgreSQL,
дополнительный компонент (кэш/очередь/хранилище), API Gateway или балансировщик.
Сдать редактируемый исходник, PNG/PDF и `architecture.md`.

**Дедлайн:** 29.11.2026 (срок пропущен — попросить преподавателя открыть сдачу).

## Что сдаём

| Требование | Файл |
|---|---|
| C4 Context | [`../service-desk/docs/c4-context.png`](../service-desk/docs/c4-context.png) |
| C4 Container | [`../service-desk/docs/c4-container.png`](../service-desk/docs/c4-container.png) |
| C4 Component | [`../service-desk/docs/c4-component.png`](../service-desk/docs/c4-component.png) |
| Редактируемый исходник | [`../service-desk/docs/architecture.drawio`](../service-desk/docs/architecture.drawio) — 3 страницы |
| Описание архитектуры | [`../service-desk/docs/architecture.md`](../service-desk/docs/architecture.md) |
| API | `users-service`, `tickets-service`, `notifications-service` |
| PostgreSQL | контейнер `db`, БД `app` |
| Дополнительный компонент | Redis 7 — кэш списков заявок |
| API Gateway / LB | Nginx `gateway`, порт 8080 |

## Состав диаграмм

### Context

Сотрудник, сотрудник поддержки, администратор, система Service Desk,
внешняя система GitLab CI/CD.

### Container

- `gateway` (nginx) — единая точка входа;
- `users-service` :8081;
- `tickets-service` :8082;
- `notifications-service` :8083;
- `db` — PostgreSQL 16, volume `db_data`;
- `redis` — кэш;
- внешний GitLab CI/CD.

### Component (tickets-service)

`TicketController` → `TicketService` → `TicketRepository` → PostgreSQL;
`TicketService` → `UserClient` → users-service;
`TicketService` → `NotificationClient` → notifications-service;
`TicketService` → `TicketCache` → Redis.

## Как открыть и отредактировать

- draw.io / app.diagrams.net: File → Open → `docs/architecture.drawio`;
- VS Code: расширение **Draw.io Integration**, открыть файл;
- PNG пересобираются из исходника:

```bash
cd service-desk/docs
javac -encoding UTF-8 -d build tools/DiagramRenderer.java
java -Dfile.encoding=UTF-8 -cp build DiagramRenderer .
```

## Evidence

- [ ] три PNG из `docs/`;
- [ ] скриншот открытого `.drawio` в редакторе;
- [ ] `architecture.md` в репозитории.
