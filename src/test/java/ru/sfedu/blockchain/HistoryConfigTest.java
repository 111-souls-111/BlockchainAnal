package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.config.ConfigException;
import ru.sfedu.blockchain.history.HistoryConfig;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class HistoryConfigTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @After
    public void tearDown() {
        System.clearProperty(Constants.ACTOR_PROPERTY);
        System.clearProperty(Constants.MONGO_URI_PROPERTY);
        System.clearProperty(Constants.MONGO_DATABASE_PROPERTY);
        System.clearProperty(Constants.MONGO_COLLECTION_PROPERTY);
    }

    private File configFile(String... lines) throws IOException {
        File file = temporaryFolder.newFile("history.properties");
        Files.write(file.toPath(), Arrays.asList(lines), StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void testLoadDefaultConfig() {
        HistoryConfig config = HistoryConfig.load();

        assertEquals(Constants.DEFAULT_MONGO_URI, config.getUri());
        assertEquals(Constants.DEFAULT_MONGO_DATABASE, config.getDatabase());
        assertEquals(Constants.DEFAULT_MONGO_COLLECTION, config.getCollection());
        assertEquals(Constants.DEFAULT_ACTOR, config.getActor());
        System.out.println("Конфигурация истории по умолчанию: " + config);
    }

    @Test
    public void testLoadFromConfigFile() throws IOException {
        File file = configFile(
                "settings.mongo.uri=mongodb://mongo.example:27017",
                "settings.mongo.database=analytics",
                "settings.mongo.collection=changes",
                "settings.actor=alice");

        HistoryConfig config = HistoryConfig.load(file.getAbsolutePath());

        assertEquals("mongodb://mongo.example:27017", config.getUri());
        assertEquals("analytics", config.getDatabase());
        assertEquals("changes", config.getCollection());
        assertEquals("alice", config.getActor());
    }

    @Test
    public void testJvmPropertiesOverrideConfigFile() {
        System.setProperty(Constants.MONGO_URI_PROPERTY, "mongodb+srv://cluster.example/test");
        System.setProperty(Constants.MONGO_DATABASE_PROPERTY, "override");
        System.setProperty(Constants.MONGO_COLLECTION_PROPERTY, "history_override");
        System.setProperty(Constants.ACTOR_PROPERTY, "bob");

        HistoryConfig config = HistoryConfig.load();

        assertEquals("mongodb+srv://cluster.example/test", config.getUri());
        assertEquals("override", config.getDatabase());
        assertEquals("history_override", config.getCollection());
        assertEquals("bob", config.getActor());
    }

    @Test
    public void testGettersAndSetters() {
        HistoryConfig config = new HistoryConfig();
        config.setUri("mongodb://localhost:27018");
        config.setDatabase("db");
        config.setCollection("col");
        config.setActor("actor");

        config.validate();

        assertEquals("mongodb://localhost:27018", config.getUri());
        assertEquals("db", config.getDatabase());
        assertEquals("col", config.getCollection());
        assertEquals("actor", config.getActor());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidUri() {
        new HistoryConfig("http://localhost:27017", "blockchain", "history", "system").validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankDatabase() {
        new HistoryConfig(Constants.DEFAULT_MONGO_URI, " ", "history", "system").validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankCollection() {
        new HistoryConfig(Constants.DEFAULT_MONGO_URI, "blockchain", null, "system").validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankActor() {
        new HistoryConfig(Constants.DEFAULT_MONGO_URI, "blockchain", "history", "  ").validate();
    }

    @Test(expected = ConfigException.class)
    public void testMissingConfigFile() {
        HistoryConfig.load("missing-history.properties");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEmptyConfigPath() {
        HistoryConfig.load("   ");
    }
}
