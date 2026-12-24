package ru.sfedu.blockchain.util;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Преобразование объектов в JSON/Map и обратно с поддержкой Optional.
 */
public final class JsonConverter {

    private static final Logger log = Logger.getLogger(JsonConverter.class);

    private static final ObjectMapper MAPPER = createMapper();

    private JsonConverter() {
    }

    private static ObjectMapper createMapper() {
        SimpleModule optionalModule = new SimpleModule("OptionalSupport");
        optionalModule.addSerializer(new JsonSerializer<Optional>() {
            @Override
            public Class<Optional> handledType() {
                return Optional.class;
            }

            @Override
            public void serialize(Optional value, JsonGenerator generator,
                                  SerializerProvider serializers) throws IOException {
                if (value == null || !value.isPresent()) {
                    generator.writeNull();
                    return;
                }
                serializers.defaultSerializeValue(value.get(), generator);
            }
        });
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .registerModule(optionalModule)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * Преобразует Java-объект в карту полей и значений.
     *
     * @param object преобразуемый объект
     * @return карта полей объекта.
     */
    public static Map<String, Object> objectToMap(Object object) {
        log.debug("objectToMap[1]: converting object: "
                + (object != null ? object.getClass().getSimpleName() : "null"));
        if (object == null) {
            log.error("objectToMap[2]: error - object cannot be null.");
            throw new JsonConversionException("Object cannot be null");
        }
        try {
            Map<String, Object> map = MAPPER.convertValue(object, new TypeReference<Map<String, Object>>() {
            });
            log.debug("objectToMap[3]: converted. Fields count = " + map.size());
            return map;
        } catch (IllegalArgumentException ex) {
            log.error("objectToMap[4]: error - " + ex.getMessage(), ex);
            throw new JsonConversionException("Cannot convert object to map", ex);
        }
    }

    /**
     * Сериализует объект в JSON-строку.
     *
     * @param object сериализуемый объект
     * @return JSON-представление объекта.
     */
    public static String objectToJson(Object object) {
        log.debug("objectToJson[1]: converting object: "
                + (object != null ? object.getClass().getSimpleName() : "null"));
        if (object == null) {
            log.error("objectToJson[2]: error - object cannot be null.");
            throw new JsonConversionException("Object cannot be null");
        }
        try {
            String json = MAPPER.writeValueAsString(object);
            log.debug("objectToJson[3]: converted. JSON length = " + json.length());
            return json;
        } catch (Exception ex) {
            log.error("objectToJson[4]: error - " + ex.getMessage(), ex);
            throw new JsonConversionException("Cannot convert object to JSON", ex);
        }
    }

    /**
     * Десериализует JSON-строку в объект указанного класса.
     *
     * @param json JSON-строка
     * @param type целевой класс объекта
     * @return созданный объект.
     */
    public static <T> T jsonToObject(String json, Class<T> type) {
        log.debug("jsonToObject[1]: converting to " + (type != null ? type.getSimpleName() : "null"));
        if (json == null || json.isBlank()) {
            log.error("jsonToObject[2]: error - JSON cannot be null or empty.");
            throw new JsonConversionException("JSON cannot be null or empty");
        }
        if (type == null) {
            log.error("jsonToObject[3]: error - target type cannot be null.");
            throw new JsonConversionException("Target type cannot be null");
        }
        try {
            T object = MAPPER.readValue(json, type);
            log.debug("jsonToObject[4]: converted: " + object);
            return object;
        } catch (Exception ex) {
            log.error("jsonToObject[5]: error - " + ex.getMessage(), ex);
            throw new JsonConversionException("Cannot convert JSON to " + type.getSimpleName(), ex);
        }
    }

    /**
     * Преобразует список карт полей в список объектов указанного класса.
     *
     * @param maps список карт полей
     * @param type целевой класс элементов
     * @return список объектов.
     */
    public static <T> List<T> jsonArrayToObjectList(List<Map<String, Object>> maps, Class<T> type) {
        log.debug("jsonArrayToObjectList[1]: converting list of maps. Size = "
                + (maps != null ? maps.size() : "null"));
        if (maps == null) {
            log.error("jsonArrayToObjectList[2]: error - list cannot be null.");
            throw new JsonConversionException("Map list cannot be null");
        }
        if (type == null) {
            log.error("jsonArrayToObjectList[3]: error - target type cannot be null.");
            throw new JsonConversionException("Target type cannot be null");
        }
        try {
            CollectionType listType = MAPPER.getTypeFactory()
                    .constructCollectionType(ArrayList.class, type);
            List<T> objects = MAPPER.convertValue(maps, listType);
            log.debug("jsonArrayToObjectList[4]: converted. Objects count = " + objects.size());
            return objects;
        } catch (Exception ex) {
            log.error("jsonArrayToObjectList[5]: error - " + ex.getMessage(), ex);
            throw new JsonConversionException("Cannot convert map list to " + type.getSimpleName(), ex);
        }
    }

    /**
     * Десериализует JSON-массив в список объектов указанного класса.
     *
     * @param json JSON-строка с массивом
     * @param type целевой класс элементов
     * @return список объектов.
     */
    public static <T> List<T> jsonArrayToObjectList(String json, Class<T> type) {
        log.debug("jsonArrayToObjectList[6]: converting JSON array to "
                + (type != null ? type.getSimpleName() : "null"));
        if (json == null || json.isBlank()) {
            log.error("jsonArrayToObjectList[7]: error - JSON cannot be null or empty.");
            throw new JsonConversionException("JSON cannot be null or empty");
        }
        if (type == null) {
            log.error("jsonArrayToObjectList[8]: error - target type cannot be null.");
            throw new JsonConversionException("Target type cannot be null");
        }
        try {
            CollectionType listType = MAPPER.getTypeFactory()
                    .constructCollectionType(ArrayList.class, type);
            List<T> objects = MAPPER.readValue(json, listType);
            log.debug("jsonArrayToObjectList[9]: converted. Objects count = " + objects.size());
            return objects;
        } catch (Exception ex) {
            log.error("jsonArrayToObjectList[10]: error - " + ex.getMessage(), ex);
            throw new JsonConversionException("Cannot convert JSON array to " + type.getSimpleName(), ex);
        }
    }
}
