# Где физически сохраняются данные BlockchainAnal

Краткая карта для сдачи ЛР5–ЛР7 и демонстрации CRUD/истории/аналитики.

## 1. CSV и XML — обычные файлы

- Каталог задаётся JVM-свойством `-Dblockchain.data.dir=<каталог>`, по умолчанию
  `data/` относительно текущего рабочего каталога процесса (при запуске из корня
  проекта — `/home/maxim/NetBeansProjects/blockchainAnal/data/`).
- Имя файла — простое имя сущности в нижнем регистре + расширение:
  `block.csv`/`block.xml`, `transaction.csv`/`.xml`, `address.*`, `token.*`,
  `tokentransfer.*`, `logevent.*`, `anomaly.*`, `reorganization.*`,
  `indexerstatus.*`.
- Формат CSV: первая строка — заголовки колонок по алфавиту (opencsv);
  пустая ячейка означает `null`. XML — Jackson `XmlMapper`, корневой список
  `<ArrayList><item>...</item></ArrayList>`.
- Файлы создаются при первом `initDataSource()`/`saveRecord()` для нужной
  сущности. Каталог `data/` исключён из Git (`.gitignore`), в нём уже есть
  демонстрационные `block.csv` и `anomaly.xml`.

Пример для показа:

```bash
rm -rf /tmp/ba-demo && mkdir -p /tmp/ba-demo
java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider csv --command create \
  --entity Anomaly --args "entityType=ADDRESS,entityId=0xabc,anomalyType=HIGH_FREQUENCY,description=test"
# открыть /tmp/ba-demo/anomaly.csv (или data/anomaly.csv без -D)
java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider xml --command create \
  --entity Block --args "blockNumber=1,blockHash=0x01,parentHash=0x00,timestamp=2026-01-01T10:00:00,txCount=2"
# открыть /tmp/ba-demo/block.xml
```

## 2. PostgreSQL — таблицы в контейнере `blockchain-postgres`

- Параметры по умолчанию (`src/main/resources/environment.properties`):
  `db.platform=postgres`, `db.url=jdbc:postgresql://localhost:5432/blockchain`,
  `db.user=blockchain`, `db.password=blockchain`.
- Переопределяются JVM-свойствами `-Dblockchain.db.platform`,
  `-Dblockchain.db.url`, `-Dblockchain.db.user`, `-Dblockchain.db.password`
  или в конфигурационном файле (`-Dblockchain.config.path=...`).
- Таблицы в схеме `public` (имена — строчные имена сущностей):
  `block`, `transaction`, `address`, `token`, `tokentransfer`, `logevent`,
  `anomaly`, `reorganization`, `indexerstatus`.
  Для связей/фильтров создаются индексы `idx_<таблица>_<колонка>`.
  `logevent.data` имеет тип `TEXT`; при запуске `initDataSource()` старая
  колонка `VARCHAR(2048)` автоматически мигрирует в `TEXT`.
- DBeaver: **New Database Connection → PostgreSQL**
  - Host: `localhost`, Port: `5432`
  - Database: `blockchain`
  - Username: `blockchain`, Password: `blockchain`
  - после подключения: `Databases → blockchain → Schemas → public → Tables`
    (двойной клик по таблице → вкладка `Data`).
- Проверка из терминала:

```bash
docker ps --filter name=blockchain-postgres
docker exec blockchain-postgres psql -U blockchain -d blockchain -c "\dt"
docker exec blockchain-postgres psql -U blockchain -d blockchain \
  -c "SELECT count(*) AS blocks FROM block; SELECT count(*) AS logs FROM logevent;"
```

Если контейнеры ранее были созданы вручную и `docker compose up -d` ругается
на занятые имена, используйте `docker start blockchain-postgres blockchain-mongo`
(оба имени уже есть в `docker compose`).

## 3. H2 — альтернативный SQL-режим для демонстрации без Docker

- Переключение: `-Dblockchain.db.platform=h2 -Dblockchain.db.url=...`.
  In-memory URL живёт только внутри одного процесса; для просмотра результата
  между запусками/в DBeaver используйте файловую БД:

```bash
H2URL='jdbc:h2:/tmp/ba-e2e-h2;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE'
java -Dblockchain.db.platform=h2 -Dblockchain.db.url="$H2URL" \
  -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider db --command list --entity Anomaly
```

- Файл БД: `/tmp/ba-e2e-h2.mv.db`. DBeaver: драйвер **H2**, URL выше,
  пользователь `blockchain`, пароль `blockchain`.

## 4. MongoDB — история изменений в контейнере `blockchain-mongo`

- Параметры по умолчанию: `mongo.uri=mongodb://localhost:27017`,
  `mongo.database=blockchain`, `mongo.collection=history`; переопределяются
  `-Dblockchain.mongo.uri`, `-Dblockchain.mongo.database`,
  `-Dblockchain.mongo.collection` (и `-Dblockchain.actor` для автора).
- Документы коллекции `blockchain.history` создаются при CRUD-команде с флагом
  `--history` (или при программном `HistoryRecorder`). Поля документа:
  `_id` (UUID строкой), `className`, `createdDate`, `actor`, `methodName`,
  `object` (JSON-снимок сущности), `status` (`SUCCESS`/`FAULT`).
- DBeaver: **New Database Connection → MongoDB**
  - Host: `localhost`, Port: `27017` (или URI `mongodb://localhost:27017`)
  - Database: `blockchain`, коллекция `history`
  - либо просмотр через CLI:
    `--provider history --command list --entity Block --status SUCCESS --format json`.
- Проверка из терминала:

```bash
docker exec blockchain-mongo mongosh --quiet blockchain \
  --eval 'db.history.find().limit(3).forEach(printjson)'
```

## 5. Быстрый чек-лист демонстрации

1. **CSV/XML**: выполнить `create/list/read/update/delete` с
   `-Dblockchain.data.dir=...` и открыть файлы в редакторе/файловом менеджере.
2. **SQL**: `docker start blockchain-postgres` (или `docker compose up -d postgres`),
   подключиться в DBeaver и открыть `public.block`, `public.logevent`,
   `public.anomaly`; при необходимости выполнить
   `--provider service --command sync --from 19000003 --to 19000003`
   (после синхронизации автоматически запускается детектор аномалий).
3. **MongoDB**: `docker start blockchain-mongo`, выполнить CRUD с `--history`,
   открыть `blockchain.history` в DBeaver или через
   `--provider history --command list`.
4. **Детектор аномалий**: `--provider service --command anomalies --detect`
   (сохраняет новые и обновляет описания существующих аномалий при изменении
   порогов) и `--provider service --command anomalies` для просмотра.
5. **Логи**: `logs/app.log` (DEBUG всегда пишется в файл; `--verbose` дублирует
   DEBUG в консоль).
