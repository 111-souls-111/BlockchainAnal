package ru.sfedu.blockchain.util;

import org.apache.log4j.Appender;
import org.apache.log4j.ConsoleAppender;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.Priority;

import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Управление уровнем консольного аппендера log4j.
 */
public final class LoggingConfigurator {

    private static final Logger log = Logger.getLogger(LoggingConfigurator.class);

    private static final String APP_LOGGER_NAME = "ru.sfedu.blockchain";

    private LoggingConfigurator() {
    }

    /**
     * Временно включает уровень DEBUG для консольного логгера приложения.
     *
     * @return область действия, при закрытии восстанавливающая прежние уровни логирования.
     */
    public static LoggingScope enableConsoleDebug() {
        Map<ConsoleAppender, Priority> previousLevels = new LinkedHashMap<>();
        collectConsoleAppenders(Logger.getLogger(APP_LOGGER_NAME), previousLevels);
        collectConsoleAppenders(Logger.getRootLogger(), previousLevels);
        for (ConsoleAppender appender : previousLevels.keySet()) {
            appender.setThreshold(Level.DEBUG);
        }
        log.debug("Console DEBUG logging enabled");
        return new DefaultLoggingScope(previousLevels);
    }

    private static void collectConsoleAppenders(Logger logger, Map<ConsoleAppender, Priority> target) {
        Enumeration<?> appenders = logger.getAllAppenders();
        while (appenders.hasMoreElements()) {
            Appender appender = (Appender) appenders.nextElement();
            if (appender instanceof ConsoleAppender && !target.containsKey(appender)) {
                target.put((ConsoleAppender) appender, ((ConsoleAppender) appender).getThreshold());
            }
        }
    }

    /**
     * Область действия временного включения DEBUG в консоли.
     */
    public interface LoggingScope extends AutoCloseable {

        /**
         * Восстанавливает уровни консольного логгера, действовавшие до включения DEBUG.
         */
        @Override
        void close();
    }

    /**
     * Реализация области действия с восстановлением уровней аппендеров.
     */
    private static final class DefaultLoggingScope implements LoggingScope {

        private final Map<ConsoleAppender, Priority> previousLevels;
        private boolean closed;

        private DefaultLoggingScope(Map<ConsoleAppender, Priority> previousLevels) {
            this.previousLevels = previousLevels;
        }

        /**
         * Восстанавливает уровни консольного логгера, действовавшие до включения DEBUG.
         */
        @Override
        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            for (Map.Entry<ConsoleAppender, Priority> entry : previousLevels.entrySet()) {
                entry.getKey().setThreshold(entry.getValue());
            }
        }
    }
}
