# Полная инструкция по запуску BlockchainAnal

Пошаговая инструкция: сборка, запуск PostgreSQL и MongoDB, CRUD CSV/XML и SQL,
история MongoDB, синхронизация Ethereum, аналитика, детектор аномалий, H2 и
подключение через DBeaver.

## 1. Перейти в проект и проверить окружение

```bash
cd /home/maxim/NetBeansProjects/blockchainAnal
java -version
mvn -version
docker --version
```

Если `mvn` не в `PATH`, используйте полный путь:

```bash
/snap/netbeans/151/netbeans/java/maven/bin/mvn -version
```

## 2. Собрать проект

```bash
mvn clean test
mvn clean package
mvn javadoc:javadoc
```

Результат:

- исполняемый JAR: `target/blockchainAnal-1.0-SNAPSHOT.jar`;
- JavaDoc: `target/reports/apidocs/index.html`;
- тесты: 546 тестов, 0 ошибок, 1 пропуск (`EthereumRpcIntegrationTest`
  включается флагом `-Dblockchain.eth.it=true`); PostgreSQL-тесты включают
  `RelationalSchemaPostgresTest` (FK/UNIQUE/CHECK, каскады, `RESTRICT`,
  миграция legacy-данных, откат) и `IndexerServicePostgresTest` (сквозной
  `sync`/`syncFromLast` и реорганизация под FK).

### Быстрый запуск через Docker (альтернатива шагам 1–4)

Если установлен Docker с плагином Compose, Java, Maven и локальные PostgreSQL
и MongoDB не нужны. Из корня проекта:

```bash
docker compose run --rm app
```

При первом запуске Compose соберёт образ (`Dockerfile`), поднимет PostgreSQL и
MongoDB, дождётся их готовности и откроет интерактивное меню `anal`. Внутри
compose-сети приложение подключается к сервисам `postgres:5432` и `mongo:27017`
через `ANAL_JAVA_OPTS`; данные и CSV/XML-файлы сохраняются в именованных
volume. Разовая команда без меню:

```bash
docker compose run --rm app --version
docker compose run --rm app --provider service --command anomalies --format json
docker compose run --rm app --provider db --command list --entity Block --format json
```

Обновить образы после изменения кода: `docker compose build app test`. Запустить
все тесты через Docker (без Java и Maven, контейнеры PostgreSQL/MongoDB не
нужны — тесты используют встроенные БД):

```bash
docker compose run --rm test
```

Ожидается 546 тестов, 0 падений, 1 пропуск. Остановить контейнеры с сохранением
данных: `docker compose down`; удалить и данные: `docker compose down -v`.
Только базы: `docker compose up -d`.

Для дальнейших команд удобно задать переменную:

```bash
JAR=target/blockchainAnal-1.0-SNAPSHOT.jar
```

## 3. Поднять PostgreSQL и MongoDB

```bash
docker start blockchain-postgres blockchain-mongo
docker ps
```

Должны быть запущены:

- PostgreSQL: `localhost:5432`, база `blockchain`, пользователь/пароль
  `blockchain/blockchain`;
- MongoDB: `localhost:27017`, база `blockchain`.

Если контейнеров ещё нет:

```bash
docker compose up -d postgres mongo
```

Если `docker compose` ругается на занятые имена контейнеров, используйте
`docker start blockchain-postgres blockchain-mongo`.

## 4. Проверить запуск CLI

```bash
java -jar "$JAR" --version
java -jar "$JAR" --help
```

Основные флаги:

- `--provider csv|xml|db|eth|service|history`;
- `--command <команда>`;
- `--format table|json` или `-f`;
- `--verbose` или `-v` — DEBUG в консоли;
- `--history` — запись операции в MongoDB.

Настройки читаются из `src/main/resources/environment.properties` (есть также
`environment.yml` и `environment.xml`). Путь к другому конфигу задаётся
`-Dblockchain.config.path=...`, отдельные параметры переопределяются
JVM-свойствами `-Dblockchain.*`.

## 5. Проверить CRUD на файлах CSV/XML

Каталог задаётся `-Dblockchain.data.dir`, по умолчанию `data/`.

```bash
java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar "$JAR" --provider csv --command create --entity Anomaly \
  --args "entityType=ADDRESS,entityId=0xabc,anomalyType=HIGH_FREQUENCY,description=test"

java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar "$JAR" --provider csv --command list --entity Anomaly --format json

java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar "$JAR" --provider csv --command read --entity Anomaly --id 1

java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar "$JAR" --provider csv --command update --entity Anomaly --id 1 \
  --args "description=updated"

java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar "$JAR" --provider csv --command delete --entity Anomaly --id 1
```

XML-аналогично:

```bash
java -Dblockchain.data.dir=/tmp/ba-demo \
  -jar "$JAR" --provider xml --command create --entity Block \
  --args "blockNumber=1,blockHash=0x01,parentHash=0x00,timestamp=2026-01-01T10:00:00,txCount=2"
```

Файлы появятся в `/tmp/ba-demo/anomaly.csv` и `/tmp/ba-demo/block.xml`.
Без `-Dblockchain.data.dir` файлы создаются в `data/` внутри проекта.

## 6. Проверить CRUD в PostgreSQL

По умолчанию используется PostgreSQL из `environment.properties`.

```bash
java -jar "$JAR" --provider db --command create --entity Anomaly \
  --args "entityType=ADDRESS,entityId=0xdef,anomalyType=HIGH_FREQUENCY,description=pg-demo"

java -jar "$JAR" --provider db --command list --entity Anomaly --format json
```

Таблицы создаются в схеме `public`: `block`, `transaction`, `address`, `token`,
`tokentransfer`, `logevent`, `anomaly`, `reorganization`, `indexerstatus`.
`logevent.data` хранится как `TEXT`; старая колонка `VARCHAR(2048)` автоматически
мигрирует при инициализации провайдера.

### Реляционная целостность и миграция

Для PostgreSQL `RelationalSchemaManager` идемпотентно добавляет к таблицам:

- 14 именованных FK: `transaction → block/address`, `logevent → transaction/address`,
  `token → address`, `tokentransfer → transaction/token/address`,
  `anomaly.transactionTxHash → transaction.txHash` (nullable, `CASCADE`),
  `reorganization.blockNumber → block.blockNumber` (`CASCADE`),
  `indexerstatus.lastProcessedBlock → block.blockNumber` (nullable, `SET NULL`);
  удаление блока каскадно удаляет зависимые строки, а используемые
  `address`/`token` защищены `ON DELETE RESTRICT`;
- 5 именованных `UNIQUE CONSTRAINT`: `uq_block_block_number`,
  `uq_block_block_hash`, `uq_transaction_tx_hash`, `uq_address_address`,
  `uq_token_contract_address`;
- 12 `CHECK`: неотрицательные номера блоков/значения/суммы/decimals,
  допустимые enum-значения `anomaly`/`indexerstatus`,
  `lastProcessedBlock IS NULL OR lastProcessedBlock >= 0`, а также
  `ck_anomaly_transaction_reference` (у `TRANSACTION`-аномалии
  `transactionTxHash = entityId`, у остальных типов — `NULL`);
- `NOT NULL` для обязательных колонок и индексы для связей/фильтров.

Перед добавлением ограничений миграция в одной транзакции заполняет недостающие
`address` из ссылок `transaction`/`logevent`/`tokentransfer`/`token`, создаёт
недостающие `token` по `tokentransfer.contractAddress`, синхронизирует
`tokentransfer.tokenId` с `token.id`, добавляет и заполняет
`anomaly.transactionTxHash` для `TRANSACTION`-аномалий, снимает `NOT NULL` с
`indexerstatus.lastProcessedBlock` и заменяет `-1` на `NULL`. При дублях,
некорректных ссылках или сиротских записях транзакция откатывается, а команда
завершается ошибкой с понятным сообщением. Повторный запуск миграции безопасен.

`db`-провайдер применяет схему к инициализируемой таблице и её родителям;
любая команда `service` инициализирует все 9 таблиц и применяет схему целиком:

```bash
java -jar "$JAR" --provider service --command status
```

Перед миграцией рабочей БД сделайте резервную копию:

```bash
docker exec blockchain-postgres pg_dump -U blockchain -d blockchain -Fc \
  > /tmp/backups/blockchain-before-fk.dump
```

Проверка ограничений и данных:

```bash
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

Ожидается `fk = 14`, `unique = 5`, `check = 12`. ERD и полное описание
ограничений — в [ERD.md](ERD.md) и `docs/uml/erd.png`.

При ручном CRUD через `--provider db` соблюдайте порядок ссылок: сначала
создайте `Address` и `Block`, затем зависимые `Transaction`, `Token`, `LogEvent`
и `TokenTransfer`. Нарушение FK/UNIQUE/CHECK возвращает код `1` и пишет ошибку
в `logs/app.log` (например, дубликат `blockNumber` или удаление используемого
`address`).

## 7. Проверить историю изменений в MongoDB

```bash
java -jar "$JAR" --provider db --command create --entity Anomaly \
  --args "entityType=ADDRESS,entityId=0x123,anomalyType=HIGH_FREQUENCY,description=history-demo" \
  --history

java -jar "$JAR" --provider history --command count
java -jar "$JAR" --provider history --command list --format json
```

Документы сохраняются в `blockchain.history`.

## 8. Проверить Ethereum RPC и синхронизацию

Сначала проверьте доступ к сети:

```bash
java -jar "$JAR" --provider eth --command chain-id
java -jar "$JAR" --provider eth --command head
```

Затем синхронизируйте блок:

```bash
java -jar "$JAR" --provider service --command sync \
  --from 19000003 --to 19000003 --format json
```

Во время синхронизации сохраняются блоки, транзакции, логи, адреса, токены и
переводы. После успешной синхронизации автоматически запускается детектор
аномалий.

Синхронизация от последнего обработанного блока до вершины цепи:

```bash
java -jar "$JAR" --provider service --command sync --format json
```

Непрерывный режим:

```bash
java -jar "$JAR" --provider service --command sync --follow --iterations 3
```

## 9. Проверить аналитику и детектор аномалий

```bash
java -jar "$JAR" --provider service --command status
java -jar "$JAR" --provider service --command block --number 19000003
java -jar "$JAR" --provider service --command address \
  --address 0x0000000000000000000000000000000000000000
java -jar "$JAR" --provider service --command top --top 10 --format json
java -jar "$JAR" --provider service --command tokens
java -jar "$JAR" --provider service --command transfers \
  --address 0x0000000000000000000000000000000000000000
java -jar "$JAR" --provider service --command anomalies
java -jar "$JAR" --provider service --command anomalies --detect
java -jar "$JAR" --provider service --command reorgs
java -jar "$JAR" --provider service --command speed \
  --from 2026-01-01T00:00:00 --to 2026-01-01T01:00:00
```

Команда `anomalies --detect`:

- ищет новые аномалии и сохраняет их в БД;
- обновляет описания существующих аномалий, если изменились пороги;
- выводит список новых и обновлённых аномалий.

Пример с изменением порога:

```bash
java -Dblockchain.eth.anomaly.suspicious.volume.threshold=150000000000000000000 \
  -jar "$JAR" --provider service --command anomalies --detect --format json
```

## 10. Проверить фоновый индексатор

```bash
java -jar "$JAR" --provider service --command start
java -jar "$JAR" --provider service --command status
java -jar "$JAR" --provider service --command stop
```

В CLI-процесс завершается после выполнения команды, поэтому для длительной
фоновой работы используйте `sync --follow`: процесс остаётся запущенным и
периодически синхронизирует новые блоки.

## 11. Проверить H2-режим (без PostgreSQL)

```bash
H2URL='jdbc:h2:/tmp/ba-e2e-h2;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE'

java -Dblockchain.db.platform=h2 -Dblockchain.db.url="$H2URL" \
  -jar "$JAR" --provider db --command list --entity Anomaly
```

Файл БД: `/tmp/ba-e2e-h2.mv.db`.

## 12. Открыть данные в DBeaver

### PostgreSQL

- Host: `localhost`
- Port: `5432`
- Database: `blockchain`
- Username: `blockchain`
- Password: `blockchain`
- Путь: `blockchain → Schemas → public → Tables`
- Ограничения: открыть таблицу → вкладка **Properties → Constraints**;
  для `transaction`, `logevent`, `tokentransfer`, `token`, `anomaly`,
  `reorganization`, `indexerstatus` видны `FOREIGN KEY` с правилами
  `ON DELETE CASCADE`/`RESTRICT`/`SET NULL` (включая nullable-ссылки
  `anomaly.transactionTxHash` и `indexerstatus.lastProcessedBlock`), для `block`,
  `transaction`, `address`, `token` — именованные `UNIQUE`, для `block`,
  `transaction`, `token`, `tokentransfer`, `anomaly`, `reorganization`,
  `indexerstatus` — `CHECK`.
- ERD-диаграмма: `docs/uml/erd.png`, редактируемый исходник —
  `docs/uml/erd.drawio` (draw.io / diagrams.net; таблицы ограничений —
  `docs/ERD.md`).

### MongoDB

- Host: `localhost`
- Port: `27017`
- Database: `blockchain`
- Collection: `history`
- либо URI `mongodb://localhost:27017`

### H2

- Драйвер: `H2`
- URL: `jdbc:h2:/tmp/ba-e2e-h2;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE`
- Пользователь/пароль: `blockchain/blockchain`

### CSV/XML

Открываются любым редактором или файловым менеджером:

- каталог по умолчанию: `<корень проекта>/data/`;
- файлы: `<сущность в нижнем регистре>.csv` или `.xml`
  (`block.csv`, `anomaly.xml` и т.д.).

## 13. Где смотреть логи и результаты

- DEBUG-логи всегда пишутся в `logs/app.log`.
- `--verbose` включает DEBUG в консоли.
- `--format json` выводит результат в JSON.
- Подробная карта хранения данных: `docs/DATA_LOCATIONS.md`.
- Реляционная схема, ограничения и миграция: `docs/ERD.md` и `docs/uml/erd.png`.
- Сводка по ЛР5–ЛР7: `docs/SUMMARY_LR5-LR7.md`.
- Справка по CLI: `readme.txt` и `--help`.

## 14. Минимальный сценарий показа

1. `./scripts/check.sh` (или `mvn clean test` и `mvn clean package`) либо через
   Docker: `docker compose run --rm test`.
2. `docker start blockchain-postgres blockchain-mongo`.
3. Показать CSV/XML CRUD и файлы в `data/` или `/tmp/ba-demo`.
4. Показать CRUD в PostgreSQL, таблицы в DBeaver и ограничения
   (**Properties → Constraints**, ERD `docs/uml/erd.png`).
5. Показать `--history` и коллекцию `blockchain.history` в MongoDB.
6. Выполнить `service sync --from 19000003 --to 19000003 --format json`
   (повторная синхронизация уже сохранённого блока идемпотентна).
7. Выполнить `service anomalies --detect`.
8. Показать таблицы `block`, `transaction`, `logevent`, `address`, `token`,
   `tokentransfer`, `anomaly` в DBeaver.
