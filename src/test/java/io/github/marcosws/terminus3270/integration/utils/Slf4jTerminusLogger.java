package io.github.marcosws.terminus3270.integration.utils;

import io.github.marcosws.terminus3270.logger.TerminusLogger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Slf4jTerminusLogger implements TerminusLogger {
	
	private final Logger delegate;

    public Slf4jTerminusLogger(Class<?> sourceClass) {
        this.delegate = LoggerFactory.getLogger(sourceClass);
    }

    @Override
    public boolean isDebugEnabled() {
        return delegate.isDebugEnabled();
    }

    @Override
    public void trace(String message, Object... args) {
        delegate.trace(message, args);
    }

    @Override
    public void debug(String message, Object... args) {
        delegate.debug(message, args);
    }

    @Override
    public void info(String message, Object... args) {
        delegate.info(message, args);
    }

    @Override
    public void warn(String message, Object... args) {
        delegate.warn(message, args);
    }

    @Override
    public void error(String message, Object... args) {
        delegate.error(message, args);
    }

    @Override
    public void error(String message, Throwable throwable, Object... args) {
        if (throwable != null && args != null && args.length > 0) {
            delegate.error(message, throwable);
        } else if (throwable != null) {
            delegate.error(message, throwable);
        } else {
            delegate.error(message, args);
        }
    }

}
