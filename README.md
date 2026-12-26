# BlockchainAnal

Учебная Java-библиотека и CLI-приложение для анализа блокчейн-данных Ethereum:
модель предметной области, журналирование, конфигурация в трёх форматах,
файловые и реляционные источники данных, история изменений в MongoDB,
Ethereum JSON-RPC, индексатор блоков с обработкой реорганизаций, сервисный слой
аналитики, детектор аномалий и исполняемый JAR с командной строкой.

Краткая инструкция для преподавателя по запуску и проверке —
[TEACHER_GUIDE.md](TEACHER_GUIDE.md).

## Возможности

- **Модель предметной области** — `Block`, `Transaction`, `Address`, `Token`,
  `TokenTransfer`, `LogEvent`, `Anomaly`, `Reorganization`, `IndexerStatus`
  наследуют `BaseEntity` (`id`, `createdDate`); `HistoryContent` хранится отдельно.
  У сущностей есть геттеры и сеттеры, сеттеры валидируют значения.
- **Журналирование** — log4j: консольный и файловый аппендеры (`logs/app.log`,
  ротация 500 КБ, две резервные копии); консоль по умолчанию выводит INFO и выше,
  DEBUG всегда пишется в файл и включается в консоли флагом `--verbose`;
  `System.out` в основном коде не используется.
- **Обобщённые операции** — поиск в коллекции с результатом `Optional`
  и преобразование списка в `Map` через Stream API (`DataOperations`).
- **Конфигурация** — `properties`, `yml` и `xml` с одинаковым набором параметров;
  путь задаётся JVM-свойством `-Dblockchain.config.path=...` (по умолчанию
  `environment.properties` из classpath). Внешние параметры переопределяются
  JVM-свойствами `blockchain.*`, значения по умолчанию заданы в `Constants`.
- **Обработка ошибок** — публичные методы API возвращают `OperationResult`
  (`SUCCESS` / `NOT_FOUND` / `ERROR`) или `Optional`, не возвращают `null`
  и не завершают приложение при ошибке; исключения `MyException`,
  `ConfigException`, `DataProviderException`, `HistoryException`, `RpcException`
  используются внутри и преобразуются в результат.
- **История изменений** — сохранение снимков объектов в MongoDB (`HistoryRecorder`,
  `MongoHistoryRepository`), поиск по классу, автору, статусу и идентификатору.
  При недоступной MongoDB CRUD-операция продолжает работу, ошибка логируется.
- **Файловые источники** — `IDataProvider` с CRUD-реализациями CSV и XML
  (`DataProviderFactory`), поддержка enum-полей и null-значений, опциональная
  автоматическая запись истории.
- **Реляционные источники** — универсальный `JdbcDataProvider` для PostgreSQL и H2,
  выбор платформы настройкой `db.platform`, слой запросов `IQueryProvider`
  (`findBy`, `findOneBy`, `findBetween`, `existsBy`, `count`, `max`) и индексы
  по ключевым колонкам. Длинные данные логов (`logevent.data`) хранятся в `TEXT`,
  старая схема `VARCHAR(2048)` автоматически мигрирует при инициализации.
  Для PostgreSQL `RelationalSchemaManager` идемпотентно добавляет реляционную
  целостность: 14 именованных FK с `ON DELETE CASCADE`/`RESTRICT`/`SET NULL`
  (включая `anomaly.transactionTxHash → transaction.txHash`,
  `reorganization.blockNumber → block.blockNumber` и
  `indexerstatus.lastProcessedBlock → block.blockNumber`), 5 именованных
  `UNIQUE CONSTRAINT`, 12 `CHECK`, `NOT NULL` и индексы, а также бэкфилит
  существующие данные (`address`, `token`, `tokentransfer.tokenId`,
  `anomaly.transactionTxHash`, `indexerstatus -1 → NULL`) перед добавлением
  ограничений; при дублях/сиротах изменения откатываются с явной ошибкой.
  Схема и ERD — в [docs/ERD.md](docs/ERD.md) и
  [docs/uml/erd.png](docs/uml/erd.png). Фабрика — `DatabaseProviderFactory`.
- **Ethereum JSON-RPC** — клиент `EthereumRpcClient` на `java.net.http.HttpClient`
  и Jackson (без web3j): `eth_chainId`, `eth_blockNumber`, `eth_getBlockByNumber`,
  `eth_getBlockByHash`, `eth_getTransactionReceipt`, `eth_getLogs`; маппинг блоков,
  транзакций, логов и ERC-20 `Transfer`-событий (`EthereumMapper`).
- **Индексатор** — `IndexerService`: синхронизация диапазона и от последнего блока
  пакетами `batchSize`, проверка `eth_chainId`, повторные попытки с backoff,
  чтение чеков/логов, идемпотентная запись, обнаружение реорганизаций с откатом
  осиротевших блоков и записью `Reorganization`, защита от ложного реорга при
  временно недоступном каноническом блоке, состояние `LAG` при отставании от
  вершины цепи, сохранение `Address`/`Token` и связывание `TokenTransfer.tokenId`,
  поддержка ERC-20 и ERC-721 `Transfer`, очистка устаревших токенов/аномалий при
  реорге, сохранение состояния в `IndexerStateStore`, фоновый режим `start`/`stop`.
- **Сервисный слой** — `IBlockchainService` / `BlockchainService`: синхронизация,
  управление индексатором, статус и скорость, блоки, транзакции, сводка и топ
  адресов (с учётом токен-переводов), токены, переводы, логи, аномалии, запуск
  детектора `detectAnomalies()`, реорганизации.
- **Детектор аномалий** — `AnomalyDetector`: подозрительный объём перевода
  (`SUSPICIOUS_VOLUME`), высокая частота транзакций адреса за окно
  (`HIGH_FREQUENCY`), взаимодействие с адресом-миксером (`MIXER_INTERACTION`);
  `detectAndSave()` сохраняет новые аномалии и обновляет описания существующих
  при изменении порогов; запускается через `service anomalies --detect` и
  автоматически после успешной синхронизации через сервис.
- **CLI** — исполняемый JAR (`ru.sfedu.blockchain.App`) с провайдерами
  `csv`, `xml`, `db`, `eth`, `service`, `history`, командами CRUD и аналитики,
  флагом `--history` для записи изменений в MongoDB, режимом
  `--follow`, кодами возврата 0/1/2, табличным выводом по умолчанию и выбором
  формата `--format table|json`, флагом `--verbose` для DEBUG в консоли.
  Подробности — в [readme.txt](readme.txt); где физически лежат данные CRUD —
  в [docs/DATA_LOCATIONS.md](docs/DATA_LOCATIONS.md).
- **Тесты** — 546 модульных тестов JUnit 4 (1 пропускается по флагу интеграционного
  теста Ethereum): H2, встроенные PostgreSQL (zonky) и MongoDB
  (`mongo-java-server`), заглушки RPC; Docker для тестов не требуется.
  В PostgreSQL-тестах дополнительно проверяются FK/UNIQUE/CHECK, каскады,
  `RESTRICT`, миграция legacy-данных, откат при ошибке и сквозная синхронизация
  индексатора под ограничениями (`RelationalSchemaPostgresTest`,
  `IndexerServicePostgresTest`).

## Технологии

| Компонент | Версия |
|---|---|
| Java | 11 |
| Maven | 3.x |
| log4j | 1.2.17 |
| JUnit | 4.13.2 |
| Jackson (JSON/YAML/XML) | 2.17.2 |
| MongoDB driver | 4.11.1 |
| PostgreSQL JDBC | 42.7.4 |
| H2 | 2.2.224 |
| opencsv | 5.9 |

Тестовые зависимости: `mongo-java-server` (встроенная MongoDB),
`embedded-postgres` (встроенный PostgreSQL). Для сборки исполняемого JAR
используется `maven-shade-plugin` с `Main-Class: ru.sfedu.blockchain.App`.

## Структура проекта

    src/main/java/ru/sfedu/blockchain/
    ├── App.java                     CLI-точка входа (исполняемый JAR)
    ├── BlockchainClient.java        API загрузки файлов и поиска блока по хэшу
    ├── Constants.java               имена свойств и значения по умолчанию
    ├── DataOperations.java          generic-методы над коллекциями
    ├── OperationResult.java         результат операции API
    ├── anomaly/                     AnomalyDetector
    ├── beans/                       сущности предметной области и enum-типы
    ├── cli/                         разбор аргументов, провайдеров и полей сущностей
    ├── config/                      чтение properties/yml/xml
    ├── dataprovider/                CRUD для CSV и XML, HistoryAwareDataProvider
    ├── db/                          JDBC-провайдер, запросы, конфигурация, RelationalSchemaManager
    ├── eth/                         JSON-RPC клиент, конфигурация и маппинг Ethereum
    ├── exception/                   MyException
    ├── history/                     репозиторий истории и HistoryRecorder
    ├── indexer/                     IndexerService, IndexerStateStore, IndexingResult
    ├── service/                     BlockchainService, FileService и DTO сервиса
    └── util/                        JsonConverter

## Сборка, тесты и документация

    mvn clean test
    mvn clean package
    mvn javadoc:javadoc

Самая быстрая проверка всего проекта одной командой (Docker, PostgreSQL и MongoDB
не нужны — тесты поднимают встроенные БД, а smoke-тест использует CSV/XML):

    ./scripts/check.sh

Скрипт выполняет `mvn clean package` (сборка JAR и все тесты), проверяет
`--version` и CRUD в CSV/XML во временном каталоге. Для ручной демонстрации
без Docker можно использовать CSV/XML-провайдеры или H2.

Тесты можно запустить и только через Docker (нужен лишь Docker с Compose):

    docker compose run --rm test

После `mvn clean package` в `target/` создаётся исполняемый JAR
`blockchainAnal-1.0-SNAPSHOT.jar` (и исходный `original-*.jar`).
JavaDoc генерируется в `target/reports/apidocs/index.html`.
Краткая сводка-шпаргалка по ЛР5–ЛР7 — в [docs/SUMMARY_LR5-LR7.md](docs/SUMMARY_LR5-LR7.md),
ERD и описание реляционных ограничений/миграции — в [docs/ERD.md](docs/ERD.md),
карта физического хранения данных и подключения в DBeaver — в
[docs/DATA_LOCATIONS.md](docs/DATA_LOCATIONS.md), полная пошаговая инструкция
запуска — в [docs/LAUNCH.md](docs/LAUNCH.md).

Тесты автономны: MongoDB и PostgreSQL запускаются встроенно внутри тестового
процесса. Сетевой интеграционный тест Ethereum (`EthereumRpcIntegrationTest`)
по умолчанию пропускается и включается флагом:

    mvn test -Dblockchain.eth.it=true

## Конфигурация

Параметры хранятся в `src/main/resources/environment.properties` и дублируются
в `environment.yml` и `environment.xml`. Путь к файлу задаётся JVM-свойством:

    java -Dblockchain.config.path=/path/to/environment.properties ...

Если свойство не задано, используется `environment.properties` из classpath.
Любой параметр можно переопределить JVM-свойством с префиксом `blockchain.`.

| Параметр JVM | Ключ в конфиге (`settings.*`) | По умолчанию |
|---|---|---|
| `blockchain.config.path` | — | `environment.properties` |
| `blockchain.data.dir` | — | `data` |
| `blockchain.mongo.uri` | `mongo.uri` | `mongodb://localhost:27017` |
| `blockchain.mongo.database` | `mongo.database` | `blockchain` |
| `blockchain.mongo.collection` | `mongo.collection` | `history` |
| `blockchain.actor` | `actor` | `system` |
| `blockchain.db.platform` | `db.platform` | `postgres` |
| `blockchain.db.url` | `db.url` | URL платформы (`jdbc:postgresql://localhost:5432/blockchain` / H2) |
| `blockchain.db.user` | `db.user` | `blockchain` |
| `blockchain.db.password` | `db.password` | `blockchain` |
| `blockchain.eth.rpc.url` | `eth.rpc.url` | `https://ethereum.rpc.thirdweb.com` |
| `blockchain.eth.chain.id` | `eth.chain.id` | `1` |
| `blockchain.eth.start.block` | `eth.start.block` | `19000000` |
| `blockchain.eth.batch.size` | `eth.batch.size` | `10` |
| `blockchain.eth.timeout.seconds` | `eth.timeout.seconds` | `20` |
| `blockchain.eth.receipts.enabled` | `eth.receipts.enabled` | `true` |
| `blockchain.eth.retry.max.attempts` | `eth.retry.max.attempts` | `3` |
| `blockchain.eth.retry.delay.millis` | `eth.retry.delay.millis` | `500` |
| `blockchain.eth.poll.interval.millis` | `eth.poll.interval.millis` | `5000` |
| `blockchain.eth.anomaly.suspicious.volume.threshold` | `eth.anomaly.suspicious.volume.threshold` | `100000000000000000000` |
| `blockchain.eth.anomaly.high.frequency.threshold` | `eth.anomaly.high.frequency.threshold` | `10` |
| `blockchain.eth.anomaly.high.frequency.window.seconds` | `eth.anomaly.high.frequency.window.seconds` | `3600` |
| `blockchain.eth.anomaly.mixer.addresses` | `eth.anomaly.mixer.addresses` | пусто (список через запятую) |

Платформа БД переключается в конфиге:

    db.platform=postgres
    db.url=jdbc:postgresql://localhost:5432/blockchain

или

    db.platform=h2
    db.url=jdbc:h2:mem:blockchain;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1

## Запуск через Docker

Если установлен Docker с плагином Compose, Java, Maven и локальные PostgreSQL/MongoDB
не нужны. Из корня проекта:

    docker compose run --rm app

При первом запуске Compose соберёт образ приложения (`Dockerfile`), поднимет
PostgreSQL и MongoDB, дождётся их готовности и откроет интерактивное меню `anal`.
Повторный запуск идёт из готового образа; обновить образы после изменения кода:

    docker compose build app test
    docker compose run --rm app

Запустить все тесты через Docker (Maven-контейнер, встроенные PostgreSQL и
MongoDB, контейнеры баз запускать не нужно):

    docker compose run --rm test

Ожидаемый результат: `Tests run: 546, Failures: 0, Errors: 0, Skipped: 1`,
`BUILD SUCCESS`.

Разовая команда без меню — аргументы передаются `anal` и JAR:

    docker compose run --rm app --version
    docker compose run --rm app --provider service --command anomalies --format json
    docker compose run --rm app --provider db --command list --entity Block --format json

Данные сохраняются в именованных volume: `postgres-data`, `mongo-data` для БД и
`app-data`, `app-logs` для CSV/XML-файлов (`/app/data`) и логов (`/app/logs`).
Остановка с сохранением данных — `docker compose down`; удалить и данные —
`docker compose down -v`.

Только PostgreSQL и MongoDB (без приложения) поднимаются командой
`docker compose up -d`: сервис `app` вынесен в profile `app` и запускается через
`docker compose run`. PostgreSQL доступен на `localhost:5432` (БД, пользователь и
пароль — `blockchain`), MongoDB — на `localhost:27017`. Внутри compose-сети
приложение подключается к `jdbc:postgresql://postgres:5432/blockchain` и
`mongodb://mongo:27017` через `ANAL_JAVA_OPTS`.

Docker-образ многоэтапный: сборка выполняется в `maven:3.9-eclipse-temurin-17`,
запуск — в `eclipse-temurin:17-jre-alpine` с JRE и Bash от пользователя `appuser`.
Первый запуск требует интернет для скачивания образов и зависимостей Maven;
тесты при сборке образа приложения пропускаются и запускаются отдельным
сервисом `test` (profile `test`).

## Реляционная схема PostgreSQL и ERD

![ERD](docs/uml/erd.png)

- 9 таблиц: `block`, `transaction`, `address`, `token`, `tokentransfer`,
  `logevent`, `anomaly`, `reorganization`, `indexerstatus`;
- 14 именованных FK: `transaction → block/address`, `logevent → transaction/address`,
  `token → address`, `tokentransfer → transaction/token/address`,
  `anomaly.transactionTxHash → transaction.txHash` (nullable, `CASCADE`),
  `reorganization.blockNumber → block.blockNumber` (`CASCADE`),
  `indexerstatus.lastProcessedBlock → block.blockNumber` (nullable, `SET NULL`);
  удаление блока каскадно удаляет зависимые строки, используемые
  `address`/`token` защищены `ON DELETE RESTRICT`;
- 5 именованных `UNIQUE`: `uq_block_block_number`, `uq_block_block_hash`,
  `uq_transaction_tx_hash`, `uq_address_address`, `uq_token_contract_address`;
- 12 `CHECK`: неотрицательные номера блоков/значения/суммы/decimals,
  допустимые enum-значения `anomaly`/`indexerstatus`,
  `lastProcessedBlock IS NULL OR lastProcessedBlock >= 0`, а также
  `ck_anomaly_transaction_reference` (у `TRANSACTION`-аномалии
  `transactionTxHash = entityId`, у остальных типов — `NULL`);
- миграция `RelationalSchemaManager` выполняется в транзакции идемпотентно:
  добавляет отсутствующую колонку `anomaly.transactionTxHash`, бэкфилит
  `address`/`token`/`tokentransfer.tokenId`/`anomaly.transactionTxHash`,
  снимает `NOT NULL` с `indexerstatus.lastProcessedBlock` и превращает `-1`
  в `NULL`, затем добавляет ограничения; дубли и сиротские ссылки приводят
  к `DataProviderException` с откатом;
- полная миграция существующей БД выполняется при инициализации всех таблиц
  (`--provider service ...`, в частности `service status`) или по мере
  инициализации таблиц через `db`-провайдер. Перед миграцией рабочей БД:
  `docker exec blockchain-postgres pg_dump -U blockchain -d blockchain -Fc > /tmp/backups/blockchain-before-fk.dump`.

Подробное описание ограничений, ERD в Mermaid и SQL для проверки —
в [docs/ERD.md](docs/ERD.md); редактируемый исходник диаграммы —
[`docs/uml/erd.drawio`](docs/uml/erd.drawio) (draw.io / diagrams.net),
PNG-диаграмма — `docs/uml/erd.png`.
H2 используется как упрощённый SQL-режим для демонстрации без Docker:
`RelationalSchemaManager` применяет FK/UNIQUE/CHECK только к PostgreSQL.

## CLI

Краткая справка и примеры команд находятся в [readme.txt](readme.txt).
Для частого запуска есть обёртка `scripts/anal` (симлинк `~/.local/bin/anal`):
`anal` без аргументов открывает интерактивное меню с циклом выбора команд
(статус индексатора, `service`, список таблиц PostgreSQL, CRUD `db`/`csv`/`xml`,
история MongoDB, Ethereum JSON-RPC, ручной ввод аргументов и переключение
формата `table`/`json`); `anal -p service -c status -f json` выполняет
команду один раз, как раньше. Основные вызовы:

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar --help

    java -Dblockchain.data.dir=data -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider csv --command create --entity Block \
        --args "blockNumber=1,blockHash=0x01,parentHash=0x00,timestamp=2026-01-01T10:00:00,txCount=2"

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider service --command sync --from 19000000 --to 19000005

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider service --command status

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider eth --command block --number 19000000

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider service --command status --format json --verbose

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider service --command anomalies --detect

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider csv --command create --entity Block \
        --args "blockNumber=1,blockHash=0x01" --history

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider history --command list --entity Block --actor system \
        --status SUCCESS

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider history --command read --id <UUID> --format json

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider history --command count

По умолчанию результаты выводятся таблицей; `--format json` переключает
вывод на JSON, а `--verbose` (или `-v`) добавляет DEBUG-сообщения в консоль
(в `logs/app.log` DEBUG пишется всегда).

Коды возврата: `0` — успех, `1` — ошибка операции или запись не найдена,
`2` — неверные аргументы командной строки.

## Примеры использования API

Поиск блока по хэшу через Ethereum RPC:

    BlockchainClient client = new BlockchainClient();
    OperationResult<Block> result = client.findBlockByHash("0x...");
    if (result.isSuccess()) {
        Block block = result.getData().get();
    }

Файловый провайдер:

    IDataProvider<Block> csv = DataProviderFactory.create(ProviderType.CSV, Block.class);
    csv.initDataSource();
    Block saved = csv.saveRecord(new Block(1L, "0xhash"));
    Optional<Block> stored = csv.getRecordById(saved.getId());
    csv.close();

Провайдер БД со слоем запросов:

    DatabaseConfig config = DatabaseConfig.load();
    IQueryProvider<Block> blocks = DatabaseProviderFactory.createQuery(config, Block.class);
    blocks.initDataSource();
    List<Block> recent = blocks.findBy("blockNumber", 1L);
    boolean exists = blocks.existsBy("blockHash", "0xhash");
    blocks.close();

Запись истории изменения объекта:

    IHistoryRepository repository = new MongoHistoryRepository(
            Constants.DEFAULT_MONGO_URI, Constants.DEFAULT_MONGO_DATABASE,
            Constants.HISTORY_COLLECTION);
    repository.init();
    new HistoryRecorder(repository, "system")
            .record("saveBlock", Status.SUCCESS, new Block(1L, "0xhash"));
    repository.close();

Чтение блока из Ethereum:

    EthereumConfig eth = EthereumConfig.load();
    IEthereumRpcClient rpc = new EthereumRpcClient(eth);
    long latest = rpc.getBlockNumber();
    Block block = new EthereumMapper()
            .mapBlock(rpc.getBlockByNumber(latest, true).orElseThrow());

Индексация и аналитика через сервисный слой:

    EthereumConfig ethConfig = EthereumConfig.load();
    try (IBlockchainService service = BlockchainService.create(ethConfig, DatabaseConfig.load())) {
        OperationResult<IndexingResult> syncResult = service.sync(new BlockRange(19000000L, 19000010L));
        OperationResult<Block> block = service.getBlock(19000000L);
        OperationResult<AddressSummary> summary = service.getAddressSummary("0x...");
        OperationResult<List<Anomaly>> anomalies = service.getAnomalies();
        OperationResult<List<Anomaly>> detected = service.detectAnomalies();
        OperationResult<IndexerSpeed> speed = service.getIndexerSpeed(
                new TimeRange(LocalDateTime.now().minusHours(1), LocalDateTime.now()));
    }

Детектор аномалий:

    try (AnomalyDetector detector = AnomalyDetector.create(EthereumConfig.load(),
            DatabaseConfig.load())) {
        OperationResult<List<Anomaly>> detected = detector.detectAndSave();
    }
