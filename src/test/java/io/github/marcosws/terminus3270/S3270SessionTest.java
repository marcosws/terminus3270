package io.github.marcosws.terminus3270;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.marcosws.terminus3270.exceptions.S3270SessionException;
import io.github.marcosws.terminus3270.logger.NoOpTerminusLogger;
import io.github.marcosws.terminus3270.logger.TerminusLogger;

/**
 * Unit tests for S3270Session class using JUnit 5.
 * Tests low-level I/O operations with mocked Process and streams.
 * 
 * @author Marcos Willian de Souza
 * @version 1.0
 * @since 2026-04
 */
@DisplayName("S3270Session Unit Tests")
class S3270SessionTest {

	private S3270Session session;
	
	@BeforeEach
	void setUp() {
		session = new S3270Session();
	}
	
	// ============== CONSTRUCTOR TEST ==============
	
	@Test
	@DisplayName("Should create S3270Session with initialized executor")
	void testConstructor() {
		assertNotNull(session);
		assertSame(NoOpTerminusLogger.INSTANCE, session.getLogger());
	}

	@Test
	@DisplayName("Constructors should configure custom logger, command, environment, and null logger fallback")
	void testConstructorsAndLogger() {
		TerminusLogger customLogger = mock(TerminusLogger.class);

		try (S3270Session withLogger = new S3270Session(customLogger);
			 S3270Session withNullLogger = new S3270Session((TerminusLogger) null);
			 S3270Session withCmdEnv = new S3270Session(List.of("s3270"), Map.of("KEY", "VAL"));
			 S3270Session withAll = new S3270Session(List.of("s3270"), Map.of("KEY", "VAL"), customLogger);
			 S3270Session withNullAllLogger = new S3270Session(List.of("s3270"), Map.of(), null)) {

			assertSame(customLogger, withLogger.getLogger());
			assertSame(NoOpTerminusLogger.INSTANCE, withNullLogger.getLogger());
			assertSame(NoOpTerminusLogger.INSTANCE, withCmdEnv.getLogger());
			assertSame(customLogger, withAll.getLogger());
			assertSame(NoOpTerminusLogger.INSTANCE, withNullAllLogger.getLogger());
			verify(customLogger, times(2)).info("Initializing s3270 session");
		}
	}
	
	// ============== SESSION VALIDATION TESTS ==============
	
	@Test
	@DisplayName("checkSession should throw exception when not connected")
	void testCheckSessionNotConnected() {
		S3270SessionException exception = assertThrows(
			S3270SessionException.class,
			() -> session.checkSession()
		);
		
		assertTrue(exception.getMessage().contains("not initialized"));
		assertTrue(exception.getMessage().contains("connect"));
	}

	@Test
	@DisplayName("checkSession should throw when reader or process is partially missing")
	void testCheckSessionPartiallyInitialized() {
		setPrivateField(session, "writer", new BufferedWriter(new StringWriter()));
		assertThrows(S3270SessionException.class, () -> session.checkSession());

		setPrivateField(session, "reader", new BufferedReader(new StringReader("")));
		assertThrows(S3270SessionException.class, () -> session.checkSession());
	}
	
	// ============== SEND COMMAND TESTS ==============
	
	@Test
	@DisplayName("sendCommand should send command and read response")
	void testSendCommand() throws IOException {
		// Setup
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = new BufferedWriter(writerStream);
		StringReader readerStream = new StringReader("response line1\nok\n");
		BufferedReader mockReader = new BufferedReader(readerStream);
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute
		String result = session.sendCommand("TestCommand");
		
		// Verify
		assertNotNull(result);
		assertTrue(result.contains("ok"));
	}
	
	@Test
	@DisplayName("sendCommand should throw exception on error response")
	void testSendCommandError() throws IOException {
		// Setup
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = new BufferedWriter(writerStream);
		StringReader readerStream = new StringReader("error\n");
		BufferedReader mockReader = new BufferedReader(readerStream);
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute & Verify
		S3270SessionException exception = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("FailCommand")
		);
		
		assertTrue(exception.getMessage().contains("error"));
		assertTrue(exception.getMessage().contains("FailCommand"));
	}
	
	@Test
	@DisplayName("sendCommand with timeout should execute with deadline")
	void testSendCommandWithTimeout() throws IOException {
		// Setup
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = new BufferedWriter(writerStream);
		StringReader readerStream = new StringReader("response\nok\n");
		BufferedReader mockReader = new BufferedReader(readerStream);
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute
		String result = session.sendCommand("TestCommand", 5000);
		
		// Verify
		assertNotNull(result);
		assertTrue(result.contains("ok"));
	}
	
	@Test
	@DisplayName("sendCommand with timeout should throw on timeout")
	void testSendCommandTimeout() throws IOException, InterruptedException {
		// Setup: Create mock reader that delays
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = spy(new BufferedWriter(writerStream));
		
		// Mock reader that simulates slow response
		BufferedReader mockReader = mock(BufferedReader.class);
		when(mockReader.readLine()).thenAnswer(invocation -> {
			Thread.sleep(2000); // Simulate delay longer than timeout
			return "ok";
		});
		
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute & Verify
		S3270SessionException exception = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("SlowCommand", 100)
		);
		
		assertTrue(exception.getMessage().contains("Timeout"));
	}

	@Test
	@DisplayName("sendCommand should throw on unexpected stream close")
	void testSendCommandStreamClosedUnexpectedly() {
		setPrivateField(session, "writer", new BufferedWriter(new StringWriter()));
		setPrivateField(session, "reader", new BufferedReader(new StringReader("")));
		setPrivateField(session, "process", mock(Process.class));

		S3270SessionException ex = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("Ascii()")
		);
		assertTrue(ex.getMessage().contains("closed unexpectedly"));
	}

	@Test
	@DisplayName("sendCommand should throw on IOException for non-Quit command")
	void testSendCommandIOException() throws IOException {
		BufferedReader mockReader = mock(BufferedReader.class);
		when(mockReader.readLine()).thenThrow(new IOException("read failure"));
		setPrivateField(session, "writer", new BufferedWriter(new StringWriter()));
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mock(Process.class));

		S3270SessionException ex = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("Ascii()")
		);
		assertTrue(ex.getMessage().contains("Error sending command"));
	}

	@Test
	@DisplayName("sendCommand Quit should handle closed stream or IOException gracefully")
	void testSendCommandQuitGracefulClose() throws IOException {
		setPrivateField(session, "writer", new BufferedWriter(new StringWriter()));
		setPrivateField(session, "reader", new BufferedReader(new StringReader("bye\n")));
		setPrivateField(session, "process", mock(Process.class));
		assertEquals("bye\n", session.sendCommand("Quit"));

		BufferedReader mockReader = mock(BufferedReader.class);
		when(mockReader.readLine()).thenThrow(new IOException("pipe broken"));
		setPrivateField(session, "reader", mockReader);
		assertEquals("", session.sendCommand("Quit"));
	}

	@Test
	@DisplayName("sendCommand with timeout should wrap error response, EOF, IOException, and InterruptedException")
	void testSendCommandWithTimeoutErrorAndInterruptPaths() throws Exception {
		// error response inside async task
		setPrivateField(session, "writer", new BufferedWriter(new StringWriter()));
		setPrivateField(session, "reader", new BufferedReader(new StringReader("error\n")));
		setPrivateField(session, "process", mock(Process.class));
		S3270SessionException errEx = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("BadCmd", 2000)
		);
		assertTrue(errEx.getMessage().contains("Execution exception"));

		// EOF inside async task
		setPrivateField(session, "reader", new BufferedReader(new StringReader("")));
		S3270SessionException eofEx = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("EofCmd", 2000)
		);
		assertTrue(eofEx.getMessage().contains("Execution exception"));

		// IOException inside async task
		BufferedReader ioReader = mock(BufferedReader.class);
		when(ioReader.readLine()).thenThrow(new IOException("boom"));
		setPrivateField(session, "reader", ioReader);
		S3270SessionException ioEx = assertThrows(
			S3270SessionException.class,
			() -> session.sendCommand("IoCmd", 2000)
		);
		assertTrue(ioEx.getMessage().contains("Execution exception"));

		// InterruptedException while waiting on future.get
		CountDownLatch started = new CountDownLatch(1);
		BufferedReader blockingReader = mock(BufferedReader.class);
		when(blockingReader.readLine()).thenAnswer(inv -> {
			started.countDown();
			Thread.sleep(2000);
			return "ok";
		});
		setPrivateField(session, "reader", blockingReader);

		Thread caller = Thread.currentThread();
		Thread interrupter = new Thread(() -> {
			try {
				if (started.await(2, TimeUnit.SECONDS)) {
					Thread.sleep(30);
					caller.interrupt();
				}
			} catch (InterruptedException ignored) {
			}
		});
		interrupter.start();

		try {
			S3270SessionException intEx = assertThrows(
				S3270SessionException.class,
				() -> session.sendCommand("SlowCmd", 5000)
			);
			assertTrue(intEx.getMessage().contains("Interrupted while sending command"));
			assertTrue(Thread.interrupted()); // verifies and clears interrupt flag
		} finally {
			interrupter.join(1000);
		}
	}
	
	// ============== CONNECTION TESTS ==============
	
	@Test
	@DisplayName("disconnect should send Disconnect command")
	void testDisconnect() throws IOException {
		// Setup
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = new BufferedWriter(writerStream);
		StringReader readerStream = new StringReader("ok\n");
		BufferedReader mockReader = new BufferedReader(readerStream);
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute
		String result = session.disconnect();
		
		// Verify
		assertNotNull(result);
		assertTrue(result.contains("ok"));
	}

	@Test
	@DisplayName("disconnect should return empty string when session is not initialized")
	void testDisconnectWhenNotInitialized() {
		assertEquals("", session.disconnect());
	}

	@Test
	@DisplayName("connect overloads should support String, Integer, Long ports and throw on process start error")
	void testConnectOverloadsAndProcessError() {
		try (S3270Session badSession = new S3270Session(List.of("/nonexistent-s3270-binary-xyz"), Map.of())) {
			S3270SessionException ex = assertThrows(
				S3270SessionException.class,
				() -> badSession.connect("localhost", "23")
			);
			assertTrue(ex.getMessage().contains("Error starting s3270 process"));
		}

		String echoConnectScript = "read cmd; echo \"$cmd\"; echo ok";
		try (S3270Session intSession = new S3270Session(
				List.of("sh", "-c", echoConnectScript),
				Map.of("TERMINUS_TEST_ENV", "1"))) {
			String resp = intSession.connect("localhost", Integer.valueOf(2323));
			assertTrue(resp.contains("connect(localhost:2323)"));
			assertTrue(resp.contains("ok"));
		}

		try (S3270Session longSession = new S3270Session(
				List.of("sh", "-c", echoConnectScript),
				Map.of())) {
			String resp = longSession.connect("127.0.0.1", Long.valueOf(3270L));
			assertTrue(resp.contains("connect(127.0.0.1:3270)"));
			assertTrue(resp.contains("ok"));
		}
	}

	@Test
	@DisplayName("quit should send Quit, close session, and handle uninitialized or error state")
	void testQuit() throws IOException {
		// Uninitialized session: catches S3270SessionException, still closes cleanly
		assertEquals("", session.quit());

		// Active session returning ok
		S3270Session activeSession = new S3270Session();
		BufferedWriter mockWriter = mock(BufferedWriter.class);
		BufferedReader mockReader = new BufferedReader(new StringReader("ok\n"));
		Process mockProcess = mock(Process.class);
		when(mockProcess.isAlive()).thenReturn(false);

		setPrivateField(activeSession, "writer", mockWriter);
		setPrivateField(activeSession, "reader", mockReader);
		setPrivateField(activeSession, "process", mockProcess);

		String result = activeSession.quit();
		assertEquals("ok\n", result);
		verify(mockWriter).close();
	}
	
	@Test
	@DisplayName("isConnected should return true when connected")
	void testIsConnectedTrue() throws IOException {
		// Setup
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = new BufferedWriter(writerStream);
		StringReader readerStream = new StringReader("connected-3270\nok\n");
		BufferedReader mockReader = new BufferedReader(readerStream);
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute
		boolean connected = session.isConnected();
		
		// Verify
		assertTrue(connected);
	}
	
	@Test
	@DisplayName("isConnected should return false when not connected")
	void testIsConnectedFalse() throws IOException {
		// Setup
		StringWriter writerStream = new StringWriter();
		BufferedWriter mockWriter = new BufferedWriter(writerStream);
		StringReader readerStream = new StringReader("not-connected\nok\n");
		BufferedReader mockReader = new BufferedReader(readerStream);
		Process mockProcess = mock(Process.class);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute
		boolean connected = session.isConnected();
		
		// Verify
		assertFalse(connected);
	}

	@Test
	@DisplayName("isConnected should return false when session is not initialized")
	void testIsConnectedWhenNotInitialized() {
		assertFalse(session.isConnected());
	}
	
	// ============== CLOSE TESTS ==============
	
	@Test
	@DisplayName("close should clean up resources")
	void testClose() throws IOException, InterruptedException {
		// Setup
		BufferedWriter mockWriter = mock(BufferedWriter.class);
		BufferedReader mockReader = mock(BufferedReader.class);
		Process mockProcess = mock(Process.class);
		when(mockProcess.isAlive()).thenReturn(true);
		when(mockProcess.waitFor(anyLong(), any(TimeUnit.class))).thenReturn(true);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute
		session.close();
		
		// Verify
		verify(mockWriter).close();
		verify(mockReader).close();
		verify(mockProcess).destroy();
	}
	
	@Test
	@DisplayName("close should handle IOException gracefully")
	void testCloseWithIOException() throws IOException {
		// Setup
		BufferedWriter mockWriter = mock(BufferedWriter.class);
		doThrow(new IOException("Mock close error")).when(mockWriter).close();
		
		BufferedReader mockReader = mock(BufferedReader.class);
		Process mockProcess = mock(Process.class);
		when(mockProcess.isAlive()).thenReturn(false);
		
		// Inject mocks
		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);
		
		// Execute & Verify
		S3270SessionException exception = assertThrows(
			S3270SessionException.class,
			() -> session.close()
		);
		
		assertTrue(exception.getMessage().contains("Error closing"));
	}

	@Test
	@DisplayName("close should notify listeners, handle non-alive process, and force-destroy on wait interruption")
	void testCloseListenersAndInterruptedProcessWait() throws Exception {
		AtomicBoolean listenerCalled = new AtomicBoolean(false);
		session.addCloseListener(() -> listenerCalled.set(true));

		BufferedWriter mockWriter = mock(BufferedWriter.class);
		BufferedReader mockReader = mock(BufferedReader.class);
		Process mockProcess = mock(Process.class);
		when(mockProcess.isAlive()).thenReturn(true);
		when(mockProcess.waitFor(2, TimeUnit.SECONDS)).thenThrow(new InterruptedException("wait interrupted"));

		setPrivateField(session, "writer", mockWriter);
		setPrivateField(session, "reader", mockReader);
		setPrivateField(session, "process", mockProcess);

		session.close();

		verify(mockProcess).destroy();
		verify(mockProcess).destroyForcibly();
		assertTrue(listenerCalled.get());

		// Also verify listener runs in finally even when close() throws S3270SessionException
		S3270Session failingSession = new S3270Session();
		AtomicBoolean failingListenerCalled = new AtomicBoolean(false);
		failingSession.addCloseListener(() -> failingListenerCalled.set(true));
		BufferedReader failingReader = mock(BufferedReader.class);
		doThrow(new IOException("reader close error")).when(failingReader).close();
		setPrivateField(failingSession, "reader", failingReader);

		assertThrows(S3270SessionException.class, failingSession::close);
		assertTrue(failingListenerCalled.get());
	}
	
	// ============== HELPER METHODS ==============
	
	/**
	 * Utility method to inject private fields for testing.
	 * Uses reflection to set private fields on the session object.
	 */
	private void setPrivateField(Object target, String fieldName, Object value) {
		try {
			var field = target.getClass().getDeclaredField(fieldName);
			field.setAccessible(true);
			field.set(target, value);
		} catch (Exception e) {
			throw new RuntimeException(
				String.format("Failed to set private field '%s'", fieldName), e
			);
		}
	}

}
