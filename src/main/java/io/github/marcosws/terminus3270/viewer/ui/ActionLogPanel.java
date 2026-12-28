package io.github.marcosws.terminus3270.viewer.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.time.LocalTime;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class ActionLogPanel extends UIComponents {
	
    private static final String FONT_TYPE_LINUX = "Monospaced";
    private static final String FONT_TYPE_WINDOWS = "Consolas";
	
    private final JPanel logPanel;
    private final JButton copyLogButton;
    private final JTextArea actionLogArea;
    private final StatusBar statusBar;

    public JPanel getLogPanel() {
		return logPanel;
	}

	public JButton getCopyLogButton() {
		return copyLogButton;
	}

    public JTextArea getActionLogArea() {
		return actionLogArea;
	}

	public ActionLogPanel() {
		this(null);
	}

	public ActionLogPanel(StatusBar statusBar) {
		this.statusBar = statusBar;

		logPanel = new JPanel(new BorderLayout());
		logPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

		JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
		topPanel.setBackground(new Color(245, 247, 250));

		copyLogButton = createButton("Copy Log to Clipboard");
		copyLogButton.setPreferredSize(new Dimension(200, BTN_SIZE.height));
		copyLogButton.setToolTipText("Copy terminal actions log to the system clipboard");
		copyLogButton.addActionListener(e -> copyLogToClipboard());
		topPanel.add(copyLogButton);

        String osName = System.getProperty("os.name").toLowerCase();
        String fontType = (osName.contains("win") ? FONT_TYPE_WINDOWS : FONT_TYPE_LINUX);
		
        actionLogArea = new JTextArea(8, 84);
        actionLogArea.setFont(new Font(fontType, Font.PLAIN, 11));
        actionLogArea.setEditable(false);
        actionLogArea.setLineWrap(false);
        actionLogArea.setFocusable(true);
        actionLogArea.setBackground(new Color(245, 247, 250));
        actionLogArea.setForeground(Color.GRAY);
        actionLogArea.setBorder(BorderFactory.createCompoundBorder(
        		BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        actionLogArea.append("=== Terminal actions log ===\n");

        logPanel.add(topPanel, BorderLayout.NORTH);
        logPanel.add(new JScrollPane(actionLogArea), BorderLayout.CENTER);
    }

    /**
     * Copies the full terminal actions log text to the system clipboard.
     */
    public void copyLogToClipboard() {
    	copyLogToClipboard(Toolkit.getDefaultToolkit().getSystemClipboard());
    }

    void copyLogToClipboard(Clipboard clipboard) {
    	String logText = actionLogArea.getText();
    	clipboard.setContents(new StringSelection(logText), null);
    	recordAction("Copy Log", "logCopied=true; chars=" + logText.length());
    	if (statusBar != null) {
    		statusBar.setStatus("Log copied to clipboard");
    	}
    }
    
	
    public void recordAction(String action, String details) {
        String time = LocalTime.now().format(TIME_FMT);
        String log = "[" + time + "] " + action + (details != null && !details.isEmpty() ? " | " + details : "");
        actionLogArea.append(log + "\n");
        actionLogArea.setCaretPosition(actionLogArea.getDocument().getLength());
    }

}
