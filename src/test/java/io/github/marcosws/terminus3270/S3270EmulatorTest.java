package io.github.marcosws.terminus3270;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import io.github.marcosws.terminus3270.components.CursorPosition;
import io.github.marcosws.terminus3270.components.ScreenContent;
import io.github.marcosws.terminus3270.enums.PAKey;
import io.github.marcosws.terminus3270.enums.PFKey;
import io.github.marcosws.terminus3270.enums.WaitType;
import io.github.marcosws.terminus3270.exceptions.S3270EmulatorException;

/**
 * Unit tests for S3270Emulator class using JUnit 5 and Mockito.
 * Tests high-level interaction methods with mocked S3270Session.
 * 
 * @author Marcos Willian de Souza
 * @version 1.0
 * @since 2026-04
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("S3270Emulator Unit Tests")
class S3270EmulatorTest {

	@Mock
	private S3270Session mockSession;
	
	private S3270Emulator emulator;
	
	@BeforeEach
	void setUp() {
		emulator = new S3270Emulator(mockSession);
	}
	
	// ============== CONSTRUCTOR & GETTER TESTS ==============
	
	@Test
	@DisplayName("Should create S3270Emulator with valid session")
	void testConstructor() {
		assertNotNull(emulator);
		assertEquals(mockSession, emulator.getSession());
	}
	
	@Test
	@DisplayName("Should return the session passed in constructor")
	void testGetSession() {
		S3270Session session = emulator.getSession();
		assertNotNull(session);
		assertEquals(mockSession, session);
	}
	
	// ============== SCREEN RETRIEVAL TESTS ==============
	
	@Test
	@DisplayName("getScreen should send Ascii command and return processed screen")
	void testGetScreen() {
		String rawResponse = "data: line1\ndata: line2\ndata: line3\nok\n";
		when(mockSession.sendCommand("Ascii()")).thenReturn(rawResponse);
		
		String result = emulator.getScreen().getContent();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Ascii()");
	}
	
	@Test
	@DisplayName("asciiScreen should retry until screen is not empty")
	void testAsciiScreenWithRetry() {
		String emptyResponse = "data:\nok\n";
		String filledResponse = "data: Username: ___\ndata: Password: ___\nok\n";
		
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(emptyResponse)
			.thenReturn(filledResponse);
		
		String result = emulator.asciiScreen();
		
		assertNotNull(result);
		verify(mockSession, atLeastOnce()).sendCommand("Ascii()");
	}
	
	// ============== FIELD POSITION TESTS ==============
	
	@Test
	@DisplayName("getPositionField should find field label and return correct position")
	void testGetPositionFieldFound() {
		String screen = "Username: ________\nPassword: ________\n";
		
		Optional<CursorPosition> result = emulator.getPositionField(screen, "Username:");
		
		assertTrue(result.isPresent());
		assertEquals(1, result.get().getRow());
		assertEquals(10, result.get().getCol());
	}
	
	@Test
	@DisplayName("getPositionField should return empty Optional when field not found")
	void testGetPositionFieldNotFound() {
		String screen = "Login Screen\n";
		
		Optional<CursorPosition> result = emulator.getPositionField(screen, "Username:");
		
		assertTrue(result.isEmpty());
	}
	
	@Test
	@DisplayName("getPositionField should find field on second line")
	void testGetPositionFieldSecondLine() {
		String screen = "Header\nUsername: ________\nPassword: ________\n";
		
		Optional<CursorPosition> result = emulator.getPositionField(screen, "Username:");
		
		assertTrue(result.isPresent());
		assertEquals(2, result.get().getRow());
	}
	
	// ============== SEND TEXT TESTS ==============
	
	@Test
	@DisplayName("sendTextByField should send text to identified field")
	void testSendTextByField() {
		String screen = "data: Username: ________\ndata: Password: ________\nok\n";
		when(mockSession.sendCommand("Ascii()")).thenReturn(screen);
		when(mockSession.sendCommand(startsWith("MoveCursor"))).thenReturn("ok\n");
		when(mockSession.sendCommand(startsWith("String("))).thenReturn("ok\n");

		String result = emulator.sendTextByLabel("Username:", "admin");

		assertNotNull(result);
		verify(mockSession, times(4)).sendCommand("Ascii()");
		verify(mockSession, atLeastOnce()).sendCommand(startsWith("MoveCursor"));
		verify(mockSession, atLeastOnce()).sendCommand(startsWith("String("));
	}
	
	@Test
	@DisplayName("sendTextByField should throw exception when field not found")
	void testSendTextByFieldNotFound() {
		String screen = "data: Login Screen\nok\n";
		when(mockSession.sendCommand("Ascii()")).thenReturn(screen);
		
		S3270EmulatorException exception = assertThrows(
			S3270EmulatorException.class,
			() -> emulator.sendTextByLabel("Username:", "admin")
		);
		
		assertTrue(exception.getMessage().contains("Username:"));
		assertTrue(exception.getMessage().contains("not found"));
	}
	
	@Test
	@DisplayName("sendTextByField with offset should adjust cursor position")
	void testSendTextByFieldWithOffset() {
		String screen = "data: Username: ________\ndata: Password: ________\n";
		when(mockSession.sendCommand("Ascii()")).thenReturn(screen);
		when(mockSession.sendCommand(startsWith("MoveCursor"))).thenReturn("ok\n");
		when(mockSession.sendCommand(startsWith("String("))).thenReturn("ok\n");
		
		String result = emulator.sendTextByLabel("Username:", "admin", 1, 5);
		
		assertNotNull(result);
		verify(mockSession, atLeastOnce()).sendCommand(anyString());
	}
	
	// ============== MOVE CURSOR TESTS ==============
	
	@Test
	@DisplayName("moveCursor should send MoveCursor command with row and col")
	void testMoveCursor() {
		when(mockSession.sendCommand("MoveCursor(5,10)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.moveCursor(5, 10);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("MoveCursor(5,10)");
	}
	
	@Test
	@DisplayName("moveCursor with CursorPosition should send correct command")
	void testMoveCursorWithPosition() {
		CursorPosition position = new CursorPosition(10, 20);
		when(mockSession.sendCommand("MoveCursor(10,20)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.moveCursor(position);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("MoveCursor(10,20)");
	}
	
	// ============== TEXT MOVEMENT TESTS ==============
	
	@Test
	@DisplayName("sendString should send String command with text")
	void testSendString() {
		when(mockSession.sendCommand("String(\"hello\")")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.sendString("hello");
		
		assertNotNull(result);
		verify(mockSession).sendCommand("String(\"hello\")");
	}
	
	@Test
	@DisplayName("moveAndSendString should move cursor and send text")
	void testMoveAndSendString() {
		when(mockSession.sendCommand(startsWith("MoveCursor"))).thenReturn("ok\n");
		when(mockSession.sendCommand(startsWith("String("))).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.moveAndSendString(5, 10, "test");
		
		assertNotNull(result);
		verify(mockSession, atLeast(2)).sendCommand(anyString());
	}
	
	// ============== KEYBOARD ACTION TESTS ==============
	
	@Test
	@DisplayName("enter should send Enter command")
	void testEnter() {
		when(mockSession.sendCommand("Enter")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.enter();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Enter");
	}
	
	@Test
	@DisplayName("tab should send Tab command")
	void testTab() {
		when(mockSession.sendCommand("Tab()")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.tab();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Tab()");
	}
	
	@Test
	@DisplayName("home should send Home command")
	void testHome() {
		when(mockSession.sendCommand("Home()")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.home();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Home()");
	}
	
	@Test
	@DisplayName("backspace should send Backspace command")
	void testBackspace() {
		when(mockSession.sendCommand("Backspace()")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.backspace();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Backspace()");
	}
	
	@Test
	@DisplayName("deleteField should send DeleteField command")
	void testDeleteField() {
		when(mockSession.sendCommand("DeleteField")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.deleteField();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("DeleteField");
	}
	
	@Test
	@DisplayName("eraseEOF should send EraseEOF command")
	void testEraseEOF() {
		when(mockSession.sendCommand("EraseEOF")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.eraseEOF();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("EraseEOF");
	}
	
	@Test
	@DisplayName("eraseInput should send EraseInput command")
	void testEraseInput() {
		when(mockSession.sendCommand("EraseInput")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.eraseInput();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("EraseInput");
	}
	
	@Test
	@DisplayName("reset should send Reset command")
	void testReset() {
		when(mockSession.sendCommand("Reset")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.reset();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Reset");
	}
	
	@Test
	@DisplayName("clear should send Clear command")
	void testClear() {
		when(mockSession.sendCommand("Clear()")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.clear();
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Clear()");
	}
	
	// ============== FUNCTION KEY TESTS ==============
	
	@Test
	@DisplayName("pressPF should send PF command with correct key number")
	void testPressPF() {
		when(mockSession.sendCommand("PF(1)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.pressPF(PFKey.PF1);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("PF(1)");
	}
	
	@Test
	@DisplayName("pressPF should work with different PF keys")
	void testPressPFDifferentKeys() {
		when(mockSession.sendCommand("PF(3)")).thenReturn("ok\n");
		when(mockSession.sendCommand("PF(12)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		emulator.pressPF(PFKey.PF3);
		emulator.pressPF(PFKey.PF12);
		
		verify(mockSession).sendCommand("PF(3)");
		verify(mockSession).sendCommand("PF(12)");
	}
	
	@Test
	@DisplayName("pressPA should send PA command with correct key number")
	void testPressPA() {
		when(mockSession.sendCommand("PA(1)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.pressPA(PAKey.PA1);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("PA(1)");
	}
	
	// ============== WAIT TESTS ==============
	
	@Test
	@DisplayName("waitFor with WaitType should send Wait command with default timeout")
	void testWaitForWithType() {
		when(mockSession.sendCommand(eq("Wait(Unlock)"), eq(30000))).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.waitFor(WaitType.UNLOCK);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Wait(Unlock)", 30000);
	}
	
	@Test
	@DisplayName("waitFor with WaitType and int seconds should send Wait command")
	void testWaitForWithTypeAndSeconds() {
		when(mockSession.sendCommand("Wait(10,Unlock)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.waitFor(WaitType.UNLOCK, 10);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Wait(10,Unlock)");
	}
	
	@Test
	@DisplayName("waitFor with WaitType and long seconds should send Wait command")
	void testWaitForWithTypeAndLongSeconds() {
		when(mockSession.sendCommand("Wait(20,InputField)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.waitFor(WaitType.INPUT_FIELD, 20L);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Wait(20,InputField)");
	}
	
	@Test
	@DisplayName("waitSeconds with int should send Wait command with Seconds")
	void testWaitSecondsInt() {
		when(mockSession.sendCommand("Wait(5,Seconds)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.waitSeconds(5);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Wait(5,Seconds)");
	}
	
	@Test
	@DisplayName("waitSeconds with long should send Wait command with Seconds")
	void testWaitSecondsLong() {
		when(mockSession.sendCommand("Wait(10,Seconds)")).thenReturn("ok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");
		
		String result = emulator.waitSeconds(10L);
		
		assertNotNull(result);
		verify(mockSession).sendCommand("Wait(10,Seconds)");
	}
	
	@Test
	@DisplayName("waitForText should return when text appears on screen")
	void testWaitForTextFound() {
		String screenWithText = "data: Login successful\nok\n";
		when(mockSession.sendCommand("Ascii()")).thenReturn(screenWithText);
		
		assertDoesNotThrow(() -> emulator.waitForText("Login successful", 3000));
		verify(mockSession, atLeastOnce()).sendCommand("Ascii()");
	}
	
	@Test
	@DisplayName("waitForText should throw exception on timeout")
	void testWaitForTextTimeout() {
		String screenWithoutText = "data: Login screen\nok\n";
		when(mockSession.sendCommand("Ascii()")).thenReturn(screenWithoutText);
		
		S3270EmulatorException exception = assertThrows(
			S3270EmulatorException.class,
			() -> emulator.waitForText("Login successful", 100)
		);
		
		assertTrue(exception.getMessage().contains("Timeout"));
		assertTrue(exception.getMessage().contains("Login successful"));
	}
	
	// ============== TEXT EXTRACTION TESTS ==============
	
	@Test
	@DisplayName("getTextBottonField should retrieve value below the field with correct offset")
	void testGetTextBottomField() {
		String gridScreen = String.join("\n",
			"Numero    | Nome       | Credencial  ",
			"--------------------------------------",
			"2345      | Marcos     | AB34        ",
			"3455      | Roger      | BF32        ",
			"4577      | Pedro      | GF90        ",
			"--------------------------------------"
		);
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(gridScreen);

		// offset = 1 (Marcos)
		String value1 = emulator.getTextBelowField("Nome", 8, 2).trim();
		assertEquals("Marcos", value1);

		// offset = 2 (Roger)
		String value2 = emulator.getTextBelowField("Nome", 8, 3).trim();
		assertEquals("Roger", value2);

		// offset = 3 (Pedro)
		String value3 = emulator.getTextBelowField("Nome", 8, 4).trim();
		assertEquals("Pedro", value3);
		
		// offset = 1 (4577)
		String value4 = emulator.getTextBelowField("Numero", 10, 4).trim();
		assertEquals("4577", value4);

		// offset = 2 (3455)
		String value5 = emulator.getTextBelowField("Numero", 10, 3).trim();
		assertEquals("3455", value5);

		// offset = 3 (2345)
		String value6 = emulator.getTextBelowField("Numero", 10, 2).trim();
		assertEquals("2345", value6);
		
		// offset = 1 (GF90)
		String value7 = emulator.getTextBelowField("Credencial", 10, 4).trim();
		assertEquals("GF90", value7);

		// offset = 2 (BF32)
		String value8 = emulator.getTextBelowField("Credencial", 10, 3).trim();
		assertEquals("BF32", value8);

		// offset = 3 (AB34)
		String value9 = emulator.getTextBelowField("Credencial", 10, 2).trim();
		assertEquals("AB34", value9);
	}

	@Test
	@DisplayName("getTextBottonField should throw exception if field not found")
	void testGetTextBottonFieldNotFound() {
		String gridScreen = String.join("\n",
			"Numero    | Nome       | Credencial  ",
			"--------------------------------------",
			"2345      | Marcos     | AB34        ",
			"3455      | Roger      | BF32        ",
			"4577      | Pedro      | GF90        ",
			"--------------------------------------"
		);
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(gridScreen);

		S3270EmulatorException exception = assertThrows(
			S3270EmulatorException.class,
			() -> emulator.getTextBelowField("Inexistente", 8, 1)
		);
		assertTrue(exception.getMessage().contains("Inexistente"));
	}

	@Test
	@DisplayName("getTextTopField should retrieve value above the field with correct offset")
	void testGetTextTopField() {
		String gridScreen = String.join("\n",
			"2345      | Marcos     | AB34        ",
			"3455      | Roger      | BF32        ",
			"4577      | Pedro      | GF90        ",
			"--------------------------------------",
			"Numero    | Nome       | Credencial  ",
			"--------------------------------------"
		);
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(gridScreen);

		// offset = 1 (Pedro)
		String value1 = emulator.getTextAboveField("Nome", 10, 2).trim();
		assertEquals("Pedro", value1);

		// offset = 2 (Roger)
		String value2 = emulator.getTextAboveField("Nome", 10, 3).trim();
		assertEquals("Roger", value2);

		// offset = 3 (Marcos)
		String value3 = emulator.getTextAboveField("Nome", 10, 4).trim();
		assertEquals("Marcos", value3);
		
		// offset = 1 (4577)
		String value4 = emulator.getTextAboveField("Numero", 10, 2).trim();
		assertEquals("4577", value4);

		// offset = 2 (3455)
		String value5 = emulator.getTextAboveField("Numero", 10, 3).trim();
		assertEquals("3455", value5);

		// offset = 3 (2345)
		String value6 = emulator.getTextAboveField("Numero", 10, 4).trim();
		assertEquals("2345", value6);
		
		// offset = 1 (GF90)
		String value7 = emulator.getTextAboveField("Credencial", 10, 2).trim();
		assertEquals("GF90", value7);

		// offset = 2 (BF32)
		String value8 = emulator.getTextAboveField("Credencial", 10, 3).trim();
		assertEquals("BF32", value8);

		// offset = 3 (AB34)
		String value9 = emulator.getTextAboveField("Credencial", 10, 4).trim();
		assertEquals("AB34", value9);
		
		
	}

	@Test
	@DisplayName("getTextTopField should throw exception if field not found")
	void testGetTextTopFieldNotFound() {
		String gridScreen = String.join("\n",
			"2345      | Marcos     | AB34        ",
			"3455      | Roger      | BF32        ",
			"4577      | Pedro      | GF90        ",
			"--------------------------------------",
			"Numero    | Nome       | Credencial  ",
			"--------------------------------------"
		);
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(gridScreen);

		S3270EmulatorException exception = assertThrows(
			S3270EmulatorException.class,
			() -> emulator.getTextAboveField("Inexistente", 8, 1)
		);
		assertTrue(exception.getMessage().contains("Inexistente"));
	}
	
	@Test
	@DisplayName("getTextBottomField should throw exception if field not found and then retrieve value when field is found")
	void testGetTextBottomFieldNotFoundAndThenRetrieveValueWhenFieldIsFound() {
		String gridScreen = String.join("\n",
			"Numero    | Nome       | Credencial  ",
			"--------------------------------------",
			"2345      | Marcos     | AB34        ",
			"3455      | Roger      | BF32        ",
			"4577      | Pedro      | GF90        ",
			"--------------------------------------"
		);
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(gridScreen);

		try {
			emulator.getTextBelowField("Inexistente", 10, 2);
		}
		catch (S3270EmulatorException e) {
			assertTrue(e.getMessage().contains("Inexistente"));
			assertNotNull(emulator.getTextBelowField("Nome", 10, 2)); 
		}
		
		
	}
	
	@Test
	@DisplayName("getTextTopField should throw exception if field not found and then retrieve value when field is found")	
	void testGetTextTopFieldNotFoundAndThenRetrieveValueWhenFieldIsFound() {
		String gridScreen = String.join("\n",
			"2345      | Marcos     | AB34        ",
			"3455      | Roger      | BF32        ",
			"4577      | Pedro      | GF90        ",
			"--------------------------------------",
			"Numero    | Nome       | Credencial  ",
			"--------------------------------------"
		);
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(gridScreen);

		try {
			emulator.getTextAboveField("Inexistente", 10, 2);
		}
		catch (S3270EmulatorException e) {
			assertTrue(e.getMessage().contains("Inexistente"));
			assertNotNull(emulator.getTextAboveField("Nome", 10, 2)); 
		}
	}
	
	@Test
	@DisplayName("handleKeyFromViewer should invoke directional cursor methods")
	void testHandleKeyFromViewerDirectionalKeys() {
		when(mockSession.sendCommand(anyString())).thenReturn("ok\n");

		emulator.handleKeyFromViewer("Up");
		emulator.handleKeyFromViewer("Down");
		emulator.handleKeyFromViewer("Left");
		emulator.handleKeyFromViewer("Right");

		verify(mockSession).sendCommand("Up()");
		verify(mockSession).sendCommand("Down()");
		verify(mockSession).sendCommand("Left()");
		verify(mockSession).sendCommand("Right()");
	}

	@Test
	@DisplayName("handleSendCommandFromViewer should execute sendCommand and return response")
	void testHandleSendCommandFromViewer() {
		when(mockSession.sendCommand("Query(ConnectionState)")).thenReturn("data: connected-3270\nok\n");
		when(mockSession.sendCommand("Ascii()")).thenReturn("ok\n");

		String result = emulator.handleSendCommandFromViewer("Query(ConnectionState)");

		assertEquals("data: connected-3270\nok\n", result);
		verify(mockSession).sendCommand("Query(ConnectionState)");
	}

	// ============== ADDITIONAL COVERAGE TESTS ==============

	@Test
	@DisplayName("Constructor should fall back to NoOpTerminusLogger when session logger is null and pauseScript should return in headless mode")
	void testConstructorNullLoggerAndPauseScriptHeadless() {
		S3270Session nullLoggerSession = mock(S3270Session.class);
		when(nullLoggerSession.getLogger()).thenReturn(null);

		S3270Emulator localEmulator = new S3270Emulator(nullLoggerSession);
		assertDoesNotThrow(localEmulator::pauseScript);
		assertDoesNotThrow(localEmulator::onClose);
	}

	@Test
	@DisplayName("asciiScreen should retry 10 times when screen remains blank")
	void testAsciiScreenRetriesExhausted() {
		when(mockSession.sendCommand("Ascii()")).thenReturn("data:\nok\n");

		String result = emulator.asciiScreen();

		assertEquals("data:\nok\n", result);
		verify(mockSession, times(11)).sendCommand("Ascii()");
	}

	@Test
	@DisplayName("getPositionField(ScreenContent) and getPositionStartField should locate fields and handle missing labels")
	void testPositionFieldOverloadsAndStartField() {
		ScreenContent screenContent = new ScreenContent("data:   FAKE3270 v2.1\ndata: Username: ________\n");

		Optional<CursorPosition> afterField = emulator.getPositionField(screenContent, "Username:");
		assertTrue(afterField.isPresent());
		assertEquals(2, afterField.get().getRow());
		assertEquals(16, afterField.get().getCol());

		Optional<CursorPosition> startPos = emulator.getPositionStartField(screenContent, "FAKE3270");
		assertTrue(startPos.isPresent());
		assertEquals(1, startPos.get().getRow());
		assertEquals(4, startPos.get().getCol());

		assertTrue(emulator.getPositionStartField(screenContent, "Missing").isEmpty());
	}

	@Test
	@DisplayName("sendTextByLabel with negative offsets should adjust coordinates and throw when label missing")
	void testSendTextByLabelNegativeOffsetsAndMissing() {
		String screen = String.join("\n",
				"data: Header Row",
				"data:       Username: ________",
				"ok");
		when(mockSession.sendCommand("Ascii()")).thenReturn(screen);
		when(mockSession.sendCommand(startsWith("MoveCursor"))).thenReturn("ok\n");
		when(mockSession.sendCommand(startsWith("String("))).thenReturn("ok\n");

		String result = emulator.sendTextByLabel("Username:", "admin", -1, -2);
		assertNotNull(result);
		verify(mockSession).sendCommand(startsWith("MoveCursor("));

		when(mockSession.sendCommand("Ascii()")).thenReturn("data: Blank\nok\n");
		assertThrows(S3270EmulatorException.class,
				() -> emulator.sendTextByLabel("Missing:", "admin", 0, 1));
	}

	@Test
	@DisplayName("Directional cursor methods up, down, left, right and sendCommand should send expected s3270 commands")
	void testDirectionalMethodsAndSendCommand() {
		when(mockSession.sendCommand(anyString())).thenReturn("ok\n");

		assertEquals("ok\n", emulator.up());
		assertEquals("ok\n", emulator.down());
		assertEquals("ok\n", emulator.left());
		assertEquals("ok\n", emulator.right());
		assertEquals("ok\n", emulator.sendCommand("Query(Model)"));

		verify(mockSession).sendCommand("Up()");
		verify(mockSession).sendCommand("Down()");
		verify(mockSession).sendCommand("Left()");
		verify(mockSession).sendCommand("Right()");
		verify(mockSession).sendCommand("Query(Model)");
	}

	@Test
	@DisplayName("sleep should pause normally and restore interrupt flag when interrupted")
	void testSleepNormalAndInterrupted() throws Exception {
		assertDoesNotThrow(() -> emulator.sleep(5));

		Thread.currentThread().interrupt();
		emulator.sleep(50);
		assertTrue(Thread.interrupted());
	}

	@Test
	@DisplayName("getText overloads should handle valid coordinates, clamping, and out-of-bounds inputs")
	void testGetTextEdgeCases() {
		when(mockSession.sendCommand("Ascii()")).thenReturn("data: Username: user123\ndata:\nok\n");

		assertEquals("", emulator.getText(null, 5));
		assertEquals("", emulator.getText(new CursorPosition(1, 1), 0));
		assertEquals("", emulator.getText(new CursorPosition(99, 1), 5));
		assertEquals("", emulator.getText(new CursorPosition(1, 99), 5));
		assertEquals("user123", emulator.getText(1, 12, 50));

		ScreenContent content = emulator.getScreenContent();
		assertTrue(content.getContent().contains("Username: user123"));
	}

	@Test
	@DisplayName("getTextFromField and getTextBeforeField should extract text, clamp column, and throw when missing")
	void testGetTextFromAndBeforeField() {
		when(mockSession.sendCommand("Ascii()")).thenReturn("data: 12345 Username: admin\nok\n");

		assertEquals("admin", emulator.getTextFromField("Username:", 5));
		assertEquals("12345 ", emulator.getTextBeforeField("Username:", 6));
		assertEquals(" 12345 Username: admin", emulator.getTextBeforeField("Username:", 50));

		assertThrows(S3270EmulatorException.class, () -> emulator.getTextFromField("Missing:", 5));
		assertThrows(S3270EmulatorException.class, () -> emulator.getTextBeforeField("Missing:", 5));
	}

	@Test
	@DisplayName("Viewer handlers for sendText, getText, cursor, and sendTextByPosition should delegate properly")
	void testViewerReadWriteHandlers() {
		String screen = String.join("\n",
				"data:   AboveVal",
				"data: LeftVal Label: RightVal",
				"data:   BelowVal",
				"ok");
		when(mockSession.sendCommand("Ascii()")).thenReturn(screen);
		when(mockSession.sendCommand(startsWith("MoveCursor"))).thenReturn("ok\n");
		when(mockSession.sendCommand(startsWith("String("))).thenReturn("ok\n");

		for (String dir : new String[] { "Right Field", "Left Field", "Above Field", "Below Field", "Other" }) {
			emulator.handleSendTextFromViewer("Label:", "abc", dir);
			assertNotNull(emulator.handleGetTextFromViewer("Label:", 8, dir));
		}

		assertEquals("2,10", emulator.handleGetCursorFromViewer("Label:"));
		assertEquals("2,16", emulator.handleGetPositionAfterFieldFromViewer("Label:"));
		assertEquals("RightVal", emulator.handleGetTextByCursorFromViewer(2, 17, 8));

		emulator.handleSendTextByPositionFromViewer(2, 18, "XYZ");
		emulator.handleSendOnlyTextFromViewer("ONLY");
		verify(mockSession).sendCommand("String(\"ONLY\")");

		assertThrows(S3270EmulatorException.class, () -> emulator.handleGetCursorFromViewer("Missing:"));
		assertThrows(S3270EmulatorException.class, () -> emulator.handleGetPositionAfterFieldFromViewer("Missing:"));
	}

	@Test
	@DisplayName("handleKeyFromViewer should dispatch all control, PF1-PF24, PA1-PA3, and unknown keys")
	void testHandleKeyFromViewerAllKeys() {
		when(mockSession.sendCommand(anyString())).thenReturn("ok\n");

		for (String key : new String[] {
				"Enter", "Tab", "Home", "Backspace", "Clear", "Reset",
				"Delete Field", "Erase EOF", "Erase Input", "UnknownKey"
		}) {
			emulator.handleKeyFromViewer(key);
		}
		for (int i = 1; i <= 24; i++) {
			emulator.handleKeyFromViewer("PF" + i);
		}
		for (int i = 1; i <= 3; i++) {
			emulator.handleKeyFromViewer("PA" + i);
		}

		verify(mockSession).sendCommand("Enter");
		verify(mockSession).sendCommand("Tab()");
		verify(mockSession).sendCommand("Home()");
		verify(mockSession).sendCommand("Backspace()");
		verify(mockSession).sendCommand("Clear()");
		verify(mockSession).sendCommand("Reset");
		verify(mockSession).sendCommand("DeleteField");
		verify(mockSession).sendCommand("EraseEOF");
		verify(mockSession).sendCommand("EraseInput");
		for (int i = 1; i <= 24; i++) {
			verify(mockSession).sendCommand("PF(" + i + ")");
		}
		for (int i = 1; i <= 3; i++) {
			verify(mockSession).sendCommand("PA(" + i + ")");
		}
	}

	@Test
	@DisplayName("handleAbortSessionFromViewer should mark aborted, call quit, and fallback to close on error")
	void testHandleAbortSessionFromViewer() {
		emulator.handleAbortSessionFromViewer();
		assertTrue(emulator.isAborted());
		verify(mockSession).quit();

		S3270Session failingSession = mock(S3270Session.class);
		doThrow(new RuntimeException("quit failed")).when(failingSession).quit();
		S3270Emulator failingEmulator = new S3270Emulator(failingSession);
		failingEmulator.handleAbortSessionFromViewer();
		assertTrue(failingEmulator.isAborted());
		verify(failingSession).close();

		S3270Emulator nullSessionEmulator = new S3270Emulator(mock(S3270Session.class));
		try {
			var f = S3270Emulator.class.getDeclaredField("session");
			f.setAccessible(true);
			f.set(nullSessionEmulator, null);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		assertDoesNotThrow(nullSessionEmulator::handleAbortSessionFromViewer);
		assertTrue(nullSessionEmulator.isAborted());
	}

	// ============== INTEGRATION SCENARIO TESTS ==============
	
	@Test
	@DisplayName("Full login workflow should work correctly")
	void testFullLoginWorkflow() {
		// Setup
		String loginScreen = "data: Username: ________\ndata: Password: ________\nok\n";
		String welcomeScreen = "data: Welcome to System\nok\n";
		
		when(mockSession.sendCommand("Ascii()"))
			.thenReturn(loginScreen);
		when(mockSession.sendCommand(startsWith("MoveCursor"))).thenReturn("ok\n");
		when(mockSession.sendCommand(startsWith("String("))).thenReturn("ok\n");
		when(mockSession.sendCommand("Enter")).thenReturn(welcomeScreen);
		
		// Execute
		String screen = emulator.asciiScreen();
		emulator.sendTextByLabel("Username:", "testuser");
		emulator.sendTextByLabel("Password:", "testpass");
		emulator.enter();
		
		// Verify
		assertNotNull(screen);
	}
}
