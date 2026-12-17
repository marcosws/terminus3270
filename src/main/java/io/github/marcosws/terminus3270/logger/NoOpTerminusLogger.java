package io.github.marcosws.terminus3270.logger;


/**
 * @author Marcos Willian de Souza
 * @version 1.1.0
 * @since 2026-12
 */
public final class NoOpTerminusLogger implements TerminusLogger {
	
	public static final TerminusLogger INSTANCE = new NoOpTerminusLogger();

	@Override
	public boolean isDebugEnabled() {
		return false;
	}

	@Override
	public void trace(String message, Object... args) {
	}

	@Override
	public void debug(String message, Object... args) {
	}

	@Override
	public void info(String message, Object... args) {
	}

	@Override
	public void warn(String message, Object... args) {
	}

	@Override
	public void error(String message, Object... args) {
	}

	@Override
	public void error(String message, Throwable throwable, Object... args) {
	}

}
