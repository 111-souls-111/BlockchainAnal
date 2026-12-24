package ru.sfedu.blockchain.service;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.exception.MyException;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Чтение файлов и подсчёт записей.
 */
public class FileService {

    private static final Logger log = Logger.getLogger(FileService.class);

    /**
     * Читает текстовый файл и возвращает его содержимое в виде списка строк.
     *
     * @param fileName имя или путь к читаемому файлу
     * @return список строк файла.
     * @throws MyException если файл не найден, недопустим или не может быть прочитан
     */
    public List<String> uploadFile(String fileName) throws MyException {
        log.debug("uploadFile[1]: started. fileName=" + fileName);
        Path path = resolvePath(fileName);
        List<String> content = new ArrayList<>();
        BufferedReader reader = null;
        try {
            reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
            String line;
            while ((line = reader.readLine()) != null) {
                content.add(line);
            }
            log.debug("uploadFile[2]: file read. Path=" + path + ", lines=" + content.size());
        } catch (IOException ex) {
            log.error("uploadFile[3]: error reading file " + fileName + ": " + ex.getMessage(), ex);
            throw new MyException("Cannot read file: " + fileName, ex);
        } finally {
            closeQuietly(reader, fileName);
        }
        return content;
    }

    /**
     * Подсчитывает количество записей (непустых строк) в текстовом файле.
     *
     * @param fileName имя или путь к читаемому файлу
     * @return количество записей в файле.
     * @throws MyException если файл не найден, недопустим или не может быть прочитан
     */
    public int countRecords(String fileName) throws MyException {
        log.debug("countRecords[1]: started. fileName=" + fileName);
        List<String> content = uploadFile(fileName);
        int records = (int) content.stream()
                .filter(line -> !line.isBlank())
                .count();
        log.debug("countRecords[2]: file=" + fileName + ", records=" + records);
        return records;
    }

    /**
     * Определяет абсолютный путь к файлу данных по его имени.
     *
     * @param fileName имя файла данных
     * @return путь к файлу.
     * @throws MyException если файл не найден или путь недопустим
     */
    public Path resolvePath(String fileName) throws MyException {
        log.debug("resolvePath[1]: started. fileName=" + fileName);
        if (fileName == null || fileName.isBlank()) {
            log.error("resolvePath[2]: error - file name cannot be null or empty.");
            throw new MyException("File name cannot be null or empty");
        }

        Path path;
        try {
            path = Paths.get(fileName);
        } catch (InvalidPathException ex) {
            log.error("resolvePath[3]: error - invalid path: " + fileName, ex);
            throw new MyException("Invalid file path: " + fileName, ex);
        }

        if (!Files.exists(path)) {
            log.error("resolvePath[4]: error - file does not exist: " + fileName);
            throw new MyException("File does not exist: " + fileName);
        }
        if (!Files.isRegularFile(path)) {
            log.error("resolvePath[5]: error - path is not a regular file: " + fileName);
            throw new MyException("Path is not a regular file: " + fileName);
        }
        if (!Files.isReadable(path)) {
            log.error("resolvePath[6]: error - file is not readable: " + fileName);
            throw new MyException("File is not readable: " + fileName);
        }
        log.debug("resolvePath[7]: resolved path=" + path.toAbsolutePath());
        return path;
    }

    private void closeQuietly(BufferedReader reader, String fileName) {
        if (reader == null) {
            return;
        }
        try {
            reader.close();
        } catch (IOException ex) {
            log.error("closeQuietly[1]: error closing file " + fileName + ": " + ex.getMessage(), ex);
        }
    }
}
