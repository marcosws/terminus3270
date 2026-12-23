package io.github.marcosws.terminus3270.viewer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;

import javax.swing.text.AttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ActionScriptPanel Unit Tests")
class ActionScriptPanelTest {

	@Test
	@DisplayName("Copy Script to Clipboard button should appear at top and copy script content")
	void testCopyScriptButtonAtTopAndCopiesContent() throws Exception {
		StatusBar statusBar = new StatusBar();
		ActionLogPanel actionLogPanel = new ActionLogPanel();
		ActionScriptPanel panel = new ActionScriptPanel(statusBar, actionLogPanel);
		panel.recordScript("emulator.enter();", "Key = Enter");

		assertEquals("Copy Script to Clipboard", panel.getCopyScriptButton().getText());
		BorderLayout layout = (BorderLayout) panel.getScriptPanel().getLayout();
		assertTrue(layout.getLayoutComponent(BorderLayout.NORTH) != null);

		Clipboard localClipboard = new Clipboard("test-clipboard");
		panel.copyScriptToClipboard(localClipboard);

		String copied = (String) localClipboard.getData(DataFlavor.stringFlavor);
		assertTrue(copied.contains("emulator.enter();"));
		assertTrue(actionLogPanel.getActionLogArea().getText().contains("Copy Script"));
	}

	@Test
	@DisplayName("recordScript should highlight PFKey, PAKey, WaitType, EmulatorMode and emulator methods")
	void testEnumAndMethodSyntaxHighlighting() throws Exception {
		ActionScriptPanel panel = new ActionScriptPanel();
		panel.recordScript(
				"emulator.pressPF(PFKey.PF3);\n"
				+ "emulator.pressPA(PAKey.PA1);\n"
				+ "emulator.waitFor(WaitType.UNLOCK);\n"
				+ "new S3270Emulator(session, EmulatorMode.VIEWER_MODE);",
				"Highlight test");

		StyledDocument doc = panel.getActionScriptArea().getStyledDocument();
		String text = doc.getText(0, doc.getLength());

		assertTrue(text.contains("PFKey.PF3"));
		assertTrue(text.contains("PAKey.PA1"));
		assertTrue(text.contains("WaitType.UNLOCK"));
		assertTrue(text.contains("EmulatorMode.VIEWER_MODE"));

		Color pfColor = foregroundAt(doc, text, "PFKey.PF3");
		Color paColor = foregroundAt(doc, text, "PAKey.PA1");
		Color waitColor = foregroundAt(doc, text, "WaitType.UNLOCK");
		Color modeColor = foregroundAt(doc, text, "EmulatorMode.VIEWER_MODE");
		Color methodColor = foregroundAt(doc, text, "emulator.pressPF");

		assertEquals(pfColor, paColor);
		assertEquals(waitColor, modeColor);
		assertEquals(waitColor, methodColor);
		assertTrue(StyleConstants.isBold(doc.getCharacterElement(text.indexOf("PFKey.PF3")).getAttributes()));
		assertTrue(StyleConstants.isBold(doc.getCharacterElement(text.indexOf("WaitType.UNLOCK")).getAttributes()));
	}

	private static Color foregroundAt(StyledDocument doc, String text, String token) {
		int idx = text.indexOf(token);
		assertTrue(idx >= 0, "Expected token in document: " + token);
		AttributeSet attrs = doc.getCharacterElement(idx).getAttributes();
		return StyleConstants.getForeground(attrs);
	}
}
