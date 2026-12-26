BlockchainAnal CLI
==================

Сборка исполняемого JAR:

    mvn clean package

Быстрая проверка без Docker (сборка, все тесты и smoke-тест CSV/XML):

    ./scripts/check.sh

Запуск через Docker (нужен только Docker с Compose — без Java, Maven,
PostgreSQL и MongoDB):

    docker compose run --rm app

Первый запуск собирает образ, поднимает PostgreSQL и MongoDB, ждёт их
готовности и открывает интерактивное меню anal. Разовая команда с аргументами:

    docker compose run --rm app --provider service --command anomalies -f json

Все тесты через Docker (без Java и Maven):

    docker compose run --rm test

Ожидается 546 тестов, 0 падений, 1 пропуск (сетевой Ethereum-тест).

Только базы данных: docker compose up -d. Данные PostgreSQL/MongoDB, CSV/XML
и логи сохраняются в именованных Docker volumes; docker compose down
останавливает контейнеры, а docker compose down -v удаляет и данные.

Запуск:

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar --provider <provider> --command <command> [опции]

Удобная обёртка (если настроен PATH):

    anal                              интерактивное меню с циклом выбора команд
    anal --menu                       то же самое
    anal -p service -c status -f json разовый запуск с аргументами

Обёртка лежит в scripts/anal; при отсутствии аргументов открывается меню:
статус индексатора, команды service, список таблиц PostgreSQL, CRUD для
db/csv/xml, история MongoDB, Ethereum JSON-RPC, ручной ввод аргументов и
переключение формата table/json.

Общие опции:

    --provider, -p   csv | xml | db | eth | service | history
    --command, -c    команда выбранного провайдера
    --format, -f     формат вывода: table (по умолчанию) или json
    --verbose, -v    показывать DEBUG-сообщения в консоли
    --history        записывать операции create/update/delete в MongoDB
    --actor <name>   фильтр истории по автору операции
    --status <S>     фильтр истории по статусу: SUCCESS или FAULT
    --help, -h       справка
    --version        версия

Провайдеры файлов и БД: csv, xml, db
------------------------------------
Команды CRUD:

    create --entity <Entity> --args "field=value,field2=value2"
    read   --entity <Entity> --id <id>
    update --entity <Entity> --id <id> --args "field=value"
    delete --entity <Entity> --id <id>
    list   --entity <Entity>

Сущности: Block, Transaction, Address, Token, TokenTransfer, LogEvent,
Anomaly, Reorganization, IndexerStatus.

Поля задаются через --args (можно повторять --arg/--field, пары через запятую).
Даты в формате ISO: 2026-01-31T12:00:00. Enum-значения без учёта регистра.

Каталог файлов для csv/xml: JVM-свойство -Dblockchain.data.dir (по умолчанию data).
Файлы называются <сущность в нижнем регистре>.csv или .xml, например
data/block.csv, data/anomaly.xml; data/ исключён из Git.
Параметры БД для db: db.platform, db.url, db.user, db.password в конфигурационном
файле или JVM-свойства -Dblockchain.db.platform, -Dblockchain.db.url и т.д.
Таблицы PostgreSQL/H2 в схеме public: block, transaction, address, token,
tokentransfer, logevent, anomaly, reorganization, indexerstatus.
В PostgreSQL автоматически создаются реляционные ограничения (FK с
ON DELETE CASCADE/RESTRICT, именованные UNIQUE, CHECK, NOT NULL) и
идемпотентно мигрируют существующие данные; схема и ERD — docs/ERD.md,
docs/uml/erd.png, редактируемый исходник ERD — docs/uml/erd.drawio
(draw.io / diagrams.net). В H2 реляционные ограничения не применяются.
Параметры MongoDB: mongo.uri, mongo.database, mongo.collection (по умолчанию
mongodb://localhost:27017, blockchain.history).

Примеры:

    java -Dblockchain.data.dir=/tmp/blockchain-data -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider csv --command create --entity Block \
        --args "blockNumber=1,blockHash=0x01,parentHash=0x00,timestamp=2026-01-01T10:00:00,txCount=2"

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider xml --command list --entity Block --format table

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider service --command address --address 0x... --format json

    java -Dblockchain.db.platform=h2 \
         -Dblockchain.db.url="jdbc:h2:mem:blockchain;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1" \
         -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider db --command read --entity Block --id 1

Провайдер eth (напрямую Ethereum JSON-RPC)
------------------------------------------
    head                       Последний номер блока
    chain-id                   Идентификатор сети
    block --number <N>         Блок по номеру
    block --hash <0x...>       Блок по хэшу
    tx --hash <0x...>          Чек транзакции
    logs --from <N> --to <N> [--contract <0x...>]

Параметры RPC берутся из eth.* конфигурации или JVM-свойств blockchain.eth.*.

Провайдер history (история изменений объектов в MongoDB)
----------------------------------------------------------
Хранит снимки объектов после операций saveRecord/deleteRecord:
класс, автор, имя метода, JSON-состояние объекта, статус SUCCESS/FAULT.
Путь к MongoDB и параметры задаются ключами mongo.uri, mongo.database,
mongo.collection и actor в конфигурации или JVM-свойствами
-Dblockchain.mongo.uri, -Dblockchain.mongo.database,
-Dblockchain.mongo.collection, -Dblockchain.actor.

    list [--entity <Entity>] [--actor <name>] [--status SUCCESS|FAULT]
    read --id <UUID>
    delete --id <UUID>
    count

Флаг --history у провайдеров csv, xml и db включает запись истории для
команд create, update и delete. Если MongoDB недоступна, CRUD-операция
всё равно выполняется, а ошибка истории логируется.

Примеры:

    java -Dblockchain.mongo.uri=mongodb://localhost:27017 \
        -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider csv --command create --entity Block \
        --args "blockNumber=1,blockHash=0x01" --history

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider history --command list --entity Block --status SUCCESS

    java -jar target/blockchainAnal-1.0-SNAPSHOT.jar \
        --provider history --command read --id <UUID> --format json

Провайдер service (индексатор и аналитика)
------------------------------------------
    sync                         Синхронизация от последнего обработанного блока
    sync --from <N> --to <N>     Синхронизация диапазона блоков
    sync --follow [--iterations <N>]
                                 Непрерывная синхронизация; --iterations ограничивает
                                 число проходов (для проверки/скриптов)
    start / stop                 Запуск/остановка фонового индексатора
    status                       Статус индексатора
    block --number <N> | --hash <0x...>
    tx --hash <0x...>
    address --address <0x...>    Сводка по адресу
    address --top <N>            Топ адресов по числу транзакций
    transactions --address <0x...>
    tokens                       Сохранённые токены
    transfers --address <0x...>  Переводы токенов по адресу/контракту
    logs --contract <0x...>      События логов контракта
    anomalies                    Сохранённые аномалии
    anomalies --detect           Запуск детектора: новые аномалии сохраняются,
                                 описания существующих обновляются при смене порогов
    reorgs                       Реорганизации
    speed --from <ISO> --to <ISO>
                                 Скорость индексации за период

Коды возврата:

    0 — успешное выполнение;
    1 — ошибка выполнения или запись не найдена;
    2 — неверные аргументы командной строки.

Настройки читаются из environment.properties (yml/xml) через
-Dblockchain.config.path=<путь>; остальные параметры переопределяются
JVM-свойствами blockchain.*. Логи пишутся в logs/app.log и на консоль.
По умолчанию в консоль выводятся сообщения уровня INFO и выше, а DEBUG
доступен только в logs/app.log; флаг --verbose включает DEBUG в консоли.
Вывод результатов по умолчанию табличный; --format json включает JSON.
