package ru.sfedu.blockchain;

import org.apache.log4j.Appender;
import org.apache.log4j.ConsoleAppender;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.Priority;
import org.junit.Test;
import ru.sfedu.blockchain.util.LoggingConfigurator;

import java.util.Enumeration;

import static org.junit.Assert.assertEquals;

public class LoggingConfiguratorTest {

    @Test
    public void testEnableConsoleDebugPositive() {
        ConsoleAppender appender = consoleAppender();
        Priority before = appender.getThreshold();

        LoggingConfigurator.LoggingScope scope = LoggingConfigurator.enableConsoleDebug();
        try {
            assertEquals(Level.DEBUG, appender.getThreshold());
        } finally {
            scope.close();
        }

        assertEquals(before, appender.getThreshold());
    }

    @Test
    public void testCloseTwiceKeepsPreviousThreshold() {
        ConsoleAppender appender = consoleAppender();
        Priority before = appender.getThreshold();

        LoggingConfigurator.LoggingScope scope = LoggingConfigurator.enableConsoleDebug();
        scope.close();
        scope.close();

        assertEquals(before, appender.getThreshold());
    }

    @Test
    public void testVerboseFlagRestoresConsoleThreshold() {
        ConsoleAppender appender = consoleAppender();
        Priority before = appender.getThreshold();

        assertEquals(App.EXIT_SUCCESS, new App().run(new String[]{"--version", "--verbose"}));
        assertEquals(before, appender.getThreshold());

        assertEquals(App.EXIT_SUCCESS, new App().run(new String[]{"--version", "-v"}));
        assertEquals(before, appender.getThreshold());
    }

    private static ConsoleAppender consoleAppender() {
        Enumeration<?> appenders = Logger.getLogger("ru.sfedu.blockchain").getAllAppenders();
        while (appenders.hasMoreElements()) {
            Appender appender = (Appender) appenders.nextElement();
            if (appender instanceof ConsoleAppender) {
                return (ConsoleAppender) appender;
            }
        }
        throw new AssertionError("Console appender must be configured");
    }
}
