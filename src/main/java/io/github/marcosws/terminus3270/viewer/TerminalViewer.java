package io.github.marcosws.terminus3270.viewer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import io.github.marcosws.terminus3270.utils.Utils;
import io.github.marcosws.terminus3270.viewer.ui.ActionLogPanel;
import io.github.marcosws.terminus3270.viewer.ui.ActionScriptPanel;
import io.github.marcosws.terminus3270.viewer.ui.CommandPanel;
import io.github.marcosws.terminus3270.viewer.ui.CommandsDialog;
import io.github.marcosws.terminus3270.viewer.ui.ConsoleDialog;
import io.github.marcosws.terminus3270.viewer.ui.KeysDialog;
import io.github.marcosws.terminus3270.viewer.ui.ScreenPanel;
import io.github.marcosws.terminus3270.viewer.ui.StatusBar;
import io.github.marcosws.terminus3270.viewer.ui.UIComponents;

/**
 * TODO implements records scripts in buttons for features
 */
public class TerminalViewer extends UIComponents implements ActionListener {

    private final JFrame frame;

    private final JButton continueButton;
    private final JButton abortButton;
    private String lastScreen = "";
    private JButton keysButton;
    private JButton commandsButton;
    private JButton consoleButton;
    private Runnable onContinue;
    private Runnable onAbortSession;
    
    private KeysDialog keysDialog;
    private CommandsDialog commandsDialog;
    private ConsoleDialog consoleDialog;
    private ScreenPanel screenPanel;
    private ActionLogPanel actionLogPanel;
    private ActionScriptPanel actionScriptPanel;
    private CommandPanel commandPanel;
    private StatusBar statusBar;
    
	public StatusBar getStatusBar() {
		return statusBar;
	}

	public JFrame getFrame() {
		return frame;
	}

	/**
     * @param onContinue          Continue
     * @param onSendText          (field, text, direction)
     * @param onGetCursor         field → "row,col"
     * @param onGetText           (field, size, direction) → value
     * @param onGetTextByCursor   (row, col, size) → value
     * @param onKeyAction         nome da tecla: "Enter", "PF3", "PA1"...
     * @param onSendCommand       command → resposta do s3270
     * @param onAbortSession      encerra sessão + fecha viewer
     */
    public TerminalViewer(Runnable onContinue,
            TriConsumer<String, String, String> onSendText,
            Consumer<String> onSendTextOnly,
            Function<String, String> onGetCursor,
            Function<String, String> onGetPositionAfterField,
            TriFunction<String, Integer, String, String> onGetText,
            TriFunction<Integer, Integer, Integer, String> onGetTextByCursor,
            TriConsumer<Integer, Integer, String> onSendTextByPosition,
            Consumer<String> onKeyAction,
            Function<String, String> onSendCommand,
            Runnable onAbortSession) {
        this(new JFrame("Terminus 3270 - Terminal Viewer"),
                onContinue,
                onSendText,
                onSendTextOnly,
                onGetCursor,
                onGetPositionAfterField,
                onGetText,
                onGetTextByCursor,
                onSendTextByPosition,
                onKeyAction,
                onSendCommand,
                onAbortSession);
    }

    TerminalViewer(JFrame frame,
            Runnable onContinue,
            TriConsumer<String, String, String> onSendText,
            Consumer<String> onSendTextOnly,
            Function<String, String> onGetCursor,
            Function<String, String> onGetPositionAfterField,
            TriFunction<String, Integer, String, String> onGetText,
            TriFunction<Integer, Integer, Integer, String> onGetTextByCursor,
            TriConsumer<Integer, Integer, String> onSendTextByPosition,
            Consumer<String> onKeyAction,
            Function<String, String> onSendCommand,
            Runnable onAbortSession) {
    	
    	this.onContinue = onContinue;
    	this.onAbortSession = onAbortSession;

        this.frame = frame;
        statusBar = new StatusBar();
        actionLogPanel = new ActionLogPanel(statusBar);
        screenPanel = new ScreenPanel();
        actionScriptPanel = new ActionScriptPanel(statusBar, actionLogPanel);
        commandPanel = new CommandPanel(this, statusBar, actionLogPanel, actionScriptPanel, onSendCommand);
        consoleDialog = new ConsoleDialog(this, actionLogPanel, actionScriptPanel, commandPanel);
        keysDialog = new KeysDialog(this, actionLogPanel, actionScriptPanel ,statusBar, onKeyAction);
        commandsDialog = new CommandsDialog(
        		this, 
        		statusBar, 
        		actionLogPanel,
        		actionScriptPanel,
        		screenPanel,
        		onSendText, 
        		onSendTextOnly, 
        		onGetCursor,
        		onGetPositionAfterField, 
        		onGetText, 
        		onGetTextByCursor, 
        		onSendTextByPosition);

        
        List<Image> icons = new ArrayList<>();
        addIcons(icons, "/icons/terminus3270_16.png");
        addIcons(icons, "/icons/terminus3270_32.png");

        if (!icons.isEmpty()) {
            frame.setIconImages(icons);
        }

        continueButton = createToolbarButton("Continue");
        continueButton.setEnabled(false);
        continueButton.setForeground(new Color(0, 160, 0));
        continueButton.addActionListener(this);
        
        abortButton = createToolbarButton("Abort Session");
        abortButton.setForeground(new Color(160, 0, 0));
        abortButton.addActionListener(this);
        
        commandsButton = createToolbarButton("Commands");
        commandsButton.setToolTipText("Open the window using terminal commands (Send Text, Get Text, etc.)");
        commandsButton.setForeground(new Color(0, 0, 160));
        commandsButton.addActionListener(this);
        
        keysButton = createToolbarButton("Keys");
        keysButton.setToolTipText("Opens the window using the PF, PA, Enter, Tab, etc. keys.");
        keysButton.setForeground(new Color(0, 0, 160));
        keysButton.addActionListener(this);

        consoleButton = createToolbarButton("Console");
        consoleButton.setToolTipText("Opens the window with the Log, Script, and Command tabs");
        consoleButton.setForeground(new Color(0, 0, 160));
        consoleButton.addActionListener(this);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        buttonsPanel.add(continueButton);
        buttonsPanel.add(commandsButton);
        buttonsPanel.add(keysButton);
        buttonsPanel.add(consoleButton);
        buttonsPanel.add(abortButton);

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(buttonsPanel, BorderLayout.WEST);

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(new JScrollPane(screenPanel.getAreaScreen()), BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.add(statusBar.getStatusBar(), BorderLayout.SOUTH);

        frame.add(northPanel, BorderLayout.NORTH);
        frame.add(centerPanel, BorderLayout.CENTER);
        frame.add(footerPanel, BorderLayout.SOUTH);

        frame.pack();
        Dimension preferred = frame.getPreferredSize();
        int frameWidth = Math.max(740, preferred != null ? preferred.width : 0);
        int frameHeight = Math.max(540, preferred != null ? preferred.height : 0);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmAndAbortSession();
            }
        });
        frame.setLocationRelativeTo(null);
        frame.setSize(frameWidth, frameHeight);
        frame.setMinimumSize(new Dimension(700, 480));
        frame.setResizable(true);
        
    }

	public void warn(String msg) {
        statusBar.setStatus(msg);
        showMessageDialog(msg, "Warning", JOptionPane.WARNING_MESSAGE);
    }

    public void error(String msg) {
        showMessageDialog(msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    void showMessageDialog(String msg, String title, int messageType) {
        JOptionPane.showMessageDialog(frame, msg, title, messageType);
    }

    int showAbortConfirmDialog() {
        return JOptionPane.showConfirmDialog(frame,
                "Sign out and close the viewer?",
                "Abort Session",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
    }

    JButton getContinueButton() {
        return continueButton;
    }

    JButton getAbortButton() {
        return abortButton;
    }

    JButton getKeysButton() {
        return keysButton;
    }

    JButton getCommandsButton() {
        return commandsButton;
    }

    JButton getConsoleButton() {
        return consoleButton;
    }

    ScreenPanel getScreenPanel() {
        return screenPanel;
    }

    ActionLogPanel getActionLogPanel() {
        return actionLogPanel;
    }

    void setKeysDialog(KeysDialog keysDialog) {
        this.keysDialog = keysDialog;
    }

    void setCommandsDialog(CommandsDialog commandsDialog) {
        this.commandsDialog = commandsDialog;
    }

    void setConsoleDialog(ConsoleDialog consoleDialog) {
        this.consoleDialog = consoleDialog;
    }



    // -------------------------------------------------------------------------
    // API pública
    // -------------------------------------------------------------------------
    public void show() {
        SwingUtilities.invokeLater(() -> frame.setVisible(true));
    }

    public void updateScreen(String screen) {
        if (screen == null || screen.equals(lastScreen)) return;
        lastScreen = screen;
        SwingUtilities.invokeLater(() -> {
        	screenPanel.getAreaScreen().setText(Utils.frameText(screen));
        	screenPanel.getAreaScreen().setCaretPosition(0);
        });
    }



    public void setContinueEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            continueButton.setEnabled(enabled);
            if (enabled) statusBar.setStatus("Script paused — click Continue");
        });
    }

    public void close() {
        SwingUtilities.invokeLater(() -> {
            if (commandsDialog != null && commandsDialog.getCommandsDialog() != null) {
                commandsDialog.getCommandsDialog().dispose();
                commandsDialog.setCommandsDialog(null);
                commandsDialog = null;
            }
            if (keysDialog != null && keysDialog.getKeysDialog() != null) {
                keysDialog.getKeysDialog().dispose();
                keysDialog.setKeysDialog(null);
                keysDialog = null;
            }
            if (consoleDialog != null && consoleDialog.getConsoleDialog() != null) {
                consoleDialog.getConsoleDialog().dispose();
                consoleDialog.setConsoleDialog(null);
                consoleDialog = null;
            }
            if (frame != null) frame.dispose();
        });
    }
    
    
    private static void addIcons(List<Image> listIcons, String caminho) {
        URL url = TerminalViewer.class.getResource(caminho);
        if (url != null) {
        	listIcons.add(new ImageIcon(url).getImage());
        } else {
            System.err.println("Ícone não encontrado: " + caminho);
        }
    }

	@Override
	public void actionPerformed(ActionEvent event) {
		
		if(event.getSource().equals(keysButton)) {
			keysDialog.showKeysWindow();
		}
		else if(event.getSource().equals(commandsButton)) {
			commandsDialog.showCommandsWindow();
		}
		else if(event.getSource().equals(consoleButton)) {
			consoleDialog.showConsoleWindow();
		}
		else if(event.getSource().equals(continueButton)) {
            actionLogPanel.recordAction("Continue", "button=Continue");
            onContinue.run();
		}
		else if(event.getSource().equals(abortButton)) {
            confirmAndAbortSession();
		}
	
	}

	private void confirmAndAbortSession() {
        int opt = showAbortConfirmDialog();
        if (opt == JOptionPane.YES_OPTION) {
            try {
                onAbortSession.run();
            } catch (Exception ex) {
                close();
            }
        }
	}
	
	
	private JButton createToolbarButton(String text) {
		JButton btn = createButton(text);
		btn.setPreferredSize(new Dimension(132, BTN_SIZE.height));
		return btn;
	}
	
	
}