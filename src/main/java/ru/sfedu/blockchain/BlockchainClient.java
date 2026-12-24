package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.EthereumRpcClient;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.exception.MyException;
import ru.sfedu.blockchain.service.FileService;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Фасад прикладного API: поиск блока по хэшу через Ethereum JSON-RPC и операции чтения файлов через
 * FileService.
 */
public class BlockchainClient {

    private static final Logger log = Logger.getLogger(BlockchainClient.class);

    private static final Pattern BLOCK_HASH_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{64}$");

    private final FileService fileService;
    private final IEthereumRpcClient rpcClient;
    private final EthereumMapper mapper;

    /**
     * Создаёт пустой экземпляр класса BlockchainClient.
     */
    public BlockchainClient() {
        this(new FileService());
    }

    /**
     * Создаёт экземпляр класса BlockchainClient с заданными значениями полей.
     *
     * @param fileService сервис чтения файлов
     */
    public BlockchainClient(FileService fileService) {
        this(fileService, null, new EthereumMapper());
    }

    /**
     * Создаёт экземпляр класса BlockchainClient с заданными значениями полей.
     *
     * @param fileService сервис чтения файлов
     * @param rpcClient клиент Ethereum JSON-RPC
     * @param mapper маппер Ethereum
     */
    public BlockchainClient(FileService fileService,
                            IEthereumRpcClient rpcClient,
                            EthereumMapper mapper) {
        log.debug("BlockchainClient[0]: starting application......");
        if (fileService == null) {
            log.error("BlockchainClient[1]: error - file service cannot be null.");
            throw new IllegalArgumentException("File service cannot be null");
        }
        if (mapper == null) {
            log.error("BlockchainClient[2]: error - ethereum mapper cannot be null.");
            throw new IllegalArgumentException("Ethereum mapper cannot be null");
        }
        this.fileService = fileService;
        this.rpcClient = rpcClient;
        this.mapper = mapper;
        logBasicSystemInfo();
    }

    private void logBasicSystemInfo() {
        log.info("Launching the application...");
        log.info("Operating System: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        log.info("JRE: " + System.getProperty("java.version"));
        log.info("Java Launched From: " + System.getProperty("java.home"));
        log.info("Class Path: " + System.getProperty("java.class.path"));
        log.info("Library Path: " + System.getProperty("java.library.path"));
        log.info("User Home Directory: " + System.getProperty("user.home"));
        log.info("User Working Directory: " + System.getProperty("user.dir"));
        log.info("Test INFO logging.");
    }

    /**
     * Находит блок Ethereum по его хэшу через Ethereum JSON-RPC.
     *
     * @param hash хэш блока в hex-формате с префиксом 0x
     * @return результат операции с найденным блоком или сообщением об ошибке.
     */
    public OperationResult<Block> findBlockByHash(String hash) {
        log.info("findBlockByHash[1]: started with hash=" + hash);
        if (hash == null || !BLOCK_HASH_PATTERN.matcher(hash).matches()) {
            log.error("findBlockByHash[2]: error - invalid block hash: " + hash);
            return OperationResult.error(
                    "Invalid block hash: expected 0x followed by 64 hex characters");
        }
        try {
            Optional<JsonNode> node = rpc().getBlockByHash(hash, false);
            if (!node.isPresent()) {
                log.info("findBlockByHash[3]: block not found for hash=" + hash);
                return OperationResult.notFound("Block not found for hash: " + hash);
            }
            Block block = mapper.mapBlock(node.get());
            log.info("findBlockByHash[4]: block found: number=" + block.getBlockNumber()
                    + ", hash=" + block.getBlockHash());
            return OperationResult.success(block, "Block found");
        } catch (RuntimeException ex) {
            log.error("findBlockByHash[5]: error - cannot find block by hash " + hash
                    + ": " + ex.getMessage(), ex);
            return OperationResult.error("Cannot find block by hash " + hash + ": " + ex.getMessage());
        }
    }

    /**
     * Читает файл через FileService и оборачивает список строк в результат операции.
     *
     * @param fileName имя или путь к читаемому файлу
     * @return результат операции со списком строк файла.
     */
    public OperationResult<List<String>> uploadFile(String fileName) {
        log.info("uploadFile[1]: uploading file " + fileName);
        try {
            List<String> content = fileService.uploadFile(fileName);
            log.info("uploadFile[2]: file uploaded. lines=" + content.size());
            return OperationResult.success(content);
        } catch (MyException | RuntimeException ex) {
            log.error("uploadFile[3]: file upload failed: " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Подсчитывает записи в файле через FileService и возвращает результат операции.
     *
     * @param fileName имя или путь к читаемому файлу
     * @return результат операции с количеством записей.
     */
    public OperationResult<Integer> countRecords(String fileName) {
        log.info("countRecords[1]: counting records in " + fileName);
        try {
            int records = fileService.countRecords(fileName);
            log.info("countRecords[2]: records=" + records + ", file=" + fileName);
            return OperationResult.success(records);
        } catch (MyException | RuntimeException ex) {
            log.error("countRecords[3]: counting failed: " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    private IEthereumRpcClient rpc() {
        return rpcClient != null ? rpcClient : new EthereumRpcClient(EthereumConfig.load());
    }
}
