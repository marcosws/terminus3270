package io.github.marcosws.terminus3270.viewer.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.enums.PAKey;
import io.github.marcosws.terminus3270.enums.PFKey;
import io.github.marcosws.terminus3270.enums.WaitType;

public class ActionScriptPanel extends UIComponents {

    private static final Set<String> KEYWORDS = Set.of(
        "WAIT", "SEND", "KEY", "ENTER", "CLEAR", "PF", "PA", "READ", "IF", "ELSE", "END"
    );
    
	 // Grupos:
	 // 1: comentário //
	 // 2: string "..."
	 // 3: acesso qualificado (ex.: PFKey.PF3, session.pressPF)
	 // 4: identificador simples (ex.: pressPF, PF3, if)
	 // 5: número
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
    		"(//[^\\n]*)"
    			    + "|(\"(?:\\\\.|[^\"\\\\])*\")"
    			    + "|\\b([A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)+)\\b"
    			    + "|\\b([A-Za-z_][A-Za-z0-9_]*)\\b"
    			    + "|\\b(\\d+)\\b"
    );

    private final JTextPane actionScriptArea;
    private final JScrollPane scrollPane;

    private final SimpleAttributeSet normalStyle = new SimpleAttributeSet();
    private final SimpleAttributeSet commentStyle = new SimpleAttributeSet();
    private final SimpleAttributeSet stringStyle = new SimpleAttributeSet();
    private final SimpleAttributeSet keywordStyle = new SimpleAttributeSet();
    private final SimpleAttributeSet numberStyle = new SimpleAttributeSet();
    
    private final SimpleAttributeSet actionEnumStyle = new SimpleAttributeSet();
    private final SimpleAttributeSet keyEnumStyle = new SimpleAttributeSet();

    private Set<String> actionTokens = Set.of();
    private Set<String> keyTokens = Set.of();
    private Set<String> methodTokens = Set.of();
    private Set<String> qualifiedEnumTokens = Set.of();

    public JTextPane getActionScriptArea() {
        return actionScriptArea;
    }
    
    public JScrollPane getScrollPane() {
        return scrollPane;
    }

    public ActionScriptPanel() {
        initStyles();

        actionScriptArea = new JTextPane();
        actionScriptArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        actionScriptArea.setEditable(false);
        actionScriptArea.setFocusable(true);
        actionScriptArea.setBackground(Color.BLACK);
        actionScriptArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        scrollPane = new JScrollPane(
                actionScriptArea,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
            );
            scrollPane.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

            // Tamanho fixo inicial (equivalente aproximado ao JTextArea(8, 84))
            Dimension fixedSize = new Dimension(680, 140);
            scrollPane.setPreferredSize(fixedSize);
            scrollPane.setMinimumSize(fixedSize);

        appendStyled("// ======== Script =========\n");
    }

    private void initStyles() {
        StyleConstants.setForeground(normalStyle, Color.CYAN);

        StyleConstants.setForeground(commentStyle, Color.GREEN);
        StyleConstants.setItalic(commentStyle, true);

        StyleConstants.setForeground(stringStyle, Color.MAGENTA);

        StyleConstants.setForeground(keywordStyle, new Color(15, 76, 129));
        StyleConstants.setBold(keywordStyle, true);

        StyleConstants.setForeground(numberStyle, Color.ORANGE);
    }

    public void recordScript(String script, String comment) {
        String time = LocalTime.now().format(TIME_FMT);
        String commentScript = "// [" + time + "] " + (comment != null && !comment.isEmpty() ? " | " + comment : "");

        String safeScript = script != null ? script : "";
        String block = commentScript + "\n" + safeScript + "\n";

        appendStyled(block);
        actionScriptArea.setCaretPosition(actionScriptArea.getDocument().getLength());
    }

    private void appendStyled(String text) {
        StyledDocument doc = actionScriptArea.getStyledDocument();
        int startOffset = doc.getLength();

        try {
            doc.insertString(startOffset, text, normalStyle);
            highlightRange(startOffset, text.length());
        } catch (BadLocationException ignored) {
        }
    }

    private void highlightRange(int startOffset, int length) {
        StyledDocument doc = actionScriptArea.getStyledDocument();
        if (length <= 0 || startOffset < 0 || startOffset + length > doc.getLength()) {
            return;
        }

        try {
            String segment = doc.getText(startOffset, length);
            doc.setCharacterAttributes(startOffset, length, normalStyle, true);

            Matcher matcher = TOKEN_PATTERN.matcher(segment);
            while (matcher.find()) {
                AttributeSet style = null;

                String comment = matcher.group(1);
                String stringLiteral = matcher.group(2);
                String qualified = matcher.group(3);
                String simple = matcher.group(4);
                String number = matcher.group(5);

                if (comment != null) {
                    style = commentStyle;
                } else if (stringLiteral != null) {
                    style = stringStyle;
                } else if (qualified != null) {
                    if (qualifiedEnumTokens.contains(qualified)) {
                        style = keyEnumStyle;
                    } else {
                        int dotIdx = qualified.lastIndexOf('.');
                        if (dotIdx >= 0) {
                            String member = qualified.substring(dotIdx + 1);
                            String upperMember = member.toUpperCase(Locale.ROOT);
                            if (methodTokens.contains(member) || actionTokens.contains(upperMember)) {
                                style = actionEnumStyle;
                            } else if (keyTokens.contains(upperMember)) {
                                style = keyEnumStyle;
                            }
                        }
                    }
                } else if (simple != null) {
                    String upper = simple.toUpperCase(Locale.ROOT);
                    if (actionTokens.contains(upper) || methodTokens.contains(simple)) {
                        style = actionEnumStyle;
                    } else if (keyTokens.contains(upper)) {
                        style = keyEnumStyle;
                    } else if (KEYWORDS.contains(upper)) {
                        style = keywordStyle;
                    }
                } else if (number != null) {
                    style = numberStyle;
                }

                if (style != null) {
                    doc.setCharacterAttributes(
                        startOffset + matcher.start(),
                        matcher.end() - matcher.start(),
                        style,
                        true
                    );
                }
            }
        } catch (BadLocationException ignored) {
        }
    }

    public void clearScripts() {
        SwingUtilities.invokeLater(() -> {
            try {
                StyledDocument doc = actionScriptArea.getStyledDocument();
                doc.remove(0, doc.getLength());
                appendStyled("// ======== Script =========\n");
            } catch (BadLocationException ignored) {
            }
        });
    }
    
    private static Set<String> fromEnums(Class<? extends Enum<?>>... enumClasses) {
        Set<String> tokens = new HashSet<>();
        for (Class<? extends Enum<?>> enumClass : enumClasses) {
            for (Enum<?> constant : enumClass.getEnumConstants()) {
                tokens.add(constant.name().toUpperCase(Locale.ROOT));
            }
        }
        return Set.copyOf(tokens);
    }
    
    private void initEnumStyles() {
        StyleConstants.setForeground(actionEnumStyle, new Color(15, 76, 129));
        StyleConstants.setBold(actionEnumStyle, true);

        StyleConstants.setForeground(keyEnumStyle, new Color(136, 46, 145));
        StyleConstants.setBold(keyEnumStyle, true);

        // Exemplo com seus enums (substitua pelos tipos reais do pacote)
        actionTokens = fromEnums(EmulatorMode.class, WaitType.class);
        keyTokens = fromEnums(PFKey.class, PAKey.class);
    }
    
    private static Set<String> qualifiedEnumTokens(Class<? extends Enum<?>>... enumClasses) {
        Set<String> tokens = new HashSet<>();
        for (Class<? extends Enum<?>> enumClass : enumClasses) {
            String prefix = enumClass.getSimpleName() + ".";
            for (Enum<?> constant : enumClass.getEnumConstants()) {
                tokens.add(prefix + constant.name());
            }
        }
        return Set.copyOf(tokens);
    }
}