#!/usr/bin/env bash
#
# Контрольная точка 4, задание: «Написать Bash-скрипт, который создает
# конфигурацию страницы на nginx и запускает ее».
#
# Скрипт генерирует статическую страницу и конфиг nginx, поднимает
# контейнер nginx и проверяет, что страница отдаётся.
#
# Запуск:
#   chmod +x scripts/nginx-page.sh
#   ./scripts/nginx-page.sh
#
# Переменные:
#   PORT       — порт на хосте (по умолчанию 8088)
#   CONTAINER  — имя контейнера (по умолчанию service-desk-page)
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SITE_DIR="${SITE_DIR:-$SCRIPT_DIR/../nginx-site}"
PORT="${PORT:-8088}"
CONTAINER="${CONTAINER:-service-desk-page}"

log() { printf '\n\033[1;34m==> %s\033[0m\n' "$*"; }

log "Создаём каталог страницы: $SITE_DIR"
mkdir -p "$SITE_DIR"

log "Генерируем index.html"
cat > "$SITE_DIR/index.html" <<'HTML'
<!DOCTYPE html>
<html lang="ru">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Service Desk — страница nginx</title>
  <style>
    body { font-family: system-ui, sans-serif; margin: 0; background: #0f172a; color: #e2e8f0; }
    main { max-width: 760px; margin: 8vh auto; padding: 0 24px; }
    h1 { font-size: 2.2rem; margin-bottom: .4rem; }
    p.lead { color: #94a3b8; margin-top: 0; }
    ul { line-height: 1.9; }
    code { background: #1e293b; padding: 2px 6px; border-radius: 4px; }
    .card { background: #1e293b; border-radius: 12px; padding: 24px 28px; margin-top: 28px; }
    a { color: #38bdf8; }
  </style>
</head>
<body>
<main>
  <h1>Service Desk</h1>
  <p class="lead">Страница сгенерирована Bash-скриптом и отдаётся nginx в Docker.</p>

  <div class="card">
    <h2>API через шлюз</h2>
    <ul>
      <li><code>GET /api/users</code> — пользователи</li>
      <li><code>GET /api/tickets</code> — заявки</li>
      <li><code>GET /api/notifications</code> — уведомления</li>
    </ul>
    <p>Шлюз: <a href="http://localhost:8080/health">http://localhost:8080/health</a></p>
  </div>

  <div class="card">
    <h2>Сервисы</h2>
    <ul>
      <li>users-service — 8081</li>
      <li>tickets-service — 8082 (PostgreSQL + Redis)</li>
      <li>notifications-service — 8083</li>
      <li>nginx API Gateway — 8080</li>
    </ul>
  </div>
</main>
</body>
</html>
HTML

log "Генерируем конфигурацию nginx: $SITE_DIR/default.conf"
cat > "$SITE_DIR/default.conf" <<'CONF'
server {
    listen 80;
    server_name _;

    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location = /health {
        add_header Content-Type text/plain;
        return 200 'ok';
    }
}
CONF

if command -v docker >/dev/null 2>&1; then
  log "Перезапускаем контейнер $CONTAINER на порту $PORT"
  docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
  docker run -d --name "$CONTAINER" \
    -p "$PORT:80" \
    -v "$SITE_DIR/index.html:/usr/share/nginx/html/index.html:ro" \
    -v "$SITE_DIR/default.conf:/etc/nginx/conf.d/default.conf:ro" \
    nginx:1.27-alpine >/dev/null
  STOP_HINT="docker rm -f $CONTAINER"
elif [[ -n "${NGINX_BIN:-}" ]]; then
  # Локальный режим (например, Windows/CI без Docker): используем свой nginx.
  log "Docker не найден — запускаем локальный nginx: $NGINX_BIN"
  PREFIX="$(cd "$SITE_DIR" && pwd)/nginx-local"
  SITE_ABS="$(cd "$SITE_DIR" && pwd)"
  # Windows-сборке nginx нужны временные каталоги внутри prefix.
  mkdir -p "$PREFIX/logs" \
    "$PREFIX/temp/client_body_temp" "$PREFIX/temp/proxy_temp" \
    "$PREFIX/temp/fastcgi_temp" "$PREFIX/temp/uwsgi_temp" "$PREFIX/temp/scgi_temp"
  if command -v cygpath >/dev/null 2>&1; then
    ROOT_DIR="$(cygpath -m "$SITE_ABS")"
  else
    ROOT_DIR="$SITE_ABS"
  fi
  cat > "$PREFIX/nginx.conf" <<CONF
worker_processes 1;
error_log logs/error.log warn;
pid logs/nginx.pid;

events {
    worker_connections 1024;
}

http {
    default_type text/html;
    access_log logs/access.log;

    server {
        listen $PORT;
        server_name _;
        root "$ROOT_DIR";
        index index.html;

        location / {
            try_files \$uri \$uri/ /index.html;
        }

        location = /health {
            add_header Content-Type text/plain;
            return 200 'ok';
        }
    }
}
CONF
  if [[ -f "$PREFIX/logs/nginx.pid" ]]; then
    "$NGINX_BIN" -p "$PREFIX/" -c nginx.conf -s stop >/dev/null 2>&1 || true
  fi
  if command -v cygpath >/dev/null 2>&1; then
    # nginx.exe под Windows не демонизируется сам — запускаем в фоне,
    # вывод уводим в файл, чтобы не держать родительский процесс.
    "$NGINX_BIN" -p "$PREFIX/" -c nginx.conf \
      >> "$PREFIX/logs/nginx-stdout.log" 2>&1 &
  else
    "$NGINX_BIN" -p "$PREFIX/" -c nginx.conf
  fi
  STOP_HINT="$NGINX_BIN -p $PREFIX/ -c nginx.conf -s stop"
else
  echo "Не найден docker. Установите Docker или задайте NGINX_BIN=/путь/к/nginx." >&2
  exit 1
fi

log "Ждём, пока nginx начнёт отвечать"
for _ in $(seq 1 30); do
  if curl -fsS "http://localhost:$PORT/health" >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

log "Проверяем страницу"
curl -fsS "http://localhost:$PORT/" | head -n 5
echo
echo "Страница доступна: http://localhost:$PORT/"
echo "Остановить: ${STOP_HINT:-docker rm -f $CONTAINER}"
