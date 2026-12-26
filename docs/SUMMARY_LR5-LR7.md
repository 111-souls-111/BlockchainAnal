# Шпаргалка по ЛР5–ЛР7 BlockchainAnal

## 0. Общее перед защитой

- Основная ветка — `develop`; все исправления ЛР5–ЛР7 уже влиты через `--no-ff`.
- Полный прогон: `mvn clean test` — **546 тестов, 0 падений, 1 пропуск**
  (`EthereumRpcIntegrationTest` включается флагом `-Dblockchain.eth.it=true`);
  быстрая проверка одной командой — `./scripts/check.sh`.
- Запуск всего стека (приложение + PostgreSQL + MongoDB) в Docker:
  `docker compose run --rm app` (открывает интерактивное меню `anal`).
- Тесты только через Docker: `docker compose run --rm test` (546 тестов,
  0 падений, 1 пропуск; встроенные PostgreSQL и MongoDB).
- JavaDoc: `mvn javadoc:javadoc` → `target/reports/apidocs/index.html`.
- Исполняемый JAR: `mvn clean package` → `target/blockchainAnal-1.0-SNAPSHOT.jar`.
- Общие правила проекта: только log4j (без `System.out.println` в основном коде),
  внешние параметры через `-D...` и значения по умолчанию в `Constants`,
  публичные методы не возвращают «голый» `null`, ошибки оборачиваются
  в `OperationResult`/`Optional`/доменные исключения.
- CLI: `--provider csv|xml|db|eth|service|history`, `--command`, `--format table|json`,
  `--verbose`, `--history`; коды возврата `0` — успех, `1` — ошибка операции,
  `2` — неверные аргументы.
- Где физически лежат данные для показа на защите (CSV/XML-файлы, таблицы
  PostgreSQL/H2 в DBeaver, коллекция MongoDB): [DATA_LOCATIONS.md](DATA_LOCATIONS.md).

---

## 1. ЛР5 — API для файловых источников данных (CSV и XML)

### Цель по методичке
CRUD-API для `*csv` и `*xml` источников: интерфейс с `saveRecord`, `deleteRecord`,
`getRecordById(long)`, `initDataSource`, реализации для CSV/XML, unit-тесты.

### Где смотреть код
| Файл | Назначение |
|---|---|
| `src/main/java/ru/sfedu/blockchain/dataprovider/IDataProvider.java` | контракт CRUD + `findAll`, `close` |
| `dataprovider/AbstractFileDataProvider.java` | общий CRUD файлов, генерация id, `initDataSource` |
| `dataprovider/CsvDataProvider.java` | CSV через opencsv, чтение/запись по заголовку |
| `dataprovider/XmlDataProvider.java` | XML через Jackson `XmlMapper` |
| `dataprovider/DataProviderFactory.java` | выбор CSV/XML, путь из `-Dblockchain.data.dir`, обёртка историей |
| `dataprovider/HistoryAwareDataProvider.java` | опциональная запись истории в MongoDB |
| `dataprovider/ProviderType.java`, `DataProviderException.java` | тип провайдера и исключение |

### Как устроено
1. `IDataProvider<T extends BaseEntity>`: `initDataSource()`, `saveRecord(T)`,
   `deleteRecord(T)`, `getRecordById(long)`, `findAll()`, `close()`.
2. `AbstractFileDataProvider`:
   - хранит `entityClass` и `file`; файл создаётся в `initDataSource()`
     вместе с родительскими каталогами;
   - `saveRecord`: если `id == null`, выдаёт `max(id) + 1`; если запись с таким
     `id` уже есть — заменяет её, иначе добавляет в конец;
   - `deleteRecord`: `false`, если у записи нет `id` или она не найдена;
   - `getRecordById` возвращает `Optional`; `findAll` — список;
   - `close()` для файлов — no-op (потоки закрываются в try-with-resources).
3. `CsvDataProvider`:
   - свойства бина читаются через `Introspector`/`PropertyDescriptor`
     и складываются в `TreeMap` (колонки идут по алфавиту);
   - запись — `CSVWriter`, чтение — `CSVReaderHeaderAware` (сопоставление по имени
     заголовка), поэтому порядок колонок не ломает чтение;
   - `formatValue`/`convertValue`: `String`, `Long`, `Integer`, `Boolean`,
     `BigDecimal`, `LocalDateTime` (ISO), **enum через `Enum.valueOf`**;
     пустая ячейка → `Optional.empty()` (поле остаётся `null`);
   - ошибка преобразования (например, `NOT_A_TYPE` для enum или `not-a-number`
     для `BigDecimal`) оборачивается в `DataProviderException`.
4. `XmlDataProvider`:
   - Jackson `XmlMapper` + `JavaTimeModule`, даты в ISO-строках;
   - список сериализуется как `<ArrayList><item>...</item></ArrayList>`;
   - включён `FromXmlParser.Feature.EMPTY_ELEMENT_AS_NULL`, поэтому `null`-поля
     после round-trip остаются `null`, а не превращаются в пустую строку;
   - ошибки чтения/записи → `DataProviderException`.
5. `DataProviderFactory`:
   - имя файла: `<простое имя сущности в нижнем регистре>.<csv|xml>`;
   - каталог: `-Dblockchain.data.dir` (по умолчанию `data`), абсолютных путей
     в коде нет;
   - null-аргументы отклоняются с `IllegalArgumentException`;
   - если передан `HistoryRecorder`, провайдер оборачивается в
     `HistoryAwareDataProvider`; сбой истории не ломает CRUD.

### Что показывать преподавателю
- Тесты: `CsvDataProviderTest` (23), `XmlDataProviderTest` (19),
  `DataProviderFactoryTest` (8), `HistoryAwareDataProviderTest` (8).
- Демо CSV (включая enum `Anomaly` и каталог через `-D`):
  ```bash
  mvn -q -DskipTests package
  java -Dblockchain.data.dir=/tmp/ba-demo \
    -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider csv --command create \
    --entity Anomaly --args "entityType=ADDRESS,entityId=0xabc,anomalyType=HIGH_FREQUENCY,description=test"
  java -Dblockchain.data.dir=/tmp/ba-demo \
    -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider csv --command list --entity Anomaly --format json
  java -Dblockchain.data.dir=/tmp/ba-demo \
    -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider csv --command read --entity Anomaly --id 1
  ```
- Демо XML: те же команды с `--provider xml`; посмотреть содержимое
  `/tmp/ba-demo/anomaly.csv` и `/tmp/ba-demo/anomaly.xml`.
- Точечный прогон:
  ```bash
  mvn -q -Dtest=CsvDataProviderTest,XmlDataProviderTest,DataProviderFactoryTest,HistoryAwareDataProviderTest test
  ```

### Вероятные вопросы
- **Почему `id = max + 1`?** Простейшая генерация в файле без внешней БД;
  при явном `id` запись обновляется по совпадению, иначе добавляется; тесты
  проверяют последовательные id, обновление и удаление.
- **Почему enum раньше не работал?** В `convertValue` не было ветки для enum;
  добавлена `type.isEnum()` + `Enum.valueOf`, негативный тест проверяет
  `DataProviderException` на неверном значении.
- **Почему XML на Jackson, а не JAXB/simple-xml?** Jackson уже используется
  для JSON/YAML в проекте; `jackson-dataformat-xml` даёт `XmlMapper`, поддержку
  `JavaTimeModule`, enum и коллекций без генерации классов.
- **Как обрабатываются null в CSV/XML?** Пустая ячейка CSV и пустой тег XML
  дают `null` (для XML включён `EMPTY_ELEMENT_AS_NULL`); это покрыто тестами.
- **Как добавить новую сущность?** Наследовать `BaseEntity`, сделать публичный
  конструктор без аргументов и getter/setter — провайдеры и JDBC используют
  свойства бина через рефлексию.
- **Где пароль/путь?** Все внешние параметры — JVM-свойства/конфиг, значения
  по умолчанию в `Constants`; путь к данным — `-Dblockchain.data.dir`.

---

## 2. ЛР6 — Обработка ошибок

### Цель по методичке
Освоить `try-catch-finally`, научиться писать позитивные и негативные тесты
с принудительным возникновением исключений, проверять получение файла по имени,
контроль контекста файла и количества записей.

### Где смотреть код
| Файл | Назначение |
|---|---|
| `service/FileService.java` | `resolvePath`, `uploadFile`, `countRecords`, `closeQuietly` |
| `exception/MyException.java` | проверяемое исключение прикладных операций с файлами |
| `OperationResult.java` | `SUCCESS` / `NOT_FOUND` / `ERROR` + `Optional<T> data` |
| `DataOperations.java` | Stream/лямбды/`Optional`: `findInList`, `convertListToMap` |
| `BlockchainClient.java` | фасад: `uploadFile`, `countRecords`, `findBlockByHash` → `OperationResult` |
| `App.java` | глобальные `try/catch`, коды возврата, `finally` с закрытием ресурсов |

### Как устроено
1. `FileService.resolvePath(fileName)`:
   - пустой/`null` → `MyException("File name cannot be null or empty")`;
   - `InvalidPathException` (например, `\0` в имени) → `MyException`;
   - проверки `Files.exists`, `isRegularFile`, `isReadable` — каждая со своим
     сообщением и `MyException`.
2. `FileService.uploadFile(fileName)` — классический `try / catch / finally`:
   - `try`: `Files.newBufferedReader(UTF-8)` и чтение строк в `List<String>`;
   - `catch (IOException)`: логирование и `throw new MyException(..., ex)`;
   - `finally`: `closeQuietly(reader, fileName)` — ошибка закрытия логируется,
     но не маскирует основную.
3. `FileService.countRecords(fileName)` вызывает `uploadFile` и считает
   непустые/непробельные строки (`line.isBlank()` отбрасывается).
4. `BlockchainClient` ловит `MyException | RuntimeException` в `uploadFile` и
   `countRecords` и возвращает `OperationResult.error(...)`, поэтому внешний API
   не падает и не возвращает `null`.
5. `DataOperations`:
   - `findInList` → `Optional.empty()` для `null`/пустого списка,
     `IllegalArgumentException` при `null`-предикате;
   - `convertListToMap` → пустая карта для `null`/пустого списка,
     `IllegalArgumentException` при `null`-мапперах.
6. `OperationResult`: фабрики `success`, `notFound`, `error`; `null`-сообщение
   превращается в `""`, данные всегда `Optional`; `isSuccess()` проверяет статус.
7. `App.run`: `CliUsageException` → код `2`, остальные исключения → код `1`,
   в `finally` закрываются сервис и область видимости логгера.

### Что показывать преподавателю
- `FileServiceTest` (19 тестов): позитивные сценарии + негативные —
  отсутствующий файл, `null`, пустая строка, каталог вместо файла,
  недопустимый путь, нечитаемый файл (POSIX `000`, с `Assume` для запуска от root),
  файл только из пустых строк.
- `DataOperationsTest` (11), `OperationResultTest` (7),
  `BlockchainClientFileTest` (7), `BlockChainClientTest` (10).
- Прогон:
  ```bash
  mvn -q -Dtest=FileServiceTest,DataOperationsTest,OperationResultTest,BlockchainClientFileTest,BlockChainClientTest test
  ```
- Показать в коде `FileService.uploadFile` блок `try/catch/finally` и
  `resolvePath`; можно открыть `FileServiceTest` с `@Test(expected = MyException.class)`.

### Вероятные вопросы
- **Где именно `try-catch-finally`?** В `FileService.uploadFile`: `try` читает
  файл, `catch` переводит `IOException` в `MyException`, `finally` закрывает
  поток через `closeQuietly`.
- **Почему `MyException` проверяемое, а `DataProviderException` — нет?**
  Для файловых операций из методички требуется own checked exception;
  ошибки провайдеров данных — runtime-исключения, чтобы не загромождать
  сигнатуры CRUD-интерфейса.
- **Что будет при ошибке файла в фасаде?** `BlockchainClient` вернёт
  `OperationResult` со статусом `ERROR` и сообщением; в консоль/лог уйдёт
  запись log4j, приложение продолжит работу.
- **Как тестируется нечитаемый файл?** Меняются POSIX-права на `---------`,
  проверяется `Files.isReadable`; если тест запущен от root, он корректно
  пропускается через `Assume`, чтобы не быть ложнопадающим.
- **Зачем `DataOperations`, если это ЛР2?** Это часть общего API для коллекций
  (`Stream` + `Optional`), используется в тестах и демонстрирует отказ от `null`;
  в ЛР6 также проверяются его негативные сценарии.

---

## 3. ЛР7 — API для работы с базами данных (JDBC, PostgreSQL/H2)

### Цель по методичке
CRUD-API для БД, переключение платформы СУБД через конфигурационный файл,
unit-тесты.

### Где смотреть код
| Файл | Назначение |
|---|---|
| `db/JdbcDataProvider.java` | универсальный JDBC-провайдер: DDL, CRUD, запросы, миграции |
| `db/RelationalSchemaManager.java` | идемпотентная миграция PostgreSQL: бэкфил, FK, UNIQUE, CHECK, индексы |
| `db/IQueryProvider.java` | расширенный интерфейс запросов |
| `db/DatabaseConfig.java` | загрузка и валидация настроек БД |
| `db/DbPlatform.java` | платформы `POSTGRES` и `H2`, драйверы, URL-префиксы |
| `db/DbConnectionFactory.java` | загрузка драйвера и `DriverManager.getConnection` |
| `db/DatabaseProviderFactory.java` | фабрика `create` / `createQuery` (+ история) |
| `Constants.java` | имена свойств `blockchain.db.*` и значения по умолчанию |

### Как устроено
1. **Универсальность через рефлексию**: `JdbcDataProvider<T>` читает свойства
   бина (`PropertyDescriptor`), имя таблицы — простое имя сущности в нижнем
   регистре, колонки — по алфавиту; идентификаторы экранируются `"..."`.
2. **Типы**:
   - `Long/long` → `BIGINT`, `Integer/int` → `INTEGER`, `Boolean/boolean` → `BOOLEAN`;
   - `BigDecimal` → `NUMERIC`, `LocalDateTime` → `TIMESTAMP`;
   - `enum` → `VARCHAR(64)` (хранится `name()`, читается `Enum.valueOf`);
   - `String` → `VARCHAR(2048)`, а **`logevent.data` → `TEXT`**.
3. **ID и CRUD**:
   - `id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY`;
   - `saveRecord`: `id == null` → INSERT с `getGeneratedKeys()`;
     явный `id` → UPDATE, если 0 строк — INSERT с явным id;
   - `deleteRecord`: `false` без id или если запись не найдена;
   - `getRecordById` → `Optional`, `findAll` → список;
   - `close()` закрывает соединение только если провайдер является его владельцем
     (`ownsConnection`), внешнее соединение не трогает.
4. **Запросы `IQueryProvider`**: `findBy`, `findOneBy`, `findBetween`
   (границы включительно), `existsBy`, `count()`, `count(column, value)`,
   `max(column)`.
   - имя колонки проверяется по белому списку свойств (`requireColumn`) —
     защита от SQL-инъекций; значения передаются через `PreparedStatement`;
   - `null`-значение в `findBy`/`existsBy`/`count` даёт `IS NULL`;
   - `findBetween` отклоняет `null`-границы с `IllegalArgumentException`.
5. **Миграции при `initDataSource()`**:
   - `CREATE TABLE IF NOT EXISTS`;
   - десятичные колонки приводятся к `NUMERIC` (`ALTER COLUMN ... TYPE NUMERIC`);
   - `logevent.data` приводится к `TEXT` (`ALTER COLUMN ... TYPE TEXT`);
   - создаются индексы `idx_<table>_<column>` для `blockNumber`, `blockHash`,
     `txHash`, `fromAddress`, `toAddress`, `timestamp`, `contractAddress`.
6. **Конфигурация и переключение платформы**:
   - `DatabaseConfig.load()` читает `environment.properties` (или путь из
     `-Dblockchain.config.path`) через `ConfigReaderFactory`; поддерживаются
     `.properties`, `.yml`, `.xml`;
   - ключи конфига `settings.db.platform`, `db.url`, `db.user`, `db.password`;
     JVM-свойства `-Dblockchain.db.platform`, `-Dblockchain.db.url` и т.д.
     имеют приоритет;
   - `DbPlatform` проверяет соответствие URL платформе
     (`jdbc:postgresql:` / `jdbc:h2:`), `DatabaseConfig.validate()` проверяет
     платформу, URL и пользователя;
   - `DatabaseProviderFactory.create` / `createQuery` открывают соединение
     через `DbConnectionFactory`, при передаче `HistoryRecorder` оборачивают
     провайдер в `HistoryAwareDataProvider`.
7. **Исправление длинных логов**:
   - данные Ethereum-лога могут быть длиннее 2048 символов (реальный лог
     на блоке `19000003` — 2498 символов), из-за `VARCHAR(2048)` возникала
     ошибка `value too long for type character varying(2048)`;
   - `logevent.data` теперь `TEXT`, при инициализации старая таблица
     с `VARCHAR(2048)` автоматически мигрирует в `TEXT`;
   - строковые колонки читаются через `ResultSet.getString`, поэтому корректно
     работают и `TEXT`, и `CLOB` (H2), и `VARCHAR` (PostgreSQL).
8. **Реляционная схема PostgreSQL «как в реальном проекте»**
   (`RelationalSchemaManager`, ERD — [ERD.md](ERD.md), `docs/uml/erd.png`):
   - 14 именованных FK: `transaction → block/address`,
     `logevent → transaction/address`, `token → address`,
     `tokentransfer → transaction/token/address`,
     `anomaly.transactionTxHash → transaction.txHash` (nullable, `CASCADE`),
     `reorganization.blockNumber → block.blockNumber` (`CASCADE`),
     `indexerstatus.lastProcessedBlock → block.blockNumber` (nullable, `SET NULL`);
     для `block → transaction → logevent/tokentransfer` — `ON DELETE CASCADE`,
     для `address`/`token` — `ON DELETE RESTRICT`;
   - 5 именованных `UNIQUE CONSTRAINT` (`uq_block_block_number`,
     `uq_block_block_hash`, `uq_transaction_tx_hash`, `uq_address_address`,
     `uq_token_contract_address`) и 12 `CHECK` (неотрицательные значения,
     допустимые enum `anomaly`/`indexerstatus`,
     `lastProcessedBlock IS NULL OR lastProcessedBlock >= 0` и
     `ck_anomaly_transaction_reference`);
   - `initDataSource()` в PostgreSQL оборачивает DDL, миграции типов, бэкфил
     и добавление ограничений в одну транзакцию с `commit`/`rollback` и
     восстановлением `autoCommit`;
   - миграция существующих данных идемпотентна: заполняет `address` из
     `transaction`/`logevent`/`tokentransfer`/`token`, создаёт `token` по
     `tokentransfer.contractAddress`, синхронизирует `tokentransfer.tokenId`
     с `token.id`, добавляет и заполняет `anomaly.transactionTxHash`, а в
     `indexerstatus` превращает `-1` в `NULL`; дубли ключей, некорректные
     ссылки и сиротские записи завершают миграцию явной ошибкой
     `DataProviderException` с откатом;
   - `IndexerService` обновлён под FK: `ensureAddress` и `saveOrUpdateBlock` до
     транзакций/логов/переводов, при реорге сначала удаляются зависимые
     `logevent`/`tokentransfer`, затем `transaction`/`block`;
   - H2 не покрывается реляционными ограничениями (`RelationalSchemaManager`
     проверяет платформу), H2-тесты остаются зелёными.

### Что показывать преподавателю
- Тесты:
  - `JdbcDataProviderH2Test` (23) — CRUD, id, обновление, удаление, enum-сущности,
    `TEXT` и миграция старой таблицы, ошибки/закрытое соединение;
  - `JdbcQueryProviderH2Test` (23) — все методы запросов, null, диапазоны,
    enum, индексы, негативные проверки колонок и SQL-инъекций;
  - `JdbcDataProviderPostgresTest` (18) — CRUD и запросы на встроенном
    PostgreSQL (zonky) с учётом FK, `logevent.data TEXT` и миграция, большие
    `BigDecimal`;
  - `RelationalSchemaPostgresTest` (10) — наличие/правила FK, именованных
    UNIQUE и CHECK, каскадное удаление `block → transaction →
    logevent/tokentransfer`, `RESTRICT` для используемых `address`/`token`,
    бэкфил legacy-данных, откат при дублях/сиротах, повторная идемпотентная
    инициализация;
  - `IndexerServicePostgresTest` (2) — сквозной `sync`/`syncFromLast` и
    реорганизация с очисткой зависимых строк под FK на встроенном PostgreSQL;
  - `DatabaseConfigTest` (18) — properties/yml/xml, JVM-переопределения,
    неверная платформа/URL;
  - `DatabaseProviderFactoryTest` (8) — фабрика, H2, ошибки конфигурации;
  - `IndexerServiceTest` (25) — сквозная синхронизация, включая
    `testSyncStoresLongLogData` (лог > 2048 символов сохраняется, статус
    `SYNCING`), проверку `eth_chainId`, пакетный `syncFromLast` с состоянием
    `LAG`, защиту от ложного реорга, сохранение `Address`/`Token`, ERC-721 и
    очистку при реорге.
- Прогон:
  ```bash
  mvn -q -Dtest=JdbcDataProviderH2Test,JdbcQueryProviderH2Test,JdbcDataProviderPostgresTest,RelationalSchemaPostgresTest,IndexerServicePostgresTest,DatabaseConfigTest,DatabaseProviderFactoryTest,IndexerServiceTest test
  ```
- Демо на H2 через CLI:
  ```bash
  java -Dblockchain.db.platform=h2 \
       '-Dblockchain.db.url=jdbc:h2:mem:demo;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1' \
       -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider db --command create \
       --entity LogEvent --args "txHash=0xtx,contractAddress=0xc,eventSignature=0xe,data=hello"
  ```
- Демо на PostgreSQL через Docker Compose:
  ```bash
  docker compose up -d postgres
  java -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider service --command status
  java -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider db --command list --entity Block --format json
  docker compose exec postgres psql -U blockchain -d blockchain -c "\d logevent"
  # в выводе колонка data имеет тип text
  docker compose exec postgres psql -U blockchain -d blockchain -c "\d tokentransfer"
  # видны 5 FOREIGN KEY, CHECK amount >= 0, NOT NULL и индексы
  docker compose exec postgres psql -U blockchain -d blockchain -P pager=off \
    -c "SELECT conname, contype FROM pg_constraint
          WHERE connamespace='public'::regnamespace ORDER BY contype, conname;"
  # 14 FK (f), 5 UNIQUE (u), 12 CHECK (c)
  ```
  ERD и полное описание ограничений/миграции — `docs/ERD.md`,
  `docs/uml/erd.png`. Если в существующей БД осталась старая таблица `logevent`
  с `varchar(2048)`, первый же запуск `db`-команды или `service sync` вызовет
  `initDataSource()` и выполнит миграцию `data -> text`, а также идемпотентно
  добавит FK/UNIQUE/CHECK и заполнит недостающие `address`/`token`/`tokenId`.
  После этого синхронизацию можно продолжить:
  ```bash
  java -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider service --command sync --from 19000003 --to 19000003
  ```

### Вероятные вопросы
- **Как переключается платформа БД?** Через `settings.db.platform` в
  properties/yml/xml или `-Dblockchain.db.platform`; URL проверяется на
  соответствие префиксу платформы; драйвер подгружается по имени класса в
  `DbConnectionFactory`.
- **Почему один класс работает и с H2, и с PostgreSQL?** Используется общий
  JDBC-API и SQL в кавычках-идентификаторах; отличия платформ сведены к
  выбору драйвера/URL и проверке типа; `ALTER COLUMN ... TYPE ...` поддерживается
  обеими СУБД в используемом режиме H2 `MODE=PostgreSQL`.
- **Как защищены запросы от SQL-инъекций?** Имена колонок — только из
  свойств сущности (`requireColumn`), все значения — через `?` в
  `PreparedStatement`; есть негативные тесты с инъекционным именем колонки.
- **Почему `logevent.data` — `TEXT`, а не `VARCHAR`?** Реальные данные логов
  Ethereum бывают больше 2048 символов; `TEXT` не ограничивает длину, а миграция
  сохраняет совместимость со старой БД. Тесты проверяют и новую таблицу, и
  миграцию старой `VARCHAR(2048)` на H2 и PostgreSQL.
- **Как хранятся enum и `BigDecimal`?** Enum — строкой имени через `name()` /
  `Enum.valueOf`; `BigDecimal` — `NUMERIC` (с миграцией старых колонок),
  тест проверяет 256-битное значение.
- **Что если `saveRecord` с явным id?** Сначала UPDATE; если строки нет —
  INSERT с этим id; дубликат id отклоняется первичным ключом (есть тесты).
- **Почему тесты не требуют запущенного Docker?** PostgreSQL поднимается
  встроенно (`embedded-postgres` zonky), H2 — in-memory, MongoDB —
  `mongo-java-server`; Docker нужен только для ручного демо.
- **Как закрываются соединения?** `DatabaseProviderFactory` создаёт соединение
  и передаёт владение провайдеру; `close()` закрывает его; если соединение
  передано извне (`ownsConnection=false`), оно остаётся открытым (есть тест).
- **Как устроена реляционная целостность?** `RelationalSchemaManager` после
  `CREATE TABLE` и миграций типов идемпотентно добавляет `NOT NULL`, именованные
  `UNIQUE`, `CHECK`, индексы и 14 FK с `ON DELETE CASCADE`/`RESTRICT`/`SET NULL`.
  Перед ограничениями в той же транзакции выполняется бэкфил `address`, `token`,
  `tokentransfer.tokenId` и `anomaly.transactionTxHash`, а `indexerstatus -1`
  заменяется на `NULL`; дубли и сиротские ссылки дают явную ошибку и откат.
  Все ограничения и ERD — в `docs/ERD.md` и `docs/uml/erd.png`.
- **Почему `anomaly.entityId` без FK?** Это полиморфная ссылка на `BLOCK`,
  `TRANSACTION` или `ADDRESS`; для транзакционных аномалий добавлено отдельное
  nullable-поле `transactionTxHash` с FK на `transaction.txHash` и CHECK
  `ck_anomaly_transaction_reference`. `reorganization.blockNumber` и nullable
  `indexerstatus.lastProcessedBlock` связаны FK с `block`; значение `-1` до
  первой синхронизации хранится как `NULL` и наружу возвращается как `-1`.
- **Что с H2?** H2 оставлен как упрощённый SQL-режим для демонстрации без
  Docker; `RelationalSchemaManager.isPostgres` пропускает FK/UNIQUE/CHECK для
  H2, поэтому старые H2-тесты зелёные, а полноценная реляционная схема
  проверяется на встроенном PostgreSQL в тестах и на рабочем контейнере.

---

## 4. Мини-план ответа на защите (по 1 минуте на лабу)

1. **ЛР5:** «Есть интерфейс `IDataProvider` с CRUD; общий файловый предок
   реализует `saveRecord/deleteRecord/getRecordById/initDataSource`; CSV — opencsv,
   XML — Jackson `XmlMapper`; фабрика выбирает формат и каталог из
   `-Dblockchain.data.dir`; enum и `null` поддерживаются, ошибки парсинга
   оборачиваются в `DataProviderException`; всё покрыто позитивными и
   негативными тестами».
2. **ЛР6:** «`FileService` валидирует путь (`resolvePath`) и читает файл через
   `try-catch-finally` в `uploadFile`; ошибки переходят в checked `MyException`;
   `countRecords` считает непустые строки; `BlockchainClient` преобразует ошибки
   в `OperationResult`; негативные сценарии — отсутствие файла, каталог, null,
   пустое имя, недопустимый путь, нечитаемый файл».
3. **ЛР7:** «Универсальный `JdbcDataProvider` строит SQL по свойствам бина,
   поддерживает PostgreSQL и H2, переключение через конфиг/JVM-свойства,
   CRUD и запросы `IQueryProvider`, индексы и миграции; для PostgreSQL
   `RelationalSchemaManager` идемпотентно добавил 14 FK, 5 именованных UNIQUE,
   12 CHECK и бэкфил legacy-данных в транзакции с откатом при ошибках; отдельно
   исправлена проблема длинных логов: `logevent.data` теперь `TEXT` с
   автоматической миграцией `VARCHAR(2048) -> TEXT`; проверено на H2,
   встроенном PostgreSQL и сквозными тестами индексатора под FK; ERD —
   `docs/uml/erd.png` и `docs/ERD.md`».
