package ru.sfedu.blockchain.dataprovider;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.deser.FromXmlParser;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Файловый провайдер данных в формате XML.
 */
public class XmlDataProvider<T extends BaseEntity> extends AbstractFileDataProvider<T> {

    private static final Logger log = Logger.getLogger(XmlDataProvider.class);

    private final XmlMapper mapper;
    private final JavaType listType;

    /**
     * Создаёт экземпляр класса XmlDataProvider с заданными значениями полей.
     *
     * @param entityClass класс сущности
     * @param file путь к файлу источника данных
     */
    public XmlDataProvider(Class<T> entityClass, Path file) {
        super(entityClass, file);
        this.mapper = XmlMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(FromXmlParser.Feature.EMPTY_ELEMENT_AS_NULL)
                .build();
        this.listType = mapper.getTypeFactory().constructCollectionType(ArrayList.class, entityClass);
        log.debug("XmlDataProvider[1]: created for " + entityClass.getSimpleName());
    }

    /**
     * Инициализирует источник данных: готовит каталог, файл или структуру таблицы.
     */
    @Override
    public synchronized void initDataSource() {
        super.initDataSource();
        log.debug("XmlDataProvider[2]: data source ready: " + file);
    }

    /**
     * Читает все записи из файла источника данных.
     *
     * @return список записей файла.
     */
    @Override
    protected List<T> readAll() {
        if (!Files.exists(file)) {
            log.debug("XmlDataProvider[3]: file does not exist, returning empty list.");
            return new ArrayList<>();
        }
        try {
            if (Files.size(file) == 0) {
                log.debug("XmlDataProvider[4]: file is empty, returning empty list.");
                return new ArrayList<>();
            }
            List<T> records = mapper.readValue(file.toFile(), listType);
            log.debug("XmlDataProvider[5]: read records = " + (records != null ? records.size() : 0));
            return records != null ? records : new ArrayList<>();
        } catch (IOException ex) {
            log.error("XmlDataProvider[6]: error reading " + file, ex);
            throw new DataProviderException("Cannot read XML data source: " + file, ex);
        }
    }

    /**
     * Полностью перезаписывает файл источника данных указанными записями.
     *
     * @param records список записей для сохранения
     */
    @Override
    protected void writeAll(List<T> records) {
        Path tempFile = null;
        try {
            tempFile = createTempFile();
            mapper.writerFor(listType)
                    .with(SerializationFeature.INDENT_OUTPUT)
                    .writeValue(tempFile.toFile(), records);
            replaceFile(tempFile);
            tempFile = null;
            log.debug("XmlDataProvider[7]: wrote records = " + records.size());
        } catch (IOException | RuntimeException ex) {
            log.error("XmlDataProvider[8]: error writing " + file, ex);
            throw new DataProviderException("Cannot write XML data source: " + file, ex);
        } finally {
            deleteTempFileQuietly(tempFile);
        }
    }
}
