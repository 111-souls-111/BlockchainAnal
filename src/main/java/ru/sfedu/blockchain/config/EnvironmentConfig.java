package ru.sfedu.blockchain.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EnvironmentConfig {

    private List<String> planets = new ArrayList<>();
    private Map<Integer, String> months = new LinkedHashMap<>();
    private Map<String, String> settings = new LinkedHashMap<>();

    public List<String> getPlanets() { return planets; }
    public void setPlanets(List<String> planets) {
        this.planets = planets != null ? planets : new ArrayList<>();
    }

    public Map<Integer, String> getMonths() { return months; }
    public void setMonths(Map<Integer, String> months) {
        this.months = months != null ? months : new LinkedHashMap<>();
    }

    public Map<String, String> getSettings() { return settings; }
    public void setSettings(Map<String, String> settings) {
        this.settings = settings != null ? settings : new LinkedHashMap<>();
    }

    public String getSetting(String key) {
        return settings.get(key);
    }

    @Override
    public String toString() {
        return "EnvironmentConfig{planets=" + planets + ", months=" + months
                + ", settings=" + settings + '}';
    }
}
