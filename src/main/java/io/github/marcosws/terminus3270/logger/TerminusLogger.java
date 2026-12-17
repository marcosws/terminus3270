package io.github.marcosws.terminus3270.logger;


/**
 * @author Marcos Willian de Souza
 * @version 1.1.0
 * @since 2026-12
 */
public interface TerminusLogger {
	
	boolean isDebugEnabled();

    void trace(String message, Object... args);

    void debug(String message, Object... args);

    void info(String message, Object... args);

    void warn(String message, Object... args);

    void error(String message, Object... args);

    void error(String message, Throwable throwable, Object... args);

}
