package ru.sfedu.blockchain;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.config.ConfigException;
import ru.sfedu.blockchain.config.ConfigReaderFactory;
import ru.sfedu.blockchain.config.EnvironmentConfig;
import ru.sfedu.blockchain.config.PropertiesConfigReader;
import ru.sfedu.blockchain.config.XmlConfigReader;
import ru.sfedu.blockchain.config.YamlConfigReader;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EnvironmentConfigTest {

    private static final List<String> EXPECTED_PLANETS =
            Arrays.asList("Земля", "Сатурн", "Марс", "Венера");

    private static final Map<Integer, String> EXPECTED_MONTHS = new LinkedHashMap<>();

    static {
        EXPECTED_MONTHS.put(1, "Январь");
        EXPECTED_MONTHS.put(2, "Февраль");
        EXPECTED_MONTHS.put(3, "Март");
        EXPECTED_MONTHS.put(4, "Апрель");
        EXPECTED_MONTHS.put(5, "Май");
        EXPECTED_MONTHS.put(6, "Июнь");
        EXPECTED_MONTHS.put(7, "Июль");
        EXPECTED_MONTHS.put(8, "Август");
        EXPECTED_MONTHS.put(9, "Сентябрь");
        EXPECTED_MONTHS.put(10, "Октябрь");
        EXPECTED_MONTHS.put(11, "Ноябрь");
        EXPECTED_MONTHS.put(12, "Декабрь");
    }

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testPropertiesConfig() {
        EnvironmentConfig config = new PropertiesConfigReader().read(Constants.DEFAULT_PROPERTIES_CONFIG);
        System.out.println("properties: planets=" + config.getPlanets()
                + ", months=" + config.getMonths().size());

        assertEquals(EXPECTED_PLANETS, config.getPlanets());
        assertEquals(EXPECTED_MONTHS, config.getMonths());
        assertEquals(Constants.DEFAULT_ACTOR, config.getSetting("actor"));
        assertEquals("jdbc:postgresql://localhost:5432/blockchain", config.getSetting("db.url"));
        assertEquals(Constants.DEFAULT_DB_PLATFORM, config.getSetting("db.platform"));
        assertEquals(Constants.DEFAULT_ETH_RPC_URL, config.getSetting("eth.rpc.url"));
        assertEquals(String.valueOf(Constants.DEFAULT_ETH_CHAIN_ID), config.getSetting("eth.chain.id"));
    }

    @Test(expected = ConfigException.class)
    public void testPropertiesInvalidMonthKey() throws IOException {
        File file = temporaryFolder.newFile("bad.properties");
        Files.write(file.toPath(), Arrays.asList("months.abc=Ноябрь"), StandardCharsets.UTF_8);

        new PropertiesConfigReader().read(file.getAbsolutePath());
    }

    @Test
    public void testYamlConfig() {
        EnvironmentConfig config = new YamlConfigReader().read(Constants.DEFAULT_YAML_CONFIG);
        System.out.println("yaml: planets=" + config.getPlanets()
                + ", months=" + config.getMonths().size());

        assertEquals(EXPECTED_PLANETS, config.getPlanets());
        assertEquals(EXPECTED_MONTHS, config.getMonths());
        assertEquals(Constants.DEFAULT_ACTOR, config.getSetting("actor"));
        assertNotNull(config.getSetting("mongo.uri"));
        assertEquals(Constants.DEFAULT_ETH_RPC_URL, config.getSetting("eth.rpc.url"));
    }

    @Test
    public void testXmlConfig() {
        EnvironmentConfig config = new XmlConfigReader().read(Constants.DEFAULT_XML_CONFIG);
        System.out.println("xml: planets=" + config.getPlanets()
                + ", months=" + config.getMonths().size());

        assertEquals(EXPECTED_PLANETS, config.getPlanets());
        assertEquals(EXPECTED_MONTHS, config.getMonths());
        assertEquals(Constants.DEFAULT_ACTOR, config.getSetting("actor"));
        assertEquals("jdbc:postgresql://localhost:5432/blockchain", config.getSetting("db.url"));
        assertEquals(Constants.DEFAULT_DB_PLATFORM, config.getSetting("db.platform"));
        assertEquals(Constants.DEFAULT_ETH_RPC_URL, config.getSetting("eth.rpc.url"));
        assertEquals(String.valueOf(Constants.DEFAULT_ETH_CHAIN_ID), config.getSetting("eth.chain.id"));
    }

    @Test
    public void testFactorySelectsReaderByExtension() {
        assertTrue(ConfigReaderFactory.create("environment.properties") instanceof PropertiesConfigReader);
        assertTrue(ConfigReaderFactory.create("environment.yml") instanceof YamlConfigReader);
        assertTrue(ConfigReaderFactory.create("environment.yaml") instanceof YamlConfigReader);
        assertTrue(ConfigReaderFactory.create("environment.xml") instanceof XmlConfigReader);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryUnsupportedExtension() {
        ConfigReaderFactory.create("environment.conf");
    }

    @Test
    public void testCreateDefaultUsesSystemProperty() {
        String propertyName = Constants.CONFIG_PATH_PROPERTY;
        String previousValue = System.getProperty(propertyName);
        try {
            System.setProperty(propertyName, Constants.DEFAULT_YAML_CONFIG);
            EnvironmentConfig config = ConfigReaderFactory.createDefault(Constants.DEFAULT_PROPERTIES_CONFIG)
                    .read(System.getProperty(propertyName));

            assertEquals(EXPECTED_PLANETS, config.getPlanets());
        } finally {
            if (previousValue == null) {
                System.clearProperty(propertyName);
            } else {
                System.setProperty(propertyName, previousValue);
            }
        }
    }

    @Test(expected = ConfigException.class)
    public void testMissingFile() {
        new PropertiesConfigReader().read("no-such-environment.properties");
    }

    @Test(expected = ConfigException.class)
    public void testEmptyPath() {
        new YamlConfigReader().read("   ");
    }

    @Test
    public void testEnvironmentConfigSettersPositive() {
        EnvironmentConfig config = new EnvironmentConfig();
        config.setPlanets(Arrays.asList("Земля", "Марс"));
        Map<Integer, String> months = new LinkedHashMap<>();
        months.put(1, "Январь");
        config.setMonths(months);
        Map<String, String> settings = new LinkedHashMap<>();
        settings.put("actor", "alice");
        config.setSettings(settings);

        assertEquals(Arrays.asList("Земля", "Марс"), config.getPlanets());
        assertEquals("Январь", config.getMonths().get(1));
        assertEquals(settings, config.getSettings());
        assertEquals("alice", config.getSetting("actor"));
        assertNull(config.getSetting("missing"));
    }

    @Test
    public void testEnvironmentConfigSettersNullResetCollections() {
        EnvironmentConfig config = new EnvironmentConfig();
        config.setPlanets(Arrays.asList("Земля"));
        config.setMonths(Map.of(1, "Январь"));
        config.setSettings(Map.of("actor", "alice"));

        config.setPlanets(null);
        config.setMonths(null);
        config.setSettings(null);

        assertTrue(config.getPlanets().isEmpty());
        assertTrue(config.getMonths().isEmpty());
        assertTrue(config.getSettings().isEmpty());
        assertNull(config.getSetting("actor"));
    }
}
