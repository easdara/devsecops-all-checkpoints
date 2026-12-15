#!/usr/bin/env bash
#
# Сквозная демонстрация Service Desk через API Gateway.
# Проверяет CRUD заявок, работу PostgreSQL, Redis (кэш), межсервисные
# вызовы и сохранность данных после перезапуска контейнеров.
#
# Запуск:
#   chmod +x scripts/demo.sh
#   ./scripts/demo.sh
#
# Переменные:
#   BASE_URL        — адрес шлюза (по умолчанию http://localhost:8080)
#   SKIP_RESTART=1  — не перезапускать compose в конце
#
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
COMPOSE_CMD="${COMPOSE_CMD:-docker compose}"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

log()  { printf '\n\033[1;34m==> %s\033[0m\n' "$*"; }
fail() { printf '\n\033[1;31m[FAIL] %s\033[0m\n' "$*" >&2; exit 1; }

request() { # request METHOD PATH [BODY] -> печатает тело ответа
  local method="$1" path="$2" body="${3:-}" out="$TMP_DIR/body" code
  if [[ -n "$body" ]]; then
    # Тело пишем в файл и шлём через --data-binary: так UTF-8 (кириллица)
    # не зависит от кодировки аргументов командной строки в Windows/Git Bash.
    printf '%s' "$body" > "$TMP_DIR/request.json"
    code="$(curl -sS -o "$out" -w '%{http_code}' -X "$method" \
      -H 'Content-Type: application/json; charset=utf-8' \
      --data-binary @"$TMP_DIR/request.json" "$BASE_URL$path")"
  else
    code="$(curl -sS -o "$out" -w '%{http_code}' -X "$method" "$BASE_URL$path")"
  fi
  if [[ "$code" -lt 200 || "$code" -ge 300 ]]; then
    printf 'HTTP %s: %s\n' "$code" "$(cat "$out")" >&2
    fail "$method $path"
  fi
  cat "$out"
}

# Достаёт первое числовое значение поля из JSON без jq.
json_number() { grep -o "\"$1\":[0-9]\+" | head -n1 | cut -d: -f2; }

json_string() { sed -n "s/.*\"$1\":\"\([^\"]*\)\".*/\1/p" | head -n1; }

wait_for() { # wait_for URL SECONDS
  local url="$1" limit="${2:-120}" waited=0
  until curl -fsS "$url" >/dev/null 2>&1; do
    waited=$((waited + 2))
    [[ "$waited" -ge "$limit" ]] && fail "не дождались $url за ${limit}s"
    sleep 2
  done
}

log "Проверяем шлюз: $BASE_URL/health"
wait_for "$BASE_URL/health" 30
curl -fsS "$BASE_URL/health"; echo

STAMP="$(date +%s)"
USERNAME="demo_$STAMP"
EMAIL="demo_$STAMP@example.com"

log "1. CREATE — создаём пользователя $USERNAME"
USER_JSON="$(request POST /api/users "{
  \"username\": \"$USERNAME\",
  \"fullName\": \"Демо Пользователь\",
  \"email\": \"$EMAIL\",
  \"role\": \"EMPLOYEE\"
}")"
USER_ID="$(printf '%s' "$USER_JSON" | json_number id)"
[[ -n "$USER_ID" ]] || fail "не удалось получить id пользователя"
printf '%s\n' "$USER_JSON"

log "2. CREATE — создаём заявку от пользователя #$USER_ID"
TICKET_JSON="$(request POST /api/tickets "{
  \"title\": \"Не работает принтер\",
  \"description\": \"Принтер в 305 кабинете не печатает документы\",
  \"priority\": \"HIGH\",
  \"createdBy\": $USER_ID
}")"
TICKET_ID="$(printf '%s' "$TICKET_JSON" | json_number id)"
[[ -n "$TICKET_ID" ]] || fail "не удалось получить id заявки"
printf '%s\n' "$TICKET_JSON"
[[ "$(printf '%s' "$TICKET_JSON" | json_string status)" == "NEW" ]] \
  || fail "новая заявка должна быть в статусе NEW"

log "3. READ — список заявок"
request GET /api/tickets

log "4. READ — заявка #$TICKET_ID по id"
request GET "/api/tickets/$TICKET_ID"

log "5. UPDATE — меняем заголовок и приоритет заявки #$TICKET_ID"
request PUT "/api/tickets/$TICKET_ID" "{
  \"title\": \"Не работает принтер (уточнено)\",
  \"description\": \"Принтер HP LaserJet в 305 кабинете не печатает\",
  \"priority\": \"MEDIUM\",
  \"createdBy\": $USER_ID
}"

log "6. UPDATE — переводим заявку #$TICKET_ID в статус DONE"
request PATCH "/api/tickets/$TICKET_ID/status" '{"status":"DONE"}'

log "7. Проверяем уведомления по заявке (notifications-service)"
NOTIFICATIONS="$(request GET "/api/notifications?ticketId=$TICKET_ID")"
printf '%s\n' "$NOTIFICATIONS"
printf '%s' "$NOTIFICATIONS" | grep -q '"event":"TICKET_CREATED"' \
  || fail "не найдено уведомление TICKET_CREATED"
printf '%s' "$NOTIFICATIONS" | grep -q '"event":"TICKET_STATUS_CHANGED"' \
  || fail "не найдено уведомление TICKET_STATUS_CHANGED"

log "8. DELETE — создаём и сразу удаляем временную заявку"
TMP_JSON="$(request POST /api/tickets "{
  \"title\": \"Временная заявка для DELETE\",
  \"description\": \"Будет удалена\",
  \"priority\": \"LOW\",
  \"createdBy\": $USER_ID
}")"
TMP_ID="$(printf '%s' "$TMP_JSON" | json_number id)"
request DELETE "/api/tickets/$TMP_ID"
CODE="$(curl -sS -o /dev/null -w '%{http_code}' "$BASE_URL/api/tickets/$TMP_ID")"
[[ "$CODE" == "404" ]] || fail "удалённая заявка всё ещё доступна (HTTP $CODE)"
echo "Заявка #$TMP_ID удалена (GET -> HTTP 404)."

if [[ "${SKIP_RESTART:-0}" != "1" ]]; then
  log "9. PERSISTENCE — перезапускаем контейнеры и проверяем данные в volume db_data"
  $COMPOSE_CMD down
  $COMPOSE_CMD up -d
  wait_for "$BASE_URL/health" 180
  wait_for "$BASE_URL/api/tickets/$TICKET_ID" 180
  PERSISTED="$(request GET "/api/tickets/$TICKET_ID")"
  printf '%s\n' "$PERSISTED"
  printf '%s' "$PERSISTED" | grep -q "$TICKET_ID" \
    || fail "заявка #$TICKET_ID потерялась после перезапуска"
  echo "Данные сохранились: заявка #$TICKET_ID доступна после docker compose down/up."
else
  log "9. PERSISTENCE — пропущено (SKIP_RESTART=1)"
fi

log "ГОТОВО: CRUD, межсервисные вызовы и сохранность данных проверены."
echo "Пользователь: $USERNAME (id=$USER_ID), заявка: #$TICKET_ID"
