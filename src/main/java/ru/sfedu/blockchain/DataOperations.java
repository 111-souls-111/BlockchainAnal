package ru.sfedu.blockchain;

import org.apache.log4j.Logger;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Обобщённые операции над коллекциями с использованием Stream API.
 */
public class DataOperations {

    private static final Logger log = Logger.getLogger(DataOperations.class);

    /**
     * Ищет первый элемент списка, удовлетворяющий заданному условию.
     *
     * @param list исходный список элементов
     * @param predicate условие отбора элемента
     * @return Optional с найденным элементом или пустой Optional, если элемент не найден.
     */
    public static <T> Optional<T> findInList(List<T> list, Predicate<T> predicate) {
        log.debug("findInList[1]: started searching. List size = " + (list != null ? list.size() : "null"));
        if (predicate == null) {
            log.error("findInList[2]: error - predicate cannot be null.");
            throw new IllegalArgumentException("Predicate cannot be null");
        }
        if (list == null || list.isEmpty()) {
            log.debug("findInList[3]: list is null or empty. Returning empty Optional.");
            return Optional.empty();
        }

        Optional<T> result = list.stream()
                .filter(predicate)
                .findFirst();

        if (result.isPresent()) {
            log.debug("findInList[4]: object found: " + result.get());
        } else {
            log.debug("findInList[5]: no object matched the condition.");
        }
        return result;
    }

    /**
     * Преобразует список элементов в карту по заданным функциям ключа и значения.
     *
     * @param list исходный список элементов
     * @param keyMapper функция вычисления ключа карты
     * @param valueMapper функция вычисления значения карты
     * @return карта, собранная из элементов списка.
     */
    public static <T, K, V> Map<K, V> convertListToMap(List<T> list,
                                                      Function<T, K> keyMapper,
                                                      Function<T, V> valueMapper) {
        log.debug("convertListToMap[1]: started converting. List size = " + (list != null ? list.size() : "null"));
        if (keyMapper == null || valueMapper == null) {
            log.error("convertListToMap[2]: error - keyMapper and valueMapper cannot be null.");
            throw new IllegalArgumentException("KeyMapper and valueMapper cannot be null");
        }
        if (list == null || list.isEmpty()) {
            log.debug("convertListToMap[3]: list is null or empty. Returning empty map.");
            return Collections.emptyMap();
        }

        Map<K, V> resultMap = list.stream()
                .collect(Collectors.toMap(keyMapper, valueMapper));

        log.debug("convertListToMap[4]: successfully converted. Map size = " + resultMap.size());
        return resultMap;
    }
}
