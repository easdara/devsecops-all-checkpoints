# Контрольная точка 1 — Git + Dockerfiles

**Задание (LXP):** заполнить `Dockerfile` во всех папках и дописать `docker-compose.yml`
для python- и java-приложений в репозитории
`https://github.com/bogatovanton/DevOps-Practice/tree/main/Containers`.

**Дедлайн в LXP:** 14.10.2026 (срок пропущен, загрузка ответа в LXP закрыта —
преподавателя нужно попросить открыть сдачу).

## Что сделано

Взят шаблон `DevOps-Practice/Containers` и доработан:

| Файл | Что изменено |
|---|---|
| `Containers/java_app/Dockerfile` | Многоступенчатая сборка: `javac App.java` + JDBC-драйвер, runtime на `eclipse-temurin:17-jre`, запуск не от root. |
| `Containers/python_app/Dockerfile` | `python:3.12-slim`, установка `requirements.txt`, `EXPOSE 5000`, запуск от непривилегированного пользователя. |
| `Containers/docker-compose.yml` | Добавлены сервисы `java_app` и `python_app`, healthcheck и `depends_on` для `db`, volume `pg_data`, порт `5000` для Python. |
| `.dockerignore` | Исключены лишние файлы из контекста сборки. |

## Как проверить локально

```bash
cd Containers
docker compose up --build
# Java-контейнер должен вывести:
#   Подключаемся к базе данных...
#   Успешно подключились!
#   Таблица создана и данные добавлены!
docker compose ps
docker logs practice-java
# Python-приложение: http://localhost:5000
curl http://localhost:5000
docker compose down          # контейнеры удалены, данные остались в volume
docker compose up -d         # данные снова на месте
```

## Что приложить к ответу

1. Ссылку на форк `DevOps-Practice` (или на папку `Containers`) с изменёнными файлами.
2. Скриншоты/вывод: `docker compose up --build`, `docker compose ps`, `docker logs practice-java`,
   страница `http://localhost:5000`.
3. Короткое пояснение: зачем multi-stage, зачем `depends_on`/`healthcheck`, где хранятся данные.

## Как залить в GitHub (когда будет команда)

```bash
cd checkpoint-1-git
git init
git add .
git commit -m "feat: fill Dockerfiles and compose for java/python apps"
git branch -M main
git remote add origin https://github.com/<ваш-логин>/DevOps-Practice.git
git push -u origin main
```

> Важно: по заданию нужен именно **форк** репозитория `bogatovanton/DevOps-Practice`,
> а не новый пустой репозиторий. Форк создаётся кнопкой Fork на GitHub, затем файлы
> копируются в папку `Containers` форка.

## Репозиторий

Мой форк: <https://github.com/easdara/DevOps-Practice>
