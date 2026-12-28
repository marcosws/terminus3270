package io.github.marcosws.terminus3270.viewer;

import io.github.marcosws.terminus3270.components.ScreenContent;
import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.exceptions.SessionAbortedException;
import io.github.marcosws.terminus3270.interfaces.IScreenContent;
import io.github.marcosws.terminus3270.logger.NoOpTerminusLogger;
import io.github.marcosws.terminus3270.logger.TerminusLogger;
import io.github.marcosws.terminus3270.viewer.ui.UIComponents;

/**
 * Abstract base coordinator bridging terminal automation subclasses (such as {@code S3270Emulator})
 * with the Swing {@link TerminalViewer}.
 * <p>
 * Manages viewer lifecycle ({@link #showViewer()}, {@link #updateScreenViewer()}, {@link #closeViewer()}),
 * script pause/resume synchronization ({@link #pauseScreenViewer()}), session abort tracking
 * ({@link #isAborted()}, {@link #markAborted()}), and protected handler hooks invoked by viewer actions.
 *
 * @author Marcos Willian de Souza
 * @version 1.1.0
 * @since 2026-04
 */
public abstract class ManagerViewerContent extends UIComponents implements IScreenContent {
	
	private final TerminusLogger logger;
	private final Object pauseLock = new Object();
	private TerminalViewer terminalViewer;
	private EmulatorMode emulatorMode;
	private boolean paused;
	private volatile boolean aborted;
	

	
	/**
	 * Returns the {@link EmulatorMode} configured for this emulator instance.
	 *
	 * @return the active {@link EmulatorMode}
	 */
	public EmulatorMode getEmulatorMode() {
		return emulatorMode;
	}

	/**
	 * Initializes the viewer coordinator with the given execution mode and logger.
	 *
	 * @param mode the execution mode ({@link EmulatorMode#HEADLESS_MODE} or {@link EmulatorMode#VIEWER_MODE})
	 * @param logger logger instance for viewer lifecycle and screen debug messages, or {@code null} for {@link NoOpTerminusLogger}
	 */
	public ManagerViewerContent(EmulatorMode mode, TerminusLogger logger) {
		this.emulatorMode = mode;
		this.logger = (logger != null) ? logger : NoOpTerminusLogger.INSTANCE;
	}
	
	/**
	 * Launches the {@link TerminalViewer} window when running in {@link EmulatorMode#VIEWER_MODE}.
	 */
	protected void showViewer() {
		if (emulatorMode == EmulatorMode.VIEWER_MODE) {
			terminalViewer = createTerminalViewer();
			terminalViewer.show();
			setStatus("Viewer ready");
		}
	}

	TerminalViewer createTerminalViewer() {
		return new TerminalViewer(
		        this::continueScreen,
		        this::handleSendTextFromViewer,
		        this::handleSendOnlyTextFromViewer,
		        this::handleGetCursorFromViewer,
		        this::handleGetPositionAfterFieldFromViewer, 
		        this::handleGetTextFromViewer,
		        this::handleGetTextByCursorFromViewer,
		        this::handleSendTextByPositionFromViewer,
		        this::handleKeyFromViewer,
		        this::handleSendCommandFromViewer,
		        this::handleAbortSessionFromViewer);
	}
	
	/**
	 * Handles the {@code Send Text By Field (Label)} action triggered from the viewer.
	 * Subclasses override this method to locate the label and type text into the target field.
	 *
	 * @param field the label text identifying the field
	 * @param text the text to send
	 * @param direction target offset direction relative to the label (e.g., {@code "Right Field"}, {@code "Left Field"}, {@code "Above Field"}, {@code "Below Field"})
	 */
	protected void handleSendTextFromViewer(String field, String text, String direction) {
	    // empty 
	}
	
	/**
	 * Handles the {@code Get Text} action triggered from the viewer.
	 * Subclasses override this method to extract text relative to the specified field label.
	 *
	 * @param field the label text identifying the field
	 * @param size the number of characters to extract
	 * @param direction direction relative to the label
	 * @return the extracted screen text
	 */
	protected String handleGetTextFromViewer(String field, int size, String direction) {
	    return "";
	}
	
	/**
	 * Handles terminal key presses triggered from {@code KeysDialog} in the viewer.
	 *
	 * @param keyName the key identifier (e.g., {@code "Enter"}, {@code "PF3"}, {@code "PA1"}, {@code "Up"})
	 */
	protected void handleKeyFromViewer(String keyName) {
	    // sobrescrito no S3270Emulator
	}
	
	/**
	 * Resolves the 1-based starting coordinates of a text/label on the screen for the viewer's {@code Get Position} action.
	 *
	 * @param fieldLabel the text to locate on the screen
	 * @return coordinates formatted as {@code "row,col"}
	 */
	protected String handleGetCursorFromViewer(String fieldLabel) {
	    return "0,0";
	}

	/**
	 * Reads text at explicit 1-based coordinates for the viewer's {@code Get Text From Position} action.
	 *
	 * @param row the 1-based starting row
	 * @param col the 1-based starting column
	 * @param size the number of characters to read
	 * @return the extracted screen text
	 */
	protected String handleGetTextByCursorFromViewer(Integer row, Integer col, Integer size) {
	    return "";
	}

	/**
	 * Handles session abort requests triggered from the viewer ({@code Abort Session} button or main window close).
	 */
	protected void handleAbortSessionFromViewer() {
	    // sobrescrito no S3270Emulator
	}
	
	/**
	 * Resolves the 1-based input coordinates immediately after a label for the viewer's {@code Get Position After Field} action.
	 *
	 * @param fieldLabel the label text identifying the field
	 * @return coordinates formatted as {@code "row,col"}
	 */
	protected String handleGetPositionAfterFieldFromViewer(String fieldLabel) {
	    return "0,0";
	}

	/**
	 * Moves the cursor to the specified 1-based coordinates and sends text for the viewer's {@code Send Text By Position} action.
	 *
	 * @param row the 1-based target row
	 * @param col the 1-based target column
	 * @param text the text to send
	 */
	protected void handleSendTextByPositionFromViewer(Integer row, Integer col, String text) {
	    // sobrescrito no S3270Emulator
	}

	/**
	 * Sends text at the current cursor position for the viewer's {@code Send Text} action.
	 *
	 * @param text the text to send
	 */
	protected void handleSendOnlyTextFromViewer(String text) {
		
	}

	/**
	 * Executes a raw {@code s3270} command triggered from the {@code Command} tab of the viewer.
	 *
	 * @param command the raw {@code s3270} command to execute
	 * @return the response returned by {@code s3270}
	 */
	protected String handleSendCommandFromViewer(String command) {
		return "";
	}
	
	/**
	 * Pauses the calling automation thread when running in {@link EmulatorMode#VIEWER_MODE}
	 * until the user clicks {@code Continue} or aborts the session in the viewer.
	 * In {@link EmulatorMode#HEADLESS_MODE}, logs a warning and returns immediately.
	 *
	 * @throws SessionAbortedException if the user aborts the session before or during the pause
	 * @throws IllegalStateException if the waiting thread is interrupted while paused
	 */
	protected final void pauseScreenViewer() {
		
		if (emulatorMode != EmulatorMode.VIEWER_MODE) {
			logger.warn("pauseScript() was called without a viewer; continuing execution");
			return;
		}
		
		// Se já foi abortado antes de pausar, não espera Continue
	    if (aborted) {
	    	throw new SessionAbortedException("Session aborted by user");
	    }
		
		synchronized (pauseLock) {
			paused = true;
			terminalViewer.setContinueEnabled(true);
			logger.info("Script paused; wainting for Continue in the Terminal Viewer");
			while(paused) {
				try {
					pauseLock.wait();
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					paused  = false;
					terminalViewer.setContinueEnabled(false);
					throw new IllegalStateException("Interrupted while wanting for Continue",e);
				}
			}
			if (terminalViewer != null) {
	            terminalViewer.setContinueEnabled(false);
	        }
		}
		
		// Saiu do pause porque o usuário abortou → interrompe o script
	    if (aborted) {
	        throw new SessionAbortedException("Session aborted by user");
	    }
		
	}
	
	void continueScreen() {
		synchronized (pauseLock) {
			if(!paused) {
				return;
			}
			paused = false;
			if (terminalViewer != null) {
				terminalViewer.setContinueEnabled(false);
			}
			pauseLock.notifyAll();
		}
	}
	
	/** Acorda a thread do script (Continue ou Abort). */
	private void releasePause() {
	    synchronized (pauseLock) {
	        paused = false;
	        if (terminalViewer != null) {
	            terminalViewer.setContinueEnabled(false);
	        }
	        pauseLock.notifyAll();
	    }
	}
	
	/**
	 * Refreshes the viewer screen in {@link EmulatorMode#VIEWER_MODE} or logs the current
	 * screen content at debug level in {@link EmulatorMode#HEADLESS_MODE}.
	 *
	 * @throws IllegalArgumentException if {@code emulatorMode} is an unsupported value
	 */
	protected void updateScreenViewer() {
		
		ScreenContent screenContent = this.getScreenContent();
		switch (emulatorMode) {
			case HEADLESS_MODE:
				logger.debug("[HEADLESS MODE] Current screen:\n{}", screenContent.getContent());
				break;
			case VIEWER_MODE:
				logger.debug("[VIEWER MODE] Current screen:\n{}", screenContent.getContent());
				this.terminalViewer.updateScreen(screenContent.getContent());
				break;
			default:
				throw new IllegalArgumentException("Emulator mode does not exist: " + emulatorMode);
		}
		
	}
	
	/**
	 * Releases any paused script thread and closes the {@link TerminalViewer} window if open.
	 */
	protected void closeViewer() {
		releasePause();
		if (terminalViewer != null) {
			terminalViewer.close();
			terminalViewer = null;
		}
	}
	
	/**
	 * Updates the viewer status bar message if the viewer is active.
	 *
	 * @param message the status text to display
	 */
	protected void setStatus(String message) {
	    if (terminalViewer != null) {
	        terminalViewer.getStatusBar().setStatus(message);
	    }
	}
	
	/**
	 * Indicates whether the user requested to abort the session from the viewer.
	 *
	 * @return {@code true} if the session was marked as aborted; {@code false} otherwise
	 */
	public boolean isAborted() {
	    return aborted;
	}

	/**
	 * Marks the session as aborted so any active or subsequent pause throws {@link SessionAbortedException}.
	 */
	protected void markAborted() {
	    aborted = true;
	}
	
}
