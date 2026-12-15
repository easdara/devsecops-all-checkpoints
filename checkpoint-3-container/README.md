# Контрольная точка 3 — Container / GitLab CI + VM

**Задание (LXP):** создать виртуальную машину и простое приложение на Java;
настроить GitLab CI, который прогоняет тесты и разворачивает Docker-контейнер
на VM (локальный GitLab: `http://192.168.10.42`).

**Дедлайн:** 29.11.2026 (срок пропущен — попросить преподавателя открыть сдачу).

## Что сдаём

Используется тот же стек, что и в финальном проекте:
[`../service-desk/`](../service-desk/) — три Java-сервиса Spring Boot,
PostgreSQL, Redis, Nginx. Это закрывает и «простое Java-приложение»,
и «Dockerized API + README + evidence» из теории темы.

| Требование | Файл |
|---|---|
| Java-приложение | `service-desk/*-service/src/main/java` |
| Тесты | `service-desk/*-service/src/test/java` |
| Dockerfile | `service-desk/*/Dockerfile` |
| GitLab CI: тесты | `.gitlab-ci.yml`, стадия `test` |
| GitLab CI: образы | стадия `docker` (registry GitLab) |
| GitLab CI: деплой на VM | стадия `deploy` (SSH + `docker compose up -d --build`) |
| README | `service-desk/README.md` |
| Evidence | `service-desk/evidence/` |

## Как развернуть на VM

### 1. Подготовка VM

На VM должны быть Docker, плагин Compose и SSH-доступ:

```bash
sudo apt update && sudo apt install -y docker.io docker-compose-plugin openssh-server
sudo usermod -aG docker "$USER"
```

### 2. SSH-ключ для GitLab CI

```bash
ssh-keygen -t ed25519 -C "gitlab-ci@service-desk" -f ci_key -N ""
ssh-copy-id -i ci_key.pub <user>@192.168.10.42
```

Приватный ключ `ci_key` положить в GitLab:
**Settings → CI/CD → Variables → Add variable**
`SSH_PRIVATE_KEY` (тип File, Masked), `DEPLOY_HOST=192.168.10.42`,
`DEPLOY_USER=<user>`, при необходимости `DEPLOY_PATH=/opt/service-desk`.

### 3. Пайплайн

`.gitlab-ci.yml` в корне `service-desk`:

1. `test` — `mvn clean test` по каждому сервису, JUnit-отчёты в артефактах;
2. `package` — сборка JAR;
3. `docker` — сборка и push образов в registry GitLab;
4. `deploy` — копирование compose-файлов на VM по SSH и
   `docker compose up -d --build` (ручной запуск).

### 4. Проверка после деплоя

```bash
ssh <user>@192.168.10.42 "cd /opt/service-desk && docker compose ps"
curl http://192.168.10.42:8080/health
curl http://192.168.10.42:8080/api/tickets
```

## Альтернатива без registry

Если registry в локальном GitLab не настроен, стадию `docker` можно пропустить:
`deploy` собирает образы прямо на VM (`docker compose up -d --build`).
Именно этот вариант используется по умолчанию.

## Evidence (сделать на VM)

- [ ] скриншот зелёного пайплайна GitLab;
- [ ] `docker compose ps` на VM;
- [ ] `docker ps` на VM;
- [ ] `curl http://192.168.10.42:8080/health` с другой машины;
- [ ] логи `docker compose logs --tail=50 tickets-service`.

> На текущей машине GitLab `192.168.10.42` недоступен, а Docker не установлен
> (нет прав администратора), поэтому эти шаги выполняются на VM вручную.
