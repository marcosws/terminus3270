package io.github.marcosws.terminus3270.integration;


import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.integration.utils.Slf4jTerminusLogger;
import io.github.marcosws.terminus3270.logger.TerminusLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

/**
 * @author Marcos Willian de Souza
 * @version 1.1.0
 * @since 2026-12
 */
@DisplayName("S3270Session Integration SLF4J Logs Tests")
public class S3270EmulatorSlf4jIntegrationTest {
	
	private ListAppender<ILoggingEvent> logAppender;
    private Logger slf4jLogger;
    private TerminusLogger terminusLogger;

    @BeforeEach
    void setUp() {
        slf4jLogger = (Logger) LoggerFactory.getLogger(S3270EmulatorSlf4jIntegrationTest.class);
        slf4jLogger.setLevel(Level.TRACE);
        logAppender = new ListAppender<>();
        logAppender.start();
        slf4jLogger.addAppender(logAppender);

        terminusLogger = new Slf4jTerminusLogger(S3270EmulatorSlf4jIntegrationTest.class);
    }

    @AfterEach
    void tearDown() {
        slf4jLogger.detachAppender(logAppender);
        logAppender.stop();
    }

    @Test
    void shouldInheritSlf4jLoggerAndLogInfo() {
        try (S3270Session session = new S3270Session(List.of("cat"), Map.of(), terminusLogger)) {
            S3270Emulator emulator = new S3270Emulator(session);
            emulator.getSession();
            emulator.getPositionField("User ===> ", "User");
        }

        boolean hasInitLog = logAppender.list.stream()
                .anyMatch(e -> e.getLevel() == Level.INFO
                        && e.getFormattedMessage().contains("Initializing S3270Emulator with provided session"));

        boolean hasActionLog = logAppender.list.stream()
                .anyMatch(e -> e.getLevel() == Level.INFO
                        && e.getFormattedMessage().contains("Finding position of field 'User'"));

        assertTrue(hasInitLog, "Deveria registrar INFO ao inicializar o S3270Emulator");
        assertTrue(hasActionLog, "Deveria registrar INFO ao buscar posição de campo");
    }

    @Test
    void shouldLogWarnWhenSleepIsInterrupted() throws InterruptedException {
        try (S3270Session session = new S3270Session(List.of("cat"), Map.of(), terminusLogger)) {
            S3270Emulator emulator = new S3270Emulator(session);

            Thread caller = new Thread(() -> {
                Thread.currentThread().interrupt();
                emulator.sleep(500);
            });
            caller.start();
            caller.join(2000);
        }

        boolean hasWarnLog = logAppender.list.stream()
                .anyMatch(e -> e.getLevel() == Level.WARN
                        && e.getFormattedMessage().contains("Sleep interrupted"));

        assertTrue(hasWarnLog, "Deveria registrar WARN quando o sleep for interrompido");
    }

}
