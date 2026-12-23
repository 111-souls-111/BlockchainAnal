package ru.sfedu.blockchain;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.exception.MyException;
import ru.sfedu.blockchain.service.FileService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class FileServiceTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private FileService fileService;
    private Path file;

    @Before
    public void setUp() throws IOException {
        fileService = new FileService();
        file = temporaryFolder.newFile("blocks.csv").toPath();
        Files.write(file, List.of("hash,value", "0xa,1.5", "", "0xb,2.5"));
    }

    @Test
    public void testUploadFilePositive() throws MyException {
        List<String> content = fileService.uploadFile(file.toString());

        assertEquals(4, content.size());
        assertEquals("hash,value", content.get(0));
        assertEquals("0xb,2.5", content.get(3));
        System.out.println("Содержимое файла: " + content);
    }

    @Test
    public void testCountRecordsPositive() throws MyException {
        assertEquals(3, fileService.countRecords(file.toString()));
    }

    @Test
    public void testCountRecordsEmptyFile() throws IOException, MyException {
        Path empty = temporaryFolder.newFile("empty.csv").toPath();

        assertEquals(0, fileService.countRecords(empty.toString()));
    }

    @Test
    public void testResolvePathPositive() throws MyException {
        Path resolved = fileService.resolvePath(file.toString());

        assertTrue(Files.exists(resolved));
        assertTrue(Files.isRegularFile(resolved));
    }

    @Test(expected = MyException.class)
    public void testUploadFileNegativeMissing() throws MyException {
        fileService.uploadFile(file.resolveSibling("missing.csv").toString());
    }

    @Test(expected = MyException.class)
    public void testUploadFileNegativeNull() throws MyException {
        fileService.uploadFile(null);
    }

    @Test(expected = MyException.class)
    public void testUploadFileNegativeBlank() throws MyException {
        fileService.uploadFile("   ");
    }

    @Test(expected = MyException.class)
    public void testUploadFileNegativeDirectory() throws MyException {
        fileService.uploadFile(temporaryFolder.getRoot().getAbsolutePath());
    }

    @Test(expected = MyException.class)
    public void testCountRecordsNegativeMissing() throws MyException {
        fileService.countRecords(file.resolveSibling("missing.csv").toString());
    }

    @Test(expected = MyException.class)
    public void testCountRecordsNegativeNull() throws MyException {
        fileService.countRecords(null);
    }

    @Test(expected = MyException.class)
    public void testCountRecordsNegativeBlank() throws MyException {
        fileService.countRecords("   ");
    }

    @Test(expected = MyException.class)
    public void testCountRecordsNegativeDirectory() throws MyException {
        fileService.countRecords(temporaryFolder.getRoot().getAbsolutePath());
    }

    @Test
    public void testCountRecordsIgnoresBlankLines() throws IOException, MyException {
        Path blankLines = temporaryFolder.newFile("blanks.csv").toPath();
        Files.write(blankLines, List.of("first", "", "   ", "second"));

        assertEquals(2, fileService.countRecords(blankLines.toString()));
    }

    @Test(expected = MyException.class)
    public void testResolvePathNegativeBlank() throws MyException {
        fileService.resolvePath("   ");
    }

    @Test(expected = MyException.class)
    public void testResolvePathNegativeInvalidPath() throws MyException {
        fileService.resolvePath("bad\0name.csv");
    }

    @Test
    public void testResolvePathNegativeUnreadable() throws IOException {
        Path locked = temporaryFolder.newFile("locked.csv").toPath();
        Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("---------"));
        try {
            Assume.assumeFalse("Файл доступен для чтения (например, запуск от root)",
                    Files.isReadable(locked));
            try {
                fileService.resolvePath(locked.toString());
                fail("Ожидалось MyException для нечитаемого файла");
            } catch (MyException expected) {
                assertTrue(expected.getMessage().contains("not readable"));
            }
        } finally {
            Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("rw-------"));
        }
    }

    @Test(expected = MyException.class)
    public void testResolvePathNegativeNull() throws MyException {
        fileService.resolvePath(null);
    }

    @Test(expected = MyException.class)
    public void testResolvePathNegativeMissing() throws MyException {
        fileService.resolvePath(file.resolveSibling("missing.csv").toString());
    }

    @Test(expected = MyException.class)
    public void testResolvePathNegativeDirectory() throws MyException {
        fileService.resolvePath(temporaryFolder.getRoot().getAbsolutePath());
    }
}
