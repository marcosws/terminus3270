package io.github.marcosws.terminus3270;

import java.util.Optional;

import io.github.marcosws.terminus3270.components.CursorPosition;
import io.github.marcosws.terminus3270.components.ScreenContent;
import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.enums.PAKey;
import io.github.marcosws.terminus3270.enums.PFKey;
import io.github.marcosws.terminus3270.enums.WaitType;
import io.github.marcosws.terminus3270.exceptions.S3270EmulatorException;
import io.github.marcosws.terminus3270.interfaces.IControlListener;
import io.github.marcosws.terminus3270.logger.NoOpTerminusLogger;
import io.github.marcosws.terminus3270.logger.TerminusLogger;
import io.github.marcosws.terminus3270.viewer.ManagerViewerContent;

/**
 * S3270Emulator provides high-level methods to automate and interact with an IBM 3270 terminal session.
 * It uses an instance of {@link S3270Session} to send commands and receive responses from the host,
 * abstracting low-level s3270 protocol details into operations for screen reading, field detection,
 * text entry, cursor navigation, special keys, and event waiting.
 *
 * @author Marcos Willian de Souza
 * @version 1.0.2
 * @since 2026-04
 */
public class S3270Emulator extends ManagerViewerContent implements IControlListener {
	
    private final TerminusLogger logger;
	
	private S3270Session session;

	/**
	 * Creates a new emulator instance in {@link EmulatorMode#HEADLESS_MODE} using the supplied session.
	 *
	 * @param session an initialized {@link S3270Session} instance
	 */
	public S3270Emulator(S3270Session session) {
		super(EmulatorMode.HEADLESS_MODE, session.getLogger());
		this.logger = resolveLogger(session);
		logger.info("Initializing S3270Emulator with provided session");
		this.session = session;
		this.session.addCloseListener(this);
	}
	
	/**
	 * Creates a new emulator instance using the supplied session and emulator mode.
	 * When {@link EmulatorMode#VIEWER_MODE} is selected, the interactive Terminal Viewer window is opened.
	 *
	 * @param session an initialized {@link S3270Session} instance
	 * @param emulatorMode the execution mode ({@link EmulatorMode#HEADLESS_MODE} or {@link EmulatorMode#VIEWER_MODE})
	 */
	public S3270Emulator(S3270Session session, EmulatorMode emulatorMode) {
		super(emulatorMode, resolveLogger(session));
		this.logger = session.getLogger();
		logger.info("Initializing S3270Emulator with provided session, Emulator Mode: {}", emulatorMode.name());
		this.session = session;
		this.session.addCloseListener(this);
		this.showViewer();
	}
	
	private static TerminusLogger resolveLogger(S3270Session session) {
	    if (session == null || session.getLogger() == null) {
	        return NoOpTerminusLogger.INSTANCE;
	    }
	    return session.getLogger();
	}
	
	/**
	 * Returns the {@link S3270Session} associated with this emulator.
	 *
	 * @return the current {@link S3270Session} instance
	 */
	public S3270Session getSession() {
		logger.info("Retrieving the current S3270Session");
		return session;
	}
	
	/**
	 * Pauses script execution when running in {@link EmulatorMode#VIEWER_MODE} until the user
	 * clicks Continue in the Terminal Viewer.
	 * In {@link EmulatorMode#HEADLESS_MODE}, logs a warning and returns immediately.
	 *
	 * @throws io.github.marcosws.terminus3270.exceptions.SessionAbortedException if the user aborts the session from the viewer
	 */
	public void pauseScript() {
		logger.info("Pausing script execution");
		pauseScreenViewer();
	}
	
	
	/**
	 * Gets the current screen from the host in ASCII format using {@code Ascii()}.
	 * The method retries up to 10 times, waiting 150 ms between attempts, until the response
	 * contains non-blank screen content beyond the trailing s3270 status lines.
	 *
	 * @return raw response returned by s3270 for the {@code Ascii()} command
	 */
	public String asciiScreen() {
		
		logger.info("Getting ASCII screen from the host with retry mechanism");
		int retries = 10; 
		String screen = "";
		String rawScreen = "";

		while (retries-- > 0) {
		    rawScreen = session.sendCommand("Ascii()"); 
		    String[] lines = rawScreen.split("\n");
		    StringBuilder sb = new StringBuilder();

		    int limit = Math.max(0, lines.length - 2);
		    for (int i = 0; i < limit; i++) {
		        String line = lines[i].trim();
		        if (!line.isBlank() && !line.equals("data:")) { 
		            sb.append(line).append("\n");
		        }
		    }

		    screen = sb.toString().trim();

		    if (!screen.isBlank()) { 
		        break;
		    }
		    sleep(150); 
		}
		this.updateScreenViewer();
	    return rawScreen;
		
	}
	
	/**
	 * Gets the current screen from the host in ASCII format as a {@link ScreenContent} object,
	 * removing {@code data:} prefixes and the last two s3270 control lines without retrying.
	 *
	 * @return current screen wrapped in a {@link ScreenContent} object
	 */
	public ScreenContent getScreen() {
		
		logger.info("Getting ASCII screen from the host without retry mechanism");
		StringBuilder screen = new StringBuilder();
		String rawScreen = session.sendCommand("Ascii()"); // pega a tela atual

	   int limit = Math.max(0, rawScreen.split("\n").length - 2); // ignora últimas 2 linhas
	    for (int i = 0; i < limit; i++) {
	        String line = rawScreen.split("\n")[i];
	        screen.append(line.replace("data:", "")).append("\n");

	    }
	    
	    return new ScreenContent(screen.toString());
		
	}
	    
	/**
	 * Finds the 1-based input position immediately after a label on the screen.
	 * Searches each line for the label and computes the column as
	 * {@code indexOf(field) + field.length() + 1}.
	 *
	 * @param screen the current screen content in ASCII format
	 * @param field the text of the label that identifies the field
	 * @return an {@link Optional} containing the 1-based {@link CursorPosition} after the label,
	 * or {@link Optional#empty()} if not found
	 */
	public Optional<CursorPosition> getPositionField(String screen, String field) {

		logger.info("Finding position of field '{}' in the screen", field);
	    String[] lines = screen.split("\n");
	    
	    for (int i = 0; i < lines.length; i++) {
	        int col = lines[i].indexOf(field);

	        if (col >= 0) {
	            int row = i + 1;
	            int column = col + field.length() + 1;
	            return Optional.of(new CursorPosition(row, column));
	        }
	    }

	    return Optional.empty();
	}
	
	/**
	 * Finds the 1-based input position immediately after a label in a {@link ScreenContent} object.
	 *
	 * @param screen a {@link ScreenContent} object representing the current screen
	 * @param field the text of the label that identifies the field
	 * @return an {@link Optional} containing the 1-based {@link CursorPosition} after the label,
	 * or {@link Optional#empty()} if not found
	 */
	public Optional<CursorPosition> getPositionField(ScreenContent screen, String field) {
		return getPositionField(screen.getContent(), field);
	}

 	/**
	 * Returns the 1-based starting position (row and column) of the given text on the screen.
 	 * <p>
	 * Unlike {@link #getPositionField(String, String)}, which returns the position
	 * <em>after</em> the label (suitable for typing into an input field), this method
	 * returns the position where the matched text <em>begins</em> (1-based).
	 * <p>
	 * Example: for text {@code "FAKE3270 v2.1 - SIMULADOR MAINFRAME"} found at
	 * index 3 of line 0, returns {@code CursorPosition(1, 4)}.
	 *
	 * @param screen the current screen content in ASCII format
	 * @param field the text to locate on the screen
	 * @return an {@link Optional} containing the 1-based starting {@link CursorPosition},
	 * or {@link Optional#empty()} if not found
 	 */
	public Optional<CursorPosition> getPositionStartField(String screen, String field) {
		logger.info("Finding start position of text '{}' in the screen", field);
		String[] lines = screen.split("\n");

		for (int i = 0; i < lines.length; i++) {
			// Strip optional "data:" prefix that may remain from Ascii() output
			String line = lines[i].startsWith("data:") ? lines[i].substring(5) : lines[i];
			int col = line.indexOf(field);
			if (col >= 0) {
				int row = i + 1;
				int column = col + 1; // 1-based column where the text starts
				return Optional.of(new CursorPosition(row, column));
			}
		}

		return Optional.empty();
	}

 	/**
	 * Returns the 1-based starting position (row and column) of the given text in a {@link ScreenContent} object.
	 *
	 * @param screen a {@link ScreenContent} object representing the current screen
	 * @param field the text to locate on the screen
	 * @return an {@link Optional} containing the 1-based starting {@link CursorPosition},
	 * or {@link Optional#empty()} if not found
 	 */
	public Optional<CursorPosition> getPositionStartField(ScreenContent screen, String field) {
		return getPositionStartField(screen.getContent(), field);
	}

	/**
	 * Sends text to a field identified by its label. Retrieves the current screen, locates the
	 * field position after the label, moves the cursor there, and sends the text.
	 *
	 * @param label the text of the label that identifies the input field
	 * @param text the text to send to the field
	 * @return the response from s3270 for the move and string commands
	 * @throws S3270EmulatorException if the label is not found on the screen
	 */
	public String sendTextByLabel(String label, String text) {

		logger.info("Sending text '{}' to field '{}' identified by label", text, label);
	    String screen = asciiScreen().replace("data:", "");
	    Optional<CursorPosition> posOpt = getPositionField(screen, label);
	    if (posOpt.isEmpty()) {
	        throw new S3270EmulatorException(
	            "Field '" + label + "' not found in screen."
	        );
	    }
	    CursorPosition pos = posOpt.get();
	    int row = pos.getRow();
	    int col = pos.getCol();
	    return moveAndSendString(row, col, text);
	}
	
	/**
	 * Sends text to a field identified by its label using specified row and column offsets.
	 *
	 * @param label the text of the label that identifies the input field
	 * @param text the text to send to the field
	 * @param offsetRow the row offset from the label position (positive for down, negative for up)
	 * @param offsetCol the column offset from the label position (positive for right, negative for left)
	 * @return the response from s3270 for the move and string commands
	 * @throws S3270EmulatorException if the label is not found on the screen
	 */
	public String sendTextByLabel(String label, String text, int offsetRow, int offsetCol) {

		
		logger.info("Sending text '{}' to field '{}' identified by label with offsets (row: {}, col: {})", text, label, offsetRow, offsetCol);
		String screen = asciiScreen().replaceAll("data:", "");
		
		Optional<CursorPosition> posOpt = getPositionField(screen, label);
		
	    if (posOpt.isEmpty()) {
	        throw new S3270EmulatorException(
	            "Field '" + label + "' not found in screen."
	        );
	    }
	    
	    CursorPosition pos = posOpt.get();
		
		int targetRow = (offsetRow >= 0 ? Math.abs(pos.getRow() - 1) + Math.abs(offsetRow) : Math.abs(pos.getRow() - 1) - Math.abs(offsetRow));
		int targetCol = (offsetCol >= 0 ? Math.abs(pos.getCol() - 1) + Math.abs(offsetCol) : Math.abs(pos.getCol() - 1) - (label.length() + Math.abs(offsetCol)));

		return moveAndSendString(targetRow, targetCol, text);
		
	}
	
	/**
	 * Moves the cursor to the specified 1-based position and sends the given text.
	 *
	 * @param row the 1-based target row
	 * @param col the 1-based target column
	 * @param text the text to send at the target position
	 * @return the combined response from s3270 for the move and string commands
	 */
	public String moveAndSendString(int row, int col, String text) {
		
		logger.info("Moving cursor to position (row: {}, col: {}) and sending text '{}'", row, col, text);
		StringBuilder returnCommand = new StringBuilder();
		returnCommand.append("\n");
		returnCommand.append(moveCursor(row - 1, col - 1)).append("\n");
		returnCommand.append(sendString(text));
		return returnCommand.toString();
		
	}
	
	
	/**
	 * Waits for a specific terminal event defined by {@link WaitType} using a default timeout of 30 seconds.
	 *
	 * @param waitType the type of wait condition to apply
	 * @return the response from s3270 for the {@code Wait} command
	 */
	public String waitFor(WaitType waitType) {
		logger.info("Waiting for event of type '{}'", waitType.getValue());
		String command = session.sendCommand("Wait(" + waitType.getValue() + ")", 30000); // espera até 30 segundos por padrão
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Waits for a specific terminal event defined by {@link WaitType} up to the given timeout in seconds.
	 *
	 * @param waitType the type of wait condition to apply
	 * @param seconds the maximum time in seconds to wait for the event
	 * @return the response from s3270 for the {@code Wait} command
	 */
	public String waitFor(WaitType waitType, int seconds) {
		logger.info("Waiting for event of type '{}' with timeout of {} seconds", waitType.getValue(), seconds);
		String command = session.sendCommand("Wait(" + seconds + "," + waitType.getValue() + ")");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Waits for a specific terminal event defined by {@link WaitType} up to the given timeout in seconds.
	 *
	 * @param waitType the type of wait condition to apply
	 * @param seconds the maximum time in seconds to wait for the event
	 * @return the response from s3270 for the {@code Wait} command
	 */
	public String waitFor(WaitType waitType, long seconds) {
		logger.info("Waiting for event of type '{}' with timeout of {} seconds", waitType.getValue(), seconds);
		String command = session.sendCommand("Wait(" + seconds + "," + waitType.getValue() + ")");
		this.updateScreenViewer();
		return command;
		
	}
	
	/**
	 * Waits for the specified number of seconds using {@code Wait(seconds,Seconds)}.
	 *
	 * @param seconds the number of seconds to wait
	 * @return the response from s3270 for the {@code Wait} command
	 */
	public String waitSeconds(long seconds) {
		logger.info("Waiting for {} seconds", seconds);
		String command = session.sendCommand("Wait(" + seconds + ",Seconds)");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Waits for the specified number of seconds using {@code Wait(seconds,Seconds)}.
	 *
	 * @param seconds the number of seconds to wait
	 * @return the response from s3270 for the {@code Wait} command
	 */
	public String waitSeconds(int seconds) {
		logger.info("Waiting for {} seconds", seconds);
		String command =  session.sendCommand("Wait(" + seconds + ",Seconds)");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Repeatedly checks the screen until the specified text appears or the timeout expires.
	 *
	 * @param text the text to wait for on the screen
	 * @param timeoutMillis the maximum time in milliseconds to wait for the text
	 * @throws S3270EmulatorException if the timeout expires before the text appears
	 */
	public void waitForText(String text, int timeoutMillis) {

		logger.info("Waiting for text '{}' to appear on the screen with timeout of {} milliseconds", text, timeoutMillis);
	    long start = System.currentTimeMillis();
	    while (System.currentTimeMillis() - start < timeoutMillis) {
	    	
	        if (asciiScreen()
	        		.replaceFirst("ok\\s*$","")
					.replaceFirst("error\\s*$","")
					.contains(text)) {
	            return;
	        }
	        sleep(200);
	    }
	    throw new S3270EmulatorException("Timeout waiting for text: " + text);
	}
		
	/**
	 * Moves the cursor to the specified row and column via {@code MoveCursor(row,col)}.
	 *
	 * @param row the target row
	 * @param col the target column
	 * @return the response from s3270 for the {@code MoveCursor} command
	 */
	public String moveCursor(int row, int col) {
		logger.info("Moving cursor to position (row: {}, col: {})", row, col);
		String command = session.sendCommand("MoveCursor(" + row + "," + col + ")");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Moves the cursor to the position defined by a {@link CursorPosition} object via {@code MoveCursor(row,col)}.
	 *
	 * @param position a {@link CursorPosition} containing the target row and column
	 * @return the response from s3270 for the {@code MoveCursor} command
	 */
	public String moveCursor(CursorPosition position) {
		logger.info("Moving cursor to position (row: {}, col: {})", position.getRow(), position.getCol());
		String command = session.sendCommand("MoveCursor(" + position.getRow() + "," + position.getCol() + ")");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Moves the cursor to the next editable field on the screen using {@code Tab()}.
	 *
	 * @return the response from s3270 for the {@code Tab} command
	 */
	public String tab() {
		logger.info("Moving cursor to the next editable field using Tab()");
		String command =  session.sendCommand("Tab()");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Moves the cursor to the home position of the screen using {@code Home()}.
	 *
	 * @return the response from s3270 for the {@code Home} command
	 */
	public String home() {
		logger.info("Moving cursor to the first position of the screen using Home()");
		String command = session.sendCommand("Home()");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Sends the specified text at the current cursor position using {@code String("text")}.
	 *
	 * @param text the text to send at the current cursor position
	 * @return the response from s3270 for the {@code String} command
	 */
	public String sendString(String text) {
		logger.info("Sending text '{}' at the current cursor position", text);
		String command = session.sendCommand("String(\"" + text + "\")");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Deletes the content of the field containing the cursor using {@code DeleteField}.
	 *
	 * @return the response from s3270 for the {@code DeleteField} command
	 */
	public String deleteField() {
		logger.info("Deleting the content of the current field using DeleteField()");
		String command = session.sendCommand("DeleteField");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Erases all characters from the current cursor position to the end of the field/line using {@code EraseEOF}.
	 *
	 * @return the response from s3270 for the {@code EraseEOF} command
	 */
	public String eraseEOF() {
		logger.info("Erasing from the current position to the end of the line using EraseEOF()");
		String command = session.sendCommand("EraseEOF");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Erases all unprotected input fields on the screen using {@code EraseInput}.
	 *
	 * @return the response from s3270 for the {@code EraseInput} command
	 */
	public String eraseInput() {
		logger.info("Erasing from the current position to the end of the field using EraseInput()");
		String command = session.sendCommand("EraseInput");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Sends the {@code Reset} command to unlock the keyboard or reset error states.
	 *
	 * @return the response from s3270 for the {@code Reset} command
	 */
	public String reset() {
		logger.info("Resetting the screen using Reset()");
		String command = session.sendCommand("Reset");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Simulates pressing the Enter key using {@code Enter}.
	 *
	 * @return the response from s3270 for the {@code Enter} command
	 */
	public String enter() {
		logger.info("Pressing the Enter key using Enter()");
		String command = session.sendCommand("Enter");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Presses a Program Function (PF) key (PF1–PF24) using {@code PF(n)}.
	 *
	 * @param pfKey the PF key to press, represented by {@link PFKey}
	 * @return the response from s3270 for the {@code PF} command
	 */
	public String pressPF(PFKey pfKey) {
		logger.info("Pressing the PF{} key using PF({})", pfKey.getValue(), pfKey.getValue());
		String command = session.sendCommand("PF(" + pfKey.getValue() + ")");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Presses a Program Attention (PA) key (PA1–PA3) using {@code PA(n)}.
	 *
	 * @param paKey the PA key to press, represented by {@link PAKey}
	 * @return the response from s3270 for the {@code PA} command
	 */
	public String pressPA(PAKey paKey) {
		logger.info("Pressing the PA{} key using PA({})", paKey.getValue(), paKey.getValue());
		String command = session.sendCommand("PA(" + paKey.getValue() + ")");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Clears the terminal screen using {@code Clear()}.
	 *
	 * @return the response from s3270 for the {@code Clear} command
	 */
	public String clear() {
		logger.info("Clearing the entire screen using Clear()");
		String command = session.sendCommand("Clear()");
		this.updateScreenViewer();
		return command;
	}
		
	/**
	 * Presses the Backspace key using {@code Backspace()}, moving the cursor one position left.
	 *
	 * @return the response from s3270 for the {@code Backspace} command
	 */
	public String backspace() {
		logger.info("Pressing the Backspace key using Backspace()");
		String command = session.sendCommand("Backspace()");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Moves the cursor one row up using {@code Up()}.
	 *
	 * @return the response from s3270 for the {@code Up} command
	 */
	public String up() {
		logger.info("Pressing the Backspace key using Up()");
		String command = session.sendCommand("Up()");
		this.updateScreenViewer();
		return command;
	}
	
	
	/**
	 * Moves the cursor one row down using {@code Down()}.
	 *
	 * @return the response from s3270 for the {@code Down} command
	 */
	public String down() {
		logger.info("Pressing the Backspace key using Down()");
		String command = session.sendCommand("Down()");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Moves the cursor one column left using {@code Left()}.
	 *
	 * @return the response from s3270 for the {@code Left} command
	 */
	public String left() {
		logger.info("Pressing the Backspace key using Left()");
		String command = session.sendCommand("Left()");
		this.updateScreenViewer();
		return command;
	}
	
	/**
	 * Moves the cursor one column right using {@code Right()}.
	 *
	 * @return the response from s3270 for the {@code Right} command
	 */
	public String right() {
		logger.info("Pressing the Backspace key using Right()");
		String command = session.sendCommand("Right()");
		this.updateScreenViewer();
		return command;
	}
	
		
	/**
	 * Pauses the current thread for the specified number of milliseconds.
	 * If the thread is interrupted while sleeping, its interrupted status is restored.
	 *
	 * @param millis the duration to sleep in milliseconds
	 */
	public void sleep(int millis) {
		logger.info("Sleeping for {} milliseconds", millis);
		try {
			Thread.sleep(millis);
		} 
		catch (InterruptedException e) {
			logger.warn("Sleep interrupted", e);
			Thread.currentThread().interrupt();
		}
	}
	
	/**
	 * Extracts up to {@code sizeText} characters from the screen starting at the given 1-based {@link CursorPosition}.
	 * Returns an empty string if {@code position} is {@code null}, {@code sizeText <= 0},
	 * or the position falls outside the screen bounds.
	 * <p>
	 * Example: if line 5 contains {@code "Username: user123"}, calling
	 * {@code getText(new CursorPosition(5, 11), 7)} returns {@code "user123"}.
	 *
	 * @param position the 1-based starting position (row and column)
	 * @param sizeText the maximum number of characters to read
	 * @return the extracted text, or {@code ""} if out of bounds or invalid
	 */
	public String getText(CursorPosition position, int sizeText) {
		if (position == null || sizeText <= 0) {
			this.updateScreenViewer();
			return "";
		}

		logger.info("Getting text from the screen starting from position (row: {}, col: {}) with size {}", position.getRow(), position.getCol(), sizeText);
		String screen = asciiScreen().replaceFirst("ok\\s*$","").replaceFirst("error\\s*$","");
		String[] lines = screen.split("\\n");
		
		for (int i = 0; i < lines.length; i++) {
			if (lines[i].startsWith("data:")) {
				lines[i] = lines[i].substring(5);
			}
		}
		if (position.getRow() < 1 || position.getRow() > lines.length) {
			this.updateScreenViewer();
			return "";
		}
		String line = lines[position.getRow() - 1];
		int start = Math.max(0, position.getCol() - 1);
		if (start >= line.length()) {
			this.updateScreenViewer();
			return "";
		}
		int end = Math.min(line.length(), start + sizeText);
		this.updateScreenViewer();
		return line.substring(start, end);
	}
	
	/**
	 * Extracts up to {@code sizeTest} characters from the screen starting at the given 1-based row and column.
	 *
	 * @param row the 1-based starting row
	 * @param col the 1-based starting column
	 * @param sizeTest the maximum number of characters to read
	 * @return the extracted text, or {@code ""} if out of bounds or invalid
	 */
	public String getText(int row, int col, int sizeTest) {
		CursorPosition cursorPosition = new CursorPosition(row, col);
		return getText(cursorPosition, sizeTest);
	}
	
	
	/**
	 * Extracts text immediately following a field identified by its label.
	 *
	 * @param field the text of the label that identifies the field
	 * @param sizeText the maximum number of characters to extract
	 * @return the extracted text after the label
	 * @throws S3270EmulatorException if the label is not found on the screen
	 */
	public String getTextFromField(String field, int sizeText) {
		logger.info("Getting text from the screen based on field '{}' with size {}", field, sizeText);
		CursorPosition position;
		Optional<CursorPosition> posOpt = getPositionStartField(asciiScreen().replaceFirst("ok\\s*$","").replaceFirst("error\\s*$",""), field);
		if(posOpt.isPresent()) 
			position = new CursorPosition(posOpt.get().getRow(), posOpt.get().getCol() + field.length() + 1);
		else
			throw new S3270EmulatorException("Field '" + field + "' not found in screen.");
		return getText(position, sizeText);
	}
	
	/**
	 * Extracts text located immediately before a field identified by its label.
	 *
	 * @param field the text of the label that identifies the field
	 * @param sizeText the number of characters to extract before the label
	 * @return the extracted text before the label
	 * @throws S3270EmulatorException if the label is not found on the screen
	 */
	public String getTextBeforeField(String field, int sizeText) {
		logger.info("Getting text from the screen before field '{}' with size {}", field, sizeText);

		Optional<CursorPosition> posOpt = getPositionStartField(asciiScreen().replaceFirst("ok\\s*$","").replaceFirst("error\\s*$",""), field);
		if (posOpt.isEmpty()) {
			throw new S3270EmulatorException("Field '" + field + "' not found in screen.");
		}

		CursorPosition position = posOpt.get();

		// Início do texto imediatamente antes do campo
		int newCol = position.getCol() - sizeText;
		if (newCol < 1) {
			newCol = 1;
		}

		return getText(new CursorPosition(position.getRow(), newCol), sizeText);
	}
	
	
	/**
	 * Extracts text located below a field identified by its label, starting at the same column
	 * and offset downward by {@code Math.abs(offsetRow)} rows.
	 * <p>
	 * Example: calling {@code getTextBelowField("Username:", 10, 2)} reads up to 10 characters
	 * two rows below {@code "Username:"}.
	 *
	 * @param field the text of the label that identifies the field
	 * @param sizeText the maximum number of characters to extract
	 * @param offsetRow the number of rows below the label
	 * @return the extracted text below the label
	 * @throws S3270EmulatorException if the label is not found on the screen
	 */
	public String getTextBelowField(String field, int sizeText, int offsetRow) {
		logger.info("Getting text from the screen below field '{}' with size {} and row offset {}", field, sizeText, offsetRow);
		Optional<CursorPosition> posOpt = getPositionStartField(asciiScreen().replaceFirst("ok\\s*$","").replaceFirst("error\\s*$",""), field);
		if (posOpt.isEmpty()) {
			throw new S3270EmulatorException("Field '" + field + "' not found in screen.");
		}

		CursorPosition position = posOpt.get();
		int newRow = position.getRow() + Math.abs(offsetRow);
		int newCol = position.getCol();
		return getText(new CursorPosition(newRow, newCol), sizeText);
	}
	
	/**
	 * Extracts text located above a field identified by its label, starting at the same column
	 * and offset upward by {@code Math.abs(offsetRow)} rows.
	 * <p>
	 * Example: calling {@code getTextAboveField("Username:", 10, 2)} reads up to 10 characters
	 * two rows above {@code "Username:"}.
	 *
	 * @param field the text of the label that identifies the field
	 * @param sizeText the maximum number of characters to extract
	 * @param offsetRow the number of rows above the label
	 * @return the extracted text above the label
	 * @throws S3270EmulatorException if the label is not found on the screen
	 */
	public String getTextAboveField(String field, int sizeText, int offsetRow) {
		logger.info("Getting text from the screen above field '{}' with size {} and row offset {}", field, sizeText, offsetRow);

		Optional<CursorPosition> posOpt = getPositionStartField(asciiScreen().replaceFirst("ok\\s*$","").replaceFirst("error\\s*$",""), field);
		if (posOpt.isEmpty()) {
			throw new S3270EmulatorException("Field '" + field + "' not found in screen.");
		}
			
		CursorPosition position = posOpt.get();
		int newRow = Math.abs(position.getRow() - Math.abs(offsetRow));
		int newCol = position.getCol(); // já é a coluna inicial do texto

		return getText(new CursorPosition(newRow, newCol), sizeText);
	}
	
	
	/**
	 * Sends a raw command directly to the underlying {@link S3270Session} and refreshes the viewer.
	 *
	 * @param command the raw s3270 command to execute
	 * @return the response from s3270 for the command
	 */
	public String sendCommand(String command) {
		logger.info("Send command: {}", command);
		String commandResult = session.sendCommand(command);
		this.updateScreenViewer();
		return commandResult;
	}
	

	@Override
	public ScreenContent getScreenContent() {
		return getScreen();
	}
	
    @Override
    public void onClose() {
        this.closeViewer();
    }
    
    /* === Handles Methods ======================================================================================== */
    
    
    @Override
    protected void handleSendTextFromViewer(String field, String text, String direction) {
        logger.info("Viewer SendText → field='{}', text='{}', direction='{}'", field, text, direction);

        switch (direction) {
            case "Right Field":
                sendTextByLabel(field, text);
                break;
            case "Left Field":
                sendTextByLabel(field, text, 0, -1);
                break;
            case "Above Field":
                sendTextByLabel(field, text, -1, 0);
                break;
            case "Below Field":
                sendTextByLabel(field, text, 1, 0);
                break;
            default:
                sendTextByLabel(field, text);
        }
    }

    @Override
    protected String handleGetTextFromViewer(String field, int size, String direction) {
        logger.info("Viewer GetText → field='{}', size={}, direction='{}'", field, size, direction);

        switch (direction) {
            case "Right Field":
                return getTextFromField(field, size);

            case "Left Field":
                return getTextBeforeField(field, size);

            case "Above Field":
                return getTextAboveField(field, size, 1);

            case "Below Field":
                return getTextBelowField(field, size, 1);

            default:
                return getTextFromField(field, size);
        }
    }
    
    @Override
    protected void handleKeyFromViewer(String keyName) {
        logger.info("Viewer key pressed: {}", keyName);
        setStatus("Sending " + keyName + "...");

        switch (keyName) {
            case "Enter"        : enter(); break;
            case "Tab"          : tab(); break;
            case "Home"         : home(); break;
            case "Backspace"    : backspace(); break;
            case "Clear"        : clear(); break;
            case "Reset"        : reset(); break;
            case "Delete Field" : deleteField(); break;
            case "Erase EOF"    : eraseEOF(); break;
            case "Erase Input"  : eraseInput(); break;
            case "Up"           : up(); break;
            case "Down"         : down(); break;
            case "Left"         : left(); break;
            case "Right"        : right(); break;

            // PF1 .. PF24
            case "PF1"  : pressPF(PFKey.PF1); break;
            case "PF2"  : pressPF(PFKey.PF2); break;
            case "PF3"  : pressPF(PFKey.PF3); break;
            case "PF4"  : pressPF(PFKey.PF4); break;
            case "PF5"  : pressPF(PFKey.PF5); break;
            case "PF6"  : pressPF(PFKey.PF6); break;
            case "PF7"  : pressPF(PFKey.PF7); break;
            case "PF8"  : pressPF(PFKey.PF8); break;
            case "PF9"  : pressPF(PFKey.PF9); break;
            case "PF10" : pressPF(PFKey.PF10); break;
            case "PF11" : pressPF(PFKey.PF11); break;
            case "PF12" : pressPF(PFKey.PF12); break;
            case "PF13" : pressPF(PFKey.PF13); break;
            case "PF14" : pressPF(PFKey.PF14); break;
            case "PF15" : pressPF(PFKey.PF15); break;
            case "PF16" : pressPF(PFKey.PF16); break;
            case "PF17" : pressPF(PFKey.PF17); break;
            case "PF18" : pressPF(PFKey.PF18); break;
            case "PF19" : pressPF(PFKey.PF19); break;
            case "PF20" : pressPF(PFKey.PF20); break;
            case "PF21" : pressPF(PFKey.PF21); break;
            case "PF22" : pressPF(PFKey.PF22); break;
            case "PF23" : pressPF(PFKey.PF23); break;
            case "PF24" : pressPF(PFKey.PF24); break;

            // PA1 .. PA3
            case "PA1" : pressPA(PAKey.PA1); break;
            case "PA2" : pressPA(PAKey.PA2); break;
            case "PA3" : pressPA(PAKey.PA3); break;

            default : {
                logger.warn("Unknown key from viewer: {}", keyName);
                setStatus("Unknown key: " + keyName);
            }
        }

        setStatus(keyName + " sent");
    }
    
    @Override
    protected String handleGetCursorFromViewer(String fieldLabel) {
        // Usa a posição inicial real do conteúdo do campo para manter a semântica de
        // "coluna do início do texto" sem alterar a lógica legacy do getPositionField.
        Optional<CursorPosition> posOpt = getPositionStartField(getScreen(), fieldLabel);
        if (posOpt.isEmpty()) {
            throw new S3270EmulatorException("Field '" + fieldLabel + "' not found in screen.");
        }
        CursorPosition pos = posOpt.get();
        // Formato esperado pelo viewer: "row,col"
        return pos.getRow() + "," + pos.getCol();
    }

    @Override
    protected String handleGetTextByCursorFromViewer(Integer row, Integer col, Integer size) {
        return getText(new CursorPosition(row, col), size);
    }

    @Override
    protected void handleAbortSessionFromViewer() {
        logger.info("Abort Session requested from viewer");
        markAborted();   // marca ANTES de liberar o pause
        try {
            if (session != null) {
                try {
                    session.quit(); // Quit + close do processo
                } catch (Exception e) {
                    logger.warn("Error on quit, forcing close", e);
                    session.close();
                }
            }
        } finally {
            closeViewer();
        }
    }
    
    @Override
    protected String handleGetPositionAfterFieldFromViewer(String fieldLabel) {
        Optional<CursorPosition> posOpt = getPositionField(getScreen(), fieldLabel);
        if (posOpt.isEmpty()) {
            throw new S3270EmulatorException("Field '" + fieldLabel + "' not found in screen.");
        }
        CursorPosition pos = posOpt.get();
        return pos.getRow() + "," + pos.getCol();
    }

    @Override
    protected void handleSendTextByPositionFromViewer(Integer row, Integer col, String text) {
        logger.info("Viewer SendTextByPosition → row={}, col={}, text='{}'", row, col, text);
        moveAndSendString(row, col, text);
    }
    
    @Override
    protected void handleSendOnlyTextFromViewer(String text) {
    	logger.info("Viewer Send Text Only → text='{}'", text);
    	sendString(text);
    }

    @Override
    protected String handleSendCommandFromViewer(String command) {
        logger.info("Viewer SendCommand → command='{}'", command);
        return sendCommand(command);
    }
    
}
