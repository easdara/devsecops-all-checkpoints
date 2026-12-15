# Контрольная точка 4 — Docker Compose

**Задание (LXP):** написать Bash-скрипт, который создаёт конфигурацию страницы
на nginx и запускает её.

Дополнительно (теория темы) требуется CRUD API + PostgreSQL через Docker Compose.
Сделаны **оба** варианта — см. [`../service-desk/`](../service-desk/).

## 1. Bash-скрипт для страницы nginx (формулировка задания)

Файл: [`../service-desk/scripts/nginx-page.sh`](../service-desk/scripts/nginx-page.sh)

```bash
cd service-desk
chmod +x scripts/nginx-page.sh
./scripts/nginx-page.sh
# http://localhost:8088
```

Что делает скрипт:

1. создаёт каталог `nginx-site/`;
2. генерирует `index.html` (страница Service Desk);
3. генерирует `default.conf` (root, `try_files`, `/health`);
4. поднимает контейнер `nginx:1.27-alpine` с монтированием этих файлов;
5. ждёт ответа и печатает первые строки страницы.

## 2. CRUD API + PostgreSQL в Docker Compose (требования теории)

| Требование | Реализация в `service-desk/docker-compose.yml` |
|---|---|
| PostgreSQL 16 | `image: postgres:16` |
| имя сервиса `db` | `db:` |
| база `app` | `POSTGRES_DB: app` |
| пользователь `postgres` | `POSTGRES_USER: postgres` |
| пароль `1234` | `POSTGRES_PASSWORD: "1234"` |
| volume `db_data` | `volumes: db_data:/var/lib/postgresql/data` |
| данные после перезапуска | проверяет `scripts/demo.sh` (шаг 9) |
| CRUD API | `/api/tickets` GET/POST/PUT/PATCH/DELETE через Gateway |
| зависимости и порядок запуска | `depends_on` + `healthcheck` |

Полный CRUD:

```bash
docker compose up --build -d

# CREATE
curl -s -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"title":"Тест","description":"Проверка CRUD","priority":"LOW","createdBy":1}'

# READ
curl -s http://localhost:8080/api/tickets
curl -s http://localhost:8080/api/tickets/1

# UPDATE
curl -s -X PUT http://localhost:8080/api/tickets/1 \
  -H "Content-Type: application/json" \
  -d '{"title":"Тест обновлён","description":"Новое описание","priority":"HIGH","createdBy":1}'

# PATCH статуса
curl -s -X PATCH http://localhost:8080/api/tickets/1/status \
  -H "Content-Type: application/json" -d '{"status":"DONE"}'

# DELETE
curl -s -X DELETE http://localhost:8080/api/tickets/1
```

## 3. Проверка сохранности данных

```bash
docker compose down          # контейнеры удалены, volume остаётся
docker compose up -d
curl -s http://localhost:8080/api/tickets   # заявки на месте
docker volume inspect service-desk_db_data
```

## Evidence

- [ ] `docker compose ps` — `db`, `redis`, три сервиса, `gateway` здоровы;
- [ ] вывод `./scripts/demo.sh` (CRUD + уведомления + persistence);
- [ ] скриншот страницы `http://localhost:8088`;
- [ ] `docker volume ls` с томом `service-desk_db_data`.
