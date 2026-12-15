# Контрольная точка 6 — Финальный проект (55 баллов)

**Проект:** Service Desk — система обработки ИТ-заявок.

Исходный код и вся документация: [`../service-desk/`](../service-desk/).

## Требования и реализация

| Требование | Реализация |
|---|---|
| ≥ 3 Java-микросервиса | `users-service`, `tickets-service`, `notifications-service` (Spring Boot 3.3.6, Java 17) |
| 1 PostgreSQL | `postgres:16`, БД `app`, пользователь `postgres`, пароль `1234` |
| Dockerfile на каждый сервис | многоступенчатые `*/Dockerfile` |
| `docker-compose.yml` | корневой файл, healthchecks, `depends_on` |
| Взаимодействие по HTTP | `tickets-service → users-service` (проверка пользователя), `tickets-service → notifications-service` (события) |
| volume `db_data` | `db_data:/var/lib/postgresql/data`, проверка в `scripts/demo.sh` |
| C4-диаграммы | `docs/c4-context.png`, `docs/c4-container.png`, `docs/c4-component.png`, исходник `docs/architecture.drawio` |
| README | `service-desk/README.md`, `docs/architecture.md` |
| Проверки curl/Postman | `docs/requests.http`, `postman/service-desk.postman_collection.json`, `scripts/demo.sh` |
| Логи | `service-desk/evidence/`, `docker compose logs` |
| Скриншоты | `service-desk/evidence/screenshots/` (страница nginx, API, health, дерево репозитория) |

## Пользовательские сценарии

1. Сотрудник создаёт заявку → статус `NEW`, уведомление `TICKET_CREATED`.
2. Поддержка назначает исполнителя и берёт в работу → `IN_PROGRESS`,
   уведомление `TICKET_STATUS_CHANGED`.
3. Заявка закрывается → `DONE`.
4. Все события доступны через `GET /api/notifications?ticketId=<id>`.
5. Данные сохраняются после перезапуска контейнеров (volume `db_data`).

## Демонстрация

```bash
cd service-desk
docker compose up --build -d
./scripts/demo.sh
```

Ожидаемый результат:

- все контейнеры `healthy`;
- создан пользователь и заявка, выполнены update/patch/delete;
- в журнале уведомлений есть `TICKET_CREATED` и `TICKET_STATUS_CHANGED`;
- после `docker compose down/up` заявка остаётся доступной.

## Что приложить к ответу

1. Ссылку на репозиторий GitHub/GitLab с проектом.
2. Скриншоты: `docker compose ps`, `docker compose logs`, вывод `demo.sh`,
   страница nginx (`scripts/nginx-page.sh`), Postman-прогон.
3. C4-диаграммы (PNG + `.drawio`).
4. README и `architecture.md`.

## Готовые доказательства (без Docker)

Стек уже прогнан нативно (PostgreSQL + Redis + три сервиса + nginx).
Логи и скриншоты: `service-desk/evidence/`:

- `local-run-demo.log` — CRUD, уведомления, persistence;
- `local-run-persistence.log` — данные после полного рестарта;
- `local-run-redis-cache.log` — ключ `tickets::ALL` и инвалидация;
- `local-run-nginx-page.log` — генерация и запуск страницы;
- `screenshots/` — страница nginx, API, health, дерево репозитория.

На машине с Docker останется снять только `docker compose ps/logs`
и прогон Postman.

## Запуск тестов (без Docker)

```bash
cd service-desk
for s in users-service tickets-service notifications-service; do
  (cd "$s" && mvn clean verify)
done
```

Все три сервиса проходят тесты локально — см. `service-desk/evidence/`.
