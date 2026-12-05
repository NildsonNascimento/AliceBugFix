package nildo.alicefix;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Bug fixes for the PC version of Alice: Madness Returns.
 *
 * The game rebuilds its key bindings from the keys saved in each profile (GameConfig_PC.CFG)
 * using the command templates in [Engine.KeyCommands] of AliceInput.ini. Several templates are
 * broken (umbrella, attacks, jump, interact, menu) and Hysteria has no template at all, so after
 * the rebuild Enter no longer triggers it. These fixes repair the templates and give Hysteria a
 * real slot (the unused "PCAttackType" action) bound to the key of your choice.
 */
public final class Fixes {
    public static final String INPUT = "AliceInput.ini", CFG = "GameConfig_PC.CFG", ENGINE = "AliceEngine.ini";
    public static final String SECTION_KEYS = "Engine.KeyCommands", SECTION_INPUT = "Engine.PlayerInput";
    public static final String HYSTERIA_CMD = "TriggerHysteria";
    static final String KEY_FIXES_BLOCK = "TriggerBlock true | OnRelease TriggerBlock false";

    /**
     * Control slot that becomes "Hysteria". "Switch target (right)" has no key by default and its template is
     * rebuilt like every normal action. (The first version used "PCAttackType", which the game does not rebuild
     * from its template - that slot is now put back to its original command and left without a key.)
     */
    public static final String HYSTERIA_SLOT = "SwitchLockedTargetRight";
    public static final String OLD_SLOT = "PCAttackType", OLD_SLOT_CMD = "SwitchPCAttackType";
    public static final String BLOCK_HYSTERIA = KEY_FIXES_BLOCK + " | " + "TriggerHysteria";
    /** Enter is last on purpose: on many PCs the game never receives Enter in gameplay (the HUD / menus take it). */
    public static final String[] HYSTERIA_KEYS = {"V", "LeftAlt", "F", "G", "X", "Z", "H", "B", "MiddleMouseButton", "ThumbMouseButton", "ThumbMouseButton2", "Enter"};
    public static final String DEFAULT_HYSTERIA_KEY = "V";
    public static final String LAYOUT = "AliceControlLayout.ini", SECTION_LAYOUT = "AliceGame.AliceControlLayout";
    public static final String GAME_INPUT = "DefaultInput.ini", GAME_LAYOUT = "DefaultControlLayout.ini";

    /** Full commands of the game's own default bindings. */
    public static final String[][] KEY_FIXES = {
            {"Key_Block", KEY_FIXES_BLOCK},
            {"Key_AimingMode", "EnterFPSByRS | OnRelease ToggleCloseFollowCamera"},
            {"Key_LockOn", "ChangeCameraMode true | OnRelease ChangeCameraMode false | QuitFPS | DiscardWatch"},
            {"Key_Jump", "Jump | CycleFloatInputA | TryToCancelMatinee | DiscardWatch | OnRelease ShootPinball | ChargePinballCannon | MoveBlockPieceA"},
            {"Key_MeleeAttack", "MeleeAttack | OnRelease QuitWeaponAttack | TurretCannonFire | DiscardWatch | StartContextAction | FireGiantWeapon | QuitFPS"},
            {"Key_RangeAttack", "RangeWeaponFirePress | OnRelease RangeWeaponFireRelease | TurretMineFire | OnRelease SwimAttack | DiscardWatch | Button RightTrigger | GiantStomp"},
            {"Key_CallCat", "TogglePOI true | OnRelease TogglePOI false | CheshireCatAppear | StartContextAction | interactInLondonX | InteractBlockPiece | PickUpActor | Pickup | DropCarried | use | push | QuitFPS | TurretCannonFire | OnRelease ShootPinball | ChargePinballCannon | SwimTurnBack180 | BoostRoll true | OnRelease BoostRoll false | EjectAliceFromCannon | FireGiantWeapon"},
            {"Key_Menu", "CloseEditorViewport | onrelease ShowMenu | ShowJournalMenu"},
            {"Key_VorpalBladeAttack", "VorpalBladeFirePress | OnRelease VorpalBladeFireRelease"},
            {"Key_ArmTeapotCannonAttack", "TeapotCannonFirePress | OnRelease TeapotCannonFireRelease"},
    };

    private final Path base;        // ...\My Games\Alice Madness Returns\AliceGame
    private final Consumer<String> log;

    private final Path gameConfig;
    /** Also run TriggerHysteria from the umbrella key (it only does something when Hysteria is ready). */
    private boolean umbrellaBackup = true;
    public void setUmbrellaBackup(boolean on) { umbrellaBackup = on; }  // ...\steamapps\common\Alice Madness Returns\AliceGame\Config (or null)

    public Fixes(Path aliceGameDir, Consumer<String> log) {
        this(aliceGameDir, findGameConfig(), log);
    }

    Fixes(Path aliceGameDir, Path gameConfig, Consumer<String> log) {
        this.base = aliceGameDir; this.log = log; this.gameConfig = gameConfig;
    }

    public Path layoutIni() { return configDir().resolve(LAYOUT); }
    public Path gameConfigDir() { return gameConfig; }

    /** Finds the game's own Config folder through Steam (registry + libraryfolders.vdf) and common install paths. */
    public static Path findGameConfig() {
        String forced = System.getProperty("alicefix.gameConfig");   // -Dalicefix.gameConfig=<...\AliceGame\Config>
        if (forced != null && Files.isRegularFile(Paths.get(forced).resolve(GAME_INPUT))) return Paths.get(forced);
        List<Path> roots = new ArrayList<>();
        for (String[] q : new String[][]{{"HKCU\\Software\\Valve\\Steam", "SteamPath"},
                {"HKLM\\SOFTWARE\\WOW6432Node\\Valve\\Steam", "InstallPath"}, {"HKLM\\SOFTWARE\\Valve\\Steam", "InstallPath"}}) {
            String v = regQuery(q[0], q[1]);
            if (v == null) continue;
            Path steam = Paths.get(v.replace('/', '\\'));
            roots.add(steam);
            try {
                String vdf = Files.readString(steam.resolve("steamapps").resolve("libraryfolders.vdf"), java.nio.charset.StandardCharsets.ISO_8859_1);
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"path\"\\s+\"([^\"]+)\"").matcher(vdf);
                while (m.find()) roots.add(Paths.get(m.group(1).replace("\\\\", "\\")));
            } catch (Exception ignored) {}
        }
        for (char d = 'C'; d <= 'Z'; d++) {
            roots.add(Paths.get(d + ":\\SteamLibrary"));
            roots.add(Paths.get(d + ":\\Program Files (x86)\\Steam"));
        }
        for (Path r : roots) {
            Path c = r.resolve("steamapps").resolve("common").resolve("Alice Madness Returns").resolve("AliceGame").resolve("Config");
            try { if (Files.isRegularFile(c.resolve(GAME_INPUT))) return c; } catch (Exception ignored) {}
        }
        return null;
    }

    public Path configDir() { return base.resolve("Config"); }
    public Path checkpointDir() { return base.resolve("CheckPoint"); }
    public Path inputIni() { return configDir().resolve(INPUT); }
    public Path engineIni() { return configDir().resolve(ENGINE); }
    public boolean found() { return Files.isRegularFile(inputIni()); }

    // ================================================================ paths
    public static Path defaultDir() {
        Path docs = Paths.get(System.getProperty("user.home"), "Documents");
        String v = regQuery("HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\User Shell Folders", "Personal");
        if (v != null) {
            Path p = Paths.get(v.replace("%USERPROFILE%", System.getProperty("user.home")));
            if (Files.isDirectory(p)) docs = p;
        }
        return docs.resolve("My Games").resolve("Alice Madness Returns").resolve("AliceGame");
    }

    private static String regQuery(String key, String value) {
        try {
            Process pr = new ProcessBuilder("reg", "query", key, "/v", value).redirectErrorStream(true).start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(pr.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int i = line.indexOf("REG_");
                    if (i >= 0 && line.contains(value)) {
                        String rest = line.substring(i);
                        int sp = rest.indexOf(' ');
                        return sp < 0 ? null : rest.substring(sp).trim();
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static boolean gameRunning() {
        try {
            Process p = new ProcessBuilder("tasklist", "/FI", "IMAGENAME eq AliceMadnessReturns.exe", "/NH").redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes());
            return out.toLowerCase(Locale.ROOT).contains("alicemadnessreturns.exe");
        } catch (Exception e) { return false; }
    }

    public List<Path> profiles() {
        List<Path> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(checkpointDir())) {
            s.filter(p -> Files.isRegularFile(p.resolve(CFG))).sorted().forEach(out::add);
        } catch (IOException ignored) {}
        return out;
    }

    static ProfileConfig readCfg(Path f) {
        try {
            byte[] raw = Files.readAllBytes(f);
            ProfileConfig c = ProfileConfig.parse(raw);
            return Arrays.equals(raw, c.toBytes()) ? c : null;   // only touch layouts we understand byte for byte
        } catch (Exception e) { return null; }
    }

    // ================================================================ status
    public record Status(boolean umbrella, boolean controls, boolean hysteriaTemplate,
                         Map<String, String> hysteriaKeyByProfile, Map<String, Boolean> essentialsByProfile, boolean inputLocked) {}

    public Status status() throws IOException {
        IniFile in = new IniFile(inputIni());
        String blk = in.get(SECTION_KEYS, "Key_Block");
        boolean umbrella = same(blk, KEY_FIXES_BLOCK) || same(blk, BLOCK_HYSTERIA);
        boolean controls = umbrella;
        for (String[] kv : KEY_FIXES) if (!kv[0].equals("Key_Block")) controls &= same(in.get(SECTION_KEYS, kv[0]), kv[1]);
        List<String> staticKeys = staticHysteriaKeys();
        boolean hyst = same(in.get(SECTION_KEYS, "Key_" + HYSTERIA_SLOT), HYSTERIA_CMD)
                && !same(in.get(SECTION_KEYS, "Key_" + OLD_SLOT), HYSTERIA_CMD)
                && !staticKeys.isEmpty() && !staticKeys.equals(List.of("Enter"));
        Map<String, String> hk = new LinkedHashMap<>();
        Map<String, Boolean> ess = new LinkedHashMap<>();
        int slot = ProfileConfig.index(HYSTERIA_SLOT);
        for (Path p : profiles()) {
            ProfileConfig c = readCfg(p.resolve(CFG));
            String name = p.getFileName().toString();
            if (c == null) { hk.put(name, "?"); ess.put(name, true); continue; }
            hk.put(name, hyst ? c.primary(slot) : "Enter (not working)");
            ess.put(name, !"None".equals(c.primary(ProfileConfig.index("Menu"))) && !"None".equals(c.primary(ProfileConfig.index("CallCat"))));
        }
        return new Status(umbrella, controls, hyst, hk, ess, !inputIni().toFile().canWrite());
    }

    /** Keyboard/mouse keys bound to TriggerHysteria in AliceControlLayout.ini (layout 1). */
    public List<String> staticHysteriaKeys() {
        try {
            if (!Files.isRegularFile(layoutIni())) return List.of();
            return new IniFile(layoutIni()).keysWith(SECTION_LAYOUT, "KeyBindArray1", HYSTERIA_CMD);
        } catch (IOException e) { return List.of(); }
    }

    private static boolean same(String a, String b) {
        return a != null && a.replace(" ", "").equalsIgnoreCase(b.replace(" ", ""));
    }

    // ================================================================ apply
    public void apply(boolean controls, String hysteriaKey, boolean essentials, boolean lock) throws IOException {
        backup();
        IniFile in = new IniFile(inputIni());
        if (controls) {
            for (String[] kv : KEY_FIXES) in.set(SECTION_KEYS, kv[0], kv[1]);
            log.accept("[OK] Umbrella + controls templates fixed (" + KEY_FIXES.length + " commands).");
        }
        String umbrellaKey = umbrellaKey();
        if (hysteriaKey != null) hysteriaTemplates(in, hysteriaKey, umbrellaKey);
        in.save(lock);
        if (hysteriaKey != null) moveHysteriaStatic(hysteriaKey, umbrellaKey, lock);

        int slot = ProfileConfig.index(HYSTERIA_SLOT), old = ProfileConfig.index(OLD_SLOT), menu = ProfileConfig.index("Menu"), cat = ProfileConfig.index("CallCat");
        for (Path p : profiles()) {
            Path f = p.resolve(CFG);
            ProfileConfig c = readCfg(f);
            String name = p.getFileName().toString();
            if (c == null) { log.accept("• Profile " + name + ": unknown GameConfig format, skipped."); continue; }
            boolean changed = false;
            if (hysteriaKey != null) {
                for (int i = 0; i < c.keys.length; i++) {
                    if (hysteriaKey.equals(c.keys[i]) && i != slot) {
                        log.accept("• Profile " + name + ": " + hysteriaKey + " was on \"" + ProfileConfig.LABELS[i % ProfileConfig.ACTIONS] + "\" - moved to Hysteria.");
                        c.keys[i] = "None";
                    }
                }
                c.setPrimary(slot, hysteriaKey);
                c.setPrimary(old, "None");
                c.setSecondary(old, "None");
                changed = true;
                log.accept("[OK] Profile " + name + ": Hysteria on " + hysteriaKey + ".");
            }
            if (essentials) {
                if ("None".equals(c.primary(menu)) && !uses(c, "Escape")) { c.setPrimary(menu, "Escape"); changed = true; log.accept("[OK] Profile " + name + ": Menu back on Escape."); }
                if ("None".equals(c.primary(cat)) && !uses(c, "C")) { c.setPrimary(cat, "C"); changed = true; log.accept("[OK] Profile " + name + ": Interact / Cheshire Cat back on C."); }
            }
            if (changed) write(f, c.toBytes());
        }
        log.accept("Done. Start the game and load your profile.");
    }

    /** Writes a full key layout (66 entries) to the given profiles, with the fixed templates. */
    public void applyControls(String[] keys, List<Path> targets, boolean lock) throws IOException {
        backup();
        IniFile in = new IniFile(inputIni());
        for (String[] kv : KEY_FIXES) in.set(SECTION_KEYS, kv[0], kv[1]);
        keys = keys.clone();
        keys[ProfileConfig.index(OLD_SLOT)] = "None";
        keys[ProfileConfig.ACTIONS + ProfileConfig.index(OLD_SLOT)] = "None";
        String hk = keys[ProfileConfig.index(HYSTERIA_SLOT)];
        boolean hasKey = hk != null && !"None".equals(hk);
        String uk = keys[ProfileConfig.index("Block")];
        if (uk == null || "None".equals(uk)) uk = null;
        hysteriaTemplates(in, hasKey ? hk : null, uk);
        in.save(lock);
        moveHysteriaStatic(hasKey ? hk : null, uk, lock);
        if (!hasKey) log.accept("• Hysteria has no key - choose one in the table (V recommended).");
        for (Path p : targets) {
            Path f = p.resolve(CFG);
            ProfileConfig c = readCfg(f);
            if (c == null) { log.accept("• Profile " + p.getFileName() + ": unknown GameConfig format, skipped."); continue; }
            System.arraycopy(keys, 0, c.keys, 0, Math.min(keys.length, c.keys.length));
            write(f, c.toBytes());
            int b = ProfileConfig.index("Block"), h = ProfileConfig.index(HYSTERIA_SLOT);
            log.accept("[OK] Profile " + p.getFileName() + ": keys saved (Umbrella " + c.primary(b) + ", Hysteria " + c.primary(h) + ").");
        }
    }

    /** Umbrella key of the first readable profile (E by default). */
    private String umbrellaKey() {
        for (Path p : profiles()) {
            ProfileConfig c = readCfg(p.resolve(CFG));
            if (c != null && !"None".equals(c.primary(ProfileConfig.index("Block")))) return c.primary(ProfileConfig.index("Block"));
        }
        return "E";
    }

    private List<String> hysteriaKeys(String key, String umbrellaKey) {
        List<String> k = new ArrayList<>();
        if (key != null) k.add(key);
        if (umbrellaBackup && umbrellaKey != null && !k.contains(umbrellaKey)) k.add(umbrellaKey);
        return k;
    }

    /** Templates in [Engine.KeyCommands] + bindings in [Engine.PlayerInput] of AliceInput.ini. */
    private void hysteriaTemplates(IniFile in, String key, String umbrellaKey) {
        in.set(SECTION_KEYS, "Key_" + HYSTERIA_SLOT, HYSTERIA_CMD);
        in.set(SECTION_KEYS, "Key_" + OLD_SLOT, OLD_SLOT_CMD);
        in.set(SECTION_KEYS, "Key_Block", umbrellaBackup ? BLOCK_HYSTERIA : KEY_FIXES_BLOCK);
        in.setCommandKeys(SECTION_INPUT, "Bindings", HYSTERIA_CMD, hysteriaKeys(key, umbrellaKey));
        log.accept("[OK] Hysteria got its own control slot (\"Switch target (right)\" → TriggerHysteria)"
                + (umbrellaBackup ? " and the umbrella key also triggers it when it is ready." : "."));
    }

    /**
     * The game also has fixed key layouts (AliceControlLayout.ini in Documents and DefaultInput.ini /
     * DefaultControlLayout.ini in the game folder) where Hysteria is hard-wired to Enter. Enter often never
     * reaches the game in gameplay, so the command is moved to the chosen key(s) everywhere.
     */
    private void moveHysteriaStatic(String key, String umbrellaKey, boolean lock) {
        List<String> keys = hysteriaKeys(key, umbrellaKey);
        if (keys.isEmpty()) return;
        String names = String.join(" + ", keys);
        try {
            if (Files.isRegularFile(layoutIni())) {
                IniFile lay = new IniFile(layoutIni());
                lay.setCommandKeys(SECTION_LAYOUT, "KeyBindArray1", HYSTERIA_CMD, keys);
                lay.setCommandKeys(SECTION_LAYOUT, "KeyBindArray2", HYSTERIA_CMD, keys);
                lay.save(lock);
                log.accept("[OK] " + LAYOUT + ": Hysteria on " + names + (lock ? " (locked read-only)." : "."));
            }
        } catch (IOException e) { log.accept("[!] " + LAYOUT + ": " + e.getMessage()); }
        if (gameConfig == null) {
            log.accept("• Game folder not found - only the Documents files were changed.");
            return;
        }
        try {
            // The date of the game's Default*.ini files is kept: if it changed, the game would think they were
            // updated and rebuild the Documents .ini files from them, undoing the other fixes.
            Path gi = gameConfig.resolve(GAME_INPUT);
            java.nio.file.attribute.FileTime t1 = Files.getLastModifiedTime(gi);
            IniFile di = new IniFile(gi);
            di.setCommandKeys(SECTION_INPUT, "+Bindings", HYSTERIA_CMD, keys);
            di.save(false);
            Files.setLastModifiedTime(gi, t1);
            Path gl = gameConfig.resolve(GAME_LAYOUT);
            if (Files.isRegularFile(gl)) {
                java.nio.file.attribute.FileTime t2 = Files.getLastModifiedTime(gl);
                IniFile g = new IniFile(gl);
                g.setCommandKeys(SECTION_LAYOUT, "KeyBindArray1", HYSTERIA_CMD, keys);
                g.setCommandKeys(SECTION_LAYOUT, "KeyBindArray2", HYSTERIA_CMD, keys);
                g.save(false);
                Files.setLastModifiedTime(gl, t2);
            }
            log.accept("[OK] Game folder (" + GAME_INPUT + ", " + GAME_LAYOUT + "): Hysteria on " + names + ".");
        } catch (IOException e) {
            log.accept("[!] Game folder: " + e.getMessage() + " (try running as administrator).");
        }
    }

    private static boolean uses(ProfileConfig c, String key) {
        for (String k : c.keys) if (key.equals(k)) return true;
        return false;
    }

    private static void write(Path f, byte[] data) throws IOException {
        boolean ro = !f.toFile().canWrite();
        if (ro) f.toFile().setWritable(true);
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
        Files.write(tmp, data);
        Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        if (ro) f.toFile().setReadOnly();
    }

    // ================================================================ mouse / fps / resolution
    static final String SEC_SYS = "SystemSettings", SEC_ENG = "Engine.Engine";
    /** Resolution fields in the profile header (GameConfig_PC.CFG, little-endian ints). */
    static final int CFG_RES_X = 0x38, CFG_RES_Y = 0x3C;

    public record DisplayStatus(String smoothing, String sensitivity, String lookX, String lookY,
                                String smoothFps, String maxFps, String vsync, String threadLag,
                                String resX, String resY, String fullscreen, boolean engineLocked) {}

    public DisplayStatus displayStatus() throws IOException {
        IniFile in = new IniFile(inputIni());
        IniFile en = Files.isRegularFile(engineIni()) ? new IniFile(engineIni()) : null;
        java.util.function.BiFunction<String, String, String> e = (sec, k) -> en == null ? null : en.get(sec, k);
        return new DisplayStatus(in.get(SECTION_INPUT, "bEnableMouseSmoothing"), in.get(SECTION_INPUT, "MouseSensitivity"),
                in.get(SECTION_INPUT, "LookRightScale"), in.get(SECTION_INPUT, "LookUpScale"),
                e.apply(SEC_ENG, "bSmoothFrameRate"), e.apply(SEC_ENG, "MaxSmoothedFrameRate"),
                e.apply(SEC_SYS, "UseVsync"), e.apply(SEC_SYS, "OneFrameThreadLag"),
                e.apply(SEC_SYS, "ResX"), e.apply(SEC_SYS, "ResY"), e.apply(SEC_SYS, "Fullscreen"),
                IniFile.isReadOnly(engineIni()));
    }

    /**
     * Cursor / camera: mouse smoothing off (the game averages the last frames of movement = delay),
     * vertical axis as fast as the horizontal one (300 / -250 and 500 / -350 when aiming), sensitivity.
     */
    public void applyMouse(boolean noSmoothing, boolean equalAxes, double sensitivity, boolean lock) throws IOException {
        backup();
        IniFile in = new IniFile(inputIni());
        in.set(SECTION_INPUT, "bEnableMouseSmoothing", noSmoothing ? "false" : "true");
        if (equalAxes) {
            in.set(SECTION_INPUT, "LookRightScale", "300");
            in.set(SECTION_INPUT, "LookUpScale", "-300");
            in.set(SECTION_INPUT, "LookRightScaleForFP", "500");
            in.set(SECTION_INPUT, "LookUpScaleForFP", "-500");
        } else {
            in.set(SECTION_INPUT, "LookRightScale", "300");
            in.set(SECTION_INPUT, "LookUpScale", "-250");
            in.set(SECTION_INPUT, "LookRightScaleForFP", "500");
            in.set(SECTION_INPUT, "LookUpScaleForFP", "-350");
        }
        if (sensitivity > 0) in.set(SECTION_INPUT, "MouseSensitivity", String.format(Locale.ROOT, "%.1f", sensitivity));
        in.save(lock);
        log.accept("[OK] Mouse: smoothing " + (noSmoothing ? "off" : "on") + ", axes " + (equalAxes ? "equal" : "original")
                + ", sensitivity " + String.format(Locale.ROOT, "%.0f", sensitivity) + ".");
    }

    /** fps <= 0 = uncapped. VSync off is required for anything above the monitor's refresh rate. */
    public void applyFps(int fps, boolean noVsync, boolean noThreadLag, boolean lock) throws IOException {
        if (!Files.isRegularFile(engineIni())) throw new IOException(ENGINE + " not found - start the game once.");
        backup();
        IniFile en = new IniFile(engineIni());
        if (fps <= 0) {
            en.set(SEC_ENG, "bSmoothFrameRate", "FALSE");
        } else {
            en.set(SEC_ENG, "bSmoothFrameRate", "TRUE");
            en.set(SEC_ENG, "MinSmoothedFrameRate", "22");
            en.set(SEC_ENG, "MaxSmoothedFrameRate", String.valueOf(fps));
        }
        en.set(SEC_SYS, "UseVsync", noVsync ? "False" : "True");
        en.set(SEC_SYS, "OneFrameThreadLag", noThreadLag ? "False" : "True");
        en.save(lock);
        log.accept("[OK] Frame rate: " + (fps <= 0 ? "uncapped" : fps + " fps") + ", VSync " + (noVsync ? "off" : "on")
                + ", render lag " + (noThreadLag ? "removed" : "default") + (lock ? " (" + ENGINE + " locked)." : "."));
    }

    /** Resolution goes to AliceEngine.ini and to every profile (the game applies the profile's value on load). */
    public void applyResolution(int w, int h, boolean fullscreen, boolean lock) throws IOException {
        if (w < 640 || h < 480) throw new IOException("Invalid resolution " + w + "x" + h);
        if (!Files.isRegularFile(engineIni())) throw new IOException(ENGINE + " not found - start the game once.");
        backup();
        IniFile en = new IniFile(engineIni());
        en.set(SEC_SYS, "ResX", String.valueOf(w));
        en.set(SEC_SYS, "ResY", String.valueOf(h));
        en.set(SEC_SYS, "Fullscreen", fullscreen ? "True" : "False");
        en.save(lock);
        for (Path p : profiles()) {
            Path f = p.resolve(CFG);
            ProfileConfig c = readCfg(f);
            if (c == null || c.header.length < CFG_RES_Y + 4) { log.accept("• Profile " + p.getFileName() + ": unknown format, resolution only in " + ENGINE + "."); continue; }
            java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(c.header).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            int ox = b.getInt(CFG_RES_X), oy = b.getInt(CFG_RES_Y);
            if (ox < 320 || ox > 16384 || oy < 200 || oy > 16384) { log.accept("• Profile " + p.getFileName() + ": unexpected header, left as is."); continue; }
            b.putInt(CFG_RES_X, w).putInt(CFG_RES_Y, h);
            write(f, c.toBytes());
        }
        log.accept("[OK] Resolution " + w + "x" + h + (fullscreen ? " fullscreen" : " windowed") + " (" + ENGINE + " + profiles).");
    }

    // ================================================================ backups
    private Path backupDir() { return base.resolve("_AliceBugFixBackup"); }
    public boolean hasBackup() { return Files.isDirectory(backupDir()); }

    /** Keeps the original files (each one only the first time) so "Restore" goes back to before any fix. */
    private void backup() throws IOException {
        Path b = backupDir();
        boolean first = !Files.isDirectory(b);
        keep(inputIni(), b.resolve("Config").resolve(INPUT));
        keep(engineIni(), b.resolve("Config").resolve(ENGINE));
        keep(layoutIni(), b.resolve("Config").resolve(LAYOUT));
        if (gameConfig != null) {
            keep(gameConfig.resolve(GAME_INPUT), b.resolve("Game").resolve(GAME_INPUT));
            keep(gameConfig.resolve(GAME_LAYOUT), b.resolve("Game").resolve(GAME_LAYOUT));
        }
        for (Path p : profiles()) keep(p.resolve(CFG), b.resolve("CheckPoint").resolve(p.getFileName().toString()).resolve(CFG));
        if (first) log.accept("Backup of the original files: " + b);
    }

    private static void keep(Path src, Path dst) throws IOException {
        if (!Files.isRegularFile(src) || Files.exists(dst)) return;
        Files.createDirectories(dst.getParent());
        Files.copy(src, dst);
    }

    public void restore() throws IOException {
        Path b = backupDir();
        if (!Files.isDirectory(b)) { log.accept("No backup yet - nothing to restore."); return; }
        Path in = b.resolve("Config").resolve(INPUT);
        if (Files.exists(in)) { copyOver(in, inputIni()); log.accept("Restored " + INPUT); }
        Path en = b.resolve("Config").resolve(ENGINE);
        if (Files.exists(en)) { copyOver(en, engineIni()); log.accept("Restored " + ENGINE); }
        Path lay = b.resolve("Config").resolve(LAYOUT);
        if (Files.exists(lay)) { copyOver(lay, layoutIni()); log.accept("Restored " + LAYOUT); }
        if (gameConfig != null) {
            for (String g : new String[]{GAME_INPUT, GAME_LAYOUT}) {
                Path src = b.resolve("Game").resolve(g);
                if (Files.exists(src)) {
                    try {
                        Path dst = gameConfig.resolve(g);
                        java.nio.file.attribute.FileTime t = Files.exists(dst) ? Files.getLastModifiedTime(dst) : null;
                        copyOver(src, dst);
                        if (t != null) Files.setLastModifiedTime(dst, t);
                        log.accept("Restored game " + g);
                    }
                    catch (IOException e) { log.accept("[!] Game " + g + ": " + e.getMessage()); }
                }
            }
        }
        Path cps = b.resolve("CheckPoint");
        if (Files.isDirectory(cps)) {
            try (Stream<Path> s = Files.list(cps)) {
                for (Path d : (Iterable<Path>) s::iterator) {
                    Path target = checkpointDir().resolve(d.getFileName().toString()).resolve(CFG);
                    if (Files.exists(d.resolve(CFG)) && Files.isDirectory(target.getParent())) {
                        copyOver(d.resolve(CFG), target);
                        log.accept("Restored profile " + d.getFileName());
                    }
                }
            }
        }
    }

    private static void copyOver(Path src, Path dst) throws IOException {
        boolean ro = Files.exists(dst) && !dst.toFile().canWrite();
        if (ro) dst.toFile().setWritable(true);
        Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
        if (ro) dst.toFile().setReadOnly();
    }
}
