package io.github.marcosws.terminus3270.viewer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import javax.swing.JTabbedPane;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.marcosws.terminus3270.viewer.TerminalViewer;

@DisplayName("ConsoleDialog Unit Tests")
class ConsoleDialogTest {

	@Test
	@DisplayName("createTabbedPane should host Log, Script and Command tabs")
	void testTabbedPaneContainsExpectedTabs() {
		TerminalViewer mockViewer = mock(TerminalViewer.class);
		ActionLogPanel actionLogPanel = new ActionLogPanel();
		ActionScriptPanel actionScriptPanel = new ActionScriptPanel();
		StatusBar statusBar = new StatusBar();
		CommandPanel commandPanel = new CommandPanel(
				mockViewer,
				statusBar,
				actionLogPanel,
				actionScriptPanel,
				cmd -> "ok\n");

		ConsoleDialog consoleDialog = new ConsoleDialog(
				mockViewer,
				actionLogPanel,
				actionScriptPanel,
				commandPanel);

		JTabbedPane tabs = consoleDialog.getTabbedPane();
		assertEquals(3, tabs.getTabCount());
		assertEquals("Log", tabs.getTitleAt(0));
		assertEquals("Script", tabs.getTitleAt(1));
		assertEquals("Command", tabs.getTitleAt(2));
	}
}
