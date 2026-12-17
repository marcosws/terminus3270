package io.github.marcosws.terminus3270.integration;


import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.exceptions.S3270SessionException;
import io.github.marcosws.terminus3270.integration.utils.Slf4jTerminusLogger;
import io.github.marcosws.terminus3270.logger.TerminusLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;


/**
 * @author Marcos Willian de Souza
 * @version 1.1.0
 * @since 2026-12
 */
@DisplayName("S3270Session Integration SLF4J Logs Tests")
public class S3270SessionSlf4jIntegrationTest {
	
	private ListAppender<ILoggingEvent> logAppender;
    private Logger slf4jLogger;
    private TerminusLogger terminusLogger;

    @BeforeEach
    void setUp() {
        slf4jLogger = (Logger) LoggerFactory.getLogger(S3270SessionSlf4jIntegrationTest.class);
        slf4jLogger.setLevel(Level.TRACE);
        logAppender = new ListAppender<>();
        logAppender.start();
        slf4jLogger.addAppender(logAppender);

        terminusLogger = new Slf4jTerminusLogger(S3270SessionSlf4jIntegrationTest.class);
    }

    @AfterEach
    void tearDown() {
        slf4jLogger.detachAppender(logAppender);
        logAppender.stop();
    }

    @Test
    void shouldLogInfoOnInitAndClose() {
        try (S3270Session session = new S3270Session(List.of("cat"), Map.of(), terminusLogger)) {
            // inicializou e vai fechar no try-with-resources
        }

        List<ILoggingEvent> infoEvents = logAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .collect(Collectors.toList());

        assertTrue(infoEvents.stream().anyMatch(e -> e.getFormattedMessage().contains("Initializing s3270 session")));
        assertTrue(infoEvents.stream().anyMatch(e -> e.getFormattedMessage().contains("Closing s3270 session")));
        assertTrue(infoEvents.stream().anyMatch(e -> e.getFormattedMessage().contains("Shutting down executor service")));
    }

    @SuppressWarnings("resource")
	@Test
    void shouldLogErrorWhenProcessFailsToStart() {
    	S3270Session session;
    	
        session = new S3270Session(
                List.of("comando-inexistente-xyz-123"),
                Map.of(),
                terminusLogger
        );

        assertThrows(S3270SessionException.class, () -> session.connect("localhost", "23"));

        boolean hasErrorLog = logAppender.list.stream()
                .anyMatch(e -> e.getLevel() == Level.ERROR
                        && e.getFormattedMessage().contains("Error starting s3270 process"));

        assertTrue(hasErrorLog);
    }

    @Test
    void shouldLogErrorWhenCommandReturnsErrorLine() {
        // Primeira linha (connect) recebe "ok"; comandos seguintes recebem "error"
        String script = "read first; echo \"ok\"; while read line; do echo \"error\"; done";
        try (S3270Session session = new S3270Session(
                List.of("sh", "-c", script),
                Map.of(),
                terminusLogger
        )) {
            session.connect("localhost", "23");

            assertThrows(S3270SessionException.class, () -> session.sendCommand("Query(ConnectionState)"));

            boolean hasErrorLog = logAppender.list.stream()
                    .anyMatch(e -> e.getLevel() == Level.ERROR
                            && e.getFormattedMessage().contains("S3270 returned error for command"));

            assertTrue(hasErrorLog);
        }
    }

    @Test
    void shouldLogErrorOnCommandTimeout() {
        // Responde "ok" ao connect inicial e depois trava para forçar timeout no comando seguinte
        String script = "read line; echo \"ok\"; sleep 5";
        try (S3270Session session = new S3270Session(
                List.of("sh", "-c", script),
                Map.of(),
                terminusLogger
        )) {
            session.connect("localhost", "23");

            assertThrows(S3270SessionException.class, () -> session.sendCommand("AnyCommand", 100));

            boolean hasTimeoutError = logAppender.list.stream()
                    .anyMatch(e -> e.getLevel() == Level.ERROR
                            && e.getFormattedMessage().contains("Timeout reached for command"));

            assertTrue(hasTimeoutError);
        }
    }

    @SuppressWarnings("resource")
	@Test
    void shouldLogWarnWhenInterruptedDuringProcessWait() throws InterruptedException {
        // Responde "ok" ao connect inicial e depois ignora SIGTERM ficando bloqueado
        String script = "read line; echo \"ok\"; trap '' TERM; sleep 10";
        
        S3270Session session;
        
        session = new S3270Session(
                List.of("sh", "-c", script),
                Map.of(),
                terminusLogger
        );
        session.connect("localhost", "23");

        // 1. Valida o comportamento de timeout no sendCommand com timeout curto
        assertThrows(S3270SessionException.class, () -> session.sendCommand("AnyCommand", 100));

        // Cria uma nova sessão bloqueada para testar a interrupção durante o close()
        S3270Session blockedSession = new S3270Session(
                List.of("sh", "-c", "read line; echo \"ok\"; trap '' TERM; sleep 10"),
                Map.of(),
                terminusLogger
        );
        blockedSession.connect("localhost", "23");

        Thread caller = new Thread(() -> {
            Thread.currentThread().interrupt();
            blockedSession.close();
        });
        caller.start();
        caller.join(3000);

        boolean hasWarnLog = logAppender.list.stream()
                .anyMatch(e -> e.getLevel() == Level.WARN
                        && e.getFormattedMessage().contains("Process did not terminate gracefully"));

        boolean hasInfoCloseLog = logAppender.list.stream()
                .anyMatch(e -> e.getLevel() == Level.INFO
                        && e.getFormattedMessage().contains("Closing s3270 session"));

        assertTrue(hasInfoCloseLog, "Deveria registrar o log INFO ao fechar a sessão");
        assertTrue(hasWarnLog, "Deveria registrar o log WARN quando o waitFor é interrompido");
    }

}
