package nildo.alicefix;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

import static nildo.alicefix.App.*;

/** Key-binding editor: load the profile's keys, edit them (press a key), game defaults, apply to the game. */
final class ControlsPanel extends JPanel {
    private final Fixes fixesRef[];
    private final Consumer<String> log;
    private final Runnable afterApply;
    private final JComboBox<String> profileBox = new JComboBox<>();
    private final List<Path> profiles = new ArrayList<>();
    private String[] keys = new String[ProfileConfig.ACTIONS * 2];
    private final KeyModel model = new KeyModel();
    private final JTable table = new JTable(model);
    private final JLabel info = new JLabel(" ");
    private boolean dirty;

    /** Actions that may share a key (the game itself puts CapsLock on all three). */
    private static final Set<String> SHARE = Set.of("LockOn", "LockOn1", "LockOn2");

    ControlsPanel(Fixes[] fixesRef, Consumer<String> log, Runnable afterApply) {
        this.fixesRef = fixesRef;
        this.log = log;
        this.afterApply = afterApply;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 18, 10, 18));
        Arrays.fill(keys, "None");

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        JLabel pl = new JLabel("Profile");
        pl.setForeground(MUTED);
        pl.setFont(BODY);
        profileBox.setPreferredSize(new Dimension(200, 28));
        profileBox.addActionListener(e -> { if (profileBox.getSelectedIndex() >= 0 && !loading) loadProfile(); });
        top.add(pl);
        top.add(profileBox);
        top.add(button("Reload from game", false, this::loadProfile));
        top.add(button("Game defaults", false, this::defaults));
        add(top, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(BODY);
        table.setBackground(new Color(0x150F14));
        table.setForeground(TEXT);
        table.setGridColor(new Color(0x2A2027));
        table.setSelectionBackground(new Color(0x3A1A22));
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setBackground(new Color(0x221922));
        table.getTableHeader().setForeground(GOLD);
        table.getTableHeader().setFont(H2);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, false, r, c);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (c == 0) {
                    setForeground(r == ProfileConfig.index(Fixes.HYSTERIA_SLOT) || r == ProfileConfig.index("Block") ? GOLD : TEXT);
                } else {
                    String k = (String) v;
                    boolean none = "None".equals(k);
                    setForeground(none ? new Color(0x5E5158) : conflict(r, c) ? RED_HI : TEXT);
                    if (!none && conflict(r, c)) setText(k + "   (!) also used by " + conflictWith(r, c));
                }
                if (!sel) setBackground(r % 2 == 0 ? new Color(0x150F14) : new Color(0x1A1319));
                return comp;
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint()), c = table.columnAtPoint(e.getPoint());
                if (r >= 0 && c >= 1 && e.getClickCount() >= 1) capture(r, c);
            }
        });
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.getViewport().setBackground(new Color(0x150F14));
        add(sp, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        info.setFont(BODY);
        info.setForeground(MUTED);
        bottom.add(info, BorderLayout.NORTH);
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btn.setOpaque(false);
        btn.add(button("Apply to this profile", true, () -> apply(false)));
        btn.add(button("Apply to all profiles", false, () -> apply(true)));
        JLabel hint = new JLabel("Click a key to change it.");
        hint.setFont(BODY);
        hint.setForeground(MUTED);
        btn.add(hint);
        bottom.add(btn, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private boolean loading;

    /** Called by the window when the game folder changes. */
    void reload() {
        loading = true;
        profiles.clear();
        profileBox.removeAllItems();
        Fixes f = fixesRef[0];
        if (f != null) for (Path p : f.profiles()) { profiles.add(p); profileBox.addItem(p.getFileName().toString()); }
        loading = false;
        if (!profiles.isEmpty()) { profileBox.setSelectedIndex(0); loadProfile(); }
        else { info.setIcon(null); info.setText("No profile found - start the game and create a profile first. You can still edit and apply later."); }
    }

    private Path currentProfile() {
        int i = profileBox.getSelectedIndex();
        return i < 0 || i >= profiles.size() ? null : profiles.get(i);
    }

    private void loadProfile() {
        Path p = currentProfile();
        if (p == null) return;
        ProfileConfig c = Fixes.readCfg(p.resolve(Fixes.CFG));
        if (c == null) { info.setIcon(null); info.setText("This profile's GameConfig_PC.CFG has an unknown format - editing disabled."); return; }
        keys = c.keys.clone();
        dirty = false;
        int h = ProfileConfig.index(Fixes.HYSTERIA_SLOT), o = ProfileConfig.index(Fixes.OLD_SLOT);
        String moved = null;
        if (!"None".equals(keys[o])) {        // Hysteria key saved by the first version of this program
            if ("None".equals(keys[h])) { keys[h] = keys[o]; moved = keys[o]; }
            keys[o] = "None";
            dirty = true;
        }
        model.fireTableDataChanged();
        info.setIcon(null); info.setText("Loaded the keys of profile \"" + p.getFileName() + "\"."
                + (moved != null ? " Hysteria (" + moved + ") moved to its new slot - press Apply." : ""));
    }

    private void defaults() {
        String[] d = new String[ProfileConfig.ACTIONS * 2];
        Arrays.fill(d, "None");
        System.arraycopy(ProfileConfig.DEFAULTS, 0, d, 0, ProfileConfig.ACTIONS);
        d[ProfileConfig.ACTIONS] = ProfileConfig.DEFAULTS[ProfileConfig.ACTIONS];
        d[ProfileConfig.ACTIONS + 1] = ProfileConfig.DEFAULTS[ProfileConfig.ACTIONS + 1];
        d[ProfileConfig.index(Fixes.HYSTERIA_SLOT)] = Fixes.DEFAULT_HYSTERIA_KEY;  // Enter (original) usually never reaches the game
        keys = d;
        dirty = true;
        model.fireTableDataChanged();
        info.setIcon(null); info.setText("Game default keys loaded (umbrella on E, Hysteria on V - Enter does not work). Press Apply to save them.");
    }

    private void apply(boolean all) {
        Fixes f = fixesRef[0];
        if (f == null || !f.found()) { log.accept("Config not found."); return; }
        if (Fixes.gameRunning()) {
            JOptionPane.showMessageDialog(this, "Close Alice: Madness Returns first.", "Game is running", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<Path> targets = new ArrayList<>();
        if (all) targets.addAll(profiles); else if (currentProfile() != null) targets.add(currentProfile());
        if (targets.isEmpty()) { log.accept("No profile to apply to."); return; }
        try {
            f.applyControls(keys, targets, true);
            dirty = false;
            log.accept("Controls applied to " + targets.size() + " profile(s).");
            info.setIcon(null); info.setText("Saved. Start the game and load the profile.");
        } catch (Exception ex) {
            log.accept("ERROR: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        afterApply.run();
    }

    // ================================================================ conflicts
    private int slot(int row, int col) { return col == 1 ? row : ProfileConfig.ACTIONS + row; }

    private boolean conflict(int row, int col) { return conflictWith(row, col) != null; }

    private String conflictWith(int row, int col) {
        String k = keys[slot(row, col)];
        if (k == null || "None".equals(k)) return null;
        for (int i = 0; i < keys.length; i++) {
            if (i == slot(row, col) || !k.equals(keys[i])) continue;
            int other = i % ProfileConfig.ACTIONS;
            if (other == row) continue;
            if (SHARE.contains(ProfileConfig.IDS[row]) && SHARE.contains(ProfileConfig.IDS[other])) continue;
            return ProfileConfig.LABELS[other];
        }
        return null;
    }

    // ================================================================ capture
    private void capture(int row, int col) {
        String label = ProfileConfig.LABELS[row] + (col == 1 ? " (primary)" : " (secondary)");
        String k = KeyCapture.ask(SwingUtilities.getWindowAncestor(this), label, keys[slot(row, col)]);
        if (k == null) return;
        keys[slot(row, col)] = k;
        dirty = true;
        model.fireTableRowsUpdated(0, ProfileConfig.ACTIONS - 1);
        String c = conflictWith(row, col);
        info.setIcon(c == null ? null : Glyphs.icon("warn", 14, App.GOLD));
        info.setText(c == null ? label + " → " + k : k + " is also used by \"" + c + "\" - the game keeps only one of them.");
    }

    private final class KeyModel extends AbstractTableModel {
        private final String[] cols = {"Action", "Primary key", "Secondary key"};
        public int getRowCount() { return ProfileConfig.ACTIONS; }
        public int getColumnCount() { return 3; }
        public String getColumnName(int c) { return cols[c]; }
        public Object getValueAt(int r, int c) {
            if (c == 0) return ProfileConfig.LABELS[r];
            return keys[slot(r, c)];
        }
    }
}
