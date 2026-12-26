# Инструкция для преподавателя по запуску BlockchainAnal

Проект: учебная Java-библиотека и CLI для анализа блокчейн-данных Ethereum
(CRUD CSV/XML/PostgreSQL, история в MongoDB, Ethereum JSON-RPC, индексатор,
детектор аномалий).

Репозиторий: <https://github.com/111-souls-111/BlockchainAnal>  
Ветка для проверки: `main`.

## 1. Что понадобится

**Вариант А (рекомендуется) — только Docker с плагином Compose v2.**
Java, Maven, PostgreSQL и MongoDB устанавливать не нужно: всё запускается
в контейнерах. Команды выполняются через `docker compose` (не `docker-compose`).

**Вариант Б — JDK 11+ и Maven 3.x.** Нужен только для локальной сборки и
запуска тестов командой `./scripts/check.sh` (см. раздел 5.2).

При первом запуске Docker нужен доступ в интернет, чтобы скачать базовые
образы и зависимости Maven.

## 2. Получить проект

```bash
git clone https://github.com/111-souls-111/BlockchainAnal.git
cd BlockchainAnal
git checkout main
```

Дальше все команды `docker compose` выполняются из папки проекта — там, где
лежит `docker-compose.yml`. Если запускать из другого каталога, укажите файл
явно: `docker compose -f /путь/к/BlockchainAnal/docker-compose.yml run --rm app`.

## 3. Запуск приложения через Docker

```bash
docker compose run --rm app
```

Что произойдёт при первом запуске:

1. Docker соберёт образ приложения (`Dockerfile`: Maven-сборка → JRE-образ).
2. Поднимутся PostgreSQL 16 и MongoDB 7; Compose дождётся их готовности.
3. Откроется интерактивное меню `anal`.

Основные пункты меню:

- `1` — статус индексатора;
- `2` — команды индексатора и аналитики (`service`);
- `3` — список таблиц PostgreSQL;
- `4` — CRUD для PostgreSQL / CSV / XML;
- `5` — история изменений в MongoDB;
- `6` — Ethereum JSON-RPC;
- `7` — ручной ввод аргументов `anal`;
- `f` — переключить формат вывода `table` / `json`;
- `0` — выход.

На чистой базе пункт `1` вернёт `NOT_FOUND` — это штатно, пока индексатор
ничего не синхронизировал. Для проверки начните с пунктов `3` или `4`.
CSV/XML и PostgreSQL работают без доступа в интернет; Ethereum RPC требует
сеть.

Повторный запуск идёт быстрее, образ и данные сохраняются. После обновления
кода образ можно пересобрать:

```bash
docker compose build app test
```

## 4. Проверка без интерактивного меню

Аргументы после `app` передаются приложению:

```bash
docker compose run --rm app --version
docker compose run --rm app --provider db --command list --entity Block --format json
docker compose run --rm app --provider service --command anomalies --format json
```

Проверка файлового CRUD (CSV):

```bash
docker compose run --rm app --provider csv --command create --entity Block \
  --args "blockNumber=1,blockHash=0x01,parentHash=0x00,txCount=2"
docker compose run --rm app --provider csv --command list --entity Block --format json
```

Файлы CSV/XML сохраняются в Docker volume `app-data`, поэтому видны при
следующих запусках. Логи приложения пишутся в volume `app-logs`.

## 5. Запуск тестов

### 5.1. Через Docker (ничего дополнительно устанавливать не нужно)

```bash
docker compose run --rm test
```

Тесты выполняются в отдельном Maven-контейнере; PostgreSQL и MongoDB
поднимаются встроенно внутри тестового процесса, поэтому запускать контейнеры
баз для тестов не требуется и Docker внутри Docker не нужен. Первая сборка
тестового образа занимает около минуты, сам прогон — около 45 секунд.

Ожидаемый результат в конце вывода:

```text
Tests run: 546, Failures: 0, Errors: 0, Skipped: 1
BUILD SUCCESS
```

Один пропущенный тест — `EthereumRpcIntegrationTest`: это сетевой
интеграционный тест Ethereum RPC, он включается отдельно флагом
`-Dblockchain.eth.it=true`. Код возврата команды `0` означает успех.

### 5.2. Без Docker (нужны JDK 11+ и Maven)

```bash
./scripts/check.sh
```

Скрипт выполняет `mvn clean package` (сборка JAR и все тесты), проверяет
`--version` и CRUD в CSV/XML во временном каталоге. Ожидаются те же
546 тестов, 0 падений, 1 пропуск.

Либо вручную:

```bash
mvn clean test
mvn clean package
java -jar target/blockchainAnal-1.0-SNAPSHOT.jar --help
```

## 6. Остановка и данные

```bash
docker compose down       # остановить PostgreSQL и MongoDB, данные сохранить
docker compose down -v    # остановить и удалить также volumes с данными
```

PostgreSQL и MongoDB используют volumes `postgres-data` и `mongo-data`,
CSV/XML-файлы и логи приложения — `app-data` и `app-logs`.

Если нужны только базы без меню приложения:

```bash
docker compose up -d
```

## 7. Если что-то не запускается

- `docker: command not found` или `docker compose: command not found` —
  установите Docker Desktop (Windows/macOS) или Docker Engine с плагином
  `docker-compose-plugin` (Linux).
- Порты `5432` или `27017` уже заняты — остановите локальные PostgreSQL/MongoDB
  или освободите порты; можно проверить занятые порты командой `docker ps`.
- Изменился код, а команда использует старый образ — пересоберите:
  `docker compose build app test`.
- Ноутбук/среда без доступа в интернет — после того как образы и зависимости
  один раз скачаны, команды приложения с CSV/XML и PostgreSQL работают
  локально; тесты также не обращаются к сети (кроме отдельного
  `EthereumRpcIntegrationTest`).

Дополнительные материалы (`docs/` с ERD, картой хранения данных и полной
инструкцией) находятся в ветке `develop`.
