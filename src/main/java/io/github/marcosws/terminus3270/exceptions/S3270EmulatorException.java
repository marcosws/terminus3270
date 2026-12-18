package io.github.marcosws.terminus3270.exceptions;

/**
 * Runtime exception thrown when a high-level {@link io.github.marcosws.terminus3270.S3270Emulator}
 * operation fails (for example, a field label is not found or {@code waitForText} times out).
 */
public class S3270EmulatorException  extends RuntimeException {

	private static final long serialVersionUID = 1L;
	
	/**
	 * Creates a new exception with the specified detail message.
	 *
	 * @param message the detail message
	 */
	public S3270EmulatorException(String message) {
		super(message);
	}
	
	/**
	 * Creates a new exception with the specified detail message and cause.
	 *
	 * @param message the detail message
	 * @param cause the underlying cause
	 */
	public S3270EmulatorException(String message, Throwable cause) {
		super(message, cause);
	}

}
