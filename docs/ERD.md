# ERD реляционной схемы PostgreSQL

## Редактируемая диаграмма

- **`uml/erd.drawio`** — редактируемый исходник ERD для draw.io / diagrams.net.
  Откройте его в [app.diagrams.net](https://app.diagrams.net)
  (`File → Open from → Device`) или в VS Code расширением
  **Draw.io Integration**. Карточки таблиц собраны в группы: их можно
  перемещать, названия/типы полей и подписи — редактировать, связи —
  переподключать к другим полям.
- После правок экспортируйте диаграмму в PNG
  (`File → Export as → PNG`) и замените `uml/erd.png`, чтобы обновить
  изображение в Markdown.
- `uml/erd.png` — экспортированный просмотр для GitHub/Markdown.

![ERD PostgreSQL BlockchainAnal](uml/erd.png)

Реляционная схема PostgreSQL для предметной области BlockchainAnal:
**9 таблиц**, **11 внешних ключей (FK)**, **5 именованных UNIQUE-ограничений**,
**11 CHECK-ограничений**, индексы по ключевым колонкам и идемпотентная миграция
уже существующих данных. Схема создаётся и дополняется автоматически при
`JdbcDataProvider.initDataSource()` (см. `RelationalSchemaManager`).

## Mermaid-исходник

```mermaid
erDiagram
    BLOCK ||--o{ TRANSACTION : "blockNumber (CASCADE)"
    ADDRESS ||--o{ TRANSACTION : "fromAddress (RESTRICT)"
    ADDRESS ||--o{ TRANSACTION : "toAddress (RESTRICT, nullable)"
    ADDRESS ||--o| TOKEN : "contractAddress (RESTRICT)"
    TRANSACTION ||--o{ LOGEVENT : "txHash (CASCADE)"
    ADDRESS ||--o{ LOGEVENT : "contractAddress (RESTRICT)"
    TRANSACTION ||--o{ TOKENTRANSFER : "txHash (CASCADE)"
    TOKEN ||--o{ TOKENTRANSFER : "tokenId (RESTRICT)"
    TOKEN ||--o{ TOKENTRANSFER : "contractAddress (RESTRICT)"
    ADDRESS ||--o{ TOKENTRANSFER : "fromAddress (RESTRICT)"
    ADDRESS ||--o{ TOKENTRANSFER : "toAddress (RESTRICT)"

    BLOCK {
        bigint id PK
        bigint blockNumber UK "NOT NULL, >= 0"
        varchar blockHash UK "NOT NULL"
        varchar parentHash "nullable"
        timestamp timestamp
        integer txCount "nullable, >= 0"
        timestamp createdDate
    }
    TRANSACTION {
        bigint id PK
        varchar txHash UK "NOT NULL"
        bigint blockNumber FK "NOT NULL -> block"
        varchar fromAddress FK "NOT NULL -> address"
        varchar toAddress FK "nullable -> address"
        numeric value "nullable, >= 0"
        timestamp timestamp
        boolean status
        timestamp createdDate
    }
    ADDRESS {
        bigint id PK
        varchar address UK "NOT NULL"
        boolean contract
        numeric balance
        timestamp firstSeen
        timestamp lastActive
        timestamp createdDate
    }
    TOKEN {
        bigint id PK
        varchar contractAddress UK, FK "NOT NULL -> address"
        bigint tokenId "внешний id токена"
        varchar symbol
        varchar name
        integer decimals "nullable, >= 0"
        timestamp createdDate
    }
    LOGEVENT {
        bigint id PK
        varchar txHash FK "NOT NULL -> transaction"
        varchar contractAddress FK "NOT NULL -> address"
        varchar eventSignature
        text data
        timestamp createdDate
    }
    TOKENTRANSFER {
        bigint id PK
        varchar txHash FK "NOT NULL -> transaction"
        bigint tokenId FK "NOT NULL -> token.id"
        varchar contractAddress FK "NOT NULL -> token.contractAddress"
        varchar fromAddress FK "NOT NULL -> address"
        varchar toAddress FK "NOT NULL -> address"
        numeric amount "NOT NULL, >= 0"
        timestamp createdDate
    }
    ANOMALY {
        bigint id PK
        varchar entityType "NOT NULL, CHECK enum"
        varchar entityId "NOT NULL, полиморфная ссылка без FK"
        varchar anomalyType "NOT NULL, CHECK enum"
        varchar description "NOT NULL"
        timestamp createdDate
    }
    REORGANIZATION {
        bigint id PK
        bigint blockNumber "NOT NULL, >= 0"
        varchar oldHash "NOT NULL"
        varchar newHash
        timestamp createdDate
    }
    INDEXERSTATUS {
        bigint id PK
        bigint lastProcessedBlock "NOT NULL, >= -1"
        varchar status "NOT NULL, CHECK enum"
        timestamp createdDate
    }
```

## Внешние ключи

Все FK создаются с явными именами; стрелка на ERD направлена от дочерней
таблицы к родительской.

| Ограничение | Дочерняя таблица → колонка | Родительская таблица → колонка | ON DELETE |
|---|---|---|---|
| `fk_transaction_block` | `transaction.blockNumber` | `block.blockNumber` | `CASCADE` |
| `fk_transaction_from_address` | `transaction.fromAddress` | `address.address` | `RESTRICT` |
| `fk_transaction_to_address` | `transaction.toAddress` (nullable) | `address.address` | `RESTRICT` |
| `fk_token_contract_address` | `token.contractAddress` | `address.address` | `RESTRICT` |
| `fk_logevent_transaction` | `logevent.txHash` | `transaction.txHash` | `CASCADE` |
| `fk_logevent_contract_address` | `logevent.contractAddress` | `address.address` | `RESTRICT` |
| `fk_tokentransfer_transaction` | `tokentransfer.txHash` | `transaction.txHash` | `CASCADE` |
| `fk_tokentransfer_token_id` | `tokentransfer.tokenId` | `token.id` | `RESTRICT` |
| `fk_tokentransfer_token_contract` | `tokentransfer.contractAddress` | `token.contractAddress` | `RESTRICT` |
| `fk_tokentransfer_from_address` | `tokentransfer.fromAddress` | `address.address` | `RESTRICT` |
| `fk_tokentransfer_to_address` | `tokentransfer.toAddress` | `address.address` | `RESTRICT` |

Почему так:

- удаление `block` каскадно удаляет `transaction`, а через них — зависимые
  `logevent` и `tokentransfer`;
- `address` и `token` нельзя удалить, пока на них ссылаются транзакции, логи,
  переводы или сам токен (`RESTRICT`);
- `transaction.blockNumber` и `transaction.fromAddress` обязательны,
  `toAddress` допускает `NULL` (создание контракта);
- `anomaly.entityId` — полиморфная ссылка (`BLOCK`/`TRANSACTION`/`ADDRESS`),
  `reorganization` — журнал реорганизаций, `indexerstatus` — служебная строка
  с возможным `-1`, поэтому у этих таблиц FK намеренно нет.

## Уникальные ограничения

Именованные `UNIQUE CONSTRAINT` (не просто индексы) — их видно в DBeaver на
вкладке **Properties → Constraints**:

| Ограничение | Таблица | Колонки |
|---|---|---|
| `uq_address_address` | `address` | `address` |
| `uq_block_block_number` | `block` | `blockNumber` |
| `uq_block_block_hash` | `block` | `blockHash` |
| `uq_transaction_tx_hash` | `transaction` | `txHash` |
| `uq_token_contract_address` | `token` | `contractAddress` |

## CHECK-ограничения

| Ограничение | Таблица | Выражение |
|---|---|---|
| `ck_block_block_number_non_negative` | `block` | `"blockNumber" >= 0` |
| `ck_block_tx_count_non_negative` | `block` | `"txCount" IS NULL OR "txCount" >= 0` |
| `ck_transaction_block_number_non_negative` | `transaction` | `"blockNumber" >= 0` |
| `ck_transaction_value_non_negative` | `transaction` | `"value" IS NULL OR "value" >= 0` |
| `ck_token_decimals_non_negative` | `token` | `"decimals" IS NULL OR "decimals" >= 0` |
| `ck_tokentransfer_amount_non_negative` | `tokentransfer` | `"amount" >= 0` |
| `ck_anomaly_entity_type` | `anomaly` | `"entityType" IN ('BLOCK', 'TRANSACTION', 'ADDRESS')` |
| `ck_anomaly_anomaly_type` | `anomaly` | `"anomalyType" IN ('SUSPICIOUS_VOLUME', 'MIXER_INTERACTION', 'HIGH_FREQUENCY')` |
| `ck_reorganization_block_number_non_negative` | `reorganization` | `"blockNumber" >= 0` |
| `ck_indexerstatus_block_non_negative` | `indexerstatus` | `"lastProcessedBlock" >= -1` |
| `ck_indexerstatus_state` | `indexerstatus` | `"status" IN ('SYNCING', 'LAG', 'ERROR')` |

## NOT NULL и индексы

Обязательные колонки (помимо первичных ключей `id`):

- `address.address`;
- `block.blockNumber`, `block.blockHash`;
- `transaction.txHash`, `transaction.blockNumber`, `transaction.fromAddress`;
- `token.contractAddress`;
- `logevent.txHash`, `logevent.contractAddress`;
- `tokentransfer.txHash`, `tokentransfer.tokenId`,
  `tokentransfer.contractAddress`, `tokentransfer.fromAddress`,
  `tokentransfer.toAddress`, `tokentransfer.amount`;
- `anomaly.entityType`, `anomaly.entityId`, `anomaly.anomalyType`,
  `anomaly.description`;
- `reorganization.blockNumber`, `reorganization.oldHash`;
- `indexerstatus.lastProcessedBlock`, `indexerstatus.status`.

Индексы:

- универсальные `idx_<таблица>_<колонка>` для колонок `blockNumber`,
  `blockHash`, `txHash`, `fromAddress`, `toAddress`, `timestamp`,
  `contractAddress` (создаёт `JdbcDataProvider.createIndexes`);
- дополнительные из `RelationalSchemaManager`:
  - `idx_address_contract` — `address(contract)`;
  - `idx_tokentransfer_token_id` — `tokentransfer(tokenId)`;
  - `idx_anomaly_entity` — `anomaly(entityType, entityId)`;
  - `idx_reorganization_old_hash` — `reorganization(oldHash)`.

## Миграция существующих PostgreSQL-данных

`RelationalSchemaManager.apply(connection, entityClass)` вызывается из
`JdbcDataProvider.initDataSource()` после `CREATE TABLE IF NOT EXISTS` и
миграций типов (`NUMERIC`, `logevent.data TEXT`). Для PostgreSQL весь блок
выполняется в одной транзакции (при `autoCommit=true`):

1. Рекурсивно инициализируются родительские таблицы
   (`initializeParent`): `transaction` → `block` + `address`,
   `logevent` → `transaction` + `address`, `token` → `address`,
   `tokentransfer` → `transaction` + `token` + `address`.
2. Пустые `address` восстанавливаются из ссылок
   `transaction.fromAddress/toAddress`, `token.contractAddress`,
   `logevent.contractAddress`, `tokentransfer.fromAddress/toAddress/contractAddress`;
   для контрактных адресов выставляется `contract = TRUE`.
3. `tokentransfer.contractAddress` при `NULL` подтягивается из `token` по
   `tokenId`; недостающие `token` создаются по `tokentransfer.contractAddress`.
4. `tokentransfer.tokenId` синхронизируется с `token.id` по совпадению
   `contractAddress`.
5. Добавляются `NOT NULL`, `CHECK`, уникальные ограничения, индексы и FK.

Свойства миграции:

- **идемпотентность** — повторный `initDataSource()` не дублирует ограничения
  и не меняет данные;
- **явная ошибка вместо тихого пропуска** — перед добавлением UNIQUE
  проверяется наличие дублей, при их обнаружении в лог пишется имя ограничения
  и выбрасывается `DataProviderException`; сиротская ссылка приводит к ошибке
  FK при `ALTER TABLE ADD CONSTRAINT`;
- **атомарность** — при любой ошибке транзакция откатывается, `autoCommit`
  восстанавливается, исходные данные и схема сохраняются; после исправления
  данных миграцию можно повторить;
- **только PostgreSQL** — `RelationalSchemaManager.isPostgres` пропускает
  реляционные ограничения для H2, поэтому H2-тесты и H2-демо продолжают
  работать без изменений.

Миграция применяется к таблице при её инициализации (а также к её родителям).
Любая команда провайдера `service` (`IndexerService.create` /
`BlockchainService.create`) инициализирует все 9 таблиц и тем самым применяет
всю схему целиком. Перед миграцией рабочей БД рекомендуется резервная копия:

```bash
docker exec blockchain-postgres pg_dump -U blockchain -d blockchain -Fc \
  > /tmp/backups/blockchain-before-fk.dump
```

## Проверка в PostgreSQL

```bash
docker exec blockchain-postgres psql -U blockchain -d blockchain -P pager=off \
  -c "SELECT conrelid::regclass AS table_name, conname, contype
        FROM pg_constraint WHERE connamespace='public'::regnamespace
        ORDER BY 1,3,2;"
docker exec blockchain-postgres psql -U blockchain -d blockchain -P pager=off \
  -c "SELECT 'address' t, count(*) FROM \"address\"
       UNION ALL SELECT 'token', count(*) FROM \"token\"
       UNION ALL SELECT 'tokentransfer', count(*) FROM \"tokentransfer\"
       UNION ALL SELECT 'transaction', count(*) FROM \"transaction\"
       UNION ALL SELECT 'block', count(*) FROM \"block\";"
```

Ожидаемые результаты на мигрированной рабочей БД:

- 11 FK (`contype='f'`), 5 именованных UNIQUE (`contype='u'`),
  11 CHECK (`contype='c'`);
- `address` выросло с 346 до 1131 записей, `token` — с 53 до 135;
- у всех 525 `tokentransfer` заполнен `tokenId` (было 383 `NULL`);
- сиротских `transaction`/`logevent`/`tokentransfer` нет;
- повторная синхронизация блока/сервиса и CRUD-операции работают под FK:
  дубликат `block.blockNumber`, сиротская транзакция и удаление используемого
  `address` завершаются ошибкой с кодом возврата `1` и записью в `logs/app.log`.

## Тесты схемы

- `RelationalSchemaPostgresTest` — наличие и правила всех FK/UNIQUE/CHECK,
  каскадное удаление `block → transaction → logevent/tokentransfer`, `RESTRICT`
  для используемых `address`/`token`, бэкфил legacy-данных, откат при
  дублях/сиротах и повторная идемпотентная инициализация;
- `IndexerServicePostgresTest` — сквозной `sync`/`syncFromLast` и реорганизация
  с очисткой зависимых строк под FK на встроенном PostgreSQL;
- `JdbcDataProviderPostgresTest` — CRUD и запросы на PostgreSQL с учётом FK.
