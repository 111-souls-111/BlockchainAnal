# BlockchainAnal

Учебная Java-библиотека для анализа блокчейн-данных: модели предметной области,
журналирование, конфигурация, файловые и реляционные источники данных,
история изменений в MongoDB и набор модульных тестов.

## Возможности

- **Модель предметной области** — блоки, транзакции, адреса, токены,
  переводы токенов, события логов, аномалии, реорганизации, статус индексатора.
  Все сущности имеют геттеры и сеттеры, `BaseEntity` задаёт общие `id` и `createdDate`.
- **Журналирование** — log4j: консольный и файловый аппендеры, файл `logs/app.log`,
  ограничение размера 500 КБ с двумя резервными копиями.
- **Обобщённые операции** — поиск в коллекции с результатом `Optional`
  и преобразование списка в `Map` через Stream API.
- **Конфигурация** — три формата (`properties`, `yml`, `xml`) с одинаковым набором
  параметров, путь к файлу передаётся через JVM-свойство.
- **История изменений** — сохранение состояния объектов в MongoDB
  с конвертацией в JSON и поиском по классу, автору и статусу.
- **Файловые источники** — CRUD-интерфейс `IDataProvider` с реализациями для CSV и XML.
- **Реляционные источники** — CRUD через JDBC для PostgreSQL и H2,
  платформа выбирается в конфигурационном файле.
- **Обработка ошибок** — собственное проверяемое исключение `MyException`,
  валидация пути и содержимого файла.
- **Интеграция с Ethereum** — JSON-RPC клиент к ноде (по умолчанию публичный
  `publicnode`), чтение блоков, транзакций, чеков и логов, маппинг в сущности
  и разбор ERC-20 `Transfer`-событий.
- **Тесты** — 214 модульных тестов JUnit 4, включая работу с реальными
  PostgreSQL и MongoDB (встроенные серверы, Docker не требуется);
  интеграционный тест Ethereum включается флагом `-Dblockchain.eth.it=true`.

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
`embedded-postgres` (встроенный PostgreSQL).

## Структура проекта

    src/main/java/ru/sfedu/blockchain/
    ├── BlockchainClient.java        точка входа API
    ├── Constants.java               имена свойств и значения по умолчанию
    ├── DataOperations.java          generic-методы над коллекциями
    ├── beans/                       сущности предметной области и enum-типы
    ├── config/                      чтение properties/yml/xml
    ├── dataprovider/                CRUD для CSV и XML
    ├── db/                          JDBC-провайдер, конфигурация БД, подключения
    ├── eth/                         JSON-RPC клиент, конфигурация и маппинг Ethereum
    ├── exception/                   MyException
    ├── history/                     репозиторий истории и HistoryRecorder
    ├── service/                     FileService
    └── util/                        JsonConverter

## Сборка и тесты

    mvn clean test
    mvn clean package

Тесты автономны: MongoDB и PostgreSQL запускаются встроенно внутри тестового
процесса, поэтому `mvn test` проходит без Docker и установленных серверов.

## Конфигурация

Параметры хранятся в `src/main/resources/environment.properties`
(дублируются в `environment.yml` и `environment.xml`).
Путь к файлу задаётся JVM-свойством:

    java -Dblockchain.config.path=/path/to/environment.properties ...

Если свойство не задано, используется `environment.properties` из classpath.

| Параметр JVM | Ключ в конфиге | По умолчанию |
|---|---|---|
| `blockchain.config.path` | — | `environment.properties` |
| `blockchain.data.dir` | — | `data` |
| `blockchain.mongo.uri` | `mongo.uri` | `mongodb://localhost:27017` |
| `blockchain.db.platform` | `db.platform` | `postgres` |
| `blockchain.db.url` | `db.url` | `jdbc:postgresql://localhost:5432/blockchain` |
| `blockchain.db.user` | `db.user` | `blockchain` |
| `blockchain.db.password` | `db.password` | `blockchain` |
| `blockchain.eth.rpc.url` | `eth.rpc.url` | `https://ethereum-rpc.publicnode.com` |
| `blockchain.eth.chain.id` | `eth.chain.id` | `1` |
| `blockchain.eth.start.block` | `eth.start.block` | `19000000` |
| `blockchain.eth.batch.size` | `eth.batch.size` | `10` |
| `blockchain.eth.timeout.seconds` | `eth.timeout.seconds` | `20` |

Платформа БД переключается в конфиге:

    db.platform=postgres
    db.url=jdbc:postgresql://localhost:5432/blockchain

или

    db.platform=h2
    db.url=jdbc:h2:mem:blockchain;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1

## Запуск PostgreSQL и MongoDB

Обе базы поднимаются через Docker Compose:

    docker compose up -d
    docker compose logs -f postgres
    docker compose down

PostgreSQL доступен на `localhost:5432` (БД, пользователь и пароль — `blockchain`),
MongoDB — на `localhost:27017`.

## Примеры использования

Проверка блока через API:

    BlockchainClient client = new BlockchainClient();
    String block = client.validateAndFindBlock("0xabc123");

Файловый провайдер:

    IDataProvider<Block> csv = DataProviderFactory.create(ProviderType.CSV, Block.class);
    csv.initDataSource();
    csv.saveRecord(new Block(1L, "0xhash"));

Провайдер БД:

    DatabaseConfig config = DatabaseConfig.load();
    IDataProvider<Block> db = DatabaseProviderFactory.create(config, Block.class);
    db.initDataSource();
    Optional<Block> stored = db.getRecordById(1L);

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
