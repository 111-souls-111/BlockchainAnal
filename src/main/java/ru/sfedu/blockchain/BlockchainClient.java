package ru.sfedu.blockchain;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.exception.MyException;
import ru.sfedu.blockchain.service.FileService;

import java.util.List;

public class BlockchainClient {

    private static final Logger log = Logger.getLogger(BlockchainClient.class);

    private final FileService fileService;

    public BlockchainClient() {
        this(new FileService());
    }

    public BlockchainClient(FileService fileService) {
        log.debug("BlockchainClient[0]: starting application......");
        if (fileService == null) {
            log.error("BlockchainClient[1]: error - file service cannot be null.");
            throw new IllegalArgumentException("File service cannot be null");
        }
        this.fileService = fileService;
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

    public String validateAndFindBlock(String hash) {
        log.debug("validateAndFindBlock[1]: started with hash=" + hash);
        if (hash == null || hash.isEmpty()) {
            log.error("validateAndFindBlock[2]: error - Hash cannot be empty");
            throw new IllegalArgumentException("Hash cannot be empty");
        }
        log.info("Block with hash " + hash + " successfully found.");
        return "Block data for: " + hash;
    }

    public List<String> uploadFile(String fileName) throws MyException {
        log.info("uploadFile[1]: uploading file " + fileName);
        List<String> content = fileService.uploadFile(fileName);
        log.info("uploadFile[2]: file uploaded. lines=" + content.size());
        return content;
    }

    public int countRecords(String fileName) throws MyException {
        log.info("countRecords[1]: counting records in " + fileName);
        int records = fileService.countRecords(fileName);
        log.info("countRecords[2]: records=" + records + ", file=" + fileName);
        return records;
    }
}
