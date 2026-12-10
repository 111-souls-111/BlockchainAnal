package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.config.ConfigException;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DbPlatform;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class DatabaseConfigTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @After
    public void tearDown() {
        System.clearProperty(Constants.DB_PLATFORM_PROPERTY);
        System.clearProperty(Constants.DB_URL_PROPERTY);
        System.clearProperty(Constants.DB_USER_PROPERTY);
        System.clearProperty(Constants.DB_PASSWORD_PROPERTY);
    }

    private File configFile(String... lines) throws IOException {
        File file = temporaryFolder.newFile("db.properties");
        Files.write(file.toPath(), Arrays.asList(lines), StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void testLoadDefaultConfig() {
        DatabaseConfig config = DatabaseConfig.load();

        assertEquals(DbPlatform.POSTGRES, config.getPlatform());
        assertEquals("jdbc:postgresql://localhost:5432/blockchain", config.getUrl());
        assertEquals("blockchain", config.getUser());
        assertEquals("blockchain", config.getPassword());
        System.out.println("Конфигурация БД по умолчанию: " + config);
    }

    @Test
    public void testPlatformSwitchesFromConfigFile() throws IOException {
        File file = configFile(
                "settings.db.platform=h2",
                "settings.db.url=jdbc:h2:mem:switch",
                "settings.db.user=sa",
                "settings.db.password=");

        DatabaseConfig config = DatabaseConfig.load(file.getAbsolutePath());

        assertEquals(DbPlatform.H2, config.getPlatform());
        assertEquals("jdbc:h2:mem:switch", config.getUrl());
        assertEquals("sa", config.getUser());
    }

    @Test
    public void testJvmPropertyOverridesConfigFile() {
        System.setProperty(Constants.DB_PLATFORM_PROPERTY, "h2");
        System.setProperty(Constants.DB_URL_PROPERTY, "jdbc:h2:mem:override");

        DatabaseConfig config = DatabaseConfig.load();

        assertEquals(DbPlatform.H2, config.getPlatform());
        assertEquals("jdbc:h2:mem:override", config.getUrl());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUnsupportedPlatform() throws IOException {
        File file = configFile(
                "settings.db.platform=oracle",
                "settings.db.url=jdbc:oracle:thin:@localhost:1521:xe");

        DatabaseConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUrlDoesNotMatchPlatform() throws IOException {
        File file = configFile(
                "settings.db.platform=h2",
                "settings.db.url=jdbc:postgresql://localhost:5432/blockchain");

        DatabaseConfig.load(file.getAbsolutePath());
    }

    @Test
    public void testBlankPlatformFallsBackToDefault() throws IOException {
        File file = configFile(
                "settings.db.platform=   ",
                "settings.db.url=jdbc:postgresql://localhost:5432/blockchain");

        DatabaseConfig config = DatabaseConfig.load(file.getAbsolutePath());

        assertEquals(DbPlatform.POSTGRES, config.getPlatform());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testPlatformFromBlank() {
        DbPlatform.from("   ");
    }

    @Test(expected = ConfigException.class)
    public void testMissingConfigFile() {
        DatabaseConfig.load("missing-environment.properties");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEmptyConfigPath() {
        DatabaseConfig.load("   ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testValidateWithoutPlatform() {
        DatabaseConfig config = new DatabaseConfig();
        config.setUrl("jdbc:h2:mem:test");
        config.setUser("sa");

        config.validate();
    }

    @Test
    public void testPlatformFromString() {
        assertEquals(DbPlatform.POSTGRES, DbPlatform.from("postgres"));
        assertEquals(DbPlatform.H2, DbPlatform.from(" H2 "));
    }
}
