package io.github.marcosws.terminus3270.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Dimension;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import io.github.marcosws.terminus3270.viewer.ui.CommandsDialog;
import io.github.marcosws.terminus3270.viewer.ui.ConsoleDialog;
import io.github.marcosws.terminus3270.viewer.ui.KeysDialog;
import io.github.marcosws.terminus3270.viewer.ui.UIComponents;

@DisplayName("TerminalViewer Unit Tests")
class TerminalViewerTest extends UIComponents {

	private JFrame mockFrame;
	private AtomicBoolean continued;
	private AtomicBoolean aborted;
	private AtomicBoolean throwOnAbort;
	private AtomicInteger abortConfirmAnswer;
	private List<String> shownDialogs;
	private TerminalViewer viewer;

	@BeforeEach
	void setUp() {
		mockFrame = mock(JFrame.class);
		when(mockFrame.getPreferredSize()).thenReturn(new Dimension(740, 540));

		continued = new AtomicBoolean(false);
		aborted = new AtomicBoolean(false);
		throwOnAbort = new AtomicBoolean(false);
		abortConfirmAnswer = new AtomicInteger(JOptionPane.NO_OPTION);
		shownDialogs = new ArrayList<>();

		viewer = new TerminalViewer(
				mockFrame,
				() -> continued.set(true),
				(f, t, d) -> {},
				t -> {},
				f -> "1,1",
				f -> "1,1",
				(f, s, d) -> "",
				(r, c, s) -> "",
				(r, c, t) -> {},
				k -> {},
				c -> "ok\n",
				() -> {
					aborted.set(true);
					if (throwOnAbort.get()) {
						throw new RuntimeException("abort failure");
					}
				}) {
			@Override
			void showMessageDialog(String msg, String title, int messageType) {
				shownDialogs.add(title + ":" + messageType + ":" + msg);
			}

			@Override
			int showAbortConfirmDialog() {
				return abortConfirmAnswer.get();
			}
		};
	}

	@Test
	@DisplayName("Constructor should configure frame size, close behavior, and initial toolbar state")
	void testConstructorFrameConfiguration() {
		assertEquals(mockFrame, viewer.getFrame());
		assertNotNull(viewer.getStatusBar());
		assertFalse(viewer.getContinueButton().isEnabled());

		verify(mockFrame).setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		verify(mockFrame).setSize(740, 540);
		verify(mockFrame).setMinimumSize(new Dimension(700, 480));
		verify(mockFrame).setResizable(true);
		verify(mockFrame).addWindowListener(any(WindowListener.class));
	}

	@Test
	@DisplayName("show should make the main frame visible on EDT")
	void testShow() throws Exception {
		viewer.show();
		flushEdt();

		verify(mockFrame).setVisible(true);
	}

	@Test
	@DisplayName("updateScreen should frame new content and ignore null or duplicate screens")
	void testUpdateScreen() throws Exception {
		viewer.updateScreen(null);
		flushEdt();
		assertEquals("", viewer.getScreenPanel().getAreaScreen().getText());

		viewer.updateScreen("Welcome to Mainframe");
		flushEdt();
		String firstText = viewer.getScreenPanel().getAreaScreen().getText();
		assertTrue(firstText.contains("Welcome to Mainframe"));
		assertEquals(0, viewer.getScreenPanel().getAreaScreen().getCaretPosition());

		// Duplicate screen should not rewrite area
		viewer.getScreenPanel().getAreaScreen().setText("custom-marker");
		viewer.updateScreen("Welcome to Mainframe");
		flushEdt();
		assertEquals("custom-marker", viewer.getScreenPanel().getAreaScreen().getText());
	}

	@Test
	@DisplayName("setContinueEnabled should toggle button and update status bar when enabled")
	void testSetContinueEnabled() throws Exception {
		viewer.setContinueEnabled(true);
		flushEdt();

		assertTrue(viewer.getContinueButton().isEnabled());
		assertTrue(viewer.getStatusBar().getStatusBar().getText().contains("Script paused — click Continue"));

		viewer.setContinueEnabled(false);
		flushEdt();

		assertFalse(viewer.getContinueButton().isEnabled());
	}

	@Test
	@DisplayName("warn and error should show corresponding dialogs and warn should update status bar")
	void testWarnAndError() throws Exception {
		viewer.warn("Missing field");
		viewer.error("Connection lost");
		flushEdt();

		assertTrue(viewer.getStatusBar().getStatusBar().getText().contains("Missing field"));
		assertEquals(
				List.of(
						"Warning:" + JOptionPane.WARNING_MESSAGE + ":Missing field",
						"Error:" + JOptionPane.ERROR_MESSAGE + ":Connection lost"),
				shownDialogs);
	}

	@Test
	@DisplayName("Toolbar buttons should open Keys, Commands, Console and run Continue")
	void testToolbarButtons() {
		KeysDialog mockKeys = mock(KeysDialog.class);
		CommandsDialog mockCommands = mock(CommandsDialog.class);
		ConsoleDialog mockConsole = mock(ConsoleDialog.class);

		viewer.setKeysDialog(mockKeys);
		viewer.setCommandsDialog(mockCommands);
		viewer.setConsoleDialog(mockConsole);

		viewer.getKeysButton().doClick();
		viewer.getCommandsButton().doClick();
		viewer.getConsoleButton().doClick();
		viewer.getContinueButton().setEnabled(true);
		viewer.getContinueButton().doClick();

		verify(mockKeys).showKeysWindow();
		verify(mockCommands).showCommandsWindow();
		verify(mockConsole).showConsoleWindow();
		assertTrue(continued.get());
		assertTrue(viewer.getActionLogPanel().getActionLogArea().getText().contains("button=Continue"));
	}

	@Test
	@DisplayName("Abort button should run abort callback only when user confirms Yes")
	void testAbortButtonConfirmation() throws Exception {
		abortConfirmAnswer.set(JOptionPane.NO_OPTION);
		viewer.getAbortButton().doClick();
		assertFalse(aborted.get());

		abortConfirmAnswer.set(JOptionPane.YES_OPTION);
		viewer.getAbortButton().doClick();
		assertTrue(aborted.get());
	}

	@Test
	@DisplayName("Abort button should fallback to close when abort callback throws")
	void testAbortButtonFallbackCloseOnException() throws Exception {
		abortConfirmAnswer.set(JOptionPane.YES_OPTION);
		throwOnAbort.set(true);

		viewer.getAbortButton().doClick();
		flushEdt();

		assertTrue(aborted.get());
		verify(mockFrame).dispose();
	}

	@Test
	@DisplayName("Closing main window should trigger Abort Session confirmation")
	void testWindowClosingConfirmation() {
		ArgumentCaptor<WindowListener> captor = ArgumentCaptor.forClass(WindowListener.class);
		verify(mockFrame, atLeastOnce()).addWindowListener(captor.capture());
		WindowListener listener = captor.getValue();

		abortConfirmAnswer.set(JOptionPane.NO_OPTION);
		listener.windowClosing(new WindowEvent(mockFrame, WindowEvent.WINDOW_CLOSING));
		assertFalse(aborted.get());

		abortConfirmAnswer.set(JOptionPane.YES_OPTION);
		listener.windowClosing(new WindowEvent(mockFrame, WindowEvent.WINDOW_CLOSING));
		assertTrue(aborted.get());
	}

	@Test
	@DisplayName("close should dispose all open dialogs and frame and tolerate repeated calls")
	void testCloseDisposesDialogsAndFrame() throws Exception {
		KeysDialog mockKeys = mock(KeysDialog.class);
		CommandsDialog mockCommands = mock(CommandsDialog.class);
		ConsoleDialog mockConsole = mock(ConsoleDialog.class);

		JDialog keysJDialog = mock(JDialog.class);
		JDialog commandsJDialog = mock(JDialog.class);
		JDialog consoleJDialog = mock(JDialog.class);

		when(mockKeys.getKeysDialog()).thenReturn(keysJDialog);
		when(mockCommands.getCommandsDialog()).thenReturn(commandsJDialog);
		when(mockConsole.getConsoleDialog()).thenReturn(consoleJDialog);

		viewer.setKeysDialog(mockKeys);
		viewer.setCommandsDialog(mockCommands);
		viewer.setConsoleDialog(mockConsole);

		viewer.close();
		flushEdt();

		verify(keysJDialog).dispose();
		verify(commandsJDialog).dispose();
		verify(consoleJDialog).dispose();
		verify(mockKeys).setKeysDialog(null);
		verify(mockCommands).setCommandsDialog(null);
		verify(mockConsole).setConsoleDialog(null);
		verify(mockFrame, times(1)).dispose();

		// Second call should not fail when dialogs are nulled out
		viewer.close();
		flushEdt();
		verify(mockFrame, times(2)).dispose();
		verify(keysJDialog, never()).setVisible(true);
	}

	private static void flushEdt() throws Exception {
		SwingUtilities.invokeAndWait(() -> {});
		SwingUtilities.invokeAndWait(() -> {});
	}
}
