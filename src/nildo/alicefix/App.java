package nildo.alicefix;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Alice: Madness Returns - Bug Fixer (portable). By Nildo. */
public final class App extends JFrame {
    static final Color BG = new Color(0x0D0A0E), CARD = new Color(0x1A1319), BORDER = new Color(0x3A2830),
            RED = new Color(0xB3242E), RED_HI = new Color(0xD8414A), GOLD = new Color(0xCDA65E),
            TEXT = new Color(0xEDE3D1), MUTED = new Color(0x9E8F86), GREEN = new Color(0x6CBF84);
    static final Font TITLE = font(new String[]{"Palatino Linotype", "Book Antiqua", "Georgia", "Serif"}, Font.BOLD, 24);
    static final Font H2 = font(new String[]{"Segoe UI Semibold", "Segoe UI", "SansSerif"}, Font.PLAIN, 14);
    static final Font BODY = font(new String[]{"Segoe UI", "SansSerif"}, Font.PLAIN, 13);
    static final Font MONO = font(new String[]{"Consolas", "Monospaced"}, Font.PLAIN, 12);

    private Fixes fixes;
    private final Fixes[] fixesRef = new Fixes[1];
    private ControlsPanel controls;
    private DisplayPanel display;
    private Path dir = Fixes.defaultDir();
    private final JTextArea log = new JTextArea();
    private final JLabel pathLabel = new JLabel();
    private final JPanel statusPanel = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JComboBox<String> keyBox = new JComboBox<>(Fixes.HYSTERIA_KEYS);
    private final JCheckBox cbControls = check("Fix umbrella + controls (attacks, jump, interact, menu)", true);
    private final JCheckBox cbHysteria = check("Fix Hysteria key", true);
    private final JCheckBox cbUmbrellaHys = check("The umbrella key also triggers Hysteria when it is ready (backup)", true);
    private final JCheckBox cbEssentials = check("Re-assign Menu (Esc) and Interact (C) if they are unassigned", true);
    private final JCheckBox cbLock = check("Lock AliceInput.ini (read-only) so the game can't undo the fixes", true);

    static Font font(String[] names, int style, int size) {
        java.util.Set<String> av = new java.util.HashSet<>(java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : names) if (av.contains(n)) return new Font(n, style, size);
        return new Font(names[names.length - 1], style, size);
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        SwingUtilities.invokeLater(() -> new App().setVisible(true));
    }

    App() {
        super("Alice: Madness Returns - Bug Fixer");
        setIconImages(icons());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(header(), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(10, 18, 10, 18));

        // status
        statusPanel.setOpaque(false);
        body.add(card("Status", statusPanel));
        body.add(Box.createVerticalStrut(10));

        // options
        JPanel opts = new JPanel(new GridLayout(0, 1, 0, 4));
        opts.setOpaque(false);
        opts.add(cbControls);
        JPanel hk = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        hk.setOpaque(false);
        hk.add(cbHysteria);
        hk.add(Box.createHorizontalStrut(10));
        keyBox.setPreferredSize(new Dimension(190, 26));
        hk.add(keyBox);
        opts.add(hk);
        opts.add(cbUmbrellaHys);
        cbUmbrellaHys.addActionListener(e -> { if (fixes != null) fixes.setUmbrellaBackup(cbUmbrellaHys.isSelected()); });
        opts.add(note("Hysteria only works when Alice is near death (the Hysteria icon appears and a sound plays). Enter usually does not reach the game, so use another key (V recommended) - it is changed in every key layout, including the game folder."));
        opts.add(cbEssentials);
        opts.add(cbLock);
        body.add(card("Fixes", opts));
        body.add(Box.createVerticalStrut(10));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(button("Apply fixes", true, this::apply));
        buttons.add(button("Restore originals", false, this::restore));
        buttons.add(button("Open folder", false, () -> { try { Desktop.getDesktop().open(dir.toFile()); } catch (Exception ignored) {} }));
        buttons.add(button("Change folder…", false, this::browse));
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        body.add(buttons);
        body.add(Box.createVerticalStrut(10));

        log.setEditable(false);
        log.setFont(MONO);
        log.setBackground(new Color(0x150F14));
        log.setForeground(TEXT);
        log.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane sp = new JScrollPane(log);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.setPreferredSize(new Dimension(600, 150));
        sp.setAlignmentX(LEFT_ALIGNMENT);
        body.add(sp);
        controls = new ControlsPanel(fixesRef, this::print, this::refresh);
        CardLayout cl = new CardLayout();
        JPanel pages = new JPanel(cl);
        pages.setOpaque(false);
        pages.add(body, "fixes");
        pages.add(controls, "controls");
        display = new DisplayPanel(fixesRef, this::print);
        pages.add(display, "display");
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        tabs.setBorder(new EmptyBorder(10, 18, 0, 18));
        JToggleButton t1 = tab("Bug fixes"), t2 = tab("Controls / Key bindings"), t3 = tab("Cursor · FPS · Resolution");
        ButtonGroup g = new ButtonGroup();
        g.add(t1); g.add(t2); g.add(t3);
        t1.setSelected(true);
        t1.addActionListener(e -> cl.show(pages, "fixes"));
        t2.addActionListener(e -> cl.show(pages, "controls"));
        t3.addActionListener(e -> { display.reload(); cl.show(pages, "display"); });
        tabs.add(t1); tabs.add(t2); tabs.add(t3);
        center.add(tabs, BorderLayout.NORTH);
        center.add(pages, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        pathLabel.setFont(BODY);
        pathLabel.setForeground(MUTED);
        pathLabel.setBorder(new EmptyBorder(6, 18, 8, 18));
        add(pathLabel, BorderLayout.SOUTH);

        setSize(820, 800);
        setMinimumSize(new Dimension(760, 700));
        setLocationRelativeTo(null);
        load();
    }

    // ================================================================ actions
    private void load() {
        fixes = new Fixes(dir, this::print);
        fixes.setUmbrellaBackup(cbUmbrellaHys.isSelected());
        fixesRef[0] = fixes;
        if (controls != null) controls.reload();
        if (display != null) display.reload();
        pathLabel.setText("Folder: " + dir);
        refresh();
        if (!fixes.found()) print("AliceInput.ini not found in " + fixes.configDir() + " - start the game once, or use \"Change folder…\".");
        else {
            try {
                Fixes.Status s = fixes.status();
                String cur = s.hysteriaKeyByProfile().values().stream().filter(v -> v.length() < 20 && !"None".equals(v)).filter(v -> !v.startsWith("Enter")).findFirst().orElse(Fixes.DEFAULT_HYSTERIA_KEY);
                keyBox.setSelectedItem(cur);
            } catch (Exception ignored) {}
            print("Ready. Close the game, choose the fixes and press \"Apply fixes\".");
        }
    }

    private void refresh() {
        statusPanel.removeAll();
        if (fixes == null || !fixes.found()) {
            statusPanel.add(statusRow(false, "Game config not found"));
        } else {
            try {
                Fixes.Status s = fixes.status();
                statusPanel.add(statusRow(s.umbrella(), "Umbrella (Block) command"));
                statusPanel.add(statusRow(s.controls(), "Controls templates (attacks, jump, interact, menu)"));
                java.util.List<String> sk = fixes.staticHysteriaKeys();
                statusPanel.add(statusRow(s.hysteriaTemplate(), "Hysteria key layout: " + (sk.isEmpty() ? "none" : String.join(", ", sk))
                        + (sk.equals(java.util.List.of("Enter")) ? " (Enter does not work - change it)" : "")));
                statusPanel.add(statusRow(fixes.gameConfigDir() != null, fixes.gameConfigDir() != null ? "Game folder found" : "Game folder not found (Steam)"));
                for (Map.Entry<String, String> e : s.hysteriaKeyByProfile().entrySet()) {
                    boolean ok = s.hysteriaTemplate() && !"None".equals(e.getValue()) && !"?".equals(e.getValue());
                    statusPanel.add(statusRow(ok, "Profile \"" + e.getKey() + "\": Hysteria key = " + e.getValue()));
                }
                for (Map.Entry<String, Boolean> e : s.essentialsByProfile().entrySet())
                    statusPanel.add(statusRow(e.getValue(), "Profile \"" + e.getKey() + "\": Menu and Interact keys assigned"));
                statusPanel.add(statusRow(s.inputLocked(), "AliceInput.ini locked (read-only)"));
            } catch (Exception ex) {
                statusPanel.add(statusRow(false, "Cannot read config: " + ex.getMessage()));
            }
        }
        statusPanel.revalidate();
        statusPanel.repaint();
    }

    private void apply() {
        if (fixes == null || !fixes.found()) { print("Config not found."); return; }
        if (Fixes.gameRunning()) {
            JOptionPane.showMessageDialog(this, "Close Alice: Madness Returns first.\nThe game keeps the controls in memory and would overwrite the fixes.",
                    "Game is running", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            fixes.setUmbrellaBackup(cbUmbrellaHys.isSelected());
            fixes.apply(cbControls.isSelected(), cbHysteria.isSelected() ? (String) keyBox.getSelectedItem() : null,
                    cbEssentials.isSelected(), cbLock.isSelected());
        } catch (Exception ex) {
            print("ERROR: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void restore() {
        if (fixes == null) return;
        if (Fixes.gameRunning()) { JOptionPane.showMessageDialog(this, "Close the game first."); return; }
        if (JOptionPane.showConfirmDialog(this, "Put back the original files (from before the first fix)?", "Restore",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try { fixes.restore(); } catch (Exception ex) { print("ERROR: " + ex.getMessage()); }
        refresh();
    }

    private void browse() {
        JFileChooser fc = new JFileChooser(dir.toFile());
        fc.setDialogTitle("Select the \"AliceGame\" folder (contains Config and CheckPoint)");
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path p = fc.getSelectedFile().toPath();
        if (!Files.isDirectory(p.resolve("Config")) && Files.isDirectory(p.resolve("AliceGame"))) p = p.resolve("AliceGame");
        dir = p;
        load();
    }

    private void print(String s) {
        SwingUtilities.invokeLater(() -> {
            log.append(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "  " + s + "\n");
            log.setCaretPosition(log.getDocument().getLength());
        });
    }

    // ================================================================ widgets
    private JComponent header() {
        JPanel h = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, new Color(0x2A0B12), getWidth(), 0, BG));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(RED);
                g2.fillRect(0, getHeight() - 2, getWidth(), 2);
            }
        };
        h.setBorder(new EmptyBorder(14, 18, 14, 18));
        List<Image> ic = icons();
        if (!ic.isEmpty()) {
            Image big = ic.get(ic.size() - 1).getScaledInstance(64, 64, Image.SCALE_SMOOTH);
            h.add(new JLabel(new ImageIcon(big)), BorderLayout.WEST);
        }
        JPanel t = new JPanel(new GridLayout(0, 1));
        t.setOpaque(false);
        JLabel small = new JLabel("B U G   F I X E R   ·   B Y   N I L D O");
        small.setFont(BODY.deriveFont(Font.BOLD, 11f));
        small.setForeground(RED_HI);
        JLabel title = new JLabel("Alice: Madness Returns");
        title.setFont(TITLE);
        title.setForeground(TEXT);
        JLabel sub = new JLabel("Umbrella, Hysteria, controls, cursor, FPS and resolution - fixed in one click");
        sub.setFont(BODY);
        sub.setForeground(MUTED);
        t.add(small); t.add(title); t.add(sub);
        h.add(t, BorderLayout.CENTER);
        return h;
    }

    static JPanel card(String title, JComponent content) {
        JPanel c = new JPanel(new BorderLayout(0, 8)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        c.setOpaque(false);
        c.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel t = new JLabel(title);
        t.setFont(H2);
        t.setForeground(GOLD);
        c.add(t, BorderLayout.NORTH);
        c.add(content, BorderLayout.CENTER);
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height + 400));
        return c;
    }

    private static JToggleButton tab(String text) {
        JToggleButton b = new JToggleButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean sel = isSelected();
                g2.setColor(sel ? new Color(0x2A1A21) : (getModel().isRollover() ? new Color(0x1F171D) : BG));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                if (sel) { g2.setColor(RED_HI); g2.fillRect(8, getHeight() - 3, getWidth() - 16, 3); }
                g2.setFont(H2);
                g2.setColor(sel ? TEXT : MUTED);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        b.setFont(H2);
        Dimension d = b.getPreferredSize();
        b.setPreferredSize(new Dimension(d.width + 16, 34));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JLabel statusRow(boolean ok, String text) {
        JLabel l = new JLabel(text, Glyphs.icon(ok ? "check" : "cross", 14, ok ? GREEN : RED_HI), JLabel.LEFT);
        l.setIconTextGap(8);
        l.setFont(BODY);
        l.setForeground(ok ? GREEN : RED_HI);
        return l;
    }

    static JLabel note(String html) {
        JLabel l = new JLabel("<html>" + html + "</html>");
        l.setFont(BODY.deriveFont(12f));
        l.setForeground(MUTED);
        return l;
    }

    static JCheckBox check(String text, boolean on) {
        JCheckBox c = new JCheckBox(text, on);
        c.setOpaque(false);
        c.setForeground(TEXT);
        c.setFont(BODY);
        c.setFocusPainted(false);
        return c;
    }

    static JButton button(String text, boolean primary, Runnable r) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean h = getModel().isRollover();
                g2.setColor(primary ? (h ? RED_HI : RED) : (h ? new Color(0x3A2C34) : new Color(0x2A2027)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(primary ? RED_HI : BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setFont(H2);
                g2.setColor(TEXT);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        b.setFont(H2);
        Dimension d = b.getPreferredSize();
        b.setPreferredSize(new Dimension(d.width + 10, 34));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> r.run());
        return b;
    }

    private static List<Image> icons() {
        List<Image> l = new ArrayList<>();
        for (int s : new int[]{16, 32, 48, 64, 128, 256}) {
            try (var in = App.class.getResourceAsStream("/nildo/alicefix/res/icon_" + s + ".png")) {
                if (in != null) { BufferedImage img = ImageIO.read(in); if (img != null) l.add(img); }
            } catch (Exception ignored) {}
        }
        return l;
    }
}
