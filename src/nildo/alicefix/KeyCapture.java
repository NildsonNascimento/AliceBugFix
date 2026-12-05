package nildo.alicefix;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.HashMap;
import java.util.Map;

import static nildo.alicefix.App.*;

/** "Press a key" dialog that returns the Unreal Engine 3 key name (or "None"). */
final class KeyCapture {
    private KeyCapture() {}

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        for (char c = 'A'; c <= 'Z'; c++) NAMES.put((int) c, String.valueOf(c));
        String[] digits = {"Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine"};
        for (int i = 0; i <= 9; i++) {
            NAMES.put(KeyEvent.VK_0 + i, digits[i]);
            NAMES.put(KeyEvent.VK_NUMPAD0 + i, "NumPad" + digits[i]);
        }
        for (int i = 1; i <= 12; i++) NAMES.put(KeyEvent.VK_F1 + i - 1, "F" + i);
        Object[][] m = {
                {KeyEvent.VK_SPACE, "SpaceBar"}, {KeyEvent.VK_ENTER, "Enter"}, {KeyEvent.VK_ESCAPE, "Escape"}, {KeyEvent.VK_TAB, "Tab"},
                {KeyEvent.VK_BACK_SPACE, "BackSpace"}, {KeyEvent.VK_CAPS_LOCK, "CapsLock"}, {KeyEvent.VK_UP, "Up"}, {KeyEvent.VK_DOWN, "Down"},
                {KeyEvent.VK_LEFT, "Left"}, {KeyEvent.VK_RIGHT, "Right"}, {KeyEvent.VK_INSERT, "Insert"}, {KeyEvent.VK_DELETE, "Delete"},
                {KeyEvent.VK_HOME, "Home"}, {KeyEvent.VK_END, "End"}, {KeyEvent.VK_PAGE_UP, "PageUp"}, {KeyEvent.VK_PAGE_DOWN, "PageDown"},
                {KeyEvent.VK_MULTIPLY, "Multiply"}, {KeyEvent.VK_ADD, "Add"}, {KeyEvent.VK_SUBTRACT, "Subtract"}, {KeyEvent.VK_DECIMAL, "Decimal"},
                {KeyEvent.VK_DIVIDE, "Divide"}, {KeyEvent.VK_BACK_QUOTE, "Tilde"}, {KeyEvent.VK_DEAD_ACUTE, "Tilde"}, {KeyEvent.VK_SEMICOLON, "Semicolon"},
                {KeyEvent.VK_COMMA, "Comma"}, {KeyEvent.VK_PERIOD, "Period"}, {KeyEvent.VK_SLASH, "Slash"}, {KeyEvent.VK_QUOTE, "Quote"},
                {KeyEvent.VK_OPEN_BRACKET, "LeftBracket"}, {KeyEvent.VK_CLOSE_BRACKET, "RightBracket"}, {KeyEvent.VK_BACK_SLASH, "Backslash"},
                {KeyEvent.VK_MINUS, "Underscore"}, {KeyEvent.VK_EQUALS, "Equals"}, {KeyEvent.VK_PAUSE, "Pause"},
        };
        for (Object[] e : m) NAMES.put((Integer) e[0], (String) e[1]);
    }

    static String nameOf(KeyEvent e) {
        int c = e.getKeyCode();
        boolean right = e.getKeyLocation() == KeyEvent.KEY_LOCATION_RIGHT;
        if (c == KeyEvent.VK_SHIFT) return right ? "RightShift" : "LeftShift";
        if (c == KeyEvent.VK_CONTROL) return right ? "RightControl" : "LeftControl";
        if (c == KeyEvent.VK_ALT) return right ? "RightAlt" : "LeftAlt";
        return NAMES.get(c);
    }

    /** @return the new key name, "None" to clear, or null when cancelled. */
    static String ask(Window owner, String action, String current) {
        JDialog d = new JDialog(owner, "Set key", Dialog.ModalityType.APPLICATION_MODAL);
        String[] result = {null};
        JPanel p = new JPanel(new BorderLayout(0, 12)) {
            @Override protected void paintComponent(Graphics g) { g.setColor(CARD); g.fillRect(0, 0, getWidth(), getHeight()); }
        };
        p.setBorder(new EmptyBorder(18, 22, 16, 22));
        JLabel t = new JLabel("<html><b>" + action + "</b><br><br>Press a key, click a mouse button or scroll the wheel inside this window.<br>"
                + "Current: <b>" + current + "</b></html>");
        t.setForeground(TEXT);
        t.setFont(BODY);
        p.add(t, BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        b.setOpaque(false);
        JButton clear = new JButton("Clear (None)");
        JButton cancel = new JButton("Cancel");
        clear.setFocusable(false);
        cancel.setFocusable(false);
        clear.addActionListener(e -> { result[0] = "None"; d.dispose(); });
        cancel.addActionListener(e -> d.dispose());
        b.add(clear);
        b.add(cancel);
        p.add(b, BorderLayout.SOUTH);
        d.setContentPane(p);
        d.setFocusTraversalKeysEnabled(false);
        p.setFocusTraversalKeysEnabled(false);

        KeyEventDispatcher ked = e -> {
            if (e.getID() != KeyEvent.KEY_PRESSED || !d.isActive()) return false;
            String n = nameOf(e);
            if (n != null) { result[0] = n; d.dispose(); }
            return true;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(ked);
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (e.getSource() != p && e.getSource() != t) return;
                switch (e.getButton()) {
                    case MouseEvent.BUTTON1 -> result[0] = "LeftMouseButton";
                    case MouseEvent.BUTTON2 -> result[0] = "MiddleMouseButton";
                    case MouseEvent.BUTTON3 -> result[0] = "RightMouseButton";
                    case 4 -> result[0] = "ThumbMouseButton";
                    case 5 -> result[0] = "ThumbMouseButton2";
                    default -> { return; }
                }
                d.dispose();
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                result[0] = e.getWheelRotation() < 0 ? "MouseScrollUp" : "MouseScrollDown";
                d.dispose();
            }
        };
        p.addMouseListener(ma);
        p.addMouseWheelListener(ma);
        t.addMouseListener(ma);
        t.addMouseWheelListener(ma);
        d.setSize(460, 210);
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(ked);
        return result[0];
    }
}
