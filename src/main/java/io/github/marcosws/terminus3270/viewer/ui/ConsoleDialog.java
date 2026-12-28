package io.github.marcosws.terminus3270.viewer.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Image;
import java.util.List;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import io.github.marcosws.terminus3270.viewer.TerminalViewer;

/**
 * Separate non-modal window hosting the {@link JTabbedPane} with the
 * {@code Log}, {@code Script}, and {@code Command} tabs.
 */
public class ConsoleDialog extends UIComponents {

	private JDialog consoleDialog;
	private final JFrame frame;
	private final JTabbedPane tabbedPane;
	private final ActionLogPanel actionLogPanel;
	private final ActionScriptPanel actionScriptPanel;
	private final CommandPanel commandPanel;

	/**
	 * Returns the underlying {@link JDialog}, or {@code null} if not created yet.
	 *
	 * @return the console {@link JDialog}
	 */
	public JDialog getConsoleDialog() {
		return consoleDialog;
	}

	/**
	 * Sets the underlying {@link JDialog} reference.
	 *
	 * @param consoleDialog the {@link JDialog} instance (or {@code null} on dispose)
	 */
	public void setConsoleDialog(JDialog consoleDialog) {
		this.consoleDialog = consoleDialog;
	}

	/**
	 * Returns the {@link JTabbedPane} containing {@code Log}, {@code Script}, and {@code Command}.
	 *
	 * @return the {@link JTabbedPane} instance
	 */
	public JTabbedPane getTabbedPane() {
		return tabbedPane;
	}

	/**
	 * Creates a {@link ConsoleDialog} bound to the main viewer frame and shared tab panels.
	 *
	 * @param terminalViewer parent {@link TerminalViewer}
	 * @param actionLogPanel panel displayed in the {@code Log} tab
	 * @param actionScriptPanel panel displayed in the {@code Script} tab
	 * @param commandPanel panel displayed in the {@code Command} tab
	 */
	public ConsoleDialog(
			TerminalViewer terminalViewer,
			ActionLogPanel actionLogPanel,
			ActionScriptPanel actionScriptPanel,
			CommandPanel commandPanel) {
		this.frame = terminalViewer.getFrame();
		this.actionLogPanel = actionLogPanel;
		this.actionScriptPanel = actionScriptPanel;
		this.commandPanel = commandPanel;
		this.tabbedPane = createTabbedPane();
	}

	/**
	 * Builds the {@link JTabbedPane} containing the {@code Log}, {@code Script}, and {@code Command} tabs.
	 *
	 * @return the configured {@link JTabbedPane}
	 */
	public JTabbedPane createTabbedPane() {
		JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("Log", actionLogPanel.getLogPanel());
		tabs.addTab("Script", actionScriptPanel.getScriptPanel());
		tabs.addTab("Command", commandPanel.getCommandPanel());
		return tabs;
	}

	/**
	 * Opens or brings to front the separate console window, matching the main viewer's size.
	 */
	public void showConsoleWindow() {
		if (consoleDialog != null && consoleDialog.isDisplayable()) {
			if (consoleDialog.isVisible()) {
				consoleDialog.toFront();
				return;
			}
			consoleDialog.setVisible(true);
			consoleDialog.toFront();
			return;
		}

		consoleDialog = new JDialog(frame, "Terminal Console", false);
		consoleDialog.setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);

		List<Image> icons = frame.getIconImages();
		if (icons != null && !icons.isEmpty()) {
			consoleDialog.setIconImages(icons);
		}

		JPanel content = new JPanel(new BorderLayout());
		content.add(tabbedPane, BorderLayout.CENTER);
		consoleDialog.setContentPane(content);

		Dimension mainSize = frame.getSize();
		if (mainSize.width > 0 && mainSize.height > 0) {
			consoleDialog.setSize(mainSize);
		} else {
			consoleDialog.pack();
			consoleDialog.setSize(740, 560);
		}
		consoleDialog.setMinimumSize(new Dimension(480, 320));
		consoleDialog.setLocationRelativeTo(frame);
		consoleDialog.setVisible(true);
	}
}
