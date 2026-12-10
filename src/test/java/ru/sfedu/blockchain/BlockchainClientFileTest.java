package ru.sfedu.blockchain;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.exception.MyException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class BlockchainClientFileTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testUploadFilePositive() throws IOException, MyException {
        Path file = temporaryFolder.newFile("blocks.csv").toPath();
        Files.write(file, List.of("0xa,1.5", "0xb,2.5"));
        BlockchainClient client = new BlockchainClient();

        List<String> content = client.uploadFile(file.toString());

        assertNotNull(content);
        assertEquals(2, content.size());
        System.out.println("Загружено строк: " + content.size());
    }

    @Test
    public void testCountRecordsPositive() throws IOException, MyException {
        Path file = temporaryFolder.newFile("blocks.csv").toPath();
        Files.write(file, List.of("0xa,1.5", "0xb,2.5", "0xc,3.5"));
        BlockchainClient client = new BlockchainClient();

        assertEquals(3, client.countRecords(file.toString()));
    }

    @Test(expected = MyException.class)
    public void testUploadFileNegativeMissing() throws MyException {
        BlockchainClient client = new BlockchainClient();
        client.uploadFile("no-such-file.csv");
    }

    @Test(expected = MyException.class)
    public void testCountRecordsNegativeMissing() throws MyException {
        BlockchainClient client = new BlockchainClient();
        client.countRecords("no-such-file.csv");
    }
}
