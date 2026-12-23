package io.github.marcosws.terminus3270.viewer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ActionLogPanel Unit Tests")
class ActionLogPanelTest {

	@Test
	@DisplayName("Copy Log to Clipboard button should appear at top and copy log content")
	void testCopyLogButtonAtTopAndCopiesContent() throws Exception {
		StatusBar statusBar = new StatusBar();
		ActionLogPanel panel = new ActionLogPanel(statusBar);
		panel.recordAction("Enter", "key='Enter'");

		assertEquals("Copy Log to Clipboard", panel.getCopyLogButton().getText());
		BorderLayout layout = (BorderLayout) panel.getLogPanel().getLayout();
		assertTrue(layout.getLayoutComponent(BorderLayout.NORTH) != null);

		Clipboard localClipboard = new Clipboard("test-log-clipboard");
		panel.copyLogToClipboard(localClipboard);

		String copied = (String) localClipboard.getData(DataFlavor.stringFlavor);
		assertTrue(copied.contains("=== Terminal actions log ==="));
		assertTrue(copied.contains("key='Enter'"));
		assertTrue(panel.getActionLogArea().getText().contains("Copy Log"));
	}
}
