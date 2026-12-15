# Evidence — что приложить к сдаче

В этом каталоге лежат **реальные** логи локальных сборок (сгенерированы Maven):

| Файл | Содержимое |
|---|---|
| `mvn-verify-users-service.log` | `mvn clean verify` для users-service |
| `mvn-verify-tickets-service.log` | `mvn clean verify` для tickets-service |
| `mvn-verify-notifications-service.log` | `mvn clean verify` для notifications-service |
| `build-summary.txt` | коды возврата сборок |
| `local-run-demo.log` | полный прогон `scripts/demo.sh` на живом стеке |
| `local-run-persistence.log` | проверка сохранности данных после рестарта |
| `local-run-redis-cache.log` | кэш `tickets::ALL` и его инвалидация |
| `local-run-nginx-page.log` | `scripts/nginx-page.sh` и выдача страницы |
| `screenshots/*.png` | снимки работающего стека (headless Edge) |

Итог: все три сервиса собираются, тесты проходят
(3 + 4 + 1 тестов, 0 падений).

## Нативный прогон вместо Docker

Docker на текущей машине недоступен (нет прав администратора и WSL-дистрибутива),
поэтому стек был поднят **без контейнеров**, на портативных сборках:

- PostgreSQL 16.9 — порт 5433, БД `app`, пользователь `postgres` / `1234`;
- Redis 5.0.14 — порт 6380, AOF включён;
- три Spring Boot-сервиса — порты 8081–8083;
- nginx 1.27.4 — API Gateway на 8080 и статическая страница на 8088.

Что подтверждено живым прогоном (`local-run-*.log`):

1. `GET /health` шлюза и `/actuator/health` всех трёх сервисов — `UP`.
2. Полный CRUD: создание пользователя и заявки, чтение списка и по id,
   обновление (`PUT`), смена статуса (`PATCH`), удаление (`DELETE`).
3. Межсервисное взаимодействие: tickets-service вызывает users-service
   при создании заявки и notifications-service при каждом событии.
   В БД появились уведомления `TICKET_CREATED`, `TICKET_UPDATED`,
   `TICKET_STATUS_CHANGED`, `TICKET_DELETED`.
4. Кэш: после `GET /api/tickets` в Redis лежит ключ `tickets::ALL` с TTL 60;
   после `POST` ключ сбрасывается и пересоздаётся при следующем чтении.
5. Persistence: сервисы и PostgreSQL полностью остановлены и запущены снова —
   заявка #1, её статус `DONE` и все 5 уведомлений на месте (проверено `psql`).
6. `scripts/nginx-page.sh` в локальном режиме (`NGINX_BIN`) генерирует
   страницу и конфиг, поднимает nginx, `/health` и `/` отдают 200.

В `evidence/screenshots/` лежат снимки, сделанные headless Edge с живого стека:

- `nginx-page.png` — страница, сгенерированная Bash-скриптом;
- `api-tickets.png` — ответ `GET /api/tickets` через nginx-шлюз;
- `gateway-health.png` — `GET /health` шлюза;
- `repo-tree.png` — структура репозитория (список файлов из git).

### Особенности запуска на Windows (не влияют на Docker/Linux)

- `scripts/demo.sh` отправляет тело запроса файлом (`--data-binary @file`):
  аргументы командной строки в Git Bash ломают UTF-8, файл — нет.
- В tickets-service индикатор Redis отключается переменной
  `REDIS_HEALTH_ENABLED=false`: Windows-сборка Redis отдаёт в `INFO`
  путь с обратными слэшами, и парсер Spring Data Redis падает.
  В Docker (`redis:7-alpine`) значение по умолчанию `true` и индикатор работает.
- nginx.exe не демонизируется сам, поэтому скрипт запускает его в фоне;
  для Windows-сборки заранее создаются каталоги `temp/*`.

## Скриншоты, которые нужно сделать на машине с Docker

Контейнерные проверки выполняются на VM/ноутбуке с Docker.
Ниже — чек-лист для сдачи.

### Контрольная точка 3 (Container)

- [ ] `docker compose up --build -d` — процесс сборки образов.
- [ ] `docker compose ps` — все контейнеры `healthy`.
- [ ] `docker compose logs tickets-service` — старт Spring Boot и обработка запроса.
- [ ] Успешный пайплайн GitLab CI (стадии test → package → docker → deploy).
- [ ] `docker ps` на VM после деплоя.
- [ ] `curl http://<vm>:8080/health` снаружи VM.

### Контрольная точка 4 (Compose)

- [ ] `docker compose ps` — сервисы `db`, `redis`, три сервиса, `gateway`.
- [ ] `./scripts/demo.sh` — полный вывод (CRUD + уведомления + persistence).
- [ ] `./scripts/nginx-page.sh` и страница `http://localhost:8088`.
- [ ] `docker volume ls` / `docker volume inspect service-desk_db_data`.
- [ ] Повторный `docker compose up -d` после `down` — данные на месте.

### Контрольная точка 5 (Architecture)

- [ ] PNG-диаграммы из `docs/` (они уже готовы).
- [ ] Открытый `docs/architecture.drawio` в draw.io (подтверждение редактируемого исходника).
- [ ] `docs/architecture.md` в репозитории.

### Контрольная точка 6 (Final)

- [ ] `docker compose ps` и `docker compose logs` всех сервисов.
- [ ] `./scripts/demo.sh` — успешный прогон.
- [ ] Postman: импорт `postman/service-desk.postman_collection.json`, прогон коллекции.
- [ ] `curl` создания пользователя/заявки и смены статуса.
- [ ] Страница nginx.
- [ ] Структура репозитория (скриншот дерева файлов).

## Как пересобрать логи

```bash
cd service-desk
for s in users-service tickets-service notifications-service; do
  (cd "$s" && mvn -B clean verify) > "evidence/mvn-verify-$s.log" 2>&1
done
```
