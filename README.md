# Введение в DevSecOps — контрольные точки

Все шесть контрольных точек курса (IThub LMS, студент Зверев Михаил Дмитриевич).
Работы собраны локально; публикация в GitHub/GitLab — по отдельной команде.

## Состав

| № | Тема | Баллы | Дедлайн | Каталог | Статус |
|---|---|---|---|---|---|
| 1 | Git + Dockerfiles | 5 | 14.10.2026 | [`checkpoint-1-git/`](checkpoint-1-git/) | готово, нужен форк и скриншоты |
| 2 | Linux / CI | 10 | 29.11.2026 | [`checkpoint-2-linux/`](checkpoint-2-linux/) | готово, нужен репозиторий и запуск workflow |
| 3 | Container / VM + GitLab CI | 10 | 29.11.2026 | [`checkpoint-3-container/`](checkpoint-3-container/) + [`service-desk/`](service-desk/) | код готов, деплой на VM за пользователем |
| 4 | Docker Compose | 10 | 29.11.2026 | [`checkpoint-4-compose/`](checkpoint-4-compose/) + [`service-desk/`](service-desk/) | готово, нужен запуск Docker |
| 5 | Архитектура C4 | 10 | 29.11.2026 | [`checkpoint-5-architecture/`](checkpoint-5-architecture/) + [`service-desk/docs/`](service-desk/docs/) | готово |
| 6 | Финальный проект (55) | 55 | — | [`checkpoint-6-final/`](checkpoint-6-final/) + [`service-desk/`](service-desk/) | готово, нужен запуск Docker |

Дедлайны КП1–КП3 в LXP уже истекли («Пропущен срок сдачи»), загрузка ответа
закрыта. Нужно попросить преподавателя открыть сдачу.

## Что где лежит

### КП1 — Git

`checkpoint-1-git/Containers/` — форк шаблона `bogatovanton/DevOps-Practice`:
заполнены `java_app/Dockerfile`, `python_app/Dockerfile`, дописан
`docker-compose.yml` (PostgreSQL + Java + Python, healthcheck, volume).
Инструкция и команды пуша — в `checkpoint-1-git/README.md`.

### КП2 — Linux / CI

`checkpoint-2-linux/` — Java-приложение с JUnit-тестами и GitHub Actions:
`mvn clean verify` → smoke-run JAR → загрузка `checkpoint-2-linux.jar`
в артефакты. Локально проверено: `Hello, DevSecOps!`, `2 + 3 = 5`.

### КП3–КП6 — Service Desk

`service-desk/` — общий проект для контейнеров, compose, архитектуры и финала:

- `users-service` (8081), `tickets-service` (8082), `notifications-service` (8083);
- PostgreSQL 16 (`db`, БД `app`, `postgres/1234`, volume `db_data`);
- Redis 7 — кэш заявок (дополнительный компонент для КП5);
- Nginx API Gateway (8080);
- Dockerfile у каждого сервиса, корневой `docker-compose.yml`;
- GitHub Actions и GitLab CI (тесты → сборка → docker → деплой на VM);
- C4 Context/Container/Component (PNG + `.drawio`) и `docs/architecture.md`;
- `scripts/demo.sh` (CRUD + уведомления + persistence),
  `scripts/nginx-page.sh` (Bash-скрипт страницы nginx для КП4);
- Postman-коллекция и `docs/requests.http`.

## Проверено локально

| Проверка | Результат |
|---|---|
| `mvn clean verify` — users-service | 3 теста, 0 падений |
| `mvn clean verify` — tickets-service | 4 теста, 0 падений |
| `mvn clean verify` — notifications-service | 1 тест, 0 падений |
| `java -jar checkpoint-2-linux.jar` | `Hello, DevSecOps!` / `2 + 3 = 5` |
| Нативный стек (PostgreSQL + Redis + 3 сервиса + nginx) | все health `UP` |
| `scripts/demo.sh` | CRUD, уведомления, persistence — успешно |
| Рестарт БД и сервисов | данные и уведомления сохранились |
| Кэш Redis | `tickets::ALL`, TTL 60, инвалидация при записи |
| `scripts/nginx-page.sh` | страница и `/health` отдают 200 |

Логи: `service-desk/evidence/`, скриншоты: `service-desk/evidence/screenshots/`.

## Что нельзя было выполнить на этой машине

- **Docker / Docker Compose** — нет Docker Desktop, Podman и WSL-дистрибутива,
  установка требует прав администратора. Запуск стека и скриншоты контейнеров
  выполняются на VM/машине с Docker.
- **GitLab `http://192.168.10.42`** — недоступен из этой сети; пайплайн КП3
  и деплой на VM демонстрируются в учебной сети.
- **Публикация** — репозитории созданы и запушены в GitHub (аккаунт `easdara`):
  [DevOps-Practice](https://github.com/easdara/DevOps-Practice) (форк, КП1),
  [devsecops-checkpoint-2-linux](https://github.com/easdara/devsecops-checkpoint-2-linux) (КП2),
  [devsecops-service-desk](https://github.com/easdara/devsecops-service-desk) (КП3–КП6).

## Следующие шаги (по команде)

1. Создать форк `bogatovanton/DevOps-Practice`, перенести `checkpoint-1-git/Containers`.
2. Создать репозитории `devsecops-checkpoint-2-linux` и `service-desk`, запушить код.
3. Запустить GitHub Actions / GitLab CI, приложить зелёные пайплайны.
4. На VM с Docker выполнить `docker compose up --build -d`, `./scripts/demo.sh`,
   `./scripts/nginx-page.sh`, снять скриншоты по чек-листу
   `service-desk/evidence/README.md`.
5. Загрузить ответы в LXP (после открытия сдачи преподавателем).

## Ссылки на репозитории

| Что | URL |
|---|---|
| КП1 — форк | <https://github.com/easdara/DevOps-Practice> |
| КП2 | <https://github.com/easdara/devsecops-checkpoint-2-linux> |
| КП3–КП6 | <https://github.com/easdara/devsecops-service-desk> |
