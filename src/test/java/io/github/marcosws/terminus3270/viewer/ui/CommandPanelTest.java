package io.github.marcosws.terminus3270.viewer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.marcosws.terminus3270.viewer.TerminalViewer;

@DisplayName("CommandPanel Unit Tests")
class CommandPanelTest {

	@Test
	@DisplayName("Send Command button should execute callback, display output, and record log/script")
	void testSendCommandButtonExecutesAndDisplaysResult() {
		TerminalViewer mockViewer = mock(TerminalViewer.class);
		StatusBar statusBar = new StatusBar();
		ActionLogPanel actionLogPanel = new ActionLogPanel();
		ActionScriptPanel actionScriptPanel = new ActionScriptPanel();

		CommandPanel panel = new CommandPanel(
				mockViewer,
				statusBar,
				actionLogPanel,
				actionScriptPanel,
				cmd -> "command=" + cmd + "\nok\n");

		assertEquals("Send Command", panel.getSendCommandButton().getText());

		panel.getCommandField().setText("Query(ConnectionState)");
		panel.getSendCommandButton().doClick();

		assertEquals("command=Query(ConnectionState)\nok\n", panel.getResultArea().getText());
		assertTrue(actionLogPanel.getActionLogArea().getText().contains("Send Command"));
		assertTrue(actionScriptPanel.getActionScriptArea().getText().contains("emulator.sendCommand(\"Query(ConnectionState)\");"));
	}

	@Test
	@DisplayName("Empty command should warn and not invoke callback")
	void testEmptyCommandWarns() {
		TerminalViewer mockViewer = mock(TerminalViewer.class);
		StatusBar statusBar = new StatusBar();
		ActionLogPanel actionLogPanel = new ActionLogPanel();
		ActionScriptPanel actionScriptPanel = new ActionScriptPanel();

		CommandPanel panel = new CommandPanel(
				mockViewer,
				statusBar,
				actionLogPanel,
				actionScriptPanel,
				cmd -> "should-not-run");

		panel.getCommandField().setText("   ");
		panel.getSendCommandButton().doClick();

		verify(mockViewer).warn("Informe o comando s3270.");
		verify(mockViewer, never()).error(anyString());
		assertEquals("", panel.getResultArea().getText());
	}

	@Test
	@DisplayName("Exception from sendCommand callback should show error in result area and viewer")
	void testCommandExceptionShowsError() {
		TerminalViewer mockViewer = mock(TerminalViewer.class);
		StatusBar statusBar = new StatusBar();
		ActionLogPanel actionLogPanel = new ActionLogPanel();
		ActionScriptPanel actionScriptPanel = new ActionScriptPanel();

		CommandPanel panel = new CommandPanel(
				mockViewer,
				statusBar,
				actionLogPanel,
				actionScriptPanel,
				cmd -> {
					throw new RuntimeException("S3270 error");
				});

		panel.getCommandField().setText("Invalid()");
		panel.getSendCommandButton().doClick();

		verify(mockViewer).error("S3270 error");
		assertEquals("Error: S3270 error", panel.getResultArea().getText());
	}
}
