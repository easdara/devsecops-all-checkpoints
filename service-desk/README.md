# Service Desk — система обработки ИТ-заявок

Учебный микросервисный проект для контрольных точек 3–6 курса
«Введение в DevSecOps»: три Java-сервиса, PostgreSQL, Redis, Nginx API Gateway,
Docker Compose, C4-диаграммы, CI/CD и коллекция запросов для проверки.

## Стек

| Слой | Технологии |
|---|---|
| Сервисы | Java 17, Spring Boot 3.3.6, Spring Web, Spring Data JPA, Actuator |
| БД | PostgreSQL 16, Hibernate (`ddl-auto: update`) |
| Кэш | Redis 7 (`spring-boot-starter-data-redis`, `@Cacheable`) |
| Шлюз | Nginx 1.27 (alpine), `proxy_pass` на три upstream |
| Тесты | JUnit 5, Mockito, Maven Surefire |
| Сборка | Maven 3.9, многоступенчатые Dockerfile |
| CI/CD | GitHub Actions и GitLab CI (test → package → docker → deploy) |
| Документация | C4 (drawio + PNG), `docs/requests.http`, Postman-коллекция |

## Архитектура

```
Клиент ──HTTP──▶ API Gateway :8080
                     ├── /api/users         ──▶ users-service :8081        ──▶ PostgreSQL :5432
                     ├── /api/tickets       ──▶ tickets-service :8082      ──▶ PostgreSQL, Redis :6379
                     │                              ├──▶ users-service (проверка пользователя)
                     │                              └──▶ notifications-service (события)
                     └── /api/notifications ──▶ notifications-service :8083 ──▶ PostgreSQL
```

Подробное описание и диаграммы — в [`docs/architecture.md`](docs/architecture.md).

## Структура

```
service-desk/
├── docker-compose.yml            # весь стек: db, redis, 3 сервиса, gateway
├── .env.example                  # переменные окружения
├── users-service/                # CRUD пользователей      (8081)
├── tickets-service/              # CRUD заявок + кэш       (8082)
├── notifications-service/        # журнал уведомлений      (8083)
├── gateway/nginx.conf            # API Gateway              (8080)
├── scripts/demo.sh               # сквозная проверка CRUD + persistence
├── scripts/nginx-page.sh         # генерация страницы nginx (КП4)
├── docs/architecture.md          # описание C4
├── docs/architecture.drawio      # исходник диаграмм (3 страницы)
├── docs/c4-*.png                 # отрендеренные диаграммы
├── docs/requests.http            # примеры запросов
├── postman/service-desk.postman_collection.json
├── evidence/                     # логи локальных сборок
├── .github/workflows/ci.yml      # GitHub Actions
└── .gitlab-ci.yml                # GitLab CI (тесты, docker, деплой на VM)
```

## Быстрый старт

Требуется Docker с плагином Compose v2.

```bash
cd service-desk
cp .env.example .env          # опционально
docker compose up --build -d
docker compose ps
```

Дождитесь статуса `healthy` у всех контейнеров (Spring Boot стартует ~30–40 с):

```bash
docker compose ps
curl http://localhost:8080/health
# {"status":"UP","service":"api-gateway"}
```

Порты на хосте:

| Адрес | Назначение |
|---|---|
| http://localhost:8080 | API Gateway (единая точка входа) |
| http://localhost:8081 | users-service (напрямую, для отладки) |
| http://localhost:8082 | tickets-service |
| http://localhost:8083 | notifications-service |
| localhost:5432 | PostgreSQL (`app` / `postgres` / `1234`) |
| localhost:6379 | Redis |

Остановка:

```bash
docker compose down          # данные остаются в volume db_data
docker compose down -v       # удалить и данные
```

## Проверка API

```bash
# health
curl http://localhost:8080/health

# создать пользователя
curl -s -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"ivanov","fullName":"Иван Иванов","email":"ivanov@example.com","role":"EMPLOYEE"}'

# создать заявку (createdBy = id пользователя)
curl -s -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"title":"Не работает принтер","description":"305 кабинет","priority":"HIGH","createdBy":1}'

# список заявок
curl -s http://localhost:8080/api/tickets

# сменить статус
curl -s -X PATCH http://localhost:8080/api/tickets/1/status \
  -H "Content-Type: application/json" -d '{"status":"DONE"}'

# уведомления по заявке
curl -s "http://localhost:8080/api/notifications?ticketId=1"
```

Полный набор запросов: [`docs/requests.http`](docs/requests.http),
Postman-коллекция: [`postman/service-desk.postman_collection.json`](postman/service-desk.postman_collection.json).

## Сквозная демонстрация

```bash
chmod +x scripts/demo.sh
./scripts/demo.sh
```

Скрипт проверяет:

1. health шлюза;
2. создание пользователя;
3. CRUD заявки: create → read → update → patch status → delete;
4. уведомления `TICKET_CREATED` и `TICKET_STATUS_CHANGED` в notifications-service;
5. сохранность данных: `docker compose down && up` → заявка на месте (volume `db_data`).

Пропустить перезапуск: `SKIP_RESTART=1 ./scripts/demo.sh`.

## Страница на nginx (КП4, Bash-скрипт)

```bash
chmod +x scripts/nginx-page.sh
./scripts/nginx-page.sh
# открыть http://localhost:8088
```

Скрипт создаёт `nginx-site/index.html` и `nginx-site/default.conf`,
поднимает контейнер nginx и проверяет доступность страницы.
Без Docker можно указать свой бинарник:
`NGINX_BIN=/path/to/nginx PORT=8088 ./scripts/nginx-page.sh`.

## Тесты и сборка

```bash
# в каждом каталоге сервиса
mvn clean verify
```

Результаты локального прогона:

| Сервис | Тесты |
|---|---|
| users-service | 3 (0 failures) |
| tickets-service | 4 (0 failures) |
| notifications-service | 1 (0 failures) |

Логи: [`evidence/`](evidence/). Сервисы собираются в исполняемые JAR
(`target/*-1.0.0.jar`).

## CI/CD

### GitHub Actions — `.github/workflows/ci.yml`

- матрица по трём сервисам: `mvn -B clean verify`, загрузка JAR и отчётов;
- отдельная джоба валидирует `docker-compose.yml` и `nginx.conf` (`nginx -t`).

### GitLab CI — `.gitlab-ci.yml`

Стадии: `test → package → docker → deploy`.

Переменные GitLab (Settings → CI/CD → Variables):

| Переменная | Назначение |
|---|---|
| `SSH_PRIVATE_KEY` | приватный ключ доступа к VM (File/Masked) |
| `DEPLOY_HOST` | IP/домен VM, например `192.168.10.42` |
| `DEPLOY_USER` | пользователь на VM |
| `DEPLOY_PATH` | каталог деплоя (по умолчанию `/opt/service-desk`) |

`docker`-стадия собирает и публикует образы в registry GitLab,
`deploy` — копирует репозиторий на VM по SSH и выполняет
`docker compose up -d --build` (запускается вручную).

## Что показать на защите

1. `docker compose up --build -d` и `docker compose ps` — все контейнеры `healthy`.
2. `./scripts/demo.sh` — CRUD, уведомления, сохранность после перезапуска.
3. `curl http://localhost:8080/api/tickets` через шлюз.
4. `./scripts/nginx-page.sh` — страница на nginx.
5. `docker compose logs tickets-service` — обработка запросов и события.
6. C4-диаграммы из `docs/` (PNG и `.drawio`).
7. Успешный пайплайн GitHub Actions / GitLab CI.

## Соответствие контрольным точкам

| КП | Что берём из проекта |
|---|---|
| 3. Container | Dockerfile сервисов, GitLab CI с тестами и деплоем на VM, README |
| 4. Compose | `docker-compose.yml` (PostgreSQL 16, `db`, `app`, `postgres/1234`, `db_data`), CRUD API, `scripts/nginx-page.sh` |
| 5. Architecture | `docs/architecture.md`, `.drawio`, C4 Context/Container/Component PNG, Redis и API Gateway |
| 6. Final | 3 Java-сервиса + PostgreSQL, HTTP-взаимодействие, volume, README, curl/Postman, логи, скриншоты |

## Репозиторий

<https://github.com/easdara/devsecops-service-desk>
