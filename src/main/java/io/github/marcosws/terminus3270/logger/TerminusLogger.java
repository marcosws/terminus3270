package io.github.marcosws.terminus3270.logger;


/**
 * Framework-agnostic logging contract used across {@code terminus3270}.
 * <p>
 * Implement this interface to bridge library log events to any logging framework
 * (such as SLF4J, Log4j2, or {@code java.util.logging}), and pass the instance to
 * {@link io.github.marcosws.terminus3270.S3270Session}. Messages use {@code {}}
 * placeholders for positional arguments.
 *
 * @author Marcos Willian de Souza
 * @version 1.1.0
 * @since 2026-12
 */
public interface TerminusLogger {
	
	/**
	 * Indicates whether {@code DEBUG}-level logging is currently enabled.
	 *
	 * @return {@code true} if debug logging is enabled
	 */
	boolean isDebugEnabled();

	/**
	 * Logs a message at {@code TRACE} level.
	 *
	 * @param message the log message template
	 * @param args optional placeholder arguments
	 */
    void trace(String message, Object... args);

    /**
     * Logs a message at {@code DEBUG} level.
     *
     * @param message the log message template
     * @param args optional placeholder arguments
     */
    void debug(String message, Object... args);

    /**
     * Logs a message at {@code INFO} level.
     *
     * @param message the log message template
     * @param args optional placeholder arguments
     */
    void info(String message, Object... args);

    /**
     * Logs a message at {@code WARN} level.
     *
     * @param message the log message template
     * @param args optional placeholder arguments
     */
    void warn(String message, Object... args);

    /**
     * Logs a message at {@code ERROR} level.
     *
     * @param message the log message template
     * @param args optional placeholder arguments
     */
    void error(String message, Object... args);

    /**
     * Logs a message and associated {@link Throwable} at {@code ERROR} level.
     *
     * @param message the log message template
     * @param throwable the exception or error to log
     * @param args optional placeholder arguments
     */
    void error(String message, Throwable throwable, Object... args);

}
