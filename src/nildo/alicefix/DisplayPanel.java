package nildo.alicefix;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

import static nildo.alicefix.App.*;

/** Cursor (mouse) fixes, frame-rate unlock and resolution - all written to the game's .ini / profile files. */
final class DisplayPanel extends JPanel {
    private final Fixes[] fixesRef;
    private final Consumer<String> log;

    private final JLabel mouseState = state(), fpsState = state(), resState = state();
    private final JCheckBox cbSmooth = check("Disable mouse smoothing (camera follows the mouse 1:1, no delay)", true);
    private final JCheckBox cbAxes = check("Same speed on X and Y (the vertical axis is slower in the original game)", true);
    private final JSpinner sens = spinner(60, 5, 200, 1);
    private final JSpinner fps = spinner(Math.max(60, monitorHz()), 30, 360, 1);
    private final JCheckBox cbUncapped = check("Uncapped (no limit - not recommended)", false);
    private final JCheckBox cbVsync = check("Turn off in-game VSync (needed above your monitor's Hz, removes input delay)", true);
    private final JCheckBox cbLag = check("Remove one frame of render lag (OneFrameThreadLag=False)", true);
    private final JComboBox<String> res = new JComboBox<>();
    private final JCheckBox cbFull = check("Fullscreen", true);
    private final JCheckBox cbLock = check("Lock the edited .ini files (read-only) so the game can't reset them", true);

    DisplayPanel(Fixes[] fixesRef, Consumer<String> log) {
        this.fixesRef = fixesRef;
        this.log = log;
        setOpaque(false);
        setLayout(new BorderLayout());

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(10, 18, 10, 18));

        // ---------------------------------------------------------------- cursor
        JPanel m = rows();
        m.add(mouseState);
        m.add(cbSmooth);
        m.add(cbAxes);
        m.add(line(label("Mouse sensitivity (game default 60)"), sens));
        m.add(line(button("Apply cursor fix", true, () -> run(this::applyMouse))));
        body.add(card("Cursor / Mouse  (AliceInput.ini)", m));
        body.add(Box.createVerticalStrut(10));

        // ---------------------------------------------------------------- fps
        JPanel f = rows();
        f.add(fpsState);
        f.add(line(label("Frame-rate limit"), fps, label("fps   ·   your monitor: " + monitorHz() + " Hz")));
        f.add(cbUncapped);
        f.add(cbVsync);
        f.add(cbLag);
        f.add(note("The game ships locked at 31-62 fps. Above ~60 fps the original game has physics glitches (hair / dress, "
                + "Pepper Grinder, the camera spinning in Hysteria) - MadnessPatch fixes them (install it with the Alice Trainer)."));
        f.add(line(button("Apply frame rate", true, () -> run(this::applyFps))));
        body.add(card("Frame rate  (AliceEngine.ini)", f));
        body.add(Box.createVerticalStrut(10));

        // ---------------------------------------------------------------- resolution
        JPanel r = rows();
        r.add(resState);
        res.setEditable(true);
        res.setPreferredSize(new Dimension(170, 28));
        for (String s : displayModes()) res.addItem(s);
        r.add(line(label("Resolution"), res, cbFull));
        r.add(note("Saved in AliceEngine.ini and in every profile (the game applies the profile's resolution when it loads)."));
        r.add(line(button("Apply resolution", true, () -> run(this::applyResolution))));
        body.add(card("Resolution", r));
        body.add(Box.createVerticalStrut(10));

        JPanel bottom = rows();
        bottom.add(cbLock);
        bottom.add(note("While locked, changes made in the game's own options menu are not saved. \"Restore originals\" on the Bug fixes tab undoes everything."));
        bottom.add(line(button("Apply all", true, () -> run(() -> { applyMouse(); applyFps(); applyResolution(); })),
                button("Reload", false, this::reload)));
        body.add(card("All", bottom));

        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(sp, BorderLayout.CENTER);
        cbUncapped.addActionListener(e -> fps.setEnabled(!cbUncapped.isSelected()));
    }

    // ================================================================== actions
    private interface Job { void run() throws Exception; }

    private void run(Job j) {
        Fixes f = fixesRef[0];
        if (f == null || !f.found()) { log.accept("Config not found."); return; }
        if (Fixes.gameRunning()) {
            JOptionPane.showMessageDialog(this, "Close Alice: Madness Returns first - it rewrites its settings when it exits.",
                    "Game is running", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try { j.run(); }
        catch (Exception ex) {
            log.accept("ERROR: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        reload();
    }

    private void applyMouse() throws Exception {
        fixesRef[0].applyMouse(cbSmooth.isSelected(), cbAxes.isSelected(), ((Number) sens.getValue()).doubleValue(), cbLock.isSelected());
    }

    private void applyFps() throws Exception {
        fixesRef[0].applyFps(cbUncapped.isSelected() ? 0 : ((Number) fps.getValue()).intValue(), cbVsync.isSelected(), cbLag.isSelected(), cbLock.isSelected());
    }

    private void applyResolution() throws Exception {
        String s = String.valueOf(res.getEditor().getItem()).toLowerCase(Locale.ROOT).replace(" ", "");
        String[] p = s.split("[x×*]");
        if (p.length != 2) throw new IllegalArgumentException("Type the resolution as WIDTHxHEIGHT, e.g. 1920x1080");
        fixesRef[0].applyResolution(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()), cbFull.isSelected(), cbLock.isSelected());
    }

    /** Reads the current values from the files. */
    void reload() {
        Fixes f = fixesRef[0];
        if (f == null || !f.found()) {
            for (JLabel l : List.of(mouseState, fpsState, resState)) l.setText("Config not found");
            return;
        }
        try {
            Fixes.DisplayStatus s = f.displayStatus();
            boolean smoothOff = "false".equalsIgnoreCase(s.smoothing());
            boolean equal = s.lookX() != null && s.lookY() != null && s.lookX().replace("-", "").equals(s.lookY().replace("-", ""));
            setState(mouseState, smoothOff && equal, "Now: smoothing " + (smoothOff ? "off" : "ON (delay)") + "  ·  X/Y " + s.lookX() + " / " + s.lookY()
                    + "  ·  sensitivity " + s.sensitivity());
            if (s.sensitivity() != null) try { sens.setValue((int) Math.round(Double.parseDouble(s.sensitivity()))); } catch (Exception ignored) {}
            boolean capped = !"false".equalsIgnoreCase(s.smoothFps());
            boolean vsyncOn = !"false".equalsIgnoreCase(s.vsync());
            String cap = capped ? fmt(s.maxFps()) + " fps" : "uncapped";
            double mf = num(s.maxFps());
            if (capped && mf >= 30 && mf <= 360) fps.setValue((int) Math.round(mf));
            cbUncapped.setSelected(!capped);
            fps.setEnabled(capped);
            cbVsync.setSelected(!vsyncOn || cbVsync.isSelected());
            setState(fpsState, !vsyncOn && (!capped || num(s.maxFps()) > 62), "Now: " + cap + "  ·  VSync " + (vsyncOn ? "ON" : "off")
                    + "  ·  render lag " + ("false".equalsIgnoreCase(s.threadLag()) ? "removed" : "default")
                    + (s.engineLocked() ? "  ·  locked" : ""));
            setState(resState, true, "Now: " + s.resX() + "x" + s.resY() + "  ·  " + ("true".equalsIgnoreCase(s.fullscreen()) ? "fullscreen" : "windowed"));
            if (s.resX() != null && s.resY() != null) res.getEditor().setItem(s.resX() + "x" + s.resY());
            cbFull.setSelected("true".equalsIgnoreCase(s.fullscreen()));
        } catch (Exception e) {
            mouseState.setText("Could not read the config: " + e.getMessage());
        }
    }

    // ================================================================== helpers
    private static String fmt(String v) {
        double d = num(v);
        return d <= 0 ? String.valueOf(v) : String.valueOf((int) Math.round(d));
    }

    private static double num(String v) {
        try { return Double.parseDouble(v.trim()); } catch (Exception e) { return -1; }
    }

    private static void setState(JLabel l, boolean ok, String text) {
        l.setIcon(Glyphs.icon(ok ? "check" : "warn", 14, ok ? GREEN : GOLD));
        l.setText(text);
    }

    static int monitorHz() {
        try {
            int hz = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDisplayMode().getRefreshRate();
            return hz > 0 ? hz : 60;
        } catch (Exception e) { return 60; }
    }

    private static List<String> displayModes() {
        TreeSet<int[]> set = new TreeSet<>((a, b) -> a[0] != b[0] ? b[0] - a[0] : b[1] - a[1]);
        try {
            for (DisplayMode d : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDisplayModes())
                if (d.getWidth() >= 800 && d.getHeight() >= 600) set.add(new int[]{d.getWidth(), d.getHeight()});
        } catch (Exception ignored) {}
        if (set.isEmpty()) for (int[] d : new int[][]{{3840, 2160}, {2560, 1440}, {1920, 1080}, {1600, 900}, {1366, 768}, {1280, 720}}) set.add(d);
        List<String> out = new ArrayList<>();
        for (int[] d : set) out.add(d[0] + "x" + d[1]);
        return out;
    }

    /** Vertical list of rows (each keeps its own height, so long notes can wrap). */
    private static JPanel rows() {
        JPanel p = new JPanel() {
            @Override public Component add(Component c) {
                if (getComponentCount() > 0) super.add(Box.createVerticalStrut(6));
                if (c instanceof JComponent j) j.setAlignmentX(LEFT_ALIGNMENT);
                return super.add(c);
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    private static JLabel note(String text) {
        JLabel l = App.note("<div style='width:580px'>" + text + "</div>");
        return l;
    }

    private static JPanel line(JComponent... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        for (JComponent c : cs) p.add(c);
        return p;
    }

    private static JLabel label(String t) {
        JLabel l = new JLabel(t);
        l.setFont(BODY);
        l.setForeground(MUTED);
        return l;
    }

    private static JLabel state() {
        JLabel l = new JLabel(" ");
        l.setFont(BODY);
        l.setForeground(TEXT);
        l.setIconTextGap(8);
        return l;
    }

    private static JSpinner spinner(int v, int min, int max, int step) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(Math.min(max, Math.max(min, v)), min, max, step));
        s.setPreferredSize(new Dimension(90, 28));
        s.setFont(BODY);
        JComponent ed = s.getEditor();
        if (ed instanceof JSpinner.DefaultEditor de) {
            de.getTextField().setBackground(new Color(0x150F14));
            de.getTextField().setForeground(TEXT);
            de.getTextField().setCaretColor(TEXT);
        }
        return s;
    }
}
