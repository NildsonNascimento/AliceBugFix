# Alice: Madness Returns – Bug Fixer

**English** | [Português](README.pt-BR.md)

A **portable** Java tool that fixes the best-known bugs of the PC (Steam) version of **Alice: Madness Returns**: the umbrella that won't open, Hysteria that won't trigger with Enter, controls that lose their commands, mouse lag, locked FPS and resolution.

Made by **Nildo**.

> This is not a trainer and it doesn't touch the game's memory: it only edits the configuration files, and it backs everything up first.

![Bug fixes tab](docs/images/bug_fixes.png)

---

## Features

### "Bug fixes" tab
| Fix | What it does |
|---|---|
| **Umbrella (Block)** | The game's `Key_Block` template is missing `true / OnRelease false`, so the umbrella never opens once the game rebuilds the controls. The tool fixes the command. |
| **Controls** | Restores the full attack, jump, interact, aim, Vorpal Blade, Teapot Cannon and menu (ESC) commands in `[Engine.KeyCommands]`. |
| **Hysteria** | On many PCs **Enter** never reaches the game during gameplay. The tool moves Hysteria to another key (**V** by default) everywhere it is defined: `AliceInput.ini`, `AliceControlLayout.ini`, `DefaultInput.ini`, `DefaultControlLayout.ini` and the profile. It uses the "Switch target (right)" slot of the controls. Optional: the umbrella key also triggers Hysteria when it is ready. |
| **Menu / Interact** | If ESC (menu) or C (interact / Cheshire Cat) lost their key in the profile, they are reassigned. |

### "Controls / Key bindings" tab
- Shows all 33 game actions with primary and secondary keys for each profile.
- **Game defaults** restores the default keys (with Hysteria on V).
- Click a cell and press the key, mouse button or wheel.
- Duplicate keys are highlighted.
- **Apply to this profile** or **Apply to all profiles** saves to `GameConfig_PC.CFG`.

![Controls / Key bindings tab](docs/images/controls.png)

### "Cursor · FPS · Resolution" tab
- **Cursor / Mouse:** turns off mouse smoothing (the camera delay), makes the X and Y axes the same speed and sets the sensitivity.
- **Frame rate:** 30 to 360 FPS limit or uncapped, turns off the game's VSync and removes one frame of render lag (`OneFrameThreadLag`).
- **Resolution:** resolution and fullscreen/windowed, saved to `AliceEngine.ini` and to every profile.

![Cursor · FPS · Resolution tab](docs/images/cursor_fps_resolution.png)

> [!WARNING]
> **Chapter 5 – Dollhouse pinball cannon:** with the frame rate above 60 FPS you can get stuck at the pinball cannon. Set the limit to **60 FPS** in the "Cursor · FPS · Resolution" tab before this section, then raise it again afterwards.

### Safety
- Automatic backup of the original files in `Documents\My Games\Alice Madness Returns\AliceGame\_AliceBugFixBackup`.
- **Restore originals** undoes everything.
- Option to lock the `.ini` files as read-only so the game can't undo the fixes.
- The tool warns you if the game is running. Close the game before applying.

---

## How to use

1. Download `AliceBugFix_Portable.zip` from **Releases** and extract it.
2. Close the game.
3. Run `AliceBugFix.exe`.
4. Choose the fixes and click **Apply fixes** (or use the other tabs).
5. Start the game and load your profile.

**About Hysteria:** it only triggers when Alice is near death, when the Hysteria icon appears and a sound plays. The icon always says "Enter" because that text is fixed in the game's interface; press the key you chose.

---

## Files the tool edits

| File | Location |
|---|---|
| `AliceInput.ini`, `AliceEngine.ini`, `AliceControlLayout.ini` | `Documents\My Games\Alice Madness Returns\AliceGame\Config` |
| `GameConfig_PC.CFG` (one per profile) | `Documents\My Games\Alice Madness Returns\AliceGame\CheckPoint\<profile>` |
| `DefaultInput.ini`, `DefaultControlLayout.ini` | `...\steamapps\common\Alice Madness Returns\AliceGame\Config` (found through Steam; the file's original date is kept) |

---

## Building

Requires **JDK 21**. The scripts use `C:\Program Files\Java\jdk-21.0.12.1\bin`; change the `set "JDK=..."` line if yours is different.

| Script | Result |
|---|---|
| `build.bat` | Builds `AliceBugFix.jar` |
| `run.bat` | Runs the `.jar` |

The portable `.exe` (with Java included) is only available in **Releases**.

---

## Project structure

```
AliceBugFix/
├─ docs/images/                  README screenshots
├─ src/nildo/alicefix/
│  ├─ App.java                   main window and "Bug fixes" tab
│  ├─ ControlsPanel.java         key binding editor
│  ├─ KeyCapture.java            key / mouse capture
│  ├─ DisplayPanel.java          Cursor · FPS · Resolution tab
│  ├─ Fixes.java                 all fixes, backup and restore
│  ├─ IniFile.java               .ini editor that preserves the original file
│  ├─ ProfileConfig.java         reads/writes GameConfig_PC.CFG
│  ├─ UBuf.java                  binary reader/writer (Unreal Engine 3 strings)
│  ├─ Glyphs.java                icons drawn with Java2D
│  └─ res/icon_*.png             window icons
├─ build.bat · run.bat
└─ README.md · README.pt-BR.md
```

---

## Disclaimer

Fan project, not affiliated with EA or Spicy Horse. Use at your own risk; the automatic backup lets you go back to the original state at any time.
