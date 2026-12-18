package ru.sfedu.blockchain.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Содержимое файла окружения: планеты, месяцы и настройки.
 */
public class EnvironmentConfig {

    private List<String> planets = new ArrayList<>();
    private Map<Integer, String> months = new LinkedHashMap<>();
    private Map<String, String> settings = new LinkedHashMap<>();

    /**
     * Возвращает список планет.
     *
     * @return Список планет.
     */
    public List<String> getPlanets() { return planets; }
    /**
     * Задаёт список планет.
     *
     * @param planets список планет
     */
    public void setPlanets(List<String> planets) {
        this.planets = planets != null ? planets : new ArrayList<>();
    }

    /**
     * Возвращает соответствие номеров месяцев названиям.
     *
     * @return Соответствие номеров месяцев названиям.
     */
    public Map<Integer, String> getMonths() { return months; }
    /**
     * Задаёт соответствие номеров месяцев названиям.
     *
     * @param months соответствие номеров месяцев названиям
     */
    public void setMonths(Map<Integer, String> months) {
        this.months = months != null ? months : new LinkedHashMap<>();
    }

    /**
     * Возвращает карта настроек окружения.
     *
     * @return Карта настроек окружения.
     */
    public Map<String, String> getSettings() { return settings; }
    /**
     * Задаёт карта настроек окружения.
     *
     * @param settings карта настроек окружения
     */
    public void setSettings(Map<String, String> settings) {
        this.settings = settings != null ? settings : new LinkedHashMap<>();
    }

    /**
     * Возвращает значение настройки по ключу из секции settings.
     *
     * @param key имя ключа настройки
     * @return значение настройки или null, если ключ отсутствует.
     */
    public String getSetting(String key) {
        return settings.get(key);
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "EnvironmentConfig{planets=" + planets + ", months=" + months
                + ", settings=" + settings + '}';
    }
}
