package io.github.marcosws.terminus3270.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.marcosws.terminus3270.components.ScreenContent;
import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.exceptions.SessionAbortedException;
import io.github.marcosws.terminus3270.logger.TerminusLogger;
import io.github.marcosws.terminus3270.viewer.ui.StatusBar;

@DisplayName("ManagerViewerContent Unit Tests")
class ManagerViewerContentTest {

	private TerminusLogger mockLogger;
	private TerminalViewer mockViewer;
	private StatusBar statusBar;
	private ScreenContent screenContent;

	@BeforeEach
	void setUp() {
		mockLogger = mock(TerminusLogger.class);
		mockViewer = mock(TerminalViewer.class);
		statusBar = new StatusBar();
		when(mockViewer.getStatusBar()).thenReturn(statusBar);
		screenContent = new ScreenContent("MAINFRAME SCREEN");
	}

	private TestableManagerViewerContent createManager(EmulatorMode mode, TerminusLogger logger) {
		return new TestableManagerViewerContent(mode, logger);
	}

	@Test
	@DisplayName("Headless mode should not launch viewer and pauseScreenViewer should warn and return")
	void testHeadlessModeBehavior() {
		TestableManagerViewerContent manager = createManager(EmulatorMode.HEADLESS_MODE, mockLogger);

		assertEquals(EmulatorMode.HEADLESS_MODE, manager.getEmulatorMode());
		assertFalse(manager.isAborted());

		manager.showViewer();
		verify(mockViewer, never()).show();

		manager.pauseScreenViewer();
		verify(mockLogger).warn(contains("pauseScript() was called without a viewer"));

		manager.updateScreenViewer();
		verify(mockLogger).debug(eq("[HEADLESS MODE] Current screen:\n{}"), any());

		manager.setStatus("Ignored");
		manager.closeViewer();
		verify(mockViewer, never()).close();
	}

	@Test
	@DisplayName("Viewer mode should launch viewer, set ready status, update screen, and close cleanly")
	void testViewerModeLifecycle() throws Exception {
		TestableManagerViewerContent manager = createManager(EmulatorMode.VIEWER_MODE, mockLogger);

		manager.showViewer();
		SwingUtilities.invokeAndWait(() -> {});
		verify(mockViewer).show();
		assertTrue(statusBar.getStatusBar().getText().contains("Viewer ready"));

		manager.updateScreenViewer();
		verify(mockViewer).updateScreen("MAINFRAME SCREEN");
		verify(mockLogger).debug(eq("[VIEWER MODE] Current screen:\n{}"), eq("MAINFRAME SCREEN"));

		manager.setStatus("Connected");
		SwingUtilities.invokeAndWait(() -> {});
		assertTrue(statusBar.getStatusBar().getText().contains("Connected"));

		manager.closeViewer();
		manager.closeViewer(); // second call must be a safe no-op
		verify(mockViewer, times(1)).close();
	}

	@Test
	@DisplayName("pauseScreenViewer should throw SessionAbortedException immediately when already aborted")
	void testPauseThrowsWhenAlreadyAborted() {
		TestableManagerViewerContent manager = createManager(EmulatorMode.VIEWER_MODE, null);
		manager.showViewer();
		manager.markAborted();

		assertTrue(manager.isAborted());
		assertThrows(SessionAbortedException.class, manager::pauseScreenViewer);
	}

	@Test
	@DisplayName("pauseScreenViewer should block until continueScreen is called")
	void testPauseAndContinueSynchronization() throws Exception {
		TestableManagerViewerContent manager = createManager(EmulatorMode.VIEWER_MODE, mockLogger);
		manager.showViewer();

		// Calling continueScreen while not paused should be a safe no-op
		manager.continueScreen();
		verify(mockViewer, never()).setContinueEnabled(false);

		CountDownLatch finished = new CountDownLatch(1);
		AtomicReference<Throwable> error = new AtomicReference<>();

		Thread scriptThread = new Thread(() -> {
			try {
				manager.pauseScreenViewer();
			} catch (Throwable t) {
				error.set(t);
			} finally {
				finished.countDown();
			}
		});
		scriptThread.start();

		waitUntil(() -> {
			try {
				verify(mockViewer).setContinueEnabled(true);
				return true;
			} catch (AssertionError e) {
				return false;
			}
		});

		manager.continueScreen();
		assertTrue(finished.await(3, TimeUnit.SECONDS));
		assertEquals(null, error.get());
		verify(mockViewer, times(2)).setContinueEnabled(false);
	}

	@Test
	@DisplayName("pauseScreenViewer should throw SessionAbortedException when aborted during pause")
	void testPauseThrowsWhenAbortedDuringWait() throws Exception {
		TestableManagerViewerContent manager = createManager(EmulatorMode.VIEWER_MODE, mockLogger);
		manager.showViewer();

		CountDownLatch finished = new CountDownLatch(1);
		AtomicReference<Throwable> error = new AtomicReference<>();

		Thread scriptThread = new Thread(() -> {
			try {
				manager.pauseScreenViewer();
			} catch (Throwable t) {
				error.set(t);
			} finally {
				finished.countDown();
			}
		});
		scriptThread.start();

		waitUntil(() -> {
			try {
				verify(mockViewer).setContinueEnabled(true);
				return true;
			} catch (AssertionError e) {
				return false;
			}
		});

		manager.markAborted();
		manager.closeViewer();

		assertTrue(finished.await(3, TimeUnit.SECONDS));
		assertTrue(error.get() instanceof SessionAbortedException);
	}

	@Test
	@DisplayName("pauseScreenViewer should throw IllegalStateException and restore interrupt flag when interrupted")
	void testPauseInterruptedThrowsIllegalState() throws Exception {
		TestableManagerViewerContent manager = createManager(EmulatorMode.VIEWER_MODE, mockLogger);
		manager.showViewer();

		CountDownLatch finished = new CountDownLatch(1);
		AtomicReference<Throwable> error = new AtomicReference<>();
		AtomicReference<Boolean> interruptedAfter = new AtomicReference<>(false);

		Thread scriptThread = new Thread(() -> {
			try {
				manager.pauseScreenViewer();
			} catch (Throwable t) {
				error.set(t);
				interruptedAfter.set(Thread.currentThread().isInterrupted());
			} finally {
				finished.countDown();
			}
		});
		scriptThread.start();

		waitUntil(() -> {
			try {
				verify(mockViewer).setContinueEnabled(true);
				return true;
			} catch (AssertionError e) {
				return false;
			}
		});

		scriptThread.interrupt();
		assertTrue(finished.await(3, TimeUnit.SECONDS));
		assertTrue(error.get() instanceof IllegalStateException);
		assertTrue(interruptedAfter.get());
	}

	@Test
	@DisplayName("Default protected handler hooks should return expected fallback values")
	void testDefaultHandlerHooks() {
		TestableManagerViewerContent manager = createManager(EmulatorMode.HEADLESS_MODE, null);

		manager.handleSendTextFromViewer("User:", "admin", "Right Field");
		assertEquals("", manager.handleGetTextFromViewer("User:", 10, "Right Field"));
		manager.handleKeyFromViewer("Enter");
		assertEquals("0,0", manager.handleGetCursorFromViewer("User:"));
		assertEquals("", manager.handleGetTextByCursorFromViewer(1, 1, 5));
		manager.handleAbortSessionFromViewer();
		assertEquals("0,0", manager.handleGetPositionAfterFieldFromViewer("User:"));
		manager.handleSendTextByPositionFromViewer(1, 1, "admin");
		manager.handleSendOnlyTextFromViewer("admin");
		assertEquals("", manager.handleSendCommandFromViewer("Ascii()"));
	}

	private static void waitUntil(java.util.function.BooleanSupplier condition) throws InterruptedException {
		long deadline = System.currentTimeMillis() + 3000;
		while (System.currentTimeMillis() < deadline) {
			if (condition.getAsBoolean()) {
				return;
			}
			Thread.sleep(15);
		}
		throw new AssertionError("Condition was not satisfied before timeout");
	}

	private class TestableManagerViewerContent extends ManagerViewerContent {

		TestableManagerViewerContent(EmulatorMode mode, TerminusLogger logger) {
			super(mode, logger);
		}

		@Override
		TerminalViewer createTerminalViewer() {
			return mockViewer;
		}

		@Override
		public ScreenContent getScreenContent() {
			return screenContent;
		}
	}
}
