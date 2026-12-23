package io.github.marcosws.terminus3270.viewer.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import io.github.marcosws.terminus3270.viewer.TerminalViewer;

/**
 * UI tab component for executing raw {@code s3270} commands via {@code sendCommand(command)}
 * and inspecting the returned output.
 */
public class CommandPanel extends UIComponents {

	private final JPanel commandPanel;
	private final JTextField commandField;
	private final JButton sendCommandButton;
	private final JTextArea resultArea;

	private final TerminalViewer terminalViewer;
	private final StatusBar statusBar;
	private final ActionLogPanel actionLogPanel;
	private final ActionScriptPanel actionScriptPanel;
	private final Function<String, String> onSendCommand;

	/**
	 * Creates the Command tab panel with input field, {@code Send Command} button, and result area.
	 *
	 * @param terminalViewer parent viewer for warning/error dialogs
	 * @param statusBar status bar updated during command execution
	 * @param actionLogPanel log panel where actions are recorded
	 * @param actionScriptPanel script panel where generated Java calls are recorded
	 * @param onSendCommand callback that executes the raw command and returns the s3270 response
	 */
	public CommandPanel(
			TerminalViewer terminalViewer,
			StatusBar statusBar,
			ActionLogPanel actionLogPanel,
			ActionScriptPanel actionScriptPanel,
			Function<String, String> onSendCommand) {
		this.terminalViewer = terminalViewer;
		this.statusBar = statusBar;
		this.actionLogPanel = actionLogPanel;
		this.actionScriptPanel = actionScriptPanel;
		this.onSendCommand = onSendCommand;

		commandPanel = new JPanel(new BorderLayout());
		commandPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

		JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
		inputPanel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
		inputPanel.setBackground(new Color(245, 247, 250));

		commandField = new JTextField();
		commandField.setFont(new Font("Monospaced", Font.PLAIN, 12));
		commandField.setToolTipText("s3270 command (ex: Ascii(), MoveCursor(1,1), Query(ConnectionState))");
		commandField.addActionListener(e -> executeCommand());

		sendCommandButton = createButton("Send Command");
		sendCommandButton.setToolTipText("Executes the command using emulator.sendCommand(command)");
		sendCommandButton.addActionListener(e -> executeCommand());

		inputPanel.add(commandField, BorderLayout.CENTER);
		inputPanel.add(sendCommandButton, BorderLayout.EAST);

		resultArea = new JTextArea(6, 84);
		resultArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
		resultArea.setEditable(false);
		resultArea.setLineWrap(false);
		resultArea.setFocusable(true);
		resultArea.setBackground(Color.BLACK);   // new Color(245, 247, 250)
		resultArea.setForeground(Color.ORANGE);
		resultArea.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY),
				BorderFactory.createEmptyBorder(4, 8, 4, 8)));

		commandPanel.add(inputPanel, BorderLayout.NORTH);
		commandPanel.add(new JScrollPane(resultArea), BorderLayout.CENTER);
		
        //areaScreen.setBackground(Color.BLACK);
        //areaScreen.setForeground(Color.CYAN);
	}

	/**
	 * Returns the root {@link JPanel} to be added as the Command tab.
	 *
	 * @return the Command tab panel
	 */
	public JPanel getCommandPanel() {
		return commandPanel;
	}

	/**
	 * Returns the text field where the user enters the {@code s3270} command.
	 *
	 * @return the command input {@link JTextField}
	 */
	public JTextField getCommandField() {
		return commandField;
	}

	/**
	 * Returns the {@code Send Command} button.
	 *
	 * @return the {@link JButton} that triggers command execution
	 */
	public JButton getSendCommandButton() {
		return sendCommandButton;
	}

	/**
	 * Returns the text area displaying the output returned by {@code sendCommand}.
	 *
	 * @return the result {@link JTextArea}
	 */
	public JTextArea getResultArea() {
		return resultArea;
	}

	private void executeCommand() {
		String command = commandField.getText().trim();
		if (command.isEmpty()) {
			terminalViewer.warn("Informe o comando s3270.");
			return;
		}
		try {
			statusBar.setStatus("Sending command '" + command + "'...");
			actionLogPanel.recordAction("Send Command", "command='" + command + "'");
			String result = onSendCommand.apply(command);
			String displayResult = result != null ? result : "";
			resultArea.setText(displayResult);
			resultArea.setCaretPosition(0);
			statusBar.setStatus("Command '" + command + "' executed");
			actionLogPanel.recordAction("Send Command", "command='" + command + "'; resultChars=" + displayResult.length());

			String escapedCommand = command.replace("\\", "\\\\").replace("\"", "\\\"");
			actionScriptPanel.recordScript(
					"emulator.sendCommand(\"" + escapedCommand + "\");",
					"Send Command '" + command + "'");
		} catch (Exception ex) {
			resultArea.setText("Error: " + ex.getMessage());
			statusBar.setStatus("Error: " + ex.getMessage());
			actionLogPanel.recordAction("Send Command", "command='" + command + "'; error='" + ex.getMessage() + "'");
			terminalViewer.error(ex.getMessage());
		}
	}
}
