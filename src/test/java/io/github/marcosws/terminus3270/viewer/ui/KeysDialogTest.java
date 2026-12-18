package io.github.marcosws.terminus3270.viewer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.marcosws.terminus3270.viewer.TerminalViewer;

@DisplayName("KeysDialog Unit Tests")
class KeysDialogTest {

	@Test
	@DisplayName("createKeysPanel should contain Up, Down, Left and Right buttons and emit actions/scripts")
	void testDirectionalButtonsPresentAndFunctional() {
		TerminalViewer mockViewer = mock(TerminalViewer.class);
		ActionLogPanel actionLogPanel = new ActionLogPanel();
		ActionScriptPanel actionScriptPanel = new ActionScriptPanel();
		StatusBar statusBar = new StatusBar();
		List<String> sentKeys = new ArrayList<>();

		KeysDialog keysDialog = new KeysDialog(
				mockViewer,
				actionLogPanel,
				actionScriptPanel,
				statusBar,
				sentKeys::add);

		JPanel panel = keysDialog.createKeysPanel(sentKeys::add);
		Map<String, JButton> buttons = collectButtons(panel);

		for (String dir : List.of("Up", "Down", "Left", "Right")) {
			JButton btn = buttons.get(dir);
			assertNotNull(btn, "Expected button '" + dir + "' in KeysDialog panel");
			btn.doClick();
		}

		assertEquals(List.of("Up", "Down", "Left", "Right"), sentKeys);

		String scriptText = actionScriptPanel.getActionScriptArea().getText();
		assertTrue(scriptText.contains("emulator.up();"));
		assertTrue(scriptText.contains("emulator.down();"));
		assertTrue(scriptText.contains("emulator.left();"));
		assertTrue(scriptText.contains("emulator.right();"));
	}

	private static Map<String, JButton> collectButtons(Container container) {
		Map<String, JButton> buttons = new HashMap<>();
		for (Component comp : container.getComponents()) {
			if (comp instanceof JButton) {
				JButton btn = (JButton) comp;
				buttons.put(btn.getText(), btn);
			} else if (comp instanceof Container) {
				buttons.putAll(collectButtons((Container) comp));
			}
		}
		return buttons;
	}
}
