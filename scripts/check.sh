#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$(readlink -f "$0")")/.." && pwd)"
cd "$PROJECT_DIR"

JAR="$PROJECT_DIR/target/blockchainAnal-1.0-SNAPSHOT.jar"
CSV_DIR="$(mktemp -d)"
trap 'rm -rf "$CSV_DIR"' EXIT

echo "=== Сборка и тесты: mvn clean package ==="
mvn clean package

echo
echo "=== Версия приложения ==="
java -jar "$JAR" --version

echo
echo "=== Smoke-тест CSV без PostgreSQL и MongoDB ==="
java -Dblockchain.data.dir="$CSV_DIR" -jar "$JAR" \
  --provider csv --command create --entity Block \
  --args "blockNumber=1,blockHash=0x01,parentHash=0x00,txCount=2"
java -Dblockchain.data.dir="$CSV_DIR" -jar "$JAR" \
  --provider csv --command list --entity Block --format json

echo
echo "=== Smoke-тест XML без PostgreSQL и MongoDB ==="
java -Dblockchain.data.dir="$CSV_DIR" -jar "$JAR" \
  --provider xml --command create --entity Block \
  --args "blockNumber=2,blockHash=0x02,parentHash=0x01,txCount=1"
java -Dblockchain.data.dir="$CSV_DIR" -jar "$JAR" \
  --provider xml --command list --entity Block --format json

echo
echo "=== Готово: JAR собран, тесты пройдены, CSV/XML работают ==="
echo "JAR: $JAR"
