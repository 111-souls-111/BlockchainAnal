package ru.sfedu.blockchain;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BlockchainClientFileTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testUploadFilePositive() throws IOException {
        Path file = temporaryFolder.newFile("blocks.csv").toPath();
        Files.write(file, List.of("0xa,1.5", "0xb,2.5"));
        BlockchainClient client = new BlockchainClient();

        OperationResult<List<String>> result = client.uploadFile(file.toString());

        assertTrue(result.isSuccess());
        assertEquals(2, result.getData().orElseThrow().size());
        System.out.println("Загружено строк: " + result.getData().get().size());
    }

    @Test
    public void testCountRecordsPositive() throws IOException {
        Path file = temporaryFolder.newFile("blocks.csv").toPath();
        Files.write(file, List.of("0xa,1.5", "0xb,2.5", "0xc,3.5"));
        BlockchainClient client = new BlockchainClient();

        OperationResult<Integer> result = client.countRecords(file.toString());

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(3), result.getData().get());
    }

    @Test
    public void testUploadFileNegativeMissing() {
        BlockchainClient client = new BlockchainClient();

        OperationResult<List<String>> result = client.uploadFile("no-such-file.csv");

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertFalse(result.isSuccess());
        assertFalse(result.getData().isPresent());
        assertTrue(result.getMessage().contains("File does not exist"));
    }

    @Test
    public void testCountRecordsNegativeMissing() {
        BlockchainClient client = new BlockchainClient();

        OperationResult<Integer> result = client.countRecords("no-such-file.csv");

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertFalse(result.getData().isPresent());
    }

    @Test
    public void testUploadFileNegativeNull() {
        BlockchainClient client = new BlockchainClient();

        OperationResult<List<String>> result = client.uploadFile(null);

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("File name cannot be null"));
    }

    @Test
    public void testCountRecordsNegativeNull() {
        BlockchainClient client = new BlockchainClient();

        OperationResult<Integer> result = client.countRecords(null);

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertFalse(result.getData().isPresent());
        assertTrue(result.getMessage().contains("File name cannot be null"));
    }

    @Test
    public void testUploadFileNegativeDirectory() {
        BlockchainClient client = new BlockchainClient();

        OperationResult<List<String>> result = client.uploadFile(
                temporaryFolder.getRoot().getAbsolutePath());

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("not a regular file"));
    }
}
