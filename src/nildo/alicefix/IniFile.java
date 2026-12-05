package nildo.alicefix;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Line-preserving editor for Unreal Engine 3 .ini files: only the keys we touch change,
 * comments / duplicates / ordering stay exactly as the game wrote them.
 */
public final class IniFile {
    private final Path path;
    private final List<String> lines = new ArrayList<>();
    private final String eol;

    public IniFile(Path path) throws IOException {
        this.path = path;
        String text = new String(Files.readAllBytes(path), StandardCharsets.ISO_8859_1);
        eol = text.contains("\r\n") ? "\r\n" : "\n";
        for (String l : text.split("\r?\n", -1)) lines.add(l);
        if (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) lines.remove(lines.size() - 1);
    }

    public Path path() { return path; }

    private int sectionStart(String section) {
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).trim().equalsIgnoreCase("[" + section + "]")) return i;
        return -1;
    }

    private int sectionEnd(int start) {
        for (int i = start + 1; i < lines.size(); i++) if (lines.get(i).trim().startsWith("[")) return i;
        return lines.size();
    }

    private static boolean isKey(String line, String key) {
        int eq = line.indexOf('=');
        return eq > 0 && line.substring(0, eq).trim().equalsIgnoreCase(key);
    }

    public String get(String section, String key) {
        int s = sectionStart(section);
        if (s < 0) return null;
        for (int i = s + 1; i < sectionEnd(s); i++) {
            String l = lines.get(i);
            if (isKey(l, key)) return l.substring(l.indexOf('=') + 1).trim();
        }
        return null;
    }

    /** Sets every occurrence of key inside the section (adds it after the header if missing). */
    public void set(String section, String key, String value) {
        int s = sectionStart(section);
        if (s < 0) {
            if (!lines.isEmpty() && !lines.get(lines.size() - 1).isEmpty()) lines.add("");
            lines.add("[" + section + "]");
            lines.add(key + "=" + value);
            return;
        }
        boolean found = false;
        int end = sectionEnd(s);
        for (int i = s + 1; i < end; i++) {
            if (isKey(lines.get(i), key)) { lines.set(i, key + "=" + value); found = true; }
        }
        if (!found) lines.add(s + 1, key + "=" + value);
    }

    /**
     * Adds a command to the binding of a key inside the section ("Bindings=(Name=\"KEY\",Command=\"...\")").
     * Appends with " | " when the key is already bound to something else; creates the line otherwise.
     * Returns false if nothing had to change.
     */
    public boolean addBinding(String section, String keyName, String command) {
        int s = sectionStart(section);
        if (s < 0) return false;
        int end = sectionEnd(s);
        String prefix = "Bindings=(Name=\"" + keyName + "\",";
        int lastBinding = s;
        for (int i = s + 1; i < end; i++) {
            String l = lines.get(i);
            if (l.startsWith("Bindings=")) lastBinding = i;
            if (!l.startsWith(prefix)) continue;
            int c = l.indexOf("Command=\"");
            if (c < 0) continue;
            int q = l.indexOf('"', c + 9);
            String cur = l.substring(c + 9, q);
            for (String part : cur.split("\\|")) if (part.trim().equalsIgnoreCase(command)) return false;
            String merged = cur.isBlank() ? command : cur + " | " + command;
            lines.set(i, l.substring(0, c + 9) + merged + l.substring(q));
            return true;
        }
        lines.add(lastBinding + 1, prefix + "Command=\"" + command + "\")");
        return true;
    }

    /** Removes a command from a key's binding (deletes the line if it becomes empty). */
    public boolean removeBinding(String section, String keyName, String command) {
        int s = sectionStart(section);
        if (s < 0) return false;
        int end = sectionEnd(s);
        String prefix = "Bindings=(Name=\"" + keyName + "\",";
        for (int i = s + 1; i < end; i++) {
            String l = lines.get(i);
            if (!l.startsWith(prefix)) continue;
            int c = l.indexOf("Command=\"");
            if (c < 0) continue;
            int q = l.indexOf('"', c + 9);
            java.util.List<String> keep = new java.util.ArrayList<>();
            boolean removed = false;
            for (String part : l.substring(c + 9, q).split("\\|")) {
                if (part.trim().equalsIgnoreCase(command)) removed = true; else if (!part.isBlank()) keep.add(part.trim());
            }
            if (!removed) return false;
            if (keep.isEmpty()) lines.remove(i);
            else lines.set(i, l.substring(0, c + 9) + String.join(" | ", keep) + l.substring(q));
            return true;
        }
        return false;
    }

    /** Keys whose binding in the section contains the command. */
    public java.util.List<String> keysWith(String section, String command) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int s = sectionStart(section);
        if (s < 0) return out;
        for (int i = s + 1; i < sectionEnd(s); i++) {
            String l = lines.get(i);
            if (!l.startsWith("Bindings=(Name=\"")) continue;
            int c = l.indexOf("Command=\"");
            if (c < 0) continue;
            String cmd = l.substring(c + 9, l.indexOf('"', c + 9));
            for (String part : cmd.split("\\|"))
                if (part.trim().equalsIgnoreCase(command)) { out.add(l.substring(16, l.indexOf('"', 16))); break; }
        }
        return out;
    }

    /** Sets the key wherever it already exists (any section). Returns false if the key is not in the file. */
    public boolean setExisting(String key, String value) {
        boolean found = false;
        for (int i = 0; i < lines.size(); i++) {
            if (isKey(lines.get(i), key)) { lines.set(i, key + "=" + value); found = true; }
        }
        return found;
    }

    /** Value of the key in any section, or null. */
    public String getAny(String key) {
        for (String l : lines) if (isKey(l, key)) return l.substring(l.indexOf('=') + 1).trim();
        return null;
    }

    /**
     * Makes exactly one keyboard/mouse key run the command inside a section whose bindings use the given
     * line prefix (e.g. "Bindings", "+Bindings", "KeyBindArray1"): the command is removed from every other
     * non-gamepad key (empty lines are deleted) and added to the target key. Returns true if anything changed.
     */
    public boolean moveCommand(String section, String linePrefix, String command, String key) {
        return setCommandKeys(section, linePrefix, command, java.util.List.of(key));
    }

    /** Like moveCommand, but the command ends up on every key of the list (and on no other keyboard/mouse key). */
    public boolean setCommandKeys(String section, String linePrefix, String command, java.util.List<String> keys) {
        int s = sectionStart(section);
        if (s < 0) return false;
        String head = linePrefix + "=(Name=\"";
        boolean changed = false;
        java.util.Set<String> found = new java.util.HashSet<>();
        int last = -1;
        for (int i = s + 1; i < sectionEnd(s); i++) {
            String l = lines.get(i);
            if (!l.startsWith(head)) continue;
            last = i;
            int ne = l.indexOf('"', head.length());
            int c = l.indexOf("Command=\"");
            if (ne < 0 || c < 0) continue;
            int q = l.indexOf('"', c + 9);
            if (q < 0) continue;
            String name = l.substring(head.length(), ne);
            String cur = l.substring(c + 9, q);
            java.util.List<String> parts = new java.util.ArrayList<>();
            boolean has = false;
            for (String part : cur.split("\\|")) {
                if (part.trim().equalsIgnoreCase(command)) has = true;
                else if (!part.isBlank()) parts.add(part.trim());
            }
            boolean target = false;
            for (String k : keys) if (k.equalsIgnoreCase(name)) target = true;
            if (target) {
                found.add(name.toLowerCase(java.util.Locale.ROOT));
                if (!has) { parts.add(command); lines.set(i, l.substring(0, c + 9) + String.join(" | ", parts) + l.substring(q)); changed = true; }
            } else if (has && !name.startsWith("XboxTypeS_") && !name.startsWith("Gamepad")) {
                changed = true;
                if (parts.isEmpty()) { lines.remove(i); i--; last = i; }
                else lines.set(i, l.substring(0, c + 9) + String.join(" | ", parts) + l.substring(q));
            }
        }
        for (String key : keys) {
            if (found.contains(key.toLowerCase(java.util.Locale.ROOT))) continue;
            int at = last >= 0 ? last + 1 : s + 1;
            lines.add(at, head + key + "\",Command=\"" + command + "\")");
            last = at;
            changed = true;
        }
        return changed;
    }

    /** Keys (non-gamepad) whose binding with the line prefix contains the command. */
    public java.util.List<String> keysWith(String section, String linePrefix, String command) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int s = sectionStart(section);
        if (s < 0) return out;
        String head = linePrefix + "=(Name=\"";
        for (int i = s + 1; i < sectionEnd(s); i++) {
            String l = lines.get(i);
            if (!l.startsWith(head)) continue;
            int c = l.indexOf("Command=\"");
            if (c < 0) continue;
            String name = l.substring(head.length(), l.indexOf('"', head.length()));
            if (name.startsWith("XboxTypeS_") || name.startsWith("Gamepad")) continue;
            for (String part : l.substring(c + 9, l.indexOf('"', c + 9)).split("\\|"))
                if (part.trim().equalsIgnoreCase(command)) { out.add(name); break; }
        }
        return out;
    }

    public boolean hasSection(String section) { return sectionStart(section) >= 0; }

    /** Writes the file, temporarily clearing the read-only flag; optionally locks it afterwards. */
    public void save(boolean lockReadOnly) throws IOException {
        File f = path.toFile();
        if (f.exists() && !f.canWrite()) f.setWritable(true);
        StringBuilder sb = new StringBuilder();
        for (String l : lines) sb.append(l).append(eol);
        Files.write(path, sb.toString().getBytes(StandardCharsets.ISO_8859_1));
        if (lockReadOnly) f.setReadOnly();
    }

    public static boolean isReadOnly(Path p) { return Files.exists(p) && !p.toFile().canWrite(); }
}
