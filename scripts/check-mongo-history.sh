#!/usr/bin/env bash
# Проверка истории изменений MongoDB через CLI BlockchainAnal.
# Запуск из корня проекта: bash scripts/check-mongo-history.sh
# Удалить тестовую запись после проверки: bash scripts/check-mongo-history.sh --cleanup

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT_DIR"

JAR="${JAR:-target/blockchainAnal-1.0-SNAPSHOT.jar}"
CLEANUP=0
if [ "${1:-}" = "--cleanup" ]; then
  CLEANUP=1
fi

if [ ! -f "$JAR" ]; then
  echo "== JAR не найден, собираем проект =="
  mvn -q -DskipTests package
fi

echo "== Проверяем MongoDB =="
if command -v docker >/dev/null 2>&1 && docker ps -a --format '{{.Names}}' | grep -qx 'blockchain-mongo'; then
  docker start blockchain-mongo >/dev/null 2>&1 || true
  for _ in $(seq 1 15); do
    if docker exec blockchain-mongo mongosh --quiet --eval 'db.runCommand({ping:1}).ok' >/dev/null 2>&1; then
      break
    fi
    sleep 1
  done
  docker exec blockchain-mongo mongosh --quiet --eval 'db.runCommand({ping:1}).ok' >/dev/null
else
  echo "Docker-контейнер blockchain-mongo не найден, используем MongoDB на localhost:27017"
fi

DATA_DIR="$(mktemp -d /tmp/ba-mongo-history-check.XXXXXX)"
trap 'rm -rf "$DATA_DIR"' EXIT

TS="$(date +%s)-$$"
ACTOR="history-check-$TS"
ENTITY_ID="0xhistory$TS"
DESCRIPTION="mongo-history-check-$TS"

run_cli() {
  java -Dblockchain.data.dir="$DATA_DIR" -Dblockchain.actor="$ACTOR" \
    -jar "$JAR" "$@"
}

echo
echo "== Шаг 1. CRUD-команда с флагом --history =="
echo "Команда: create Anomaly с actor=$ACTOR"
run_cli --provider csv --command create --entity Anomaly \
  --args "entityType=ADDRESS,entityId=$ENTITY_ID,anomalyType=HIGH_FREQUENCY,description=$DESCRIPTION" \
  --history

echo
echo "== Шаг 2. Просмотр истории через CLI (JSON) =="
LIST_JSON="$(run_cli --provider history --command list \
  --actor "$ACTOR" --status SUCCESS --format json 2>&1)"
printf '%s\n' "$LIST_JSON"

HISTORY_ID="$(printf '%s\n' "$LIST_JSON" \
  | grep -oE '"id"[[:space:]]*:[[:space:]]*"[^"]+"' \
  | head -n 1 \
  | sed -E 's/.*"id"[[:space:]]*:[[:space:]]*"([^"]+)"/\1/')"
if [ -z "$HISTORY_ID" ]; then
  echo "ОШИБКА: не найден id записи истории" >&2
  exit 1
fi
echo "Найден id записи истории: $HISTORY_ID"

echo
echo "== Шаг 3. Чтение записи по id и подсчёт количества =="
READ_JSON="$(run_cli --provider history --command read --id "$HISTORY_ID" --format json 2>&1)"
printf '%s\n' "$READ_JSON"
if ! printf '%s\n' "$READ_JSON" | grep -q '"className":"Anomaly"'; then
  echo "ОШИБКА: в записи истории нет className=Anomaly" >&2
  exit 1
fi
if ! printf '%s\n' "$READ_JSON" | grep -q '"status":"SUCCESS"'; then
  echo "ОШИБКА: в записи истории нет status=SUCCESS" >&2
  exit 1
fi

run_cli --provider history --command count

echo
echo "== Шаг 4. Проверка фильтров history list =="
run_cli --provider history --command list --entity Anomaly --actor "$ACTOR" \
  --status SUCCESS --format json

echo
echo "== Шаг 5. Просмотр документа напрямую в MongoDB =="
if command -v docker >/dev/null 2>&1 \
    && docker ps --format '{{.Names}}' | grep -qx 'blockchain-mongo'; then
  MONGO_OUT="$(docker exec blockchain-mongo mongosh --quiet blockchain \
    --eval "db.history.find({actor: '$ACTOR'}).forEach(printjson)")"
  printf '%s\n' "$MONGO_OUT"
  if ! printf '%s\n' "$MONGO_OUT" | grep -q "$ACTOR"; then
    echo "ОШИБКА: документ с actor=$ACTOR не найден в MongoDB" >&2
    exit 1
  fi
else
  echo "Пропущено: нет контейнера blockchain-mongo для mongosh"
fi

echo
echo "== Шаг 6. Негативные проверки CLI =="
set +e
MISSING_OUT="$(run_cli --provider history --command read --id "missing-$TS" 2>&1)"
MISSING_CODE=$?
set -e
printf '%s\n' "$MISSING_OUT"
if [ "$MISSING_CODE" -ne 1 ]; then
  echo "ОШИБКА: чтение несуществующего id должно возвращать код 1, получен $MISSING_CODE" >&2
  exit 1
fi

set +e
INVALID_OUT="$(run_cli --provider history --command list --status INVALID 2>&1)"
INVALID_CODE=$?
set -e
printf '%s\n' "$INVALID_OUT"
if [ "$INVALID_CODE" -ne 2 ]; then
  echo "ОШИБКА: неверный --status должен возвращать код 2, получен $INVALID_CODE" >&2
  exit 1
fi
echo "Негативные проверки пройдены: missing id -> код 1, неверный --status -> код 2"

if [ "$CLEANUP" -eq 1 ]; then
  echo
  echo "== Шаг 7. Удаление тестовой записи истории =="
  run_cli --provider history --command delete --id "$HISTORY_ID"
  echo "Запись $HISTORY_ID удалена из blockchain.history"
else
  echo
  echo "Проверка пройдена. Запись осталась в MongoDB: blockchain.history"
  echo "  id:    $HISTORY_ID"
  echo "  actor: $ACTOR"
  echo "Удалить её:"
  echo "  java -jar $JAR --provider history --command delete --id $HISTORY_ID"
fi
