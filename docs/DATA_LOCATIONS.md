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
- При запуске через Docker (`docker compose run --rm app`) каталог `/app/data`
  хранится в именованном volume `app-data`, логи `/app/logs` — в `app-logs`.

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
- Реляционная целостность PostgreSQL (`RelationalSchemaManager`): 14 именованных
  FK (`transaction → block/address`, `logevent → transaction/address`,
  `token → address`, `tokentransfer → transaction/token/address`, а также
  nullable `anomaly.transactionTxHash → transaction.txHash` с `CASCADE`,
  `reorganization.blockNumber → block.blockNumber` с `CASCADE` и nullable
  `indexerstatus.lastProcessedBlock → block.blockNumber` с `SET NULL`; для
  остальных связей каскад при удалении `block`, `RESTRICT` для используемых
  `address`/`token`), 5 именованных `UNIQUE CONSTRAINT`
  (`uq_block_block_number`, `uq_block_block_hash`, `uq_transaction_tx_hash`,
  `uq_address_address`, `uq_token_contract_address`), 12 `CHECK` (включая
  `lastProcessedBlock IS NULL OR lastProcessedBlock >= 0` и
  `ck_anomaly_transaction_reference`) и `NOT NULL`. ERD и полный список —
  в [ERD.md](ERD.md) и `docs/uml/erd.png`.
- Миграция существующей БД идемпотентна и выполняется в одной транзакции:
  сначала заполняются `address`/`token`, `tokentransfer.tokenId` и
  `anomaly.transactionTxHash`, `indexerstatus -1` превращается в `NULL`,
  затем добавляются ограничения; при дублях/сиротах изменения откатываются с
  ошибкой. `db`-провайдер инициализирует одну таблицу и её родителей; любая
  команда `service` (например, `--provider service --command status`)
  инициализирует все 9 таблиц и применяет схему целиком. Перед миграцией
  рабочей БД:
  `docker exec blockchain-postgres pg_dump -U blockchain -d blockchain -Fc > /tmp/backups/blockchain-before-fk.dump`.
- DBeaver: **New Database Connection → PostgreSQL**
  - Host: `localhost`, Port: `5432`
  - Database: `blockchain`
  - Username: `blockchain`, Password: `blockchain`
  - после подключения: `Databases → blockchain → Schemas → public → Tables`
    (двойной клик по таблице → вкладка `Data`, вкладка `Properties → Constraints`
    показывает FK/UNIQUE/CHECK); ERD — `docs/uml/erd.png`.
- Проверка из терминала:

```bash
docker ps --filter name=blockchain-postgres
docker exec blockchain-postgres psql -U blockchain -d blockchain -c "\dt"
docker exec blockchain-postgres psql -U blockchain -d blockchain \
  -c "SELECT count(*) AS blocks FROM block; SELECT count(*) AS logs FROM logevent;"
docker exec blockchain-postgres psql -U blockchain -d blockchain -P pager=off \
  -c "SELECT conrelid::regclass AS table_name, conname, contype
        FROM pg_constraint WHERE connamespace='public'::regnamespace
        ORDER BY 1,3,2;"
docker exec blockchain-postgres psql -U blockchain -d blockchain -P pager=off \
  -c "SELECT 'fk' t, count(*) FROM pg_constraint
        WHERE connamespace='public'::regnamespace AND contype='f'
       UNION ALL SELECT 'unique', count(*) FROM pg_constraint
        WHERE connamespace='public'::regnamespace AND contype='u'
       UNION ALL SELECT 'check', count(*) FROM pg_constraint
        WHERE connamespace='public'::regnamespace AND contype='c';"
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
- H2 используется как упрощённый SQL-режим без Docker: FK/UNIQUE/CHECK из
  `RelationalSchemaManager` применяются только к PostgreSQL, поэтому в H2
  доступны CRUD, запросы, индексы и миграции типов, но без реляционных
  ограничений. Полная реляционная схема — в PostgreSQL (`docs/ERD.md`).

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
   `-Dblockchain.data.dir=...` и открыть файлы в редакторе/файловом менеджере
   (в Docker — volume `app-data`).
2. **SQL**: `docker start blockchain-postgres` (или `docker compose up -d postgres`),
   подключиться в DBeaver и открыть `public.block`, `public.logevent`,
   `public.anomaly`, вкладку **Constraints** и ERD `docs/uml/erd.png`;
   при необходимости выполнить
   `--provider service --command sync --from 19000003 --to 19000003`
   (повторная синхронизация автоматически запускает детектор аномалий).
3. **MongoDB**: `docker start blockchain-mongo`, выполнить CRUD с `--history`,
   открыть `blockchain.history` в DBeaver или через
   `--provider history --command list`.
4. **Детектор аномалий**: `--provider service --command anomalies --detect`
   (сохраняет новые и обновляет описания существующих аномалий при изменении
   порогов) и `--provider service --command anomalies` для просмотра.
5. **Логи**: `logs/app.log` (DEBUG всегда пишется в файл; `--verbose` дублирует
   DEBUG в консоль).
