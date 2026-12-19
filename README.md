# Headware

**English** | [简体中文](README.zh-CN.md)

Fabric client mod for Minecraft 26.x (26.1–26.4.1) that paints voxel cosmetics on
the player's head — the top face and all four sides — designed in a 3D web editor.

The code is split into a shared `common/` module and two version-range modules:
`v26.1-26.2/` (26.1, 26.1.1, 26.1.2, 26.2) and `v26.3-26.4.1/` (26.3, 26.4, 26.4.1).

## Versions

The `main` branch contains every stable 26.x version. Browse a range directly:

| Minecraft | Module |
| --- | --- |
| 26.1 – 26.2 | [v26.1-26.2/](v26.1-26.2/) |
| 26.3 – 26.4.1 | [v26.3-26.4.1/](v26.3-26.4.1/) |

26.1, 26.1.1, 26.1.2 and 26.2 share the `v26.1-26.2` jar; 26.3, 26.4 and 26.4.1 share
the `v26.3-26.4.1` jar. GitHub's branch selector only switches branches and tags;
the links above open each range's directory.

## Build Process

Requires JDK 25. The wrapper uses Gradle 9.8.2 and Loom 1.19.7; point Gradle at
a JDK 25 installation — the IDE's Gradle JVM setting, `JAVA_HOME`, or
`org.gradle.java.home`.

```
./gradlew build
```

The jars are put into `v26.1-26.2/build/libs/` and `v26.3-26.4.1/build/libs/`.

## Run

```
./gradlew :v26.1-26.2:runClient
./gradlew :v26.3-26.4.1:runClient
```

The first command runs 26.2 and the second runs 26.4.1; each jar supports its whole
version range. In IntelliJ IDEA, open the repository root; both range modules
appear as Gradle modules and can be run from the Gradle panel.

## Multiplayer

Custom headwear is shared through the server: every client publishes its model
to the server, and the server forwards it to the other clients, including the
players who join later.

- The **server** must run the same mod too (a Fabric server, or the integrated
  server in single player). On a vanilla server nothing is forwarded, so every
  player keeps seeing its own local model on everyone.
- Models are rendered per player: a model received from the server wins, and a
  player without a published model falls back to the client's local model.
- Turn off **Show others my model** in the editor settings (or set `"share": false`
  in `config/headware/config.json`) to stop publishing.
- Models are kept in server memory and dropped when the player disconnects; a
  new save is broadcast immediately.

## Out-of-game editor

On Windows, double-click [HeadwareEditor.bat](HeadwareEditor.bat). It requires
Python 3, starts the same editor locally, and opens it in your browser. Save to
game is disabled; use Export JSON and then Import JSON in game.

The editor also has an English / 中文 language selector. See
[tools/README.md](tools/README.md) for the other options.

## Editor

In game, run `/hw` (or `/hw open`) to open the editor in your default browser.
The chat feedback contains a clickable link and the real URL, which differs when
port 8931 is already taken.

You can also open http://127.0.0.1:8931/ by hand while the game is running.

- Paint / Erase / Add / Pick color
- Resolution 4 / 8 / 16 / 32 / 64 resamples the current voxels (undoable)
- Clear all removes every voxel, after a second confirming click (Ctrl+Z restores)
- Pixels can be painted on the head's top, front, back, left and right faces (the bottom face is not editable)
- Mirror, slice, grid toggle
- Save to game writes `config/headware/ears.json` and applies immediately
- Settings live in `config/headware/config.json`

## License

GPL-3.0-or-later — see [LICENSE](LICENSE).

Copyright (C) 2026 ftr.
