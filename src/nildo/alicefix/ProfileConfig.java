package nildo.alicefix;

import java.util.Arrays;

/**
 * GameConfig_PC.CFG - per-profile options. Layout: 0x60 bytes of video/audio settings,
 * then 66 key names (33 actions x primary/secondary, in the order of [Engine.KeyCommands]),
 * then the remaining options (kept verbatim).
 */
public final class ProfileConfig {
    public static final int HEADER = 0x60, ACTIONS = 33;

    /** Action ids, same order as [Engine.KeyCommands] in AliceInput.ini. */
    public static final String[] IDS = {"MoveForward", "MoveBackward", "MoveRight", "MoveLeft", "AimingMode", "Shrink", "LockOn",
            "SwitchLockedTargetLeft", "Dodge", "Clockbomb", "Jump", "MeleeAttack", "RangeAttack", "ToggleMelee", "SwitchPepperGrinder",
            "SwitchTeapot", "Block", "CallCat", "Menu", "SwitchLockedTargetRight", "PCAttackType", "LockOn1", "ChangeWeaponGroup",
            "VorpalBladeAttack", "PepperGrinderAttack", "HobbyHorseAttack", "ArmTeapotCannonAttack", "LockOn2", "Attack",
            "ArmVorpalBlade", "ArmPepperGrinder", "ArmHobbyHorse", "ArmTeapotCannon"};

    /** Friendly names (note: the game's MoveRight/MoveLeft templates are swapped - A is "MoveRight"). */
    public static final String[] LABELS = {"Move forward", "Move backward", "Strafe left", "Strafe right", "Aim (first person)", "Shrink",
            "Lock-on", "Switch target (left)", "Dodge", "Clockwork Bomb", "Jump / Float", "Melee attack", "Ranged attack",
            "Toggle melee weapon", "Select Pepper Grinder", "Select Teapot Cannon", "Umbrella (Block)", "Interact / Cheshire Cat", "Menu",
            "Hysteria (near death)", "PC attack type (unused)", "Lock-on (alt 1)", "Change weapon group", "Vorpal Blade attack",
            "Pepper Grinder attack", "Hobby Horse attack", "Teapot Cannon attack", "Lock-on (alt 2)", "Attack",
            "Equip Vorpal Blade", "Equip Pepper Grinder", "Equip Hobby Horse", "Equip Teapot Cannon"};

    /** Game default keyboard layout (umbrella on E). */
    public static final String[] DEFAULTS = {"W", "S", "A", "D", "T", "LeftControl", "CapsLock", "Tab", "LeftShift", "Q", "SpaceBar",
            "LeftMouseButton", "RightMouseButton", "R", "MouseScrollUp", "MouseScrollDown", "E", "C", "Escape", "None", "None", "CapsLock",
            "None", "None", "None", "None", "None", "CapsLock", "None", "One", "Two", "Three", "Four",
            "Up", "Down"};

    public static final String[] KEY_NAMES = {"None", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R",
            "S", "T", "U", "V", "W", "X", "Y", "Z", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Zero",
            "SpaceBar", "LeftShift", "RightShift", "LeftControl", "RightControl", "LeftAlt", "RightAlt", "Tab", "CapsLock", "Enter",
            "Escape", "BackSpace", "Up", "Down", "Left", "Right", "Insert", "Delete", "Home", "End", "PageUp", "PageDown",
            "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12",
            "NumPadZero", "NumPadOne", "NumPadTwo", "NumPadThree", "NumPadFour", "NumPadFive", "NumPadSix", "NumPadSeven", "NumPadEight", "NumPadNine",
            "LeftMouseButton", "RightMouseButton", "MiddleMouseButton", "ThumbMouseButton", "ThumbMouseButton2", "MouseScrollUp", "MouseScrollDown",
            "Tilde", "Semicolon", "Comma", "Period", "Slash", "Quote", "LeftBracket", "RightBracket", "Backslash"};

    public byte[] header;
    public String[] keys = new String[ACTIONS * 2];
    public byte[] tail;

    public static ProfileConfig parse(byte[] d) {
        UBuf.In r = new UBuf.In(d);
        ProfileConfig c = new ProfileConfig();
        c.header = r.bytes(HEADER);
        for (int i = 0; i < ACTIONS * 2; i++) c.keys[i] = r.s();
        c.tail = r.bytes(r.remaining());
        return c;
    }

    public byte[] toBytes() {
        UBuf.Out w = new UBuf.Out().bytes(header);
        for (String k : keys) w.s(k == null || k.isEmpty() ? "None" : k);
        return w.bytes(tail).toArray();
    }

    public String primary(int action) { return keys[action]; }
    public String secondary(int action) { return keys[ACTIONS + action]; }
    public void setPrimary(int action, String k) { keys[action] = k; }
    public void setSecondary(int action, String k) { keys[ACTIONS + action] = k; }

    public void resetDefaults() {
        Arrays.fill(keys, "None");
        System.arraycopy(DEFAULTS, 0, keys, 0, ACTIONS);
        keys[ACTIONS] = DEFAULTS[ACTIONS];          // Up    -> move forward (secondary)
        keys[ACTIONS + 1] = DEFAULTS[ACTIONS + 1];  // Down  -> move backward (secondary)
    }

    public static int index(String id) { return Arrays.asList(IDS).indexOf(id); }
}
