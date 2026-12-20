# Aether Panel — Minecraft 1.21.4

Client-side Fabric mod with a compact multi-column ClickGUI and configurable information HUD.

## Interface

- Floating category panels for HUD, Player, World, and Visual options, using Redwire's compact ClickGUI layout.
- Redwire-style compact panels with animated open/close transitions, scrollable categories, search, active rows, and an animated accent picker.
- Responsive panel widths with scrolling for longer category lists.
- UI text uses Java SansSerif typography (separate from Minecraft’s bitmap font), rasterized at 4x resolution and downsampled for antialiased glyph edges.
- Open/close with **Right Shift**; press **Escape** to close (or clear the active search query).

## HUD widgets

- Watermark, FPS, coordinates, keystrokes, local clock, and Java memory usage.
- Health, armor, food, ping, horizontal facing, and horizontal movement speed.
- Biome, dimension, world time, weather, block light, and chunk coordinates.
- Held/offhand item names, active-effect count, armor durability, and a simple custom crosshair.
- Settings are saved to `config/aether-panel.properties`.

## Requirements

- Minecraft Java Edition 1.21.4
- Java 21
- Fabric Loader 0.16.9 or newer
- Fabric API 0.119.4+1.21.4
- Gradle 8.12 (for building from source)

## Build

From the project directory:

```bash
gradle --no-daemon build
```

The mod JAR will be written to `build/libs/aether-panel-1.2.0.jar`.

The repository GitHub Actions workflow builds the JAR and uploads it as an artifact on push or manual workflow run.

## Install

Copy the built JAR into the Minecraft instance's `mods` folder. Install Fabric Loader and Fabric API for Minecraft 1.21.4 in that same instance.

This project contains interface and HUD features only; it does not perform automatic attacks or target players.


## GUI port notes

The ClickGUI layout and interaction model are adapted from the user-supplied Redwire source archive.
Its 2D renderer uses supersampled antialiased textures for rounded panels, controls, circles, and HUD cards;
Redwire's 26.3-only render-pipeline classes and gameplay modules are not included. The GUI controls only the existing
Aether Panel HUD settings. The Redwire archive's original license notice is retained in
`REDWIRE-LICENSE.txt`. The project owner reports that the author separately authorized adaptation and reuse.
