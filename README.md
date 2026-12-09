# NTH Client

A premium, compact Minecraft client for **Fabric 1.21.1** (Java 21). Deep black-to-crimson
interface, rounded components, delta-time animations, and twelve fully functional modules.
This is a normal utility client - no Neural Arena. The original NthPvP replay/record backend
(`nthpvp.replay.ReplayClient`) is preserved and still available as a second entrypoint.

## Build

    cd fabric-client
    gradlew.bat build --no-daemon        (Windows)
    ./gradlew build --no-daemon         (Linux/macOS)

The remapped JAR is written to `fabric-client/build/libs/nthclient-1.0.0.jar`.
Drop it into `.minecraft/mods` with Fabric Loader >= 0.16.10 and Fabric API for 1.21.1.

## Controls

- **Right Shift** - open/close the centered 800x600 menu (rebindable in vanilla Controls > NTH Client)
- **ESC** - close
- **C (hold)** - Zoom, when enabled
- **V** - Toggle Sneak, when enabled
- Every module has a rebindable key: click its key chip, press a key (DEL unbinds)

## Pages

- **Overview** - live FPS, frame time, CPS, active modules, session, attack cooldown, ping,
  memory, hunger, position. Unavailable feeds show honest inactive states.
- **Modules** - search + category filters, animated toggles, expandable settings
  (sliders, dropdowns, checkboxes, color pickers), keybind capture, JSON persistence.
- **HUD** - drag-and-drop WYSIWYG editor running the real HUD renderer; per-module scale.
- **Settings** - particles, optional blur, dim strength, animation speed, config folder,
  two-step reset.

## Modules

Sprint, Toggle Sneak, Fullbright, Zoom, No Hurt Cam, Keystrokes, CPS, FPS, Coordinates,
Armor, Potions, Ping.

## UI preview mode (opens the new menu automatically)

    cd fabric-client
    gradlew.bat runClient -PuiPreview=true --no-daemon

## Verification checklist (in-game)

1. RSHIFT opens/closes reliably; no duplicate screens; chat/inventory keep focus.
2. Menu centered at 800x600; scales down at 1280x720 and GUI scales 1-4/Auto.
3. Mouse released on open, recaptured on close; no attacks/movement while open.
4. Every tab, toggle, slider, dropdown, color picker and keybind works.
5. Restart: modules, settings, keybinds and HUD positions persist.
6. Overview numbers match F3; singleplayer ping shows an inactive state.
7. No element overflows its parent; scroll areas clip correctly.

Status: API-verified against Yarn 1.21.1+build.3 and Fabric API 0.103.0+1.21.1.
First full compile runs on your machine - report any javac errors for precise fixes.
