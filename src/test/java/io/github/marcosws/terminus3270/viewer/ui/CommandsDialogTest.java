package io.github.marcosws.terminus3270.viewer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.marcosws.terminus3270.viewer.TerminalViewer;

@DisplayName("CommandsDialog Unit Tests")
class CommandsDialogTest {

	private TerminalViewer mockViewer;
	private StatusBar statusBar;
	private ActionLogPanel actionLogPanel;
	private ActionScriptPanel actionScriptPanel;
	private ScreenPanel screenPanel;
	private Clipboard localClipboard;

	private List<String> recordedCalls;
	private AtomicBoolean throwOnAction;
	private AtomicReference<String> cursorResult;
	private AtomicReference<String> positionAfterResult;
	private AtomicReference<String> getTextResult;
	private AtomicReference<String> getTextByCursorResult;

	private CommandsDialog dialog;

	@BeforeEach
	void setUp() {
		mockViewer = mock(TerminalViewer.class);
		statusBar = new StatusBar();
		actionLogPanel = new ActionLogPanel();
		actionScriptPanel = new ActionScriptPanel();
		screenPanel = new ScreenPanel();
		localClipboard = new Clipboard("commands-test-clipboard");

		recordedCalls = new ArrayList<>();
		throwOnAction = new AtomicBoolean(false);
		cursorResult = new AtomicReference<>("2,5");
		positionAfterResult = new AtomicReference<>("2,15");
		getTextResult = new AtomicReference<>("VALUE123");
		getTextByCursorResult = new AtomicReference<>("MAINFRAME");

		dialog = new CommandsDialog(
				mockViewer,
				statusBar,
				actionLogPanel,
				actionScriptPanel,
				screenPanel,
				(field, text, dir) -> {
					if (throwOnAction.get()) throw new RuntimeException("sendText failed");
					recordedCalls.add("sendText:" + field + ":" + text + ":" + dir);
				},
				text -> {
					if (throwOnAction.get()) throw new RuntimeException("sendOnly failed");
					recordedCalls.add("sendOnly:" + text);
				},
				field -> {
					if (throwOnAction.get()) throw new RuntimeException("getCursor failed");
					return cursorResult.get();
				},
				field -> {
					if (throwOnAction.get()) throw new RuntimeException("getPosAfter failed");
					return positionAfterResult.get();
				},
				(field, size, dir) -> {
					if (throwOnAction.get()) throw new RuntimeException("getText failed");
					return getTextResult.get() + ":" + dir;
				},
				(row, col, size) -> {
					if (throwOnAction.get()) throw new RuntimeException("getTextByCursor failed");
					return getTextByCursorResult.get();
				},
				(row, col, text) -> {
					if (throwOnAction.get()) throw new RuntimeException("sendByPos failed");
					recordedCalls.add("sendByPos:" + row + ":" + col + ":" + text);
				}) {
			@Override
			Clipboard getSystemClipboard() {
				return localClipboard;
			}
		};
	}

	@Test
	@DisplayName("createCommandsPanel should build panel and toggle position-dependent buttons")
	void testPanelAndPositionDependentButtons() {
		assertNotNull(dialog.createCommandsPanel());
		assertFalse(dialog.getGetTextByPositionButton().isEnabled());
		assertFalse(dialog.getSendTextByPositionButton().isEnabled());

		dialog.getRowField().setText("3");
		assertFalse(dialog.getGetTextByPositionButton().isEnabled());

		dialog.getColField().setText("10");
		assertTrue(dialog.getGetTextByPositionButton().isEnabled());
		assertTrue(dialog.getSendTextByPositionButton().isEnabled());

		dialog.getClearFieldsButton().doClick();
		assertEquals("", dialog.getRowField().getText());
		assertEquals("", dialog.getColField().getText());
		assertEquals("20", dialog.getSizeField().getText());
		assertFalse(dialog.getGetTextByPositionButton().isEnabled());
		assertFalse(dialog.getSendTextByPositionButton().isEnabled());
	}

	@Test
	@DisplayName("Copy buttons should copy screen or selection and warn when nothing is selected")
	void testCopyButtons() throws Exception {
		screenPanel.getAreaScreen().setText("Username: ibmuser");

		dialog.getCopyButton().doClick();
		assertEquals("Username: ibmuser", localClipboard.getData(DataFlavor.stringFlavor));
		assertTrue(actionScriptPanel.getActionScriptArea().getText().contains("emulator.getScreen()"));

		screenPanel.getAreaScreen().select(0, 0);
		dialog.getCopySelectedToFieldButton().doClick();
		dialog.getCopySelectedToTextButton().doClick();
		verify(mockViewer, org.mockito.Mockito.times(2)).warn("Select text in Screen");

		screenPanel.getAreaScreen().select(0, 9);
		dialog.getCopySelectedToFieldButton().doClick();
		assertEquals("Username:", dialog.getFieldLabel().getText());

		screenPanel.getAreaScreen().select(10, 17);
		dialog.getCopySelectedToTextButton().doClick();
		assertEquals("ibmuser", dialog.getFieldValue().getText());
	}

	@Test
	@DisplayName("Send Text and Send Text By Field should validate, execute, record scripts, and handle errors")
	void testSendTextButtons() {
		dialog.getSendTextOnlyButton().doClick();
		verify(mockViewer).warn("Informe o Text (text).");

		dialog.getFieldValue().setText("hello");
		dialog.getSendTextOnlyButton().doClick();
		assertTrue(recordedCalls.contains("sendOnly:hello"));
		assertTrue(actionScriptPanel.getActionScriptArea().getText().contains("emulator.sendString(\"hello\");"));

		dialog.getSendTextByFieldButton().doClick();
		verify(mockViewer).warn("Informe o Field (label).");

		dialog.getFieldLabel().setText("User:");
		for (String dir : List.of("Right Field", "Left Field", "Above Field", "Below Field")) {
			dialog.getDirectionCombo().setSelectedItem(dir);
			dialog.getSendTextByFieldButton().doClick();
			assertTrue(recordedCalls.contains("sendText:User::hello:" + dir));
		}

		String scripts = actionScriptPanel.getActionScriptArea().getText();
		assertTrue(scripts.contains("emulator.sendTextByLabel(\"User:\",\"hello\");"));
		assertTrue(scripts.contains("emulator.sendTextByLabel(\"User:\",\"hello\", 0, -1);"));
		assertTrue(scripts.contains("emulator.sendTextByLabel(\"User:\",\"hello\", -1, 0);"));
		assertTrue(scripts.contains("emulator.sendTextByLabel(\"User:\",\"hello\", 1, 0);"));

		throwOnAction.set(true);
		dialog.getSendTextOnlyButton().doClick();
		verify(mockViewer).error("sendOnly failed");
		dialog.getSendTextByFieldButton().doClick();
		verify(mockViewer).error("sendText failed");
	}

	@Test
	@DisplayName("Get Text should validate inputs, handle all directions, and report errors")
	void testGetTextButton() {
		dialog.getGetTextButton().doClick();
		verify(mockViewer).warn("Informe o Field (label).");

		dialog.getFieldLabel().setText("User:");
		dialog.getSizeField().setText("0");
		dialog.getGetTextButton().doClick();
		verify(mockViewer).warn("Size deve ser um número positivo.");

		dialog.getSizeField().setText("12");
		for (String dir : List.of("Right Field", "Left Field", "Above Field", "Below Field")) {
			dialog.getDirectionCombo().setSelectedItem(dir);
			dialog.getGetTextButton().doClick();
			assertEquals("VALUE123:" + dir, dialog.getFieldValue().getText());
		}

		String scripts = actionScriptPanel.getActionScriptArea().getText();
		assertTrue(scripts.contains("emulator.getTextFromField(\"User:\",12);"));
		assertTrue(scripts.contains("emulator.getTextBeforeField(\"User:\", 12);"));
		assertTrue(scripts.contains("emulator.getTextAboveField(\"User:\", 12, 1);"));
		assertTrue(scripts.contains("emulator.getTextBelowField(\"User:\", 12, 1);"));

		throwOnAction.set(true);
		dialog.getGetTextButton().doClick();
		verify(mockViewer).error("getText failed");
	}

	@Test
	@DisplayName("Get Position and Get Position After Field should populate coordinates and handle errors")
	void testPositionLookupButtons() {
		dialog.getGetPositionButton().doClick();
		verify(mockViewer).warn(contains("Informe o Field (texto a localizar)"));

		dialog.getFieldValue().setText("MAINFRAME");
		dialog.getGetPositionButton().doClick();
		assertEquals("2", dialog.getRowField().getText());
		assertEquals("5", dialog.getColField().getText());
		assertEquals("9", dialog.getSizeField().getText());
		assertEquals("MAINFRAME", dialog.getFieldValue().getText());
		assertTrue(actionScriptPanel.getActionScriptArea().getText().contains("emulator.getPositionStartField"));

		cursorResult.set("invalid");
		dialog.getGetPositionButton().doClick();
		verify(mockViewer).error(contains("Resposta de posição inválida"));

		dialog.getGetPositionAfterFieldButton().doClick();
		verify(mockViewer).warn(contains("Informe o Field (label), ex: Username:"));

		dialog.getFieldLabel().setText("Username:");
		dialog.getGetPositionAfterFieldButton().doClick();
		assertEquals("2", dialog.getRowField().getText());
		assertEquals("15", dialog.getColField().getText());
		assertTrue(dialog.getGetTextByPositionButton().isEnabled());
		assertTrue(dialog.getSendTextByPositionButton().isEnabled());
		assertTrue(actionScriptPanel.getActionScriptArea().getText().contains("emulator.getPositionField"));

		positionAfterResult.set("bad");
		dialog.getGetPositionAfterFieldButton().doClick();
		verify(mockViewer).error("Resposta de posição inválida: 'bad'");
	}

	@Test
	@DisplayName("Position-based Get Text and Send Text should validate coordinates and record scripts")
	void testPositionBasedReadAndWrite() {
		dialog.getRowField().setText("4");
		dialog.getColField().setText("12");
		dialog.getSizeField().setText("8");
		dialog.getFieldValue().setText("ibmuser");

		dialog.getSendTextByPositionButton().doClick();
		assertTrue(recordedCalls.contains("sendByPos:4:12:ibmuser"));
		assertTrue(actionScriptPanel.getActionScriptArea().getText()
				.contains("emulator.moveAndSendString(4,12, \"ibmuser\");"));

		dialog.getGetTextByPositionButton().doClick();
		assertEquals("MAINFRAME", dialog.getFieldValue().getText());
		assertTrue(actionScriptPanel.getActionScriptArea().getText()
				.contains("emulator.getText(new CursorPosition(4,12), 8);"));

		dialog.getRowField().setText("abc");
		dialog.getGetTextByPositionButton().doClick();
		verify(mockViewer).warn("Row deve ser um número positivo.");

		dialog.getRowField().setText("4");
		throwOnAction.set(true);
		dialog.getSendTextByPositionButton().doClick();
		verify(mockViewer).error("sendByPos failed");
		dialog.getGetTextByPositionButton().doClick();
		verify(mockViewer).error("getTextByCursor failed");
	}
}
